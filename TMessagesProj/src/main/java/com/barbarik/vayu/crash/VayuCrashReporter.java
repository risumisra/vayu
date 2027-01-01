package com.barbarik.vayu.crash;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.pm.PackageInfoCompat;

import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.theme.VayuThemes;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class VayuCrashReporter {

    private static final String CRASH_FILE_NAME = "vayu_last_crash.json";
    private static final int MAX_STACK_BYTES = 16384;
    private static final int HTTP_TIMEOUT_MS = 6000;
    private static volatile boolean installed = false;
    private static volatile boolean promptShownThisSession = false;
    private static volatile long launchTimeMs = 0L;

    private VayuCrashReporter() {
    }

    public static void install(Context context) {
        if (installed || context == null) {
            return;
        }
        installed = true;
        launchTimeMs = System.currentTimeMillis();
        final Context appContext = context.getApplicationContext();
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                if (VayuConfig.isCrashReportsEnabled()) {
                    long uptime = System.currentTimeMillis() - launchTimeMs;
                    if (uptime >= 1500L) {
                        writeCrashFile(appContext, thread, throwable);
                    }
                }
            } catch (Throwable ignored) {
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable);
            }
        });
    }

    private static void writeCrashFile(Context context, Thread thread, Throwable throwable) {
        try {
            long versionCode = 0L;
            try {
                PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
                versionCode = PackageInfoCompat.getLongVersionCode(info);
            } catch (Throwable ignored) {
            }
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            throwable.printStackTrace(pw);
            pw.flush();
            String trace = sw.toString();
            if (trace.length() > MAX_STACK_BYTES) {
                trace = trace.substring(0, MAX_STACK_BYTES);
            }
            JSONObject obj = new JSONObject();
            obj.put("timestamp", System.currentTimeMillis());
            obj.put("app_version", VayuConfig.DISPLAY_VERSION_NAME);
            obj.put("version_code", versionCode);
            obj.put("android_sdk", Build.VERSION.SDK_INT);
            obj.put("device_model", Build.MANUFACTURER + " " + Build.MODEL);
            obj.put("thread_name", thread != null ? thread.getName() : "unknown");
            obj.put("exception_class", throwable.getClass().getName());
            obj.put("exception_message", throwable.getMessage() != null ? throwable.getMessage() : "");
            obj.put("stack_trace", trace);
            File file = new File(context.getFilesDir(), CRASH_FILE_NAME);
            try (FileOutputStream fos = new FileOutputStream(file, false)) {
                fos.write(obj.toString().getBytes(StandardCharsets.UTF_8));
                fos.flush();
            }
        } catch (Throwable ignored) {
        }
    }

    public static void promptIfPending(Activity activity) {
        if (activity == null || activity.isFinishing() || promptShownThisSession) {
            return;
        }
        if (!VayuConfig.isCrashReportsEnabled()) {
            return;
        }
        File file = new File(activity.getFilesDir(), CRASH_FILE_NAME);
        if (!file.exists() || file.length() == 0L) {
            return;
        }
        promptShownThisSession = true;
        final String rawJson = readFile(file);
        if (TextUtils.isEmpty(rawJson)) {
            deleteQuietly(file);
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (activity.isFinishing()) {
                return;
            }
            new AlertDialog.Builder(activity)
                    .setTitle("Vayu Closed Unexpectedly")
                    .setMessage("A crash was detected from your last session. Would you like to send the technical error log to the developer? No chats or personal account data are included.")
                    .setPositiveButton("Send Report", (d, w) -> sendReport(activity, file, rawJson))
                    .setNeutralButton("View Log", (d, w) -> showLogDialog(activity, file, rawJson))
                    .setNegativeButton("Dismiss", (d, w) -> deleteQuietly(file))
                    .show();
        });
    }

    private static void showLogDialog(Activity activity, File file, String rawJson) {
        String pretty = rawJson;
        try {
            pretty = new JSONObject(rawJson).toString(2);
        } catch (Throwable ignored) {
        }
        ScrollView scroll = new ScrollView(activity);
        int pad = AndroidUtilities.dp(16);
        scroll.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(8));
        TextView tv = new TextView(activity);
        tv.setText(pretty);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
        tv.setTextColor(VayuThemes.PURE_BLACK_TEXT_PRIMARY);
        tv.setTextIsSelectable(true);
        scroll.addView(tv);
        new AlertDialog.Builder(activity)
                .setTitle("Crash Log")
                .setView(scroll)
                .setPositiveButton("Send Report", (d, w) -> sendReport(activity, file, rawJson))
                .setNegativeButton("Dismiss", (d, w) -> deleteQuietly(file))
                .show();
    }

    private static void sendReport(Activity activity, File file, String rawJson) {
        final String endpoint = BuildConfig.VAYU_CRASH_ENDPOINT != null ? BuildConfig.VAYU_CRASH_ENDPOINT.trim() : "";
        final String token = BuildConfig.VAYU_STATS_TOKEN != null ? BuildConfig.VAYU_STATS_TOKEN.trim() : "";
        deleteQuietly(file);
        if (TextUtils.isEmpty(endpoint)) {
            Toast.makeText(activity, "Crash reporting endpoint is not configured", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(activity, "Sending crash report...", Toast.LENGTH_SHORT).show();
        Utilities.globalQueue.postRunnable(() -> {
            boolean ok = false;
            HttpURLConnection conn = null;
            try {
                byte[] body = rawJson.getBytes(StandardCharsets.UTF_8);
                URL url = new URL(endpoint);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(HTTP_TIMEOUT_MS);
                conn.setReadTimeout(HTTP_TIMEOUT_MS);
                conn.setDoOutput(true);
                conn.setFixedLengthStreamingMode(body.length);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                if (!TextUtils.isEmpty(token)) {
                    conn.setRequestProperty("X-Vayu-Token", token);
                }
                try (OutputStream out = conn.getOutputStream()) {
                    out.write(body);
                    out.flush();
                }
                int code = conn.getResponseCode();
                ok = code >= 200 && code < 300;
            } catch (Throwable ignored) {
            } finally {
                if (conn != null) {
                    try {
                        conn.disconnect();
                    } catch (Throwable ignored) {
                    }
                }
            }
            final boolean sent = ok;
            AndroidUtilities.runOnUIThread(() -> {
                if (!activity.isFinishing()) {
                    Toast.makeText(activity, sent ? "Crash report sent" : "Failed to send crash report", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private static String readFile(File file) {
        try (FileInputStream fis = new FileInputStream(file);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[2048];
            int n;
            while ((n = fis.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return out.toString(StandardCharsets.UTF_8.name());
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static void deleteQuietly(File file) {
        if (file != null && file.exists()) {
            try {
                file.delete();
            } catch (Throwable ignored) {
            }
        }
    }
}

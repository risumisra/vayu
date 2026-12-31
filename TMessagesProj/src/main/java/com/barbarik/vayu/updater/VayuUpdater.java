package com.barbarik.vayu.updater;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.core.content.pm.PackageInfoCompat;

import com.barbarik.vayu.config.VayuConfig;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public final class VayuUpdater {

    private static final Pattern VERSION_CODE_PATTERN = Pattern.compile("versionCode[^0-9]*([0-9]{4,})");
    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build();

    private VayuUpdater() {
    }

    private static final long STARTUP_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L;
    private static boolean checkedThisSession = false;

    public static String getCurrentVersionLabel(android.content.Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return BuildConfig.VERSION_NAME + " (" + PackageInfoCompat.getLongVersionCode(info) + ")";
        } catch (Exception ignored) {
            return BuildConfig.VERSION_NAME;
        }
    }

    public static void checkForUpdatesOnStartup(Activity activity) {
        if (activity == null || checkedThisSession || !VayuConfig.isSilentUpdateCheckEnabled()) {
            return;
        }
        long now = System.currentTimeMillis();
        long last = VayuConfig.getLastUpdateCheckTimeMs();
        if (last > 0L && (now - last) < STARTUP_CHECK_INTERVAL_MS) {
            return;
        }
        checkedThisSession = true;
        VayuConfig.setLastUpdateCheckTimeMs(now);
        checkForUpdates(activity, false);
    }

    public static void checkForUpdates(Activity activity, boolean showNoUpdateToast) {
        if (activity == null) {
            return;
        }
        if (showNoUpdateToast) {
            Toast.makeText(activity, "Checking for updates...", Toast.LENGTH_SHORT).show();
        }
        String slug = VayuConfig.getUpdaterRepoSlug();
        String apiUrl = "https://api.github.com/repos/" + slug + "/releases/latest";

        Utilities.globalQueue.postRunnable(() -> {
            try {
                Request req = new Request.Builder()
                        .url(apiUrl)
                        .addHeader("Accept", "application/vnd.github+json")
                        .build();
                try (Response res = client.newCall(req).execute()) {
                    if (!res.isSuccessful() || res.body() == null) {
                        if (showNoUpdateToast) {
                            AndroidUtilities.runOnUIThread(() ->
                                    Toast.makeText(activity, "Unable to check updates (HTTP " + res.code() + ")", Toast.LENGTH_SHORT).show());
                        }
                        return;
                    }
                    JSONObject release = new JSONObject(res.body().string());
                    String tag = release.optString("tag_name", "");
                    String notes = release.optString("body", "");
                    String apkUrl = null;
                    String apkName = "vayu-update.apk";
                    long apkSize = 0L;
                    String shaUrl = null;

                    JSONArray assets = release.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject a = assets.getJSONObject(i);
                            String name = a.optString("name", "");
                            String url = a.optString("browser_download_url", "");
                            if (name.endsWith(".apk") && name.toLowerCase(Locale.US).contains("arm64")) {
                                apkUrl = url;
                                apkName = name;
                                apkSize = a.optLong("size", 0L);
                            } else if (apkUrl == null && name.endsWith(".apk")) {
                                apkUrl = url;
                                apkName = name;
                                apkSize = a.optLong("size", 0L);
                            } else if (name.endsWith(".sha256")) {
                                shaUrl = url;
                            }
                        }
                    }

                    if (apkUrl == null || tag.isEmpty()) {
                        if (showNoUpdateToast) {
                            AndroidUtilities.runOnUIThread(() ->
                                    Toast.makeText(activity, "No APK release found", Toast.LENGTH_SHORT).show());
                        }
                        return;
                    }

                    long installedCode = getInstalledVersionCode(activity);
                    boolean newer = isReleaseNewer(tag, notes, installedCode);
                    String expectedSha = shaUrl != null ? fetchSha256(shaUrl) : null;
                    final String fUrl = apkUrl;
                    final String fName = apkName;
                    final long fSize = apkSize;
                    final String fSha = expectedSha;

                    AndroidUtilities.runOnUIThread(() -> {
                        if (activity.isFinishing() || activity.isDestroyed()) {
                            return;
                        }
                        if (!newer) {
                            if (showNoUpdateToast) {
                                Toast.makeText(activity, "Vayu is up to date (" + getCurrentVersionLabel(activity) + ")", Toast.LENGTH_SHORT).show();
                            }
                            return;
                        }
                        if (!showNoUpdateToast && tag.equalsIgnoreCase(VayuConfig.getSkippedUpdateTag())) {
                            return;
                        }
                        String sizeLabel = fSize > 0 ? String.format(Locale.US, "%.1f MB", fSize / (1024f * 1024f)) : "arm64-v8a";
                        String body = "Version: " + tag + "\nSize: " + sizeLabel + (notes.isEmpty() ? "" : "\n\n" + notes.trim());
                        new AlertDialog.Builder(activity)
                                .setTitle("Update Available")
                                .setMessage(body)
                                .setNeutralButton("Skip this version", (d, w) -> VayuConfig.setSkippedUpdateTag(tag))
                                .setNegativeButton("Later", null)
                                .setPositiveButton("Download & Install", (d, w) -> startDownload(activity, fUrl, fName, fSize, fSha))
                                .show();
                    });
                }
            } catch (Exception e) {
                if (showNoUpdateToast) {
                    AndroidUtilities.runOnUIThread(() ->
                            Toast.makeText(activity, "Update check failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }
            }
        });
    }

    private static long getInstalledVersionCode(Activity activity) {
        try {
            PackageInfo info = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            return PackageInfoCompat.getLongVersionCode(info);
        } catch (Exception ignored) {
            return 0L;
        }
    }

    private static boolean isReleaseNewer(String tag, String notes, long installedCode) {
        Matcher m = VERSION_CODE_PATTERN.matcher(notes == null ? "" : notes);
        if (m.find() && installedCode > 0) {
            try {
                long releaseCode = Long.parseLong(m.group(1));
                return releaseCode > installedCode;
            } catch (NumberFormatException ignored) {
            }
        }
        String cleanTag = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
        int dashIdx = cleanTag.indexOf('-');
        String baseVer = dashIdx > 0 ? cleanTag.substring(0, dashIdx) : cleanTag;
        int cmp = compareSemantic(baseVer, BuildConfig.VERSION_NAME);
        if (cmp != 0) {
            return cmp > 0;
        }
        if (dashIdx > 0) {
            try {
                int buildNum = Integer.parseInt(cleanTag.substring(dashIdx + 1).replaceAll("[^0-9]", ""));
                long localBuild = installedCode > 0 ? (installedCode / 10L) - 7304L : 0L;
                if (localBuild > 0) {
                    return buildNum > localBuild;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return !cleanTag.equalsIgnoreCase(BuildConfig.VERSION_NAME);
    }

    private static int compareSemantic(String a, String b) {
        String[] pa = a.split("\\.");
        String[] pb = b.split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = i < pa.length ? parseIntSafe(pa[i]) : 0;
            int vb = i < pb.length ? parseIntSafe(pb[i]) : 0;
            if (va != vb) {
                return Integer.compare(va, vb);
            }
        }
        return 0;
    }

    private static int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    private static String fetchSha256(String url) {
        try {
            Request req = new Request.Builder().url(url).build();
            try (Response res = client.newCall(req).execute()) {
                if (res.isSuccessful() && res.body() != null) {
                    String line = res.body().string().trim();
                    int sp = line.indexOf(' ');
                    String candidate = (sp > 0 ? line.substring(0, sp) : line).trim().toLowerCase(Locale.US);
                    if (candidate.matches("[0-9a-f]{64}")) {
                        return candidate;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static void startDownload(Activity activity, String url, String fileName, long expectedBytes, String expectedSha) {
        AtomicBoolean cancelled = new AtomicBoolean(false);
        Call[] activeCall = new Call[1];

        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(22);
        layout.setPadding(pad, AndroidUtilities.dp(12), pad, AndroidUtilities.dp(8));

        TextView status = new TextView(activity);
        status.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        status.setTextSize(14);
        status.setText("Connecting...");
        layout.addView(status, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        ProgressBar progress = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setIndeterminate(expectedBytes <= 0);
        layout.addView(progress, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Downloading Vayu Update")
                .setView(layout)
                .setNegativeButton("Cancel", (d, w) -> {
                    cancelled.set(true);
                    if (activeCall[0] != null) {
                        activeCall[0].cancel();
                    }
                })
                .create();
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();

        Utilities.globalQueue.postRunnable(() -> {
            File outFile = null;
            try {
                File outDir = new File(activity.getCacheDir(), "updates");
                if (!outDir.exists()) {
                    outDir.mkdirs();
                }
                outFile = new File(outDir, fileName);
                Request req = new Request.Builder().url(url).build();
                Call call = client.newCall(req);
                activeCall[0] = call;
                try (Response res = call.execute()) {
                    if (!res.isSuccessful() || res.body() == null) {
                        throw new IllegalStateException("HTTP " + res.code());
                    }
                    long total = res.body().contentLength() > 0 ? res.body().contentLength() : expectedBytes;
                    long downloaded = 0L;
                    long lastUiUpdate = 0L;
                    try (InputStream in = res.body().byteStream();
                         FileOutputStream out = new FileOutputStream(outFile)) {
                        byte[] buf = new byte[16384];
                        int n;
                        while ((n = in.read(buf)) != -1) {
                            if (cancelled.get()) {
                                throw new InterruptedException("Cancelled");
                            }
                            out.write(buf, 0, n);
                            downloaded += n;
                            long now = System.currentTimeMillis();
                            if (now - lastUiUpdate >= 100L || downloaded == total) {
                                lastUiUpdate = now;
                                long dNow = downloaded;
                                AndroidUtilities.runOnUIThread(() -> {
                                    if (total > 0) {
                                        int pct = (int) Math.min(100L, (dNow * 100L) / total);
                                        progress.setIndeterminate(false);
                                        progress.setProgress(pct);
                                        status.setText(String.format(Locale.US, "%.1f / %.1f MB (%d%%)",
                                                dNow / (1024f * 1024f), total / (1024f * 1024f), pct));
                                    } else {
                                        status.setText(String.format(Locale.US, "%.1f MB downloaded",
                                                dNow / (1024f * 1024f)));
                                    }
                                });
                            }
                        }
                    }
                }

                AndroidUtilities.runOnUIThread(() -> {
                    progress.setIndeterminate(true);
                    status.setText("Verifying SHA-256 checksum...");
                });

                if (expectedSha == null || expectedSha.isEmpty()) {
                    throw new IllegalStateException("SHA-256 checksum asset missing");
                }
                String actual = sha256OfFile(outFile);
                if (!expectedSha.equalsIgnoreCase(actual)) {
                    outFile.delete();
                    throw new IllegalStateException("SHA-256 mismatch. Download may be corrupted.");
                }

                final File verifiedApk = outFile;
                AndroidUtilities.runOnUIThread(() -> {
                    dialog.dismiss();
                    launchInstaller(activity, verifiedApk);
                });
            } catch (Exception e) {
                if (outFile != null && outFile.exists() && cancelled.get()) {
                    outFile.delete();
                }
                if (cancelled.get()) {
                    return;
                }
                AndroidUtilities.runOnUIThread(() -> {
                    dialog.dismiss();
                    new AlertDialog.Builder(activity)
                            .setTitle("Update Failed")
                            .setMessage(e.getMessage() == null ? "Download error" : e.getMessage())
                            .setNegativeButton("Close", null)
                            .setPositiveButton("Retry", (d, w) -> startDownload(activity, url, fileName, expectedBytes, expectedSha))
                            .show();
                });
            }
        });
    }

    private static void launchInstaller(Activity activity, File apkFile) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(activity)
                    .setTitle("Permission Required")
                    .setMessage("Allow Vayu to install unknown apps to apply this update.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Open Settings", (d, w) -> {
                        Intent permIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + activity.getPackageName()));
                        activity.startActivity(permIntent);
                    })
                    .show();
            return;
        }
        Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".updater.provider", apkFile);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(intent);
    }

    private static String sha256OfFile(File file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) != -1) {
                md.update(buf, 0, n);
            }
        }
        byte[] digest = md.digest();
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) {
            sb.append(String.format(Locale.US, "%02x", b));
        }
        return sb.toString();
    }
}

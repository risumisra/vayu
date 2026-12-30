package com.barbarik.vayu.updater;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.barbarik.vayu.config.VayuConfig;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public final class VayuUpdater {

    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    private VayuUpdater() {
    }

    public static void checkForUpdates(Activity activity, boolean showNoUpdateToast) {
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
                    String expectedSha = null;

                    JSONArray assets = release.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject a = assets.getJSONObject(i);
                            String name = a.optString("name", "");
                            String url = a.optString("browser_download_url", "");
                            if (name.endsWith(".apk") && name.toLowerCase(Locale.US).contains("arm64")) {
                                apkUrl = url;
                                apkName = name;
                            } else if (apkUrl == null && name.endsWith(".apk")) {
                                apkUrl = url;
                                apkName = name;
                            } else if (name.endsWith(".sha256")) {
                                expectedSha = fetchSha256(url);
                            }
                        }
                    }

                    if (apkUrl == null || tag.isEmpty()) {
                        if (showNoUpdateToast) {
                            AndroidUtilities.runOnUIThread(() ->
                                    Toast.makeText(activity, "No APK release found yet", Toast.LENGTH_SHORT).show());
                        }
                        return;
                    }

                    String current = "v" + BuildConfig.VERSION_NAME;
                    boolean newer = !tag.equalsIgnoreCase(current) && !tag.equalsIgnoreCase(BuildConfig.VERSION_NAME);
                    final String fUrl = apkUrl;
                    final String fName = apkName;
                    final String fSha = expectedSha;

                    AndroidUtilities.runOnUIThread(() -> {
                        if (!newer && showNoUpdateToast) {
                            Toast.makeText(activity, "VAYU is up to date (" + current + ")", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        new AlertDialog.Builder(activity)
                                .setTitle("Update available: " + tag)
                                .setMessage(notes.isEmpty() ? "Download and install the latest arm64-v8a release?" : notes)
                                .setNegativeButton("Later", null)
                                .setPositiveButton("Download", (d, w) -> downloadAndInstall(activity, fUrl, fName, fSha))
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

    private static String fetchSha256(String url) {
        try {
            Request req = new Request.Builder().url(url).build();
            try (Response res = client.newCall(req).execute()) {
                if (res.isSuccessful() && res.body() != null) {
                    String line = res.body().string().trim();
                    int sp = line.indexOf(' ');
                    return (sp > 0 ? line.substring(0, sp) : line).trim().toLowerCase(Locale.US);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static void downloadAndInstall(Activity activity, String url, String fileName, String expectedSha) {
        Toast.makeText(activity, "Downloading update...", Toast.LENGTH_SHORT).show();
        Utilities.globalQueue.postRunnable(() -> {
            try {
                File outDir = new File(activity.getFilesDir(), "temp");
                if (!outDir.exists()) {
                    outDir.mkdirs();
                }
                File outFile = new File(outDir, fileName);
                Request req = new Request.Builder().url(url).build();
                try (Response res = client.newCall(req).execute()) {
                    if (!res.isSuccessful() || res.body() == null) {
                        throw new IllegalStateException("HTTP " + res.code());
                    }
                    try (InputStream in = res.body().byteStream();
                         FileOutputStream out = new FileOutputStream(outFile)) {
                        byte[] buf = new byte[16384];
                        int n;
                        while ((n = in.read(buf)) != -1) {
                            out.write(buf, 0, n);
                        }
                    }
                }
                if (expectedSha != null && !expectedSha.isEmpty()) {
                    String actual = sha256OfFile(outFile);
                    if (!expectedSha.equalsIgnoreCase(actual)) {
                        outFile.delete();
                        throw new IllegalStateException("Checksum mismatch");
                    }
                }
                Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".updater.provider", outFile);
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setDataAndType(uri, "application/vnd.android.package-archive");
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                AndroidUtilities.runOnUIThread(() -> activity.startActivity(intent));
            } catch (Exception e) {
                AndroidUtilities.runOnUIThread(() ->
                        Toast.makeText(activity, "Download failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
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

package com.barbarik.vayu.stats;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.text.TextUtils;

import androidx.core.content.pm.PackageInfoCompat;

import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.data.VayuDatabase;

import org.json.JSONObject;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.Utilities;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class VayuStatsClient {

    private static final long DAILY_INTERVAL_MS = 24L * 60L * 60L * 1000L;
    private static final int TIMEOUT_MS = 5000;
    private static volatile boolean dispatchedThisSession = false;

    private VayuStatsClient() {
    }

    public static void reportIfDue(Context context) {
        if (context == null || dispatchedThisSession) {
            return;
        }
        if (!VayuConfig.isAnonymousStatsEnabled()) {
            return;
        }
        final String endpoint = BuildConfig.VAYU_STATS_ENDPOINT != null ? BuildConfig.VAYU_STATS_ENDPOINT.trim() : "";
        if (TextUtils.isEmpty(endpoint)) {
            return;
        }
        final boolean firstOpen = !VayuConfig.isStatsFirstOpenSent();
        final long now = System.currentTimeMillis();
        final long last = VayuConfig.getStatsLastSentMs();
        if (!firstOpen && last > 0L && (now - last) < DAILY_INTERVAL_MS) {
            return;
        }
        dispatchedThisSession = true;
        final Context appContext = context.getApplicationContext();
        final String event = firstOpen ? "first_open" : "daily_active";
        final String token = BuildConfig.VAYU_STATS_TOKEN != null ? BuildConfig.VAYU_STATS_TOKEN.trim() : "";

        Utilities.globalQueue.postRunnable(() -> {
            HttpURLConnection conn = null;
            try {
                String installId = VayuConfig.getOrCreateStatsInstallId();
                long versionCode = 0L;
                try {
                    PackageInfo info = appContext.getPackageManager().getPackageInfo(appContext.getPackageName(), 0);
                    versionCode = PackageInfoCompat.getLongVersionCode(info);
                } catch (Throwable ignored) {
                }
                VayuDatabase db = VayuDatabase.getInstance();
                JSONObject payload = new JSONObject();
                payload.put("install_id", installId);
                payload.put("event", event);
                payload.put("app_version", VayuConfig.DISPLAY_VERSION_NAME);
                payload.put("version_code", versionCode);
                payload.put("android_sdk", Build.VERSION.SDK_INT);
                payload.put("theme_mode", VayuConfig.getThemeMode());
                payload.put("bottom_pill_mode", VayuConfig.getBottomTabDisplayMode());
                payload.put("chat_lock_in_use", db.getLockedChatCount() > 0);
                payload.put("decoy_configured", VayuConfig.isDecoyPinEnabled());
                payload.put("quiet_view_once", VayuConfig.isQuietViewOnceEnabled());
                payload.put("stay_offline", VayuConfig.isFreezeLastSeenEnabled());
                payload.put("plain_fonts", VayuConfig.isPlainFontsNamesEnabled() || VayuConfig.isPlainFontsMessagesEnabled());
                payload.put("custom_emojis", VayuConfig.isVayuCustomEmojisEnabled());

                byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
                URL url = new URL(endpoint);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(TIMEOUT_MS);
                conn.setReadTimeout(TIMEOUT_MS);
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
                if (code >= 200 && code < 300) {
                    if (firstOpen) {
                        VayuConfig.setStatsFirstOpenSent(true);
                    }
                    VayuConfig.setStatsLastSentMs(now);
                }
            } catch (Throwable ignored) {
            } finally {
                if (conn != null) {
                    try {
                        conn.disconnect();
                    } catch (Throwable ignored) {
                    }
                }
            }
        });
    }
}

package com.barbarik.vayu.updater;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.pm.PackageInfoCompat;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.barbarik.vayu.config.VayuConfig;

import org.json.JSONObject;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.R;
import org.telegram.ui.LaunchActivity;

import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public final class VayuUpdateCheckWorker extends Worker {

    private static final String WORK_NAME = "vayu_bg_update_check";
    private static final String CHANNEL_ID = "vayu_updates_channel";
    private static final int NOTIFICATION_ID = 94110;
    private static final Pattern VERSION_CODE_PATTERN = Pattern.compile("versionCode[^0-9]*([0-9]{4,})");

    public VayuUpdateCheckWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static void syncSchedule(Context context) {
        if (context == null) {
            return;
        }
        WorkManager wm = WorkManager.getInstance(context.getApplicationContext());
        if (!VayuConfig.isBackgroundUpdateChecksEnabled()) {
            wm.cancelUniqueWork(WORK_NAME);
            return;
        }
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(VayuUpdateCheckWorker.class, 12L, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build();
        wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req);
    }

    @NonNull
    @Override
    public Result doWork() {
        if (!VayuConfig.isBackgroundUpdateChecksEnabled()) {
            return Result.success();
        }
        Context ctx = getApplicationContext();
        String slug = VayuConfig.getUpdaterRepoSlug();
        String apiUrl = "https://api.github.com/repos/" + slug + "/releases/latest";
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build();
        try {
            Request req = new Request.Builder()
                    .url(apiUrl)
                    .addHeader("Accept", "application/vnd.github+json")
                    .build();
            try (Response res = client.newCall(req).execute()) {
                if (!res.isSuccessful() || res.body() == null) {
                    return Result.retry();
                }
                JSONObject release = new JSONObject(res.body().string());
                String tag = release.optString("tag_name", "");
                String notes = release.optString("body", "");
                if (tag.isEmpty()) {
                    return Result.success();
                }
                long installedCode = getInstalledVersionCode(ctx);
                if (!VayuUpdater.isReleaseNewer(tag, notes, installedCode)) {
                    return Result.success();
                }
                long releaseCode = extractReleaseCode(notes);
                if (releaseCode > 0L && releaseCode == VayuConfig.getLastNotifiedUpdateCode()) {
                    return Result.success();
                }
                if (postUpdateNotification(ctx, tag)) {
                    if (releaseCode > 0L) {
                        VayuConfig.setLastNotifiedUpdateCode(releaseCode);
                    }
                }
            }
        } catch (Throwable ignored) {
            return Result.retry();
        }
        return Result.success();
    }

    private static long getInstalledVersionCode(Context ctx) {
        try {
            PackageInfo info = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return PackageInfoCompat.getLongVersionCode(info);
        } catch (Exception ignored) {
            return BuildConfig.VERSION_CODE;
        }
    }

    private static long extractReleaseCode(String notes) {
        if (notes == null) {
            return 0L;
        }
        Matcher m = VERSION_CODE_PATTERN.matcher(notes);
        if (m.find()) {
            try {
                return Long.parseLong(m.group(1));
            } catch (NumberFormatException ignored) {
            }
        }
        return 0L;
    }

    private static boolean postUpdateNotification(Context ctx, String tag) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Vayu Updates", NotificationManager.IMPORTANCE_DEFAULT);
            nm.createNotificationChannel(ch);
        }
        Intent intent = new Intent(ctx, LaunchActivity.class);
        intent.setAction(Intent.ACTION_VIEW);
        intent.setData(Uri.parse("tg://vayu_settings?section=updates&key=check_update"));
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getActivity(ctx, NOTIFICATION_ID, intent, flags);
        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.notification)
                .setContentTitle("Vayu Update Available")
                .setContentText("Version " + tag + " is ready to download")
                .setContentIntent(pi)
                .setAutoCancel(true);
        nm.notify(NOTIFICATION_ID, b.build());
        return true;
    }
}

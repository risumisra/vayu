package com.barbarik.vayu.snooze;

import android.content.Context;

import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.barbarik.vayu.data.VayuDatabase;

import org.telegram.messenger.NotificationCenter;

import java.util.concurrent.TimeUnit;

public final class SnoozeManager {

    private SnoozeManager() {
    }

    private static String workName(long dialogId) {
        return "vayu_snooze_" + dialogId;
    }

    public static void snoozeChat(Context context, int account, long dialogId, String chatTitle, long durationMinutes) {
        long delayMs = Math.max(60_000L, durationMinutes * 60_000L);
        long wakeAt = System.currentTimeMillis() + delayMs;
        VayuDatabase.getInstance().upsertSnooze(dialogId, wakeAt);

        Data data = new Data.Builder()
                .putLong("dialog_id", dialogId)
                .putString("chat_title", chatTitle == null ? "Chat" : chatTitle)
                .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(SnoozeWakeWorker.class)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build();

        WorkManager.getInstance(context)
                .enqueueUniqueWork(workName(dialogId), ExistingWorkPolicy.REPLACE, request);

        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogsNeedReload);
    }

    public static void unsnoozeChat(Context context, int account, long dialogId) {
        VayuDatabase.getInstance().removeSnooze(dialogId);
        WorkManager.getInstance(context).cancelUniqueWork(workName(dialogId));
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogsNeedReload);
    }

    public static boolean isSnoozed(long dialogId) {
        return VayuDatabase.getInstance().isSnoozed(dialogId);
    }
}

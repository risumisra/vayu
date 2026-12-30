package com.barbarik.vayu.nudge;

import android.content.Context;
import android.widget.Toast;

import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import org.telegram.ui.ActionBar.AlertDialog;

import java.util.concurrent.TimeUnit;

public final class NudgeScheduler {

    private NudgeScheduler() {
    }

    public static void showPicker(Context context, long dialogId, int msgId, String chatTitle) {
        CharSequence[] options = new CharSequence[]{"1 hour", "3 hours", "6 hours", "12 hours", "24 hours"};
        long[] hours = new long[]{1, 3, 6, 12, 24};

        new AlertDialog.Builder(context)
                .setTitle("Remind if no reply in...")
                .setItems(options, (d, which) -> {
                    schedule(context, dialogId, msgId, chatTitle, hours[which]);
                    Toast.makeText(context, "Nudge scheduled for " + options[which], Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    public static void schedule(Context context, long dialogId, int msgId, String chatTitle, long hours) {
        long sentAt = System.currentTimeMillis();
        Data data = new Data.Builder()
                .putLong("dialog_id", dialogId)
                .putInt("msg_id", msgId)
                .putLong("sent_at", sentAt)
                .putString("chat_title", chatTitle == null ? "Chat" : chatTitle)
                .build();

        OneTimeWorkRequest req = new OneTimeWorkRequest.Builder(NudgeWorker.class)
                .setInitialDelay(Math.max(1L, hours), TimeUnit.HOURS)
                .setInputData(data)
                .build();

        WorkManager.getInstance(context)
                .enqueueUniqueWork("vayu_nudge_" + dialogId + "_" + msgId, ExistingWorkPolicy.REPLACE, req);
    }
}

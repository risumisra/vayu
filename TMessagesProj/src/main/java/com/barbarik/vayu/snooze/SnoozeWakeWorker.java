package com.barbarik.vayu.snooze;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.barbarik.vayu.data.VayuDatabase;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;

public final class SnoozeWakeWorker extends Worker {

    private static final String CHANNEL_ID = "vayu_snooze_alerts";

    public SnoozeWakeWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        long dialogId = getInputData().getLong("dialog_id", 0L);
        String chatTitle = getInputData().getString("chat_title");
        if (dialogId != 0L) {
            VayuDatabase.getInstance().removeSnooze(dialogId);
            AndroidUtilities.runOnUIThread(() ->
                    NotificationCenter.getInstance(UserConfig.selectedAccount)
                            .postNotificationName(NotificationCenter.dialogsNeedReload));
            postWakeNotification(chatTitle == null ? "Chat" : chatTitle, dialogId);
        }
        return Result.success();
    }

    private void postWakeNotification(String title, long dialogId) {
        Context ctx = getApplicationContext();
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Snoozed Chats", NotificationManager.IMPORTANCE_DEFAULT);
            nm.createNotificationChannel(ch);
        }
        NotificationCompat.Builder builder = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.notification)
                .setContentTitle("Snooze ended")
                .setContentText(title + " is back in your chat list")
                .setAutoCancel(true);
        nm.notify((int) (dialogId ^ (dialogId >>> 32)), builder.build());
    }
}

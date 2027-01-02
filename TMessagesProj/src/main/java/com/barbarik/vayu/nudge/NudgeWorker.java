package com.barbarik.vayu.nudge;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.barbarik.vayu.data.VayuDatabase;

import org.telegram.messenger.R;

public final class NudgeWorker extends Worker {

    private static final String CHANNEL_ID = "vayu_nudge_alerts";

    public NudgeWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        long dialogId = getInputData().getLong("dialog_id", 0L);
        long sentAt = getInputData().getLong("sent_at", 0L);
        String title = getInputData().getString("chat_title");
        if (dialogId == 0L) {
            return Result.success();
        }
        boolean replied = VayuDatabase.getInstance().hasIncomingMessageSince(dialogId, sentAt);
        if (!replied) {
            Context ctx = getApplicationContext();
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "No-Reply Nudges", NotificationManager.IMPORTANCE_DEFAULT);
                    nm.createNotificationChannel(ch);
                }
                NotificationCompat.Builder builder = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                        .setSmallIcon(R.drawable.notification)
                        .setContentTitle("No reply yet")
                        .setContentText((title == null ? "Contact" : title) + " hasn't replied to your message")
                        .setAutoCancel(true);
                nm.notify((int) ((dialogId ^ sentAt) & 0x7FFFFFFF), builder.build());
            }
        }
        return Result.success();
    }
}

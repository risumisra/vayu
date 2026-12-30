package com.barbarik.vayu.guard;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.barbarik.vayu.data.VayuDatabase;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.LayoutHelper;

public final class WrongChatGuardBar extends LinearLayout {

    public WrongChatGuardBar(Context context, String label, Runnable onConfirm, Runnable onCancel) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1E293B"));
        bg.setCornerRadius(AndroidUtilities.dp(12));
        bg.setStroke(AndroidUtilities.dp(1), Color.parseColor("#334155"));
        setBackground(bg);
        int h = AndroidUtilities.dp(12);
        int v = AndroidUtilities.dp(10);
        setPadding(h, v, h, v);

        TextView text = new TextView(context);
        text.setText(label);
        text.setTextSize(13);
        text.setTextColor(Color.parseColor("#E2E8F0"));
        addView(text, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 8, 0));

        TextView cancel = new TextView(context);
        cancel.setText("Cancel");
        cancel.setTextSize(13);
        cancel.setTextColor(Color.parseColor("#94A3B8"));
        cancel.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(6), AndroidUtilities.dp(10), AndroidUtilities.dp(6));
        cancel.setOnClickListener(view -> {
            if (onCancel != null) {
                onCancel.run();
            }
        });
        addView(cancel);

        TextView send = new TextView(context);
        send.setText("Send");
        send.setTextSize(13);
        send.setTextColor(Color.parseColor("#2DD4BF"));
        send.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(6), AndroidUtilities.dp(6), AndroidUtilities.dp(6));
        send.setOnClickListener(view -> {
            if (onConfirm != null) {
                onConfirm.run();
            }
        });
        addView(send);
    }

    public static boolean isGuarded(long dialogId) {
        return VayuDatabase.getInstance().isChatGuarded(dialogId);
    }

    public static void setGuarded(long dialogId, boolean guarded) {
        VayuDatabase.getInstance().setChatGuarded(dialogId, guarded);
    }

    public static void confirmIfGuarded(Context context, long dialogId, String chatTitle, String actionLabel, Runnable onProceed) {
        if (!isGuarded(dialogId)) {
            onProceed.run();
            return;
        }
        new AlertDialog.Builder(context)
                .setTitle("Wrong-Chat Guard")
                .setMessage("Confirm " + actionLabel + " to " + (chatTitle == null ? "this guarded chat" : chatTitle) + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Send", (d, w) -> onProceed.run())
                .show();
    }
}

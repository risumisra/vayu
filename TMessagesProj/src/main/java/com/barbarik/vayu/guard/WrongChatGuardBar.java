package com.barbarik.vayu.guard;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.barbarik.vayu.data.VayuDatabase;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class WrongChatGuardBar extends LinearLayout {

    private static final Set<Long> bypassOnceDialogs = ConcurrentHashMap.newKeySet();

    public WrongChatGuardBar(Context context, String label, Runnable onConfirm, Runnable onCancel) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        int h = AndroidUtilities.dp(14);
        int v = AndroidUtilities.dp(10);
        setPadding(h, v, h, v);

        TextView text = new TextView(context);
        text.setText(label);
        text.setTextSize(14);
        text.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        addView(text, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 8, 0));

        TextView cancel = new TextView(context);
        cancel.setText("Cancel");
        cancel.setTextSize(14);
        cancel.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        cancel.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(6), AndroidUtilities.dp(10), AndroidUtilities.dp(6));
        cancel.setOnClickListener(view -> {
            if (onCancel != null) {
                onCancel.run();
            }
        });
        addView(cancel);

        TextView send = new TextView(context);
        send.setText("Send");
        send.setTextSize(14);
        send.setTypeface(AndroidUtilities.bold());
        send.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4));
        send.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(6), AndroidUtilities.dp(6), AndroidUtilities.dp(6));
        send.setOnClickListener(view -> {
            if (onConfirm != null) {
                onConfirm.run();
            }
        });
        addView(send);
    }

    public static boolean isGuarded(long dialogId) {
        return dialogId != 0L && VayuDatabase.getInstance().isChatGuarded(dialogId);
    }

    public static void setGuarded(long dialogId, boolean guarded) {
        VayuDatabase.getInstance().setChatGuarded(dialogId, guarded);
    }

    public static void allowNextSendOnce(long dialogId) {
        bypassOnceDialogs.add(dialogId);
    }

    public static boolean consumeBypassOnce(long dialogId) {
        return bypassOnceDialogs.remove(dialogId);
    }

    public static void confirmIfGuarded(Context context, long dialogId, String chatTitle, String actionLabel, Runnable onProceed) {
        if (!isGuarded(dialogId) || consumeBypassOnce(dialogId)) {
            onProceed.run();
            return;
        }
        String resolvedTitle = chatTitle;
        if (TextUtils.isEmpty(resolvedTitle)) {
            resolvedTitle = "this chat";
        }
        new AlertDialog.Builder(context)
                .setTitle("Send to " + resolvedTitle + "?")
                .setMessage(TextUtils.isEmpty(actionLabel)
                        ? "This chat is protected by Wrong-Chat Guard."
                        : "Confirm sending " + actionLabel + " to " + resolvedTitle + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Send", (d, w) -> {
                    allowNextSendOnce(dialogId);
                    onProceed.run();
                    consumeBypassOnce(dialogId);
                })
                .show();
    }

    public static String resolveTitle(int account, long dialogId) {
        try {
            MessagesController mc = MessagesController.getInstance(account);
            String name = DialogObject.getName(mc.getUserOrChat(dialogId));
            if (!TextUtils.isEmpty(name)) {
                return name;
            }
        } catch (Throwable ignored) {
        }
        return "this chat";
    }
}

package com.barbarik.vayu.ui;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.barbarik.vayu.ai.CatchMeUpSheet;
import com.barbarik.vayu.analytics.ChatAnalyticsSheet;
import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.ghost.ReadReceiptEngine;
import com.barbarik.vayu.guard.WrongChatGuardBar;
import com.barbarik.vayu.notes.ShadowNotesSheet;
import com.barbarik.vayu.security.ChatLockManager;
import com.barbarik.vayu.snooze.SnoozeManager;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.List;

public final class VayuChatMenu {

    public static final int ITEM_VAYU_TOOLS = 9901;

    private VayuChatMenu() {
    }

    public static void attachMenuItem(ActionBarMenuItem headerItem) {
        if (headerItem == null) {
            return;
        }
        headerItem.lazilyAddSubItem(ITEM_VAYU_TOOLS, R.drawable.msg_secret, "VAYU Tools");
    }

    public static void showToolsDialog(
            Context context,
            int account,
            long dialogId,
            String chatTitle,
            int unreadCount,
            List<MessageObject> loadedMessages
    ) {
        ArrayList<String> labels = new ArrayList<>();
        ArrayList<Runnable> actions = new ArrayList<>();

        int currentMode = VayuConfig.getDialogReadReceiptMode(dialogId);
        labels.add("Read Receipt: " + ReadReceiptEngine.getModeLabel(currentMode));
        actions.add(() -> showPerChatReadModePicker(context, dialogId));

        if (ReadReceiptEngine.hasPendingRead(account, dialogId) || unreadCount > 0) {
            labels.add("Send Read Receipt Now");
            actions.add(() -> {
                ReadReceiptEngine.sendManualReadReceipt(account, dialogId);
                Toast.makeText(context, "Read receipt sent", Toast.LENGTH_SHORT).show();
            });
        }

        if (unreadCount > VayuConfig.getAiUnreadThreshold() && loadedMessages != null && !loadedMessages.isEmpty()) {
            labels.add("Catch Me Up (AI Summary)");
            actions.add(() -> {
                int take = Math.min(loadedMessages.size(), Math.min(unreadCount, VayuConfig.getAiUnreadFetchLimit()));
                List<MessageObject> subset = new ArrayList<>(loadedMessages.subList(0, take));
                CatchMeUpSheet.show(context, chatTitle, subset);
            });
        }

        labels.add("Shadow Notes");
        actions.add(() -> ShadowNotesSheet.showDialogNotesList(context, dialogId));

        labels.add("Offline Chat Analytics");
        actions.add(() -> ChatAnalyticsSheet.show(context, dialogId, chatTitle));

        boolean guarded = WrongChatGuardBar.isGuarded(dialogId);
        labels.add(guarded ? "Disable Wrong-Chat Guard" : "Enable Wrong-Chat Guard");
        actions.add(() -> {
            WrongChatGuardBar.setGuarded(dialogId, !guarded);
            Toast.makeText(context, !guarded ? "Chat marked as Guarded" : "Guard removed", Toast.LENGTH_SHORT).show();
        });

        boolean locked = ChatLockManager.isLocked(dialogId);
        labels.add(locked ? "Remove Chat Lock" : "Lock Chat (PIN / Biometric)");
        actions.add(() -> {
            if (locked) {
                ChatLockManager.removeLock(dialogId);
                Toast.makeText(context, "Chat unlocked", Toast.LENGTH_SHORT).show();
            } else {
                showSetLockPinDialog(context, dialogId);
            }
        });

        boolean snoozed = SnoozeManager.isSnoozed(dialogId);
        labels.add(snoozed ? "Unsnooze Chat" : "Snooze Chat");
        actions.add(() -> {
            if (snoozed) {
                SnoozeManager.unsnoozeChat(context, account, dialogId);
                Toast.makeText(context, "Chat restored", Toast.LENGTH_SHORT).show();
            } else {
                showSnoozePicker(context, account, dialogId, chatTitle);
            }
        });

        new AlertDialog.Builder(context)
                .setTitle("VAYU Tools")
                .setItems(labels.toArray(new CharSequence[0]), (d, which) -> actions.get(which).run())
                .show();
    }

    private static void showPerChatReadModePicker(Context context, long dialogId) {
        CharSequence[] options = {
                "Use Global Default",
                "Normal",
                "Read on Reply",
                "Ghost Reply (Never Read)"
        };
        new AlertDialog.Builder(context)
                .setTitle("Per-Chat Read Receipt")
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        VayuConfig.clearDialogReadReceiptMode(dialogId);
                    } else {
                        VayuConfig.setDialogReadReceiptMode(dialogId, which - 1);
                    }
                    Toast.makeText(context, "Updated: " + options[which], Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private static void showSetLockPinDialog(Context context, long dialogId) {
        LinearLayout ll = new LinearLayout(context);
        ll.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        ll.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
        EditText et = new EditText(context);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setHint("Enter PIN (min 4 digits)");
        ll.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        new AlertDialog.Builder(context)
                .setTitle("Lock Chat")
                .setView(ll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Lock", (d, w) -> {
                    String pin = et.getText().toString().trim();
                    if (pin.length() < 4) {
                        Toast.makeText(context, "PIN must be at least 4 digits", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    ChatLockManager.setLock(dialogId, pin, true);
                    Toast.makeText(context, "Chat locked with PIN & Biometric", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private static void showSnoozePicker(Context context, int account, long dialogId, String chatTitle) {
        CharSequence[] options = {"30 minutes", "1 hour", "3 hours", "8 hours", "24 hours"};
        long[] minutes = {30, 60, 180, 480, 1440};
        new AlertDialog.Builder(context)
                .setTitle("Snooze Chat For...")
                .setItems(options, (d, which) -> {
                    SnoozeManager.snoozeChat(context, account, dialogId, chatTitle, minutes[which]);
                    Toast.makeText(context, "Snoozed for " + options[which], Toast.LENGTH_SHORT).show();
                })
                .show();
    }
}

package com.barbarik.vayu.ui;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.barbarik.vayu.analytics.ChatAnalyticsSheet;
import com.barbarik.vayu.batch.VayuBatchDeleteHelper;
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
import org.telegram.ui.ActionBar.Theme;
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
        headerItem.lazilyAddSubItem(ITEM_VAYU_TOOLS, R.drawable.msg_secret, "Vayu Tools");
    }

    public static void showToolsDialog(
            Context context,
            int account,
            long dialogId,
            String chatTitle,
            int unreadCount,
            List<MessageObject> loadedMessages
    ) {
        showToolsDialog(context, account, dialogId, 0, chatTitle, unreadCount, loadedMessages);
    }

    public static void showToolsDialog(
            Context context,
            int account,
            long dialogId,
            int topicId,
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

        labels.add("Shadow Notes");
        actions.add(() -> ShadowNotesSheet.showDialogNotesList(context, dialogId));

        labels.add("Offline Chat Analytics");
        actions.add(() -> ChatAnalyticsSheet.show(context, dialogId, chatTitle));

        boolean guarded = WrongChatGuardBar.isGuarded(dialogId);
        labels.add(guarded ? "Unguard Chat" : "Guard Chat");
        actions.add(() -> {
            WrongChatGuardBar.setGuarded(dialogId, !guarded);
            Toast.makeText(context, !guarded ? "Chat guarded" : "Guard removed", Toast.LENGTH_SHORT).show();
        });

        boolean locked = ChatLockManager.isLocked(dialogId);
        labels.add(locked ? "Unlock Chat" : "Lock Chat");
        actions.add(() -> {
            if (locked) {
                ChatLockManager.removeLock(dialogId);
                Toast.makeText(context, "Chat unlocked", Toast.LENGTH_SHORT).show();
            } else {
                lockChatWithCurrentMode(context, dialogId, null);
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

        if (VayuBatchDeleteHelper.canOfferDeleteAllMyMessages(account, dialogId) && context instanceof android.app.Activity) {
            labels.add("Delete All My Messages");
            actions.add(() -> VayuBatchDeleteHelper.promptAndDeleteAllMyMessages((android.app.Activity) context, account, dialogId, topicId));
        }

        new AlertDialog.Builder(context)
                .setTitle("Vayu Tools")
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

    public static void lockChatWithCurrentMode(Context context, long dialogId, Runnable onDone) {
        if (VayuConfig.getPinMode() == VayuConfig.PIN_MODE_UNIFIED) {
            if (ChatLockManager.hasUnifiedPin()) {
                ChatLockManager.setLockWithUnifiedPin(dialogId, true);
                Toast.makeText(context, "Chat locked", Toast.LENGTH_SHORT).show();
                if (onDone != null) {
                    onDone.run();
                }
                return;
            }
            showSetUnifiedPinDialog(context, () -> {
                ChatLockManager.setLockWithUnifiedPin(dialogId, true);
                Toast.makeText(context, "Chat locked", Toast.LENGTH_SHORT).show();
                if (onDone != null) {
                    onDone.run();
                }
            });
            return;
        }
        showSetLockPinDialog(context, dialogId, onDone);
    }

    public static void showSetUnifiedPinDialog(Context context, Runnable onSaved) {
        LinearLayout ll = new LinearLayout(context);
        ll.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        ll.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
        EditText et = new EditText(context);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        et.setHintTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        et.setHint("Enter Unified PIN (min 4 digits)");
        ll.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("Set Unified PIN")
                .setView(ll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String pin = et.getText().toString().trim();
            if (pin.length() < 4) {
                Toast.makeText(context, "PIN must be at least 4 digits", Toast.LENGTH_SHORT).show();
                return;
            }
            if (ChatLockManager.isRealPinSameAsDecoy(pin)) {
                Toast.makeText(context, "Real PIN cannot match your Decoy PIN", Toast.LENGTH_SHORT).show();
                return;
            }
            ChatLockManager.convertAllLocksToUnified(pin);
            dialog.dismiss();
            if (onSaved != null) {
                onSaved.run();
            }
        });
    }

    public static void showSetLockPinDialog(Context context, long dialogId) {
        showSetLockPinDialog(context, dialogId, null);
    }

    public static void showSetLockPinDialog(Context context, long dialogId, Runnable onLocked) {
        LinearLayout ll = new LinearLayout(context);
        ll.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        ll.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
        EditText et = new EditText(context);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        et.setHintTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        et.setHint("Enter PIN (min 4 digits)");
        ll.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("Lock Chat")
                .setView(ll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Lock", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String pin = et.getText().toString().trim();
            if (pin.length() < 4) {
                Toast.makeText(context, "PIN must be at least 4 digits", Toast.LENGTH_SHORT).show();
                return;
            }
            if (ChatLockManager.isRealPinSameAsDecoy(pin)) {
                Toast.makeText(context, "Real PIN cannot match your Decoy PIN", Toast.LENGTH_SHORT).show();
                return;
            }
            ChatLockManager.setLock(dialogId, pin, true);
            Toast.makeText(context, "Chat locked", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (onLocked != null) {
                onLocked.run();
            }
        });
    }

    public static void showSnoozePicker(Context context, int account, long dialogId, String chatTitle) {
        CharSequence[] options = {"30 minutes", "1 hour", "3 hours", "8 hours", "24 hours"};
        long[] minutes = {30, 60, 180, 480, 1440};
        new AlertDialog.Builder(context)
                .setTitle("Snooze Chat")
                .setItems(options, (d, which) -> {
                    SnoozeManager.snoozeChat(context, account, dialogId, chatTitle, minutes[which]);
                    Toast.makeText(context, "Snoozed for " + options[which], Toast.LENGTH_SHORT).show();
                })
                .show();
    }
}

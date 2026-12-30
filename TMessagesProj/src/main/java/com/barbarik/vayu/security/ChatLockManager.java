package com.barbarik.vayu.security;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.data.VayuDatabase.ChatLockRecord;
import com.barbarik.vayu.ui.DecoyChatActivity;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.PasscodeView;

import java.util.List;

public final class ChatLockManager {

    private static final java.util.Map<Long, Long> justUnlockedDialogs = new java.util.concurrent.ConcurrentHashMap<>();

    private ChatLockManager() {
    }

    public static void markJustUnlocked(long dialogId) {
        justUnlockedDialogs.put(dialogId, System.currentTimeMillis());
    }

    public static boolean consumeJustUnlocked(long dialogId) {
        Long ts = justUnlockedDialogs.remove(dialogId);
        return ts != null && (System.currentTimeMillis() - ts) < 10000L;
    }

    public static boolean isLocked(long dialogId) {
        return dialogId != 0L && VayuDatabase.getInstance().getChatLock(dialogId) != null;
    }

    public static boolean isHiddenByDecoy(long dialogId) {
        return dialogId != 0L && VayuDatabase.getInstance().isChatHiddenByDecoy(dialogId);
    }

    public static void revealHiddenChat(int account, long dialogId) {
        VayuDatabase.getInstance().setChatHiddenByDecoy(dialogId, false);
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogsNeedReload, true);
    }

    public static void setLock(long dialogId, String pin, boolean useBiometric) {
        String salt = PinHasher.generateSalt();
        String hash = PinHasher.hashPin(pin, salt);
        VayuDatabase.getInstance().setChatLock(dialogId, hash, salt, useBiometric);
    }

    public static void removeLock(long dialogId) {
        VayuDatabase.getInstance().removeChatLock(dialogId);
    }

    public static boolean matchesAnyRealLockPin(String pin) {
        if (pin == null || pin.trim().isEmpty()) {
            return false;
        }
        String candidate = pin.trim();
        VayuDatabase db = VayuDatabase.getInstance();
        List<Long> ids = db.getLockedChatIds();
        for (Long id : ids) {
            ChatLockRecord rec = db.getChatLock(id);
            if (rec != null && PinHasher.verifyPin(candidate, rec.pinHash, rec.pinSalt)) {
                return true;
            }
        }
        return false;
    }

    public static boolean matchesRealLockPin(long dialogId, String pin) {
        ChatLockRecord rec = VayuDatabase.getInstance().getChatLock(dialogId);
        return rec != null && PinHasher.verifyPin(pin, rec.pinHash, rec.pinSalt);
    }

    public static boolean setDecoyPin(String pin) {
        if (pin == null || pin.trim().length() < 4) {
            return false;
        }
        String trimmed = pin.trim();
        if (matchesAnyRealLockPin(trimmed)) {
            return false;
        }
        String salt = PinHasher.generateSalt();
        String hash = PinHasher.hashPin(trimmed, salt);
        VayuConfig.setDecoyPinSalt(salt);
        VayuConfig.setDecoyPinHash(hash);
        return true;
    }

    public static boolean isDecoyPinSameAsAnyReal(String pin) {
        return pin != null && matchesAnyRealLockPin(pin.trim());
    }

    public static boolean isDecoyMatch(String pin) {
        if (!VayuConfig.isDecoyPinEnabled()) {
            return false;
        }
        String hash = VayuConfig.getDecoyPinHash();
        String salt = VayuConfig.getDecoyPinSalt();
        if (hash.isEmpty() || salt.isEmpty()) {
            return false;
        }
        return PinHasher.verifyPin(pin, hash, salt);
    }

    public static void guardOpenChat(BaseFragment host, long dialogId, Runnable onUnlock) {
        if (host == null || dialogId == 0L) {
            if (onUnlock != null) {
                onUnlock.run();
            }
            return;
        }
        ChatLockRecord lock = VayuDatabase.getInstance().getChatLock(dialogId);
        if (lock == null) {
            onUnlock.run();
            return;
        }
        Activity activity = host.getParentActivity();
        if (activity == null) {
            return;
        }
        int account = host.getCurrentAccount();
        String title = resolveDialogTitle(account, dialogId);
        showNativePasscodeDialog(activity, lock, dialogId, title, account, host, onUnlock);
    }

    public static void guardOpenChatActivity(Activity activity, int account, long dialogId, Runnable onUnlock, Runnable onDecoyEmpty, Runnable onCancel) {
        if (activity == null || dialogId == 0L) {
            if (onUnlock != null) {
                onUnlock.run();
            }
            return;
        }
        ChatLockRecord lock = VayuDatabase.getInstance().getChatLock(dialogId);
        if (lock == null) {
            if (onUnlock != null) {
                onUnlock.run();
            }
            return;
        }
        String title = resolveDialogTitle(account, dialogId);
        showNativePasscodeDialog(activity, lock, dialogId, title, account, null, onUnlock, onDecoyEmpty, onCancel);
    }

    public static void verifyAnyRealPin(Activity activity, ChatLockRecord lock, Runnable onVerified) {
        if (activity == null || lock == null) {
            return;
        }
        showSimplePasscodeCheck(activity, lock, onVerified);
    }

    private static String resolveDialogTitle(int account, long dialogId) {
        try {
            MessagesController mc = MessagesController.getInstance(account);
            String name = DialogObject.getName(mc.getUserOrChat(dialogId));
            if (name != null && !name.isEmpty()) {
                return name;
            }
        } catch (Throwable ignored) {
        }
        return "Chat";
    }

    private static void showNativePasscodeDialog(
            Activity activity,
            ChatLockRecord lock,
            long dialogId,
            String chatTitle,
            int account,
            BaseFragment host,
            Runnable onUnlock
    ) {
        showNativePasscodeDialog(activity, lock, dialogId, chatTitle, account, host, onUnlock, null, null);
    }

    private static void showNativePasscodeDialog(
            Activity activity,
            ChatLockRecord lock,
            long dialogId,
            String chatTitle,
            int account,
            BaseFragment host,
            Runnable onUnlock,
            Runnable onDecoyEmptyCallback,
            Runnable onCancel
    ) {
        ChatPasscodeDialog dialog = new ChatPasscodeDialog(
                activity,
                entered -> {
                    if (PinHasher.verifyPin(entered, lock.pinHash, lock.pinSalt)) {
                        return 1;
                    }
                    if (isDecoyMatch(entered)) {
                        return 2;
                    }
                    return 0;
                },
                () -> {
                    if (VayuConfig.getDecoyPinAction() == VayuConfig.DECOY_ACTION_HIDE_CHAT) {
                        VayuDatabase.getInstance().setChatHiddenByDecoy(dialogId, true);
                        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogsNeedReload, true);
                    } else if (onDecoyEmptyCallback != null) {
                        onDecoyEmptyCallback.run();
                    } else if (host != null) {
                        host.presentFragment(new DecoyChatActivity(dialogId, chatTitle));
                    }
                },
                () -> {
                    markJustUnlocked(dialogId);
                    if (onUnlock != null) {
                        onUnlock.run();
                    }
                },
                onCancel,
                lock.useBiometric
        );
        dialog.show();
    }

    private static void showSimplePasscodeCheck(Activity activity, ChatLockRecord lock, Runnable onVerified) {
        ChatPasscodeDialog dialog = new ChatPasscodeDialog(
                activity,
                entered -> PinHasher.verifyPin(entered, lock.pinHash, lock.pinSalt) ? 1 : 0,
                null,
                onVerified,
                null,
                lock.useBiometric
        );
        dialog.show();
    }

    private static final class ChatPasscodeDialog extends Dialog {

        private final FrameLayout windowView;
        private final PasscodeView passcodeView;

        ChatPasscodeDialog(
                @NonNull Context context,
                java.util.function.Function<String, Integer> checker,
                Runnable onDecoy,
                Runnable onUnlock,
                Runnable onCancel,
                boolean allowBiometric
        ) {
            super(context, R.style.TransparentDialog);
            AndroidUtilities.enableEdgeToEdge(getWindow());
            windowView = new FrameLayout(context);
            ViewCompat.setOnApplyWindowInsetsListener(windowView, (v, insets) -> WindowInsetsCompat.CONSUMED);
            passcodeView = new PasscodeView(context) {
                @Override
                protected boolean isAppLock() {
                    return false;
                }

                @Override
                protected void onHidden() {
                    passcodeView.setVayuChatLockCallbacks(null, null, null, false);
                    try {
                        ChatPasscodeDialog.super.dismiss();
                    } catch (Exception ignored) {
                    }
                }
            };
            passcodeView.setVayuChatLockCallbacks(checker, onDecoy, onCancel, allowBiometric);
            passcodeView.setDelegate(view -> {
                if (onUnlock != null) {
                    onUnlock.run();
                }
            });
            windowView.addView(passcodeView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.FILL));
        }

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            Window window = getWindow();
            if (window == null) {
                return;
            }
            window.setWindowAnimations(R.style.DialogNoAnimation);
            setContentView(windowView, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            WindowManager.LayoutParams params = window.getAttributes();
            params.width = ViewGroup.LayoutParams.MATCH_PARENT;
            params.height = ViewGroup.LayoutParams.MATCH_PARENT;
            params.gravity = Gravity.FILL;
            params.dimAmount = 0;
            params.flags &= ~WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
            if (!BuildVars.DEBUG_PRIVATE_VERSION) {
                params.flags |= WindowManager.LayoutParams.FLAG_SECURE;
            }
            params.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    | WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR
                    | WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
                    | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
                    | WindowManager.LayoutParams.FLAG_FULLSCREEN;
            window.setAttributes(params);
            windowView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_VISIBLE);
            passcodeView.onShow(true, true);
        }

        @Override
        public void onBackPressed() {
            if (passcodeView.onBackPressed()) {
                passcodeView.dismiss();
            }
        }

        @Override
        public void dismiss() {
            passcodeView.setVayuChatLockCallbacks(null, null, null, false);
            super.dismiss();
        }
    }

    public static void revealAllHiddenForCurrentUser(Activity activity, Runnable onDone) {
        VayuDatabase db = VayuDatabase.getInstance();
        List<Long> locked = db.getLockedChatIds();
        if (locked.isEmpty()) {
            for (Long id : db.getHiddenLockedChatIds()) {
                db.setChatHiddenByDecoy(id, false);
            }
            NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.dialogsNeedReload, true);
            if (onDone != null) {
                onDone.run();
            }
            return;
        }
        ChatLockRecord sample = db.getChatLock(locked.get(0));
        verifyAnyRealPin(activity, sample, () -> {
            for (Long id : db.getHiddenLockedChatIds()) {
                db.setChatHiddenByDecoy(id, false);
            }
            NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.dialogsNeedReload, true);
            if (onDone != null) {
                onDone.run();
            }
        });
    }
}

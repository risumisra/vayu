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

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.PasscodeView;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ChatLockManager {

    private static final java.util.Map<Long, Long> justUnlockedDialogs = new ConcurrentHashMap<>();
    private static final Set<Long> unlockedSessions = ConcurrentHashMap.newKeySet();
    private static final CopyOnWriteArrayList<Runnable> lockListeners = new CopyOnWriteArrayList<>();

    private ChatLockManager() {
    }

    public static void addLockListener(Runnable listener) {
        if (listener != null && !lockListeners.contains(listener)) {
            lockListeners.add(listener);
        }
    }

    public static void removeLockListener(Runnable listener) {
        if (listener != null) {
            lockListeners.remove(listener);
        }
    }

    public static void markJustUnlocked(long dialogId) {
        justUnlockedDialogs.put(dialogId, System.currentTimeMillis());
        unlockedSessions.add(dialogId);
    }

    public static boolean consumeJustUnlocked(long dialogId) {
        Long ts = justUnlockedDialogs.remove(dialogId);
        if (ts != null && (System.currentTimeMillis() - ts) < 10000L) {
            unlockedSessions.add(dialogId);
            return true;
        }
        return false;
    }

    public static boolean isSessionUnlocked(long dialogId) {
        return dialogId != 0L && unlockedSessions.contains(dialogId);
    }

    public static void lockDialog(long dialogId) {
        if (dialogId != 0L) {
            justUnlockedDialogs.remove(dialogId);
            unlockedSessions.remove(dialogId);
        }
    }

    public static void lockAllSessions() {
        justUnlockedDialogs.clear();
        unlockedSessions.clear();
        for (Runnable r : lockListeners) {
            try {
                r.run();
            } catch (Throwable ignored) {
            }
        }
    }

    public static void onAppBackgrounded(Activity activity) {
        lockAllSessions();
    }

    public static void onScreenOff() {
        AndroidUtilities.runOnUIThread(ChatLockManager::lockAllSessions);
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

    public static boolean hasUnifiedPin() {
        return !VayuConfig.getUnifiedPinHash().isEmpty() && !VayuConfig.getUnifiedPinSalt().isEmpty();
    }

    public static boolean verifyUnifiedPin(String pin) {
        if (pin == null || !hasUnifiedPin()) {
            return false;
        }
        return PinHasher.verifyPin(pin.trim(), VayuConfig.getUnifiedPinHash(), VayuConfig.getUnifiedPinSalt());
    }

    public static boolean setUnifiedPin(String pin) {
        if (pin == null || pin.trim().length() < 4) {
            return false;
        }
        String trimmed = pin.trim();
        if (isRealPinSameAsDecoy(trimmed)) {
            return false;
        }
        String salt = PinHasher.generateSalt();
        String hash = PinHasher.hashPin(trimmed, salt);
        VayuConfig.setUnifiedPinSalt(salt);
        VayuConfig.setUnifiedPinHash(hash);
        return true;
    }

    public static void convertAllLocksToUnified(String pin) {
        if (!setUnifiedPin(pin)) {
            return;
        }
        String hash = VayuConfig.getUnifiedPinHash();
        String salt = VayuConfig.getUnifiedPinSalt();
        VayuDatabase db = VayuDatabase.getInstance();
        for (Long id : db.getLockedChatIds()) {
            ChatLockRecord existing = db.getChatLock(id);
            boolean bio = existing == null || existing.useBiometric;
            db.setChatLock(id, hash, salt, bio);
        }
        VayuConfig.setPinMode(VayuConfig.PIN_MODE_UNIFIED);
    }

    public static void setLock(long dialogId, String pin, boolean useBiometric) {
        String salt = PinHasher.generateSalt();
        String hash = PinHasher.hashPin(pin, salt);
        VayuDatabase.getInstance().setChatLock(dialogId, hash, salt, useBiometric);
    }

    public static boolean setLockWithUnifiedPin(long dialogId, boolean useBiometric) {
        if (!hasUnifiedPin()) {
            return false;
        }
        VayuDatabase.getInstance().setChatLock(dialogId, VayuConfig.getUnifiedPinHash(), VayuConfig.getUnifiedPinSalt(), useBiometric);
        return true;
    }

    public static void removeLock(long dialogId) {
        VayuDatabase.getInstance().removeChatLock(dialogId);
    }

    public static boolean matchesAnyRealLockPin(String pin) {
        if (pin == null || pin.trim().isEmpty()) {
            return false;
        }
        String candidate = pin.trim();
        if (verifyUnifiedPin(candidate)) {
            return true;
        }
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
        if (pin == null) {
            return false;
        }
        String trimmed = pin.trim();
        if (VayuConfig.getPinMode() == VayuConfig.PIN_MODE_UNIFIED && hasUnifiedPin()) {
            return verifyUnifiedPin(trimmed);
        }
        ChatLockRecord rec = VayuDatabase.getInstance().getChatLock(dialogId);
        return rec != null && PinHasher.verifyPin(trimmed, rec.pinHash, rec.pinSalt);
    }

    public static boolean isRealPinSameAsDecoy(String pin) {
        if (pin == null || pin.trim().isEmpty()) {
            return false;
        }
        String hash = VayuConfig.getDecoyPinHash();
        String salt = VayuConfig.getDecoyPinSalt();
        if (hash.isEmpty() || salt.isEmpty()) {
            return false;
        }
        return PinHasher.verifyPin(pin.trim(), hash, salt);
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
                    if (matchesRealLockPin(dialogId, entered)) {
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
                        Bundle decoyArgs = new Bundle();
                        if (dialogId > 0) {
                            decoyArgs.putLong("user_id", dialogId);
                        } else {
                            decoyArgs.putLong("chat_id", -dialogId);
                        }
                        decoyArgs.putBoolean("vayu_decoy_session", true);
                        host.presentFragment(new ChatActivity(decoyArgs));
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
        private final boolean autoBiometric;

        ChatPasscodeDialog(
                @NonNull Context context,
                java.util.function.Function<String, Integer> checker,
                Runnable onDecoy,
                Runnable onUnlock,
                Runnable onCancel,
                boolean allowBiometric
        ) {
            super(context, R.style.TransparentDialog);
            this.autoBiometric = allowBiometric;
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
            if (autoBiometric) {
                AndroidUtilities.runOnUIThread(() -> {
                    if (isShowing()) {
                        passcodeView.triggerVayuFingerprint();
                    }
                }, 180L);
            }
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

    public static void verifyAnyRealPinOrBiometric(Activity activity, Runnable onVerified) {
        if (activity == null || onVerified == null) {
            return;
        }
        if (VayuConfig.getPinMode() == VayuConfig.PIN_MODE_UNIFIED && hasUnifiedPin()) {
            ChatLockRecord rec = new ChatLockRecord();
            rec.dialogId = 0L;
            rec.pinHash = VayuConfig.getUnifiedPinHash();
            rec.pinSalt = VayuConfig.getUnifiedPinSalt();
            rec.useBiometric = true;
            showSimplePasscodeCheck(activity, rec, onVerified);
            return;
        }
        VayuDatabase db = VayuDatabase.getInstance();
        List<Long> locked = db.getLockedChatIds();
        if (locked.isEmpty()) {
            onVerified.run();
            return;
        }
        ChatLockRecord sample = db.getChatLock(locked.get(0));
        showSimplePasscodeCheck(activity, sample, onVerified);
    }

    public static void revealAllHiddenForCurrentUser(Activity activity, Runnable onDone) {
        verifyAnyRealPinOrBiometric(activity, () -> {
            VayuDatabase db = VayuDatabase.getInstance();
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

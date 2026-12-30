package com.barbarik.vayu.security;

import android.app.Activity;
import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.data.VayuDatabase.ChatLockRecord;
import com.barbarik.vayu.ui.DecoyChatActivity;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

public final class ChatLockManager {

    private ChatLockManager() {
    }

    public static boolean isLocked(long dialogId) {
        return VayuDatabase.getInstance().getChatLock(dialogId) != null;
    }

    public static void setLock(long dialogId, String pin, boolean useBiometric) {
        String salt = PinHasher.generateSalt();
        String hash = PinHasher.hashPin(pin, salt);
        VayuDatabase.getInstance().setChatLock(dialogId, hash, salt, useBiometric);
    }

    public static void removeLock(long dialogId) {
        VayuDatabase.getInstance().removeChatLock(dialogId);
    }

    public static boolean setDecoyPin(String pin) {
        if (pin == null || pin.trim().length() < 4) {
            return false;
        }
        String salt = PinHasher.generateSalt();
        String hash = PinHasher.hashPin(pin.trim(), salt);
        VayuConfig.setDecoyPinSalt(salt);
        VayuConfig.setDecoyPinHash(hash);
        return true;
    }

    public static boolean isDecoyMatch(String pin) {
        if (!VayuConfig.isDecoyPinEnabled()) {
            return false;
        }
        return PinHasher.verifyPin(pin, VayuConfig.getDecoyPinHash(), VayuConfig.getDecoyPinSalt());
    }

    public static void guardOpenChat(BaseFragment host, long dialogId, Runnable onUnlock) {
        ChatLockRecord lock = VayuDatabase.getInstance().getChatLock(dialogId);
        if (lock == null) {
            onUnlock.run();
            return;
        }
        Activity activity = host.getParentActivity();
        if (activity == null) {
            return;
        }
        if (lock.useBiometric && activity instanceof FragmentActivity && canUseBiometric(activity)) {
            showBiometricPrompt((FragmentActivity) activity, lock, host, onUnlock);
        } else {
            showPinDialog(activity, lock, host, onUnlock);
        }
    }

    private static boolean canUseBiometric(Context context) {
        int res = BiometricManager.from(context).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK
                        | BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return res == BiometricManager.BIOMETRIC_SUCCESS;
    }

    private static void showBiometricPrompt(FragmentActivity activity, ChatLockRecord lock, BaseFragment host, Runnable onUnlock) {
        BiometricPrompt prompt = new BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        onUnlock.run();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                            showPinDialog(activity, lock, host, onUnlock);
                        }
                    }
                });
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Locked Chat")
                .setSubtitle("Verify identity to open this conversation")
                .setNegativeButtonText("Use PIN")
                .build();
        prompt.authenticate(info);
    }

    public static void showPinDialog(Activity activity, ChatLockRecord lock, BaseFragment host, Runnable onUnlock) {
        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        container.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(4));

        TextView subtitle = new TextView(activity);
        subtitle.setText("Enter chat PIN");
        subtitle.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        subtitle.setTextSize(14);
        container.addView(subtitle);

        EditText input = new EditText(activity);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setGravity(Gravity.CENTER_HORIZONTAL);
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHint("PIN");
        container.addView(input);

        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle("Unlock Chat");
        builder.setView(container);
        builder.setNegativeButton("Cancel", null);
        builder.setPositiveButton("Unlock", (dialog, which) -> {
            String entered = input.getText().toString().trim();
            if (PinHasher.verifyPin(entered, lock.pinHash, lock.pinSalt)) {
                onUnlock.run();
            } else if (isDecoyMatch(entered)) {
                if (host != null) {
                    host.presentFragment(new DecoyChatActivity());
                }
            } else {
                Toast.makeText(activity, "Incorrect PIN", Toast.LENGTH_SHORT).show();
            }
        });
        builder.show();
    }
}

package com.barbarik.vayu.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

public final class VayuSettingsLinkRouter {

    private static final Map<String, String> KEY_TO_SECTION = new HashMap<>();

    static {
        KEY_TO_SECTION.put("read_mode", "privacy");
        KEY_TO_SECTION.put("stay_offline", "privacy");
        KEY_TO_SECTION.put("pulse_online", "privacy");
        KEY_TO_SECTION.put("hide_typing", "privacy");
        KEY_TO_SECTION.put("hide_stories", "privacy");
        KEY_TO_SECTION.put("keep_deleted", "privacy");
        KEY_TO_SECTION.put("keep_edited", "privacy");
        KEY_TO_SECTION.put("chat_lock", "privacy");
        KEY_TO_SECTION.put("guarded_chats", "privacy");
        KEY_TO_SECTION.put("custom_device_identity", "privacy");
        KEY_TO_SECTION.put("panic_mode", "privacy");
        KEY_TO_SECTION.put("plain_fonts", "chats");
        KEY_TO_SECTION.put("transfer_boost", "media");
        KEY_TO_SECTION.put("video_shape", "appearance");
        KEY_TO_SECTION.put("quick_photo_shortcuts", "chats");
        KEY_TO_SECTION.put("quick_sticker_shortcuts", "chats");
        KEY_TO_SECTION.put("quick_gallery_bar", "chats");
        KEY_TO_SECTION.put("local_transcription", "chats");
        KEY_TO_SECTION.put("hide_greeting_stickers", "chats");
        KEY_TO_SECTION.put("timestamp_seconds", "appearance");
        KEY_TO_SECTION.put("timestamp_format", "appearance");
        KEY_TO_SECTION.put("timestamp_date", "appearance");
        KEY_TO_SECTION.put("wider_channels", "appearance");
        KEY_TO_SECTION.put("theme_mode", "appearance");
        KEY_TO_SECTION.put("accent", "appearance");
        KEY_TO_SECTION.put("bottom_pill", "appearance");
        KEY_TO_SECTION.put("instant_push", "notifications");
        KEY_TO_SECTION.put("check_update", "updates");
        KEY_TO_SECTION.put("bg_update_checks", "updates");
    }

    private VayuSettingsLinkRouter() {
    }

    public static boolean isVayuSettingsUri(Uri uri) {
        if (uri == null) {
            return false;
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        return "tg".equalsIgnoreCase(scheme) && "vayu_settings".equalsIgnoreCase(host);
    }

    public static String buildLink(String section, String key) {
        String safeSection = TextUtils.isEmpty(section) ? KEY_TO_SECTION.get(key) : section;
        if (TextUtils.isEmpty(safeSection)) {
            safeSection = "general";
        }
        if (TextUtils.isEmpty(key)) {
            return "tg://vayu_settings?section=" + safeSection;
        }
        return "tg://vayu_settings?section=" + safeSection + "&key=" + key;
    }

    public static void copyLink(Context context, String section, String key) {
        if (context == null) {
            return;
        }
        String link = buildLink(section, key);
        ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Vayu Settings Link", link));
            Toast.makeText(context, "Settings link copied", Toast.LENGTH_SHORT).show();
        }
    }

    public static VayuPreferencesActivity createTargetFragment(Uri uri) {
        String section = uri != null ? uri.getQueryParameter("section") : null;
        String key = uri != null ? uri.getQueryParameter("key") : null;
        return new VayuPreferencesActivity(section, key);
    }
}

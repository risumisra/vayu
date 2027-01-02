package com.barbarik.vayu.config;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

public final class VayuConfig {

    public static final int READ_MODE_NORMAL = 0;
    public static final int READ_MODE_ON_REPLY = 1;
    public static final int READ_MODE_GHOST_REPLY = 2;

    public static final int PANIC_ACTION_BLUR = 0;
    public static final int PANIC_ACTION_LOCK = 1;
    public static final int PANIC_ACTION_EXIT = 2;

    public static final int DECOY_ACTION_EMPTY_VIEW = 0;
    public static final int DECOY_ACTION_HIDE_CHAT = 1;

    public static final int PIN_MODE_UNIFIED = 0;
    public static final int PIN_MODE_PER_CHAT = 1;

    public static final int THEME_MODE_LIGHT = 0;
    public static final int THEME_MODE_DARK = 1;
    public static final int THEME_MODE_PURE_BLACK = 2;

    public static final int PLAIN_FONTS_SCOPE_EVERYWHERE = 0;
    public static final int PLAIN_FONTS_SCOPE_CHAT_TAB_ONLY = 1;

    public static final int BOTTOM_TAB_MODE_ICONS_AND_TEXT = 0;
    public static final int BOTTOM_TAB_MODE_ICONS_ONLY = 1;
    public static final int BOTTOM_TAB_MODE_TEXT_ONLY = 2;

    public static final int ACCENT_MONOCHROME = 0;
    public static final int ACCENT_TEAL = 1;
    public static final int ACCENT_SLATE = 2;

    public static final String APP_NAME = "Vayu";
    public static final String DISPLAY_VERSION_NAME = "03.02.48";
    public static final String ATTRIBUTION_TEXT = "Vayu 03.02.48";
    public static final String WEBSITE_URL = "https://vayu.barbarik.dev";
    public static final String GITHUB_REPO_URL = "https://github.com/risumisra/vayu";
    public static final String RELEASES_API_URL = "https://api.github.com/repos/risumisra/vayu/releases/latest";
    public static final String ISSUES_URL = "https://github.com/risumisra/vayu/issues";
    public static final String LICENSE_URL = "https://github.com/risumisra/vayu/blob/main/LICENSE";
    public static final String CHANNEL_USERNAME = "vayugramofficial";
    public static final String CHANNEL_URL = "https://t.me/vayugramofficial";
    public static final String TELEGRAM_CHANNEL_URL = CHANNEL_URL;
    public static final String SUPPORT_GROUP_URL = "";

    private static final String PREFS_NAME = "vayu_preferences";
    private static SharedPreferences prefs;

    private VayuConfig() {
    }

    private static SharedPreferences getPrefs() {
        if (prefs == null) {
            prefs = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }
        return prefs;
    }

    public static int getGlobalReadReceiptMode() {
        return getPrefs().getInt("read_receipt_mode", READ_MODE_NORMAL);
    }

    public static void setGlobalReadReceiptMode(int mode) {
        getPrefs().edit().putInt("read_receipt_mode", mode).apply();
    }

    public static int getDialogReadReceiptMode(long dialogId) {
        String key = "read_mode_dialog_" + dialogId;
        if (getPrefs().contains(key)) {
            return getPrefs().getInt(key, READ_MODE_NORMAL);
        }
        return getGlobalReadReceiptMode();
    }

    public static boolean hasDialogReadReceiptOverride(long dialogId) {
        return getPrefs().contains("read_mode_dialog_" + dialogId);
    }

    public static void setDialogReadReceiptMode(long dialogId, int mode) {
        getPrefs().edit().putInt("read_mode_dialog_" + dialogId, mode).apply();
    }

    public static void clearDialogReadReceiptMode(long dialogId) {
        getPrefs().edit().remove("read_mode_dialog_" + dialogId).apply();
    }

    public static boolean isFreezeLastSeenEnabled() {
        return getPrefs().getBoolean("freeze_last_seen", false);
    }

    public static void setFreezeLastSeenEnabled(boolean value) {
        getPrefs().edit().putBoolean("freeze_last_seen", value).apply();
    }

    public static boolean isPulseOnlineEnabled() {
        return getPrefs().getBoolean("pulse_online_enabled", false);
    }

    public static void setPulseOnlineEnabled(boolean value) {
        getPrefs().edit().putBoolean("pulse_online_enabled", value).apply();
    }

    public static int getPulseIntervalMinutes() {
        return getPrefs().getInt("pulse_interval_minutes", 30);
    }

    public static void setPulseIntervalMinutes(int minutes) {
        getPrefs().edit().putInt("pulse_interval_minutes", Math.max(15, minutes)).apply();
    }

    public static int getPulseStartHour() {
        return getPrefs().getInt("pulse_start_hour", 9);
    }

    public static void setPulseStartHour(int hour) {
        getPrefs().edit().putInt("pulse_start_hour", Math.max(0, Math.min(23, hour))).apply();
    }

    public static int getPulseEndHour() {
        return getPrefs().getInt("pulse_end_hour", 22);
    }

    public static void setPulseEndHour(int hour) {
        getPrefs().edit().putInt("pulse_end_hour", Math.max(0, Math.min(23, hour))).apply();
    }

    public static boolean isHideTypingEnabled() {
        return getPrefs().getBoolean("hide_typing", false);
    }

    public static void setHideTypingEnabled(boolean value) {
        getPrefs().edit().putBoolean("hide_typing", value).apply();
    }

    public static boolean isHideStoryViewsEnabled() {
        return getPrefs().getBoolean("hide_story_views", false);
    }

    public static void setHideStoryViewsEnabled(boolean value) {
        getPrefs().edit().putBoolean("hide_story_views", value).apply();
    }

    public static boolean isSaveDeletedMessagesEnabled() {
        return getPrefs().getBoolean("save_deleted_messages", true);
    }

    public static void setSaveDeletedMessagesEnabled(boolean value) {
        getPrefs().edit().putBoolean("save_deleted_messages", value).apply();
    }

    public static boolean isSaveEditedMessagesEnabled() {
        return getPrefs().getBoolean("save_edited_messages", true);
    }

    public static void setSaveEditedMessagesEnabled(boolean value) {
        getPrefs().edit().putBoolean("save_edited_messages", value).apply();
    }

    public static boolean isSaveTtlMediaEnabled() {
        return getPrefs().getBoolean("save_ttl_media", true);
    }

    public static void setSaveTtlMediaEnabled(boolean value) {
        getPrefs().edit().putBoolean("save_ttl_media", value).apply();
    }

    public static boolean isSaveMediaEnabled() {
        return getPrefs().getBoolean("save_media", true);
    }

    public static void setSaveMediaEnabled(boolean value) {
        getPrefs().edit().putBoolean("save_media", value).apply();
    }

    public static boolean isSaveFormattingEnabled() {
        return getPrefs().getBoolean("save_formatting", true);
    }

    public static void setSaveFormattingEnabled(boolean value) {
        getPrefs().edit().putBoolean("save_formatting", value).apply();
    }

    public static boolean isLocalPremiumEnabled() {
        return getPrefs().getBoolean("local_premium", false);
    }

    public static void setLocalPremiumEnabled(boolean value) {
        getPrefs().edit().putBoolean("local_premium", value).apply();
    }

    public static boolean isAllowSecretScreenshotsEnabled() {
        return getPrefs().getBoolean("allow_secret_screenshots", false);
    }

    public static void setAllowSecretScreenshotsEnabled(boolean value) {
        getPrefs().edit().putBoolean("allow_secret_screenshots", value).apply();
    }

    public static boolean isRegexFiltersEnabled() {
        return getPrefs().getBoolean("regex_filters_enabled", false);
    }

    public static void setRegexFiltersEnabled(boolean value) {
        getPrefs().edit().putBoolean("regex_filters_enabled", value).apply();
    }

    public static boolean isRegexCaseInsensitive() {
        return getPrefs().getBoolean("regex_case_insensitive", true);
    }

    public static void setRegexCaseInsensitive(boolean value) {
        getPrefs().edit().putBoolean("regex_case_insensitive", value).apply();
    }

    public static String getDeletedBadgeLabel() {
        return getPrefs().getString("deleted_badge_label", "deleted");
    }

    public static void setDeletedBadgeLabel(String label) {
        getPrefs().edit().putString("deleted_badge_label", label == null || label.trim().isEmpty() ? "deleted" : label.trim()).apply();
    }

    public static String getEditedBadgeLabel() {
        return getPrefs().getString("edited_badge_label", "edited");
    }

    public static void setEditedBadgeLabel(String label) {
        getPrefs().edit().putString("edited_badge_label", label == null || label.trim().isEmpty() ? "edited" : label.trim()).apply();
    }

    public static boolean isDecoyPinEnabled() {
        return getPrefs().getBoolean("decoy_pin_enabled", false);
    }

    public static void setDecoyPinEnabled(boolean value) {
        getPrefs().edit().putBoolean("decoy_pin_enabled", value).apply();
    }

    public static String getDecoyPinHash() {
        return getPrefs().getString("decoy_pin_hash", "");
    }

    public static void setDecoyPinHash(String hash) {
        getPrefs().edit().putString("decoy_pin_hash", hash == null ? "" : hash).apply();
    }

    public static String getDecoyPinSalt() {
        return getPrefs().getString("decoy_pin_salt", "");
    }

    public static void setDecoyPinSalt(String salt) {
        getPrefs().edit().putString("decoy_pin_salt", salt == null ? "" : salt).apply();
    }

    public static int getDecoyPinAction() {
        return getPrefs().getInt("decoy_pin_action", DECOY_ACTION_EMPTY_VIEW);
    }

    public static void setDecoyPinAction(int action) {
        getPrefs().edit().putInt("decoy_pin_action", action == DECOY_ACTION_HIDE_CHAT ? DECOY_ACTION_HIDE_CHAT : DECOY_ACTION_EMPTY_VIEW).apply();
    }

    public static boolean isPanicTripleTapAvatarEnabled() {
        return getPrefs().getBoolean("panic_triple_tap_avatar", false);
    }

    public static void setPanicTripleTapAvatarEnabled(boolean value) {
        getPrefs().edit().putBoolean("panic_triple_tap_avatar", value).apply();
    }

    public static boolean isPanicShakeEnabled() {
        return getPrefs().getBoolean("panic_shake", false);
    }

    public static void setPanicShakeEnabled(boolean value) {
        getPrefs().edit().putBoolean("panic_shake", value).apply();
    }

    public static float getPanicShakeSensitivity() {
        return getPrefs().getFloat("panic_shake_sensitivity", 15.0f);
    }

    public static void setPanicShakeSensitivity(float threshold) {
        getPrefs().edit().putFloat("panic_shake_sensitivity", Math.max(8.0f, Math.min(30.0f, threshold))).apply();
    }

    public static boolean isPanicDoubleTapBarEnabled() {
        return getPrefs().getBoolean("panic_double_tap_bar", false);
    }

    public static void setPanicDoubleTapBarEnabled(boolean value) {
        getPrefs().edit().putBoolean("panic_double_tap_bar", value).apply();
    }

    public static int getPanicAction() {
        return getPrefs().getInt("panic_action", PANIC_ACTION_BLUR);
    }

    public static void setPanicAction(int action) {
        getPrefs().edit().putInt("panic_action", action).apply();
    }

    public static boolean isMemoryEvictionEnabled() {
        return getPrefs().getBoolean("memory_eviction_enabled", true);
    }

    public static void setMemoryEvictionEnabled(boolean value) {
        getPrefs().edit().putBoolean("memory_eviction_enabled", value).apply();
    }

    public static int getMemoryEvictionMinutes() {
        return getPrefs().getInt("memory_eviction_minutes", 15);
    }

    public static void setMemoryEvictionMinutes(int minutes) {
        getPrefs().edit().putInt("memory_eviction_minutes", Math.max(5, minutes)).apply();
    }

    public static int getThemeAccentPreset() {
        return getPrefs().getInt("theme_accent_preset", ACCENT_MONOCHROME);
    }

    public static void setThemeAccentPreset(int preset) {
        getPrefs().edit().putInt("theme_accent_preset", preset).apply();
    }

    public static boolean isMaskLockedChatPreviewsEnabled() {
        return getPrefs().getBoolean("mask_locked_chat_previews", false);
    }

    public static void setMaskLockedChatPreviewsEnabled(boolean value) {
        getPrefs().edit().putBoolean("mask_locked_chat_previews", value).apply();
    }

    public static boolean isRichMarkdownFormattingEnabled() {
        return getPrefs().getBoolean("rich_markdown_formatting", true);
    }

    public static void setRichMarkdownFormattingEnabled(boolean value) {
        getPrefs().edit().putBoolean("rich_markdown_formatting", value).apply();
    }

    public static boolean isPlainFontsNamesEnabled() {
        return getPrefs().getBoolean("plain_fonts_names", false);
    }

    public static void setPlainFontsNamesEnabled(boolean value) {
        getPrefs().edit().putBoolean("plain_fonts_names", value).apply();
    }

    public static boolean isPlainFontsMessagesEnabled() {
        return getPrefs().getBoolean("plain_fonts_messages", false);
    }

    public static void setPlainFontsMessagesEnabled(boolean value) {
        getPrefs().edit().putBoolean("plain_fonts_messages", value).apply();
    }

    public static int getHistoryAutoPruneDays() {
        return getPrefs().getInt("history_auto_prune_days", 0);
    }

    public static void setHistoryAutoPruneDays(int days) {
        getPrefs().edit().putInt("history_auto_prune_days", Math.max(0, days)).apply();
    }

    public static int getHistoryAutoPruneMaxMb() {
        return getPrefs().getInt("history_auto_prune_max_mb", 0);
    }

    public static void setHistoryAutoPruneMaxMb(int mb) {
        getPrefs().edit().putInt("history_auto_prune_max_mb", Math.max(0, mb)).apply();
    }

    public static boolean isSilentUpdateCheckEnabled() {
        return getPrefs().getBoolean("silent_update_check", true);
    }

    public static void setSilentUpdateCheckEnabled(boolean value) {
        getPrefs().edit().putBoolean("silent_update_check", value).apply();
    }

    public static boolean isSendFlyAnimationEnabled() {
        return getPrefs().getBoolean("send_fly_animation", true);
    }

    public static void setSendFlyAnimationEnabled(boolean value) {
        getPrefs().edit().putBoolean("send_fly_animation", value).apply();
    }

    public static String getUpdaterRepoSlug() {
        return getPrefs().getString("updater_repo_slug", "risumisra/vayu");
    }

    public static void setUpdaterRepoSlug(String slug) {
        getPrefs().edit().putString("updater_repo_slug", slug == null || slug.trim().isEmpty() ? "risumisra/vayu" : slug.trim()).apply();
    }

    public static int getPinMode() {
        return getPrefs().getInt("chat_lock_pin_mode", PIN_MODE_UNIFIED);
    }

    public static void setPinMode(int mode) {
        getPrefs().edit().putInt("chat_lock_pin_mode", mode == PIN_MODE_PER_CHAT ? PIN_MODE_PER_CHAT : PIN_MODE_UNIFIED).apply();
    }

    public static String getUnifiedPinHash() {
        return getPrefs().getString("unified_pin_hash", "");
    }

    public static void setUnifiedPinHash(String hash) {
        getPrefs().edit().putString("unified_pin_hash", hash == null ? "" : hash).apply();
    }

    public static String getUnifiedPinSalt() {
        return getPrefs().getString("unified_pin_salt", "");
    }

    public static void setUnifiedPinSalt(String salt) {
        getPrefs().edit().putString("unified_pin_salt", salt == null ? "" : salt).apply();
    }

    public static int getDecoyVisibleRecentMessages() {
        return getPrefs().getInt("decoy_visible_recent_messages", 1);
    }

    public static void setDecoyVisibleRecentMessages(int count) {
        getPrefs().edit().putInt("decoy_visible_recent_messages", Math.max(0, Math.min(20, count))).apply();
    }

    public static boolean isKeepDecoySentMessagesEnabled() {
        return getPrefs().getBoolean("keep_decoy_sent_messages", true);
    }

    public static void setKeepDecoySentMessagesEnabled(boolean value) {
        getPrefs().edit().putBoolean("keep_decoy_sent_messages", value).apply();
    }

    public static int getThemeMode() {
        return getPrefs().getInt("vayu_theme_mode", THEME_MODE_DARK);
    }

    public static void setThemeMode(int mode) {
        int clamped = THEME_MODE_DARK;
        if (mode == THEME_MODE_LIGHT || mode == THEME_MODE_PURE_BLACK) {
            clamped = mode;
        }
        getPrefs().edit().putInt("vayu_theme_mode", clamped).apply();
    }

    public static boolean isAllowProtectedCopyAndSaveEnabled() {
        return getPrefs().getBoolean("allow_protected_copy_save", false);
    }

    public static void setAllowProtectedCopyAndSaveEnabled(boolean value) {
        getPrefs().edit().putBoolean("allow_protected_copy_save", value).apply();
    }

    public static boolean isAllowProtectedForwardEnabled() {
        return getPrefs().getBoolean("allow_protected_forward", false);
    }

    public static void setAllowProtectedForwardEnabled(boolean value) {
        getPrefs().edit().putBoolean("allow_protected_forward", value).apply();
    }

    public static boolean isAllowProtectedScreenshotsEnabled() {
        return getPrefs().getBoolean("allow_protected_screenshots", false);
    }

    public static void setAllowProtectedScreenshotsEnabled(boolean value) {
        getPrefs().edit().putBoolean("allow_protected_screenshots", value).apply();
    }

    public static int getPlainFontsScope() {
        return getPrefs().getInt("plain_fonts_scope", PLAIN_FONTS_SCOPE_EVERYWHERE);
    }

    public static void setPlainFontsScope(int scope) {
        getPrefs().edit().putInt("plain_fonts_scope", scope == PLAIN_FONTS_SCOPE_CHAT_TAB_ONLY ? PLAIN_FONTS_SCOPE_CHAT_TAB_ONLY : PLAIN_FONTS_SCOPE_EVERYWHERE).apply();
    }

    public static boolean isStripNameEmojisEnabled() {
        return getPrefs().getBoolean("strip_name_emojis", false);
    }

    public static void setStripNameEmojisEnabled(boolean value) {
        getPrefs().edit().putBoolean("strip_name_emojis", value).apply();
    }

    public static boolean isStripNameExtraSpacesEnabled() {
        return getPrefs().getBoolean("strip_name_extra_spaces", false);
    }

    public static void setStripNameExtraSpacesEnabled(boolean value) {
        getPrefs().edit().putBoolean("strip_name_extra_spaces", value).apply();
    }

    public static boolean isStripNameExtraSignsEnabled() {
        return getPrefs().getBoolean("strip_name_extra_signs", false);
    }

    public static void setStripNameExtraSignsEnabled(boolean value) {
        getPrefs().edit().putBoolean("strip_name_extra_signs", value).apply();
    }

    public static boolean isAggressiveLookalikeFilterEnabled() {
        return getPrefs().getBoolean("aggressive_lookalike_filter", false);
    }

    public static void setAggressiveLookalikeFilterEnabled(boolean value) {
        getPrefs().edit().putBoolean("aggressive_lookalike_filter", value).apply();
    }

    public static boolean isAnalyticsBackfillDone() {
        return getPrefs().getBoolean("analytics_backfill_done_v1", false);
    }

    public static void setAnalyticsBackfillDone(boolean value) {
        getPrefs().edit().putBoolean("analytics_backfill_done_v1", value).apply();
    }

    public static String getSkippedUpdateTag() {
        return getPrefs().getString("skipped_update_tag", "");
    }

    public static void setSkippedUpdateTag(String tag) {
        getPrefs().edit().putString("skipped_update_tag", tag == null ? "" : tag.trim()).apply();
    }

    public static long getLastUpdateCheckTimeMs() {
        return getPrefs().getLong("last_update_check_ms", 0L);
    }

    public static void setLastUpdateCheckTimeMs(long ms) {
        getPrefs().edit().putLong("last_update_check_ms", ms).apply();
    }

    public static boolean isShowBottomTabLabelsEnabled() {
        return getBottomTabDisplayMode() != BOTTOM_TAB_MODE_ICONS_ONLY;
    }

    public static void setShowBottomTabLabelsEnabled(boolean value) {
        setBottomTabDisplayMode(value ? BOTTOM_TAB_MODE_ICONS_AND_TEXT : BOTTOM_TAB_MODE_ICONS_ONLY);
    }

    public static int getBottomTabDisplayMode() {
        if (getPrefs().contains("bottom_tab_display_mode")) {
            int m = getPrefs().getInt("bottom_tab_display_mode", BOTTOM_TAB_MODE_ICONS_AND_TEXT);
            if (m == BOTTOM_TAB_MODE_ICONS_ONLY || m == BOTTOM_TAB_MODE_TEXT_ONLY) {
                return m;
            }
            return BOTTOM_TAB_MODE_ICONS_AND_TEXT;
        }
        return getPrefs().getBoolean("show_bottom_tab_labels", true) ? BOTTOM_TAB_MODE_ICONS_AND_TEXT : BOTTOM_TAB_MODE_ICONS_ONLY;
    }

    public static void setBottomTabDisplayMode(int mode) {
        int clamped = (mode == BOTTOM_TAB_MODE_ICONS_ONLY || mode == BOTTOM_TAB_MODE_TEXT_ONLY) ? mode : BOTTOM_TAB_MODE_ICONS_AND_TEXT;
        getPrefs().edit()
                .putInt("bottom_tab_display_mode", clamped)
                .putBoolean("show_bottom_tab_labels", clamped != BOTTOM_TAB_MODE_ICONS_ONLY)
                .apply();
    }

    public static String getBottomTabDisplayModeLabel(int mode) {
        if (mode == BOTTOM_TAB_MODE_ICONS_ONLY) {
            return "Icons Only";
        }
        if (mode == BOTTOM_TAB_MODE_TEXT_ONLY) {
            return "Text Only";
        }
        return "Icons & Text";
    }

    public static boolean isVayuCustomEmojisEnabled() {
        return getPrefs().getBoolean("vayu_custom_emojis_enabled", true);
    }

    public static void setVayuCustomEmojisEnabled(boolean value) {
        getPrefs().edit().putBoolean("vayu_custom_emojis_enabled", value).apply();
    }

    public static long getLocalEmojiStatusDocId() {
        return getPrefs().getLong("local_emoji_status_doc_id", 0L);
    }

    public static void setLocalEmojiStatusDocId(long docId) {
        getPrefs().edit().putLong("local_emoji_status_doc_id", Math.max(0L, docId)).apply();
    }

    public static boolean isDefaultThemeSeeded() {
        return getPrefs().getBoolean("vayu_default_theme_seeded", false);
    }

    public static void setDefaultThemeSeeded(boolean seeded) {
        getPrefs().edit().putBoolean("vayu_default_theme_seeded", seeded).commit();
    }

    public static boolean isQuietViewOnceEnabled() {
        return getPrefs().getBoolean("quiet_view_once_enabled", false);
    }

    public static void setQuietViewOnceEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("quiet_view_once_enabled", enabled).apply();
    }

    public static boolean isAnonymousStatsEnabled() {
        return getPrefs().getBoolean("anonymous_stats_enabled", true);
    }

    public static void setAnonymousStatsEnabled(boolean enabled) {
        SharedPreferences.Editor ed = getPrefs().edit().putBoolean("anonymous_stats_enabled", enabled);
        if (!enabled) {
            ed.remove("vayu_stats_install_id");
            ed.remove("vayu_stats_first_open_sent");
            ed.remove("vayu_stats_last_sent_ms");
        }
        ed.apply();
    }

    public static String getOrCreateStatsInstallId() {
        String existing = getPrefs().getString("vayu_stats_install_id", "");
        if (existing != null && !existing.isEmpty()) {
            return existing;
        }
        String fresh = java.util.UUID.randomUUID().toString();
        getPrefs().edit().putString("vayu_stats_install_id", fresh).apply();
        return fresh;
    }

    public static boolean isStatsFirstOpenSent() {
        return getPrefs().getBoolean("vayu_stats_first_open_sent", false);
    }

    public static void setStatsFirstOpenSent(boolean sent) {
        getPrefs().edit().putBoolean("vayu_stats_first_open_sent", sent).apply();
    }

    public static long getStatsLastSentMs() {
        return getPrefs().getLong("vayu_stats_last_sent_ms", 0L);
    }

    public static void setStatsLastSentMs(long ms) {
        getPrefs().edit().putLong("vayu_stats_last_sent_ms", ms).apply();
    }

    public static boolean isInstantPushEnabled() {
        return getPrefs().getBoolean("instant_push_enabled", true);
    }

    public static void setInstantPushEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("instant_push_enabled", enabled).apply();
    }

    public static boolean isCrashReportsEnabled() {
        return getPrefs().getBoolean("crash_reports_enabled", true);
    }

    public static void setCrashReportsEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("crash_reports_enabled", enabled).apply();
    }

    public static final int TRANSFER_BOOST_OFF = 0;
    public static final int TRANSFER_BOOST_FAST = 1;
    public static final int TRANSFER_BOOST_EXTREME = 2;

    public static int getTransferSpeedBoost() {
        return getPrefs().getInt("transfer_speed_boost", TRANSFER_BOOST_OFF);
    }

    public static void setTransferSpeedBoost(int mode) {
        int clamped = Math.max(TRANSFER_BOOST_OFF, Math.min(TRANSFER_BOOST_EXTREME, mode));
        getPrefs().edit().putInt("transfer_speed_boost", clamped).apply();
    }

    public static String getTransferSpeedBoostLabel(int mode) {
        if (mode == TRANSFER_BOOST_FAST) {
            return "Fast (4 Connections)";
        }
        if (mode == TRANSFER_BOOST_EXTREME) {
            return "Extreme (8 Connections)";
        }
        return "Off (Default)";
    }

    public static final int VIDEO_SHAPE_CIRCLE = 0;
    public static final int VIDEO_SHAPE_SQUIRCLE = 1;
    public static final int VIDEO_SHAPE_ROUNDED_SQUARE = 2;
    public static final int VIDEO_SHAPE_HEXAGON = 3;
    public static final int VIDEO_SHAPE_OCTAGON = 4;
    public static final int VIDEO_SHAPE_DIAMOND = 5;

    public static int getVideoMessageShape() {
        return getPrefs().getInt("video_message_shape", VIDEO_SHAPE_CIRCLE);
    }

    public static void setVideoMessageShape(int shape) {
        int clamped = Math.max(VIDEO_SHAPE_CIRCLE, Math.min(VIDEO_SHAPE_DIAMOND, shape));
        getPrefs().edit().putInt("video_message_shape", clamped).apply();
    }

    public static String getVideoMessageShapeLabel(int shape) {
        switch (shape) {
            case VIDEO_SHAPE_SQUIRCLE:
                return "Squircle";
            case VIDEO_SHAPE_ROUNDED_SQUARE:
                return "Rounded Square";
            case VIDEO_SHAPE_HEXAGON:
                return "Hexagon";
            case VIDEO_SHAPE_OCTAGON:
                return "Octagon";
            case VIDEO_SHAPE_DIAMOND:
                return "Diamond";
            default:
                return "Circle (Default)";
        }
    }

    public static boolean isQuickPhotoShortcutsEnabled() {
        return getPrefs().getBoolean("quick_photo_shortcuts_enabled", true);
    }

    public static void setQuickPhotoShortcutsEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("quick_photo_shortcuts_enabled", enabled).apply();
    }

    public static boolean isQuickStickerShortcutsEnabled() {
        return getPrefs().getBoolean("quick_sticker_shortcuts_enabled", true);
    }

    public static void setQuickStickerShortcutsEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("quick_sticker_shortcuts_enabled", enabled).apply();
    }

    public static boolean isQuickGalleryBarEnabled() {
        return getPrefs().getBoolean("quick_gallery_bar_enabled", true);
    }

    public static void setQuickGalleryBarEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("quick_gallery_bar_enabled", enabled).apply();
    }

    public static boolean isLocalTranscriptionFallbackEnabled() {
        return getPrefs().getBoolean("local_transcription_fallback_enabled", true);
    }

    public static void setLocalTranscriptionFallbackEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("local_transcription_fallback_enabled", enabled).apply();
    }

    public static boolean isHideGreetingStickersEnabled() {
        return getPrefs().getBoolean("hide_greeting_stickers_enabled", false);
    }

    public static void setHideGreetingStickersEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("hide_greeting_stickers_enabled", enabled).apply();
    }

    public static final int TIME_FORMAT_SYSTEM = 0;
    public static final int TIME_FORMAT_12H = 1;
    public static final int TIME_FORMAT_24H = 2;

    public static boolean isShowTimestampSecondsEnabled() {
        return getPrefs().getBoolean("show_timestamp_seconds_enabled", false);
    }

    public static void setShowTimestampSecondsEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("show_timestamp_seconds_enabled", enabled).apply();
    }

    public static int getTimestampHourFormat() {
        return getPrefs().getInt("timestamp_hour_format", TIME_FORMAT_SYSTEM);
    }

    public static void setTimestampHourFormat(int format) {
        int clamped = Math.max(TIME_FORMAT_SYSTEM, Math.min(TIME_FORMAT_24H, format));
        getPrefs().edit().putInt("timestamp_hour_format", clamped).apply();
    }

    public static String getTimestampHourFormatLabel(int format) {
        if (format == TIME_FORMAT_12H) {
            return "12-Hour";
        }
        if (format == TIME_FORMAT_24H) {
            return "24-Hour";
        }
        return "System Default";
    }

    public static boolean isShowDateOnBubblesEnabled() {
        return getPrefs().getBoolean("show_date_on_bubbles_enabled", false);
    }

    public static void setShowDateOnBubblesEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("show_date_on_bubbles_enabled", enabled).apply();
    }

    public static boolean isWiderChannelPostsEnabled() {
        return getPrefs().getBoolean("wider_channel_posts_enabled", false);
    }

    public static void setWiderChannelPostsEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("wider_channel_posts_enabled", enabled).apply();
    }

    public static boolean isBackgroundUpdateChecksEnabled() {
        return getPrefs().getBoolean("background_update_checks_enabled", true);
    }

    public static void setBackgroundUpdateChecksEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("background_update_checks_enabled", enabled).apply();
    }

    public static long getLastNotifiedUpdateCode() {
        return getPrefs().getLong("last_notified_update_code", 0L);
    }

    public static void setLastNotifiedUpdateCode(long versionCode) {
        getPrefs().edit().putLong("last_notified_update_code", versionCode).apply();
    }

    public static boolean isCustomDeviceIdentityEnabled() {
        return getPrefs().getBoolean("custom_device_identity_enabled", false);
    }

    public static void setCustomDeviceIdentityEnabled(boolean enabled) {
        getPrefs().edit().putBoolean("custom_device_identity_enabled", enabled).apply();
    }

    public static String getCustomDeviceModel() {
        return sanitizeIdentity(getPrefs().getString("custom_device_model", ""));
    }

    public static void setCustomDeviceModel(String model) {
        getPrefs().edit().putString("custom_device_model", sanitizeIdentity(model)).apply();
    }

    public static String getCustomSystemVersion() {
        return sanitizeIdentity(getPrefs().getString("custom_system_version", ""));
    }

    public static void setCustomSystemVersion(String systemVersion) {
        getPrefs().edit().putString("custom_system_version", sanitizeIdentity(systemVersion)).apply();
    }

    public static String sanitizeIdentity(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(Math.min(raw.length(), 64));
        for (int i = 0; i < raw.length() && sb.length() < 64; i++) {
            char c = raw.charAt(i);
            if (c >= 0x20 && c != 0x7F) {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }

    public static String resolveDeviceModel(String realModel) {
        if (isCustomDeviceIdentityEnabled()) {
            String custom = getCustomDeviceModel();
            if (!custom.isEmpty()) {
                return custom;
            }
        }
        return realModel;
    }

    public static String resolveSystemVersion(String realSystemVersion) {
        if (isCustomDeviceIdentityEnabled()) {
            String custom = getCustomSystemVersion();
            if (!custom.isEmpty()) {
                return custom;
            }
        }
        return realSystemVersion;
    }
}

package com.barbarik.vayu.theme;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.Theme;

public final class VayuThemes {

    public static final int BG_DARK = Color.parseColor("#0A0A0B");
    public static final int SURFACE_DARK = Color.parseColor("#141416");
    public static final int BORDER_DARK = Color.parseColor("#27272A");
    public static final int ACCENT_MONOCHROME_COLOR = Color.parseColor("#F4F4F5");
    public static final int ACCENT_TEAL_COLOR = Color.parseColor("#14B8A6");
    public static final int ACCENT_SLATE_COLOR = Color.parseColor("#94A3B8");
    private static final int PURE_BLACK = 0xFF000000;
    private static final int PURE_BLACK_DIVIDER = 0xFF1C1C1C;
    private static final int PURE_BLACK_BUBBLE_IN = 0xFF141414;
    private static final int PURE_BLACK_BUBBLE_OUT = 0xFF262626;
    private static final int MONO_WHITE = 0xFFFFFFFF;
    private static final int MONO_GREY = 0xFF8E8E93;
    private static final int MONO_TRACK_OFF = 0xFF52525B;

    private VayuThemes() {
    }

    public static int getActiveAccentColor() {
        int preset = VayuConfig.getThemeAccentPreset();
        if (preset == VayuConfig.ACCENT_TEAL) {
            return ACCENT_TEAL_COLOR;
        }
        if (preset == VayuConfig.ACCENT_SLATE) {
            return ACCENT_SLATE_COLOR;
        }
        return ACCENT_MONOCHROME_COLOR;
    }

    public static String getAccentLabel(int preset) {
        if (preset == VayuConfig.ACCENT_TEAL) {
            return "Teal Dark";
        }
        if (preset == VayuConfig.ACCENT_SLATE) {
            return "Slate Dark";
        }
        return "Monochrome";
    }

    public static String getThemeModeLabel(int mode) {
        if (mode == VayuConfig.THEME_MODE_LIGHT) {
            return "Light";
        }
        if (mode == VayuConfig.THEME_MODE_PURE_BLACK) {
            return "Pure Black";
        }
        return "Dark";
    }

    public static void applyThemeMode(int mode) {
        VayuConfig.setThemeMode(mode);
        SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE);
        if (mode == VayuConfig.THEME_MODE_LIGHT) {
            String dayName = prefs.getString("lastDayTheme", "Blue");
            Theme.ThemeInfo day = Theme.getTheme(dayName);
            if (day == null || day.isDark()) {
                day = Theme.getTheme("Blue");
            }
            if (day != null) {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, day, false, null, -1, false, null, null, null, true);
            }
        } else {
            String darkName = prefs.getString("lastDarkTheme", "Night");
            Theme.ThemeInfo dark = Theme.getTheme(darkName);
            if (dark == null || !dark.isDark()) {
                dark = Theme.getTheme("Night");
                if (dark == null) {
                    dark = Theme.getTheme("Dark Blue");
                }
            }
            if (dark != null) {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, dark, false, null, -1, true, null, null, null, true);
            }
        }
        Theme.createCommonResources(ApplicationLoader.applicationContext);
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewTheme, true, false, false, false);
    }

    public static boolean hasOverride(int key) {
        if (!Theme.isCurrentThemeDark()) {
            return false;
        }
        boolean pureBlack = VayuConfig.getThemeMode() == VayuConfig.THEME_MODE_PURE_BLACK;
        boolean mono = pureBlack || VayuConfig.getThemeAccentPreset() == VayuConfig.ACCENT_MONOCHROME;
        if (pureBlack && isPureBlackSurfaceKey(key)) {
            return true;
        }
        return mono && isMonochromeAccentKey(key);
    }

    public static int resolveOverride(int key, int fallback) {
        if (!Theme.isCurrentThemeDark()) {
            return fallback;
        }
        boolean pureBlack = VayuConfig.getThemeMode() == VayuConfig.THEME_MODE_PURE_BLACK;
        boolean mono = pureBlack || VayuConfig.getThemeAccentPreset() == VayuConfig.ACCENT_MONOCHROME;
        if (pureBlack) {
            if (key == Theme.key_divider || key == Theme.key_windowBackgroundGrayShadow || key == Theme.key_actionBarDefaultSubmenuSeparator) {
                return PURE_BLACK_DIVIDER;
            }
            if (key == Theme.key_chat_inBubble) {
                return PURE_BLACK_BUBBLE_IN;
            }
            if (key == Theme.key_chat_outBubble) {
                return PURE_BLACK_BUBBLE_OUT;
            }
            if (key == Theme.key_chat_messageTextIn || key == Theme.key_chat_messageTextOut) {
                return MONO_WHITE;
            }
            if (isPureBlackSurfaceKey(key)) {
                return PURE_BLACK;
            }
        }
        if (mono) {
            if (key == Theme.key_chats_actionIcon
                    || key == Theme.key_checkboxSquareCheck
                    || key == Theme.key_featuredStickers_buttonText
                    || key == Theme.key_chats_unreadCounterText) {
                return PURE_BLACK;
            }
            if (key == Theme.key_switchTrack || key == Theme.key_switch2Track || key == Theme.key_switchTrackBlue || key == Theme.key_checkboxSquareUnchecked) {
                return MONO_TRACK_OFF;
            }
            if (key == Theme.key_windowBackgroundWhiteGrayText || key == Theme.key_windowBackgroundWhiteGrayText2 || key == Theme.key_dialogTextGray2) {
                return MONO_GREY;
            }
            if (isMonochromeAccentKey(key)) {
                return MONO_WHITE;
            }
        }
        return fallback;
    }

    private static boolean isPureBlackSurfaceKey(int key) {
        return key == Theme.key_windowBackgroundWhite
                || key == Theme.key_windowBackgroundGray
                || key == Theme.key_actionBarDefault
                || key == Theme.key_actionBarDefaultArchived
                || key == Theme.key_actionBarDefaultSubmenuBackground
                || key == Theme.key_dialogBackground
                || key == Theme.key_dialogBackgroundGray
                || key == Theme.key_chat_messagePanelBackground
                || key == Theme.key_chat_wallpaper
                || key == Theme.key_chat_wallpaper_gradient_to1
                || key == Theme.key_chat_wallpaper_gradient_to2
                || key == Theme.key_chat_wallpaper_gradient_to3
                || key == Theme.key_chats_menuBackground
                || key == Theme.key_chats_menuTopBackground
                || key == Theme.key_chats_menuTopBackgroundCats
                || key == Theme.key_player_background
                || key == Theme.key_inappPlayerBackground
                || key == Theme.key_profile_actionBackground
                || key == Theme.key_divider
                || key == Theme.key_windowBackgroundGrayShadow
                || key == Theme.key_actionBarDefaultSubmenuSeparator
                || key == Theme.key_chat_inBubble
                || key == Theme.key_chat_outBubble
                || key == Theme.key_chat_messageTextIn
                || key == Theme.key_chat_messageTextOut;
    }

    private static boolean isMonochromeAccentKey(int key) {
        return key == Theme.key_switchTrackChecked
                || key == Theme.key_switch2TrackChecked
                || key == Theme.key_switchTrackBlueChecked
                || key == Theme.key_switchTrack
                || key == Theme.key_switch2Track
                || key == Theme.key_switchTrackBlue
                || key == Theme.key_checkboxSquareBackground
                || key == Theme.key_checkboxSquareCheck
                || key == Theme.key_checkboxSquareUnchecked
                || key == Theme.key_chats_actionBackground
                || key == Theme.key_chats_actionPressedBackground
                || key == Theme.key_chats_actionIcon
                || key == Theme.key_featuredStickers_addButton
                || key == Theme.key_featuredStickers_addButton2
                || key == Theme.key_featuredStickers_addButtonPressed
                || key == Theme.key_featuredStickers_buttonText
                || key == Theme.key_dialogButton
                || key == Theme.key_windowBackgroundWhiteBlueHeader
                || key == Theme.key_windowBackgroundWhiteValueText
                || key == Theme.key_windowBackgroundWhiteBlueText
                || key == Theme.key_windowBackgroundWhiteBlueText2
                || key == Theme.key_windowBackgroundWhiteBlueText3
                || key == Theme.key_windowBackgroundWhiteBlueText4
                || key == Theme.key_windowBackgroundWhiteBlueText5
                || key == Theme.key_windowBackgroundWhiteBlueText6
                || key == Theme.key_windowBackgroundWhiteBlueText7
                || key == Theme.key_windowBackgroundWhiteInputFieldActivated
                || key == Theme.key_dialogInputFieldActivated
                || key == Theme.key_actionBarTabActiveText
                || key == Theme.key_actionBarTabLine
                || key == Theme.key_chats_unreadCounter
                || key == Theme.key_chats_unreadCounterText
                || key == Theme.key_profile_tabSelectedLine
                || key == Theme.key_profile_tabSelectedText
                || key == Theme.key_chat_messagePanelSend
                || key == Theme.key_windowBackgroundWhiteGrayText
                || key == Theme.key_windowBackgroundWhiteGrayText2
                || key == Theme.key_dialogTextGray2;
    }

    public static void playSendFlyAnimation(View targetView, float startDeltaY) {
        if (!VayuConfig.isSendFlyAnimationEnabled() || targetView == null) {
            return;
        }
        targetView.setTranslationY(startDeltaY);
        targetView.setScaleX(0.92f);
        targetView.setScaleY(0.92f);
        targetView.setAlpha(0.75f);
        targetView.animate()
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(220L)
                .setInterpolator(new OvershootInterpolator(0.85f))
                .withLayer()
                .start();
    }
}

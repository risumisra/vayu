package com.barbarik.vayu.theme;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.messenger.AndroidUtilities;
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

    public static final int PURE_BLACK_CANVAS = 0xFF000000;
    public static final int PURE_BLACK_CARD = 0xFF0D0D10;
    public static final int PURE_BLACK_CARD_BORDER = 0xFF19191D;
    public static final int PURE_BLACK_DIVIDER = 0xFF18181C;
    public static final int PURE_BLACK_BUBBLE_IN = 0xFF121215;
    public static final int PURE_BLACK_BUBBLE_OUT = 0xFF242429;
    public static final int PURE_BLACK_SURFACE_ELEVATED = 0xFF161619;
    public static final int PURE_BLACK_SERVICE_PILL = 0xFF141418;
    public static final int PURE_BLACK_REPLY_BG = 0xFF1B1B20;
    public static final int PURE_BLACK_REACTION_BG = 0xFF18181B;
    public static final int PURE_BLACK_REACTION_ACTIVE = 0xFF2E2E34;
    public static final int PURE_BLACK_PILL_ACTIVE = 0xFF24242A;
    public static final int PURE_BLACK_TRACK_OFF = 0xFF1A1A1E;
    public static final int PURE_BLACK_TEXT_PRIMARY = 0xFFF5F5F7;
    public static final int PURE_BLACK_TEXT_SECONDARY = 0xFF8E8E93;
    public static final int PURE_BLACK_TEXT_MUTED = 0xFF71717A;
    public static final int PURE_BLACK_TEXT_BRIGHT = 0xFFD4D4D8;
    public static final int PURE_BLACK_READ_TICK = 0xFFE4E4E7;
    public static final int PURE_BLACK_MEDIA_LABEL = 0xFFA1A1AA;
    public static final int MONO_WHITE = 0xFFFFFFFF;
    public static final int MONO_BLACK = 0xFF000000;
    public static final int MONO_GREY = 0xFF8E8E93;
    public static final int MONO_TRACK_OFF = 0xFF52525B;

    private static final java.util.HashMap<Long, Drawable> CARD_DRAWABLE_CACHE = new java.util.HashMap<>();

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

    private static void persistThemeChoice(Theme.ThemeInfo themeInfo, boolean isDark) {
        if (themeInfo == null) {
            return;
        }
        Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
        SharedPreferences mainPrefs = org.telegram.messenger.MessagesController.getGlobalMainSettings();
        SharedPreferences.Editor mainEd = mainPrefs.edit();
        mainEd.putString("theme", themeInfo.getKey());
        mainEd.putInt("selectedAutoNightType", Theme.AUTO_NIGHT_TYPE_NONE);
        if (isDark) {
            mainEd.putString("nighttheme", themeInfo.getKey());
        }
        mainEd.commit();

        SharedPreferences themePrefs = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE);
        SharedPreferences.Editor themeEd = themePrefs.edit();
        themeEd.putString("theme", themeInfo.getKey());
        themeEd.putString(isDark ? "lastDarkTheme" : "lastDayTheme", themeInfo.getKey());
        themeEd.putInt("selectedAutoNightType", Theme.AUTO_NIGHT_TYPE_NONE);
        themeEd.commit();

        Theme.saveAutoNightThemeConfig();
    }

    public static void seedDefaultThemeIfNeeded() {
        if (VayuConfig.isDefaultThemeSeeded()) {
            return;
        }
        try {
            VayuConfig.setThemeMode(VayuConfig.THEME_MODE_PURE_BLACK);
            VayuConfig.setThemeAccentPreset(VayuConfig.ACCENT_MONOCHROME);

            Theme.ThemeInfo dark = Theme.getTheme("Night");
            if (dark == null || !dark.isDark()) {
                dark = Theme.getTheme("Dark Blue");
            }
            if (dark != null) {
                Theme.OverrideWallpaperInfo wp = new Theme.OverrideWallpaperInfo();
                wp.slug = "c";
                wp.color = PURE_BLACK_CANVAS;
                wp.fileName = "";
                wp.originalFileName = "";
                wp.isBlurred = false;
                wp.isMotion = false;
                wp.intensity = 1f;
                dark.setOverrideWallpaper(wp);

                persistThemeChoice(dark, true);
                Theme.applyTheme(dark, true, false);
                if (dark.pathToFile != null) {
                    Theme.saveCurrentTheme(dark, true, false, false);
                }
            }
            Theme.createCommonResources(ApplicationLoader.applicationContext);
            VayuConfig.setDefaultThemeSeeded(true);
        } catch (Throwable ignored) {
        }
    }

    public static void applyThemeMode(int mode) {
        VayuConfig.setThemeMode(mode);
        VayuConfig.setDefaultThemeSeeded(true);
        SharedPreferences themePrefs = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE);
        if (mode == VayuConfig.THEME_MODE_LIGHT) {
            String dayName = themePrefs.getString("lastDayTheme", "Blue");
            Theme.ThemeInfo day = Theme.getTheme(dayName);
            if (day == null || day.isDark()) {
                day = Theme.getTheme("Blue");
            }
            if (day != null) {
                persistThemeChoice(day, false);
                if (day.pathToFile != null) {
                    Theme.saveCurrentTheme(day, true, false, false);
                }
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, day, false, null, -1, false, null, null, null, true);
            }
        } else {
            String darkName = themePrefs.getString("lastDarkTheme", "Night");
            Theme.ThemeInfo dark = Theme.getTheme(darkName);
            if (dark == null || !dark.isDark()) {
                dark = Theme.getTheme("Night");
                if (dark == null) {
                    dark = Theme.getTheme("Dark Blue");
                }
            }
            if (dark != null) {
                if (mode == VayuConfig.THEME_MODE_PURE_BLACK) {
                    Theme.OverrideWallpaperInfo wp = new Theme.OverrideWallpaperInfo();
                    wp.slug = "c";
                    wp.color = PURE_BLACK_CANVAS;
                    wp.fileName = "";
                    wp.originalFileName = "";
                    wp.isBlurred = false;
                    wp.isMotion = false;
                    wp.intensity = 1f;
                    dark.setOverrideWallpaper(wp);
                }
                persistThemeChoice(dark, true);
                if (dark.pathToFile != null) {
                    Theme.saveCurrentTheme(dark, true, false, false);
                }
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, dark, false, null, -1, false, null, null, null, true);
            }
        }
        CARD_DRAWABLE_CACHE.clear();
        Theme.createCommonResources(ApplicationLoader.applicationContext);
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewTheme, true, false, false, false);
    }

    public static boolean isPureBlackActive() {
        return Theme.isCurrentThemeDark() && VayuConfig.getThemeMode() == VayuConfig.THEME_MODE_PURE_BLACK;
    }

    public static Drawable createSectionCardDrawable(boolean topRounded, boolean bottomRounded) {
        final boolean stroke = isPureBlackActive();
        final int fillColor = stroke ? PURE_BLACK_CARD : Theme.getColor(Theme.key_windowBackgroundWhite);
        final long key = (((long) fillColor) << 3) | (stroke ? 4L : 0L) | (topRounded ? 2L : 0L) | (bottomRounded ? 1L : 0L);
        Drawable cached = CARD_DRAWABLE_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        final float r = AndroidUtilities.dp(16);
        final float[] radii = new float[]{
                topRounded ? r : 0f, topRounded ? r : 0f,
                topRounded ? r : 0f, topRounded ? r : 0f,
                bottomRounded ? r : 0f, bottomRounded ? r : 0f,
                bottomRounded ? r : 0f, bottomRounded ? r : 0f
        };
        Drawable created;
        if (!stroke) {
            GradientDrawable d = new GradientDrawable();
            d.setColor(fillColor);
            d.setCornerRadii(radii);
            created = d;
        } else {
            created = new Drawable() {
            private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path path = new Path();
            private final Path strokePath = new Path();
            private final RectF rect = new RectF();

            {
                fillPaint.setStyle(Paint.Style.FILL);
                fillPaint.setColor(fillColor);
                strokePaint.setStyle(Paint.Style.STROKE);
                strokePaint.setStrokeWidth(Math.max(1f, AndroidUtilities.dpf2(0.75f)));
                strokePaint.setColor(PURE_BLACK_CARD_BORDER);
            }

            @Override
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                if (b.isEmpty()) {
                    return;
                }
                float half = strokePaint.getStrokeWidth() * 0.5f;
                rect.set(b.left, b.top, b.right, b.bottom);
                path.reset();
                path.addRoundRect(rect, radii, Path.Direction.CW);
                canvas.drawPath(path, fillPaint);

                float top = topRounded ? b.top + half : b.top - half;
                float bottom = bottomRounded ? b.bottom - half : b.bottom + half;
                rect.set(b.left + half, top, b.right - half, bottom);
                strokePath.reset();
                strokePath.addRoundRect(rect, radii, Path.Direction.CW);
                canvas.save();
                canvas.clipRect(b);
                canvas.drawPath(strokePath, strokePaint);
                canvas.restore();
            }

            @Override
            public void setAlpha(int alpha) {
                fillPaint.setAlpha(alpha);
                strokePaint.setAlpha(alpha);
            }

            @Override
            public void setColorFilter(ColorFilter colorFilter) {
                fillPaint.setColorFilter(colorFilter);
                strokePaint.setColorFilter(colorFilter);
            }

            @Override
            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        };
        }
        if (CARD_DRAWABLE_CACHE.size() > 32) {
            CARD_DRAWABLE_CACHE.clear();
        }
        CARD_DRAWABLE_CACHE.put(key, created);
        return created;
    }

    public static View createProgressiveHeaderScrim(android.content.Context context) {
        View scrim = new View(context);
        int baseColor = isPureBlackActive() ? PURE_BLACK_CANVAS : Theme.getColor(Theme.key_windowBackgroundGray);
        int rgb = baseColor & 0x00FFFFFF;
        int[] colors = new int[]{
                baseColor,
                rgb | 0xCC000000,
                rgb | 0x66000000,
                rgb
        };
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors);
        scrim.setBackground(gd);
        scrim.setClickable(false);
        scrim.setFocusable(false);
        return scrim;
    }

    public static boolean hasOverride(int key) {
        if (!Theme.isCurrentThemeDark()) {
            return false;
        }
        boolean pureBlack = VayuConfig.getThemeMode() == VayuConfig.THEME_MODE_PURE_BLACK;
        boolean mono = pureBlack || VayuConfig.getThemeAccentPreset() == VayuConfig.ACCENT_MONOCHROME;
        if (pureBlack && isPureBlackSurfaceOrChatKey(key)) {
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
            if (key == Theme.key_windowBackgroundGray
                    || key == Theme.key_actionBarDefault
                    || key == Theme.key_actionBarDefaultArchived
                    || key == Theme.key_chat_wallpaper
                    || key == Theme.key_chat_wallpaper_gradient_to1
                    || key == Theme.key_chat_wallpaper_gradient_to2
                    || key == Theme.key_chat_wallpaper_gradient_to3
                    || key == Theme.key_chats_menuBackground
                    || key == Theme.key_chats_menuTopBackground
                    || key == Theme.key_chats_menuTopBackgroundCats
                    || key == Theme.key_profile_actionBackground) {
                return PURE_BLACK_CANVAS;
            }
            if (key == Theme.key_windowBackgroundWhite) {
                return PURE_BLACK_CANVAS;
            }
            if (key == Theme.key_dialogBackground
                    || key == Theme.key_dialogBackgroundGray
                    || key == Theme.key_actionBarDefaultSubmenuBackground
                    || key == Theme.key_chat_messagePanelBackground
                    || key == Theme.key_player_background
                    || key == Theme.key_inappPlayerBackground) {
                return PURE_BLACK_CARD;
            }
            if (key == Theme.key_player_progress
                    || key == Theme.key_progressCircle
                    || key == Theme.key_dialog_inlineProgressBackground) {
                return MONO_WHITE;
            }
            if (key == Theme.key_divider
                    || key == Theme.key_windowBackgroundGrayShadow
                    || key == Theme.key_actionBarDefaultSubmenuSeparator) {
                return PURE_BLACK_DIVIDER;
            }
            if (key == Theme.key_chat_inBubble || key == Theme.key_chat_inBubbleSelected) {
                return PURE_BLACK_BUBBLE_IN;
            }
            if (key == Theme.key_chat_outBubble
                    || key == Theme.key_chat_outBubbleSelected
                    || key == Theme.key_chat_outBubbleGradient1
                    || key == Theme.key_chat_outBubbleGradient2
                    || key == Theme.key_chat_outBubbleGradient3) {
                return key == Theme.key_chat_outBubble || key == Theme.key_chat_outBubbleSelected ? PURE_BLACK_BUBBLE_OUT : 0;
            }
            if (key == Theme.key_chat_outBubbleGradientAnimated) {
                return 0;
            }
            if (key == Theme.key_chat_messageTextIn) {
                return 0xFFF4F4F5;
            }
            if (key == Theme.key_chat_messageTextOut || key == Theme.key_actionBarDefaultTitle) {
                return MONO_WHITE;
            }
            if (key == Theme.key_windowBackgroundWhiteBlackText) {
                return PURE_BLACK_TEXT_PRIMARY;
            }
            if (key == Theme.key_chat_inTimeText || key == Theme.key_chat_inViews || key == Theme.key_chat_inSentClock) {
                return PURE_BLACK_TEXT_MUTED;
            }
            if (key == Theme.key_chat_outSentClock
                    || key == Theme.key_chat_outSentClockSelected
                    || key == Theme.key_chat_outSentCheck
                    || key == Theme.key_chat_outSentCheckSelected) {
                return PURE_BLACK_TEXT_MUTED;
            }
            if (key == Theme.key_chat_outSentCheckRead || key == Theme.key_chat_outSentCheckReadSelected) {
                return PURE_BLACK_READ_TICK;
            }
            if (key == Theme.key_chat_outTimeText || key == Theme.key_chat_outViews) {
                return PURE_BLACK_TEXT_BRIGHT;
            }
            if (key == Theme.key_chat_inBubbleShadow) {
                return 0xFF222226;
            }
            if (key == Theme.key_chat_outBubbleShadow) {
                return 0xFF38383F;
            }
            if (key == Theme.key_chat_inReplyLine || key == Theme.key_chat_outReplyLine || key == Theme.key_chat_outReplyLine2) {
                return PURE_BLACK_TEXT_BRIGHT;
            }
            if (key == Theme.key_chat_inReplyNameText || key == Theme.key_chat_outReplyNameText || key == Theme.key_chat_messageLinkIn || key == Theme.key_chat_messageLinkOut) {
                return 0xFFE4E4E7;
            }
            if (key == Theme.key_chat_inReplyMessageText
                    || key == Theme.key_chat_outReplyMessageText
                    || key == Theme.key_chat_inReplyMediaMessageText
                    || key == Theme.key_chat_outReplyMediaMessageText) {
                return PURE_BLACK_TEXT_SECONDARY;
            }
            if (key == Theme.key_chat_serviceBackground
                    || key == Theme.key_chat_serviceBackgroundSelected
                    || key == Theme.key_chat_mediaTimeBackground) {
                return PURE_BLACK_SERVICE_PILL;
            }
            if (key == Theme.key_chat_topPanelBackground || key == Theme.key_chat_goDownButton) {
                return PURE_BLACK_SURFACE_ELEVATED;
            }
            if (key == Theme.key_chat_serviceText || key == Theme.key_chat_topPanelTitle || key == Theme.key_chat_topPanelMessage) {
                return 0xFFF4F4F5;
            }
            if (key == Theme.key_chat_topPanelLine) {
                return PURE_BLACK_TEXT_BRIGHT;
            }
            if (key == Theme.key_glass_tabSelected || key == Theme.key_glass_tabSelectedText) {
                return MONO_WHITE;
            }
            if (key == Theme.key_glass_tabUnselected) {
                return PURE_BLACK_TEXT_MUTED;
            }
            if (key == Theme.key_chats_verifiedBackground || key == Theme.key_profile_verifiedBackground) {
                return PURE_BLACK_TEXT_BRIGHT;
            }
            if (key == Theme.key_chats_verifiedCheck) {
                return MONO_BLACK;
            }
            if (key == Theme.key_chats_onlineCircle || key == Theme.key_chats_nameMessage) {
                return PURE_BLACK_TEXT_BRIGHT;
            }
            if (key == Theme.key_chats_sentReadCheck) {
                return PURE_BLACK_READ_TICK;
            }
            if (key == Theme.key_chats_sentCheck || key == Theme.key_chats_sentClock) {
                return PURE_BLACK_TEXT_MUTED;
            }
            if (key == Theme.key_chats_attachMessage
                    || key == Theme.key_chats_actionMessage
                    || key == Theme.key_chats_message
                    || key == Theme.key_chats_messageArchived
                    || key == Theme.key_chats_message_threeLines) {
                return PURE_BLACK_MEDIA_LABEL;
            }
            if (key == Theme.key_dialogTextBlue
                    || key == Theme.key_dialogTextBlue2
                    || key == Theme.key_dialogTextBlue4) {
                return PURE_BLACK_READ_TICK;
            }
            if (key == Theme.key_switchTrack || key == Theme.key_switch2Track || key == Theme.key_switchTrackBlue) {
                return PURE_BLACK_TRACK_OFF;
            }
            if (key == Theme.key_switchTrackBlueThumbChecked) {
                return 0xFF09090B;
            }
        }
        if (mono) {
            if (key == Theme.key_chats_actionIcon
                    || key == Theme.key_checkboxSquareCheck
                    || key == Theme.key_featuredStickers_buttonText
                    || key == Theme.key_chats_unreadCounterText
                    || key == Theme.key_chat_messagePanelVoicePressed
                    || key == Theme.key_chat_goDownButtonCounter) {
                return MONO_BLACK;
            }
            if (key == Theme.key_switchTrack || key == Theme.key_switch2Track || key == Theme.key_switchTrackBlue || key == Theme.key_checkboxSquareUnchecked) {
                return MONO_TRACK_OFF;
            }
            if (key == Theme.key_windowBackgroundWhiteGrayText || key == Theme.key_windowBackgroundWhiteGrayText2 || key == Theme.key_dialogTextGray2) {
                return MONO_GREY;
            }
            if (key == Theme.key_windowBackgroundWhiteBlueHeader) {
                return PURE_BLACK_TEXT_SECONDARY;
            }
            if (isMonochromeAccentKey(key)) {
                return MONO_WHITE;
            }
        }
        return fallback;
    }

    private static boolean isPureBlackSurfaceOrChatKey(int key) {
        return key == Theme.key_windowBackgroundWhite
                || key == Theme.key_windowBackgroundGray
                || key == Theme.key_windowBackgroundWhiteBlackText
                || key == Theme.key_actionBarDefault
                || key == Theme.key_actionBarDefaultArchived
                || key == Theme.key_actionBarDefaultSubmenuBackground
                || key == Theme.key_actionBarDefaultSubmenuSeparator
                || key == Theme.key_actionBarDefaultTitle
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
                || key == Theme.key_chats_onlineCircle
                || key == Theme.key_chats_nameMessage
                || key == Theme.key_chats_sentReadCheck
                || key == Theme.key_chats_sentCheck
                || key == Theme.key_chats_sentClock
                || key == Theme.key_chats_attachMessage
                || key == Theme.key_chats_actionMessage
                || key == Theme.key_chats_message
                || key == Theme.key_chats_messageArchived
                || key == Theme.key_chats_message_threeLines
                || key == Theme.key_dialogTextBlue
                || key == Theme.key_dialogTextBlue2
                || key == Theme.key_dialogTextBlue4
                || key == Theme.key_player_background
                || key == Theme.key_player_progress
                || key == Theme.key_progressCircle
                || key == Theme.key_dialog_inlineProgressBackground
                || key == Theme.key_inappPlayerBackground
                || key == Theme.key_profile_actionBackground
                || key == Theme.key_divider
                || key == Theme.key_windowBackgroundGrayShadow
                || key == Theme.key_chat_inBubble
                || key == Theme.key_chat_inBubbleSelected
                || key == Theme.key_chat_outBubble
                || key == Theme.key_chat_outBubbleSelected
                || key == Theme.key_chat_outBubbleGradient1
                || key == Theme.key_chat_outBubbleGradient2
                || key == Theme.key_chat_outBubbleGradient3
                || key == Theme.key_chat_outBubbleGradientAnimated
                || key == Theme.key_chat_messageTextIn
                || key == Theme.key_chat_messageTextOut
                || key == Theme.key_chat_inTimeText
                || key == Theme.key_chat_outTimeText
                || key == Theme.key_chat_inViews
                || key == Theme.key_chat_outViews
                || key == Theme.key_chat_inSentClock
                || key == Theme.key_chat_outSentClock
                || key == Theme.key_chat_outSentClockSelected
                || key == Theme.key_chat_outSentCheck
                || key == Theme.key_chat_outSentCheckRead
                || key == Theme.key_chat_outSentCheckSelected
                || key == Theme.key_chat_outSentCheckReadSelected
                || key == Theme.key_chat_inBubbleShadow
                || key == Theme.key_chat_outBubbleShadow
                || key == Theme.key_chat_inReplyLine
                || key == Theme.key_chat_outReplyLine
                || key == Theme.key_chat_outReplyLine2
                || key == Theme.key_chat_inReplyNameText
                || key == Theme.key_chat_outReplyNameText
                || key == Theme.key_chat_inReplyMessageText
                || key == Theme.key_chat_outReplyMessageText
                || key == Theme.key_chat_inReplyMediaMessageText
                || key == Theme.key_chat_outReplyMediaMessageText
                || key == Theme.key_chats_verifiedBackground
                || key == Theme.key_chats_verifiedCheck
                || key == Theme.key_profile_verifiedBackground
                || key == Theme.key_chat_messageLinkIn
                || key == Theme.key_chat_messageLinkOut
                || key == Theme.key_chat_serviceBackground
                || key == Theme.key_chat_serviceBackgroundSelected
                || key == Theme.key_chat_mediaTimeBackground
                || key == Theme.key_chat_serviceText
                || key == Theme.key_chat_topPanelBackground
                || key == Theme.key_chat_topPanelTitle
                || key == Theme.key_chat_topPanelMessage
                || key == Theme.key_chat_topPanelLine
                || key == Theme.key_chat_goDownButton
                || key == Theme.key_glass_tabSelected
                || key == Theme.key_glass_tabSelectedText
                || key == Theme.key_glass_tabUnselected
                || key == Theme.key_switchTrackBlueThumbChecked;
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
                || key == Theme.key_chat_messagePanelVoicePressed
                || key == Theme.key_chat_goDownButtonCounter
                || key == Theme.key_chat_goDownButtonCounterBackground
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

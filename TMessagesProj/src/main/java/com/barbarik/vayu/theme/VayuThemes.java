package com.barbarik.vayu.theme;

import android.graphics.Color;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import com.barbarik.vayu.config.VayuConfig;

public final class VayuThemes {

    public static final int BG_DARK = Color.parseColor("#0A0A0B");
    public static final int SURFACE_DARK = Color.parseColor("#141416");
    public static final int BORDER_DARK = Color.parseColor("#27272A");
    public static final int ACCENT_MONOCHROME_COLOR = Color.parseColor("#F4F4F5");
    public static final int ACCENT_TEAL_COLOR = Color.parseColor("#14B8A6");
    public static final int ACCENT_SLATE_COLOR = Color.parseColor("#94A3B8");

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

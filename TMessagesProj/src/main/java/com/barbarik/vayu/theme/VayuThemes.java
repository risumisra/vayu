package com.barbarik.vayu.theme;

import android.graphics.Color;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import com.barbarik.vayu.config.VayuConfig;

public final class VayuThemes {

    public static final int BG_DARK = Color.parseColor("#0F172A");
    public static final int SURFACE_DARK = Color.parseColor("#1E293B");
    public static final int BORDER_DARK = Color.parseColor("#334155");
    public static final int ACCENT_PURPLE_COLOR = Color.parseColor("#8B5CF6");
    public static final int ACCENT_TEAL_COLOR = Color.parseColor("#14B8A6");
    public static final int ACCENT_SLATE_COLOR = Color.parseColor("#64748B");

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
        return ACCENT_PURPLE_COLOR;
    }

    public static String getAccentLabel(int preset) {
        if (preset == VayuConfig.ACCENT_TEAL) {
            return "Teal";
        }
        if (preset == VayuConfig.ACCENT_SLATE) {
            return "Slate";
        }
        return "Purple";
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

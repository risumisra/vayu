package com.barbarik.vayu.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.LayoutHelper;

public final class PanicBlurOverlayView extends FrameLayout {

    public PanicBlurOverlayView(Context context, Runnable onDismiss) {
        super(context);
        setClickable(true);
        setFocusable(true);

        View scrim = new View(context);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            scrim.setBackgroundColor(Color.argb(232, 15, 23, 42));
            scrim.setRenderEffect(RenderEffect.createBlurEffect(28f, 28f, Shader.TileMode.CLAMP));
        } else {
            scrim.setBackgroundColor(Color.argb(248, 15, 23, 42));
        }
        addView(scrim, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        LinearLayout center = new LinearLayout(context);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        center.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(24), AndroidUtilities.dp(24), AndroidUtilities.dp(24));

        TextView label = new TextView(context);
        label.setText("Privacy Shield Active");
        label.setTextSize(17);
        label.setTextColor(Color.parseColor("#E2E8F0"));
        center.addView(label, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        TextView sub = new TextView(context);
        sub.setText("Tap to resume");
        sub.setTextSize(13);
        sub.setTextColor(Color.parseColor("#94A3B8"));
        center.addView(sub, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));

        addView(center, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        setOnClickListener(v -> {
            if (onDismiss != null) {
                onDismiss.run();
            }
        });
    }
}

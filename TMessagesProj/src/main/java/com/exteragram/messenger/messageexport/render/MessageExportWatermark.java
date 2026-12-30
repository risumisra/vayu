/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.messageexport.render;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.TextPaint;

import com.exteragram.messenger.ExteraConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

public final class MessageExportWatermark {

    private static final int TOP_GAP = 8;
    private static final int BOTTOM_GAP = 12;
    private static final int PILL_HEIGHT = 26;
    private static final int MARK_HEIGHT = 12;
    private static final int MARK_WIDTH = 13;
    private static final int MARK_TEXT_GAP = 5;
    private static final int PILL_PADDING_H = 10;
    private static final int CONTENT_PADDING = 8;
    private static final String WATERMARK_TEXT = "Vayu";

    private final RectF pill = new RectF();
    private final Paint markPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path markPath = new Path();
    private int lastColor;

    public MessageExportWatermark(Context context) {
        markPaint.setStyle(Paint.Style.STROKE);
        markPaint.setStrokeCap(Paint.Cap.ROUND);
        markPaint.setStrokeJoin(Paint.Join.ROUND);
        markPaint.setStrokeWidth(dp(1.75f));
        textPaint.setTypeface(AndroidUtilities.bold());
        textPaint.setTextSize(dp(12));
    }

    public static boolean isEnabled() {
        return ExteraConfig.getMessageExportWatermark();
    }

    public static int getBottomInset() {
        return dp(isEnabled() ? TOP_GAP + PILL_HEIGHT + BOTTOM_GAP : CONTENT_PADDING);
    }

    public void draw(Canvas canvas, int width, float contentBottom, Theme.ResourcesProvider provider) {
        if (!isEnabled()) {
            pill.setEmpty();
            return;
        }
        float left = (width - getPillWidth()) / 2f;
        float top = Math.round(contentBottom) + dp(TOP_GAP);
        if (provider != null && provider.hasGradientService()) {
            canvas.save();
            canvas.translate(left, top);
            provider.applyServiceShaderMatrix(width, 0, left, top);
            drawPill(canvas, 0, 0, provider);
            canvas.restore();
            pill.offset(left, top);
        } else {
            drawPill(canvas, left, top, provider);
        }
    }

    public void drawPill(Canvas canvas, float left, float top, Theme.ResourcesProvider provider) {
        int color = Theme.getColor(Theme.key_chat_serviceText, provider);
        if (color != lastColor) {
            lastColor = color;
            markPaint.setColor(color);
            textPaint.setColor(color);
        }
        int pillHeight = getPillHeight();
        pill.set(left, top, left + getPillWidth(), top + pillHeight);
        canvas.drawRoundRect(pill, pillHeight / 2f, pillHeight / 2f, Theme.getThemePaint(Theme.key_paint_chatActionBackground, provider));

        float markLeft = pill.left + dp(PILL_PADDING_H);
        float markH = dp(MARK_HEIGHT);
        float markW = dp(MARK_WIDTH);
        float markTop = pill.centerY() - markH / 2f;

        markPath.reset();
        markPath.moveTo(markLeft, markTop + markH * 0.14f);
        markPath.quadTo(markLeft + markW * 0.30f, markTop + markH * 0.56f, markLeft + markW * 0.50f, markTop + markH * 0.90f);
        markPath.moveTo(markLeft + markW, markTop + markH * 0.10f);
        markPath.quadTo(markLeft + markW * 0.68f, markTop + markH * 0.54f, markLeft + markW * 0.50f, markTop + markH * 0.90f);
        canvas.drawPath(markPath, markPaint);

        float textX = markLeft + markW + dp(MARK_TEXT_GAP);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textY = pill.centerY() - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(WATERMARK_TEXT, textX, textY, textPaint);
    }

    public RectF getBounds() {
        return pill;
    }

    public int getPillWidth() {
        return dp(PILL_PADDING_H) * 2 + dp(MARK_WIDTH) + dp(MARK_TEXT_GAP) + Math.round(textPaint.measureText(WATERMARK_TEXT));
    }

    public int getPillHeight() {
        return dp(PILL_HEIGHT);
    }
}

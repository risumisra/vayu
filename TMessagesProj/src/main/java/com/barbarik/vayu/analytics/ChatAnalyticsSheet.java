package com.barbarik.vayu.analytics;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.barbarik.vayu.analytics.ChatAnalyticsEngine.DialogStats;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.Components.LayoutHelper;

import java.util.Locale;

public final class ChatAnalyticsSheet {

    private ChatAnalyticsSheet() {
    }

    public static void show(Context context, long dialogId, String titleText) {
        DialogStats stats = ChatAnalyticsEngine.computeForDialog(dialogId);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#E60F172A"));
        bg.setCornerRadii(new float[]{
                AndroidUtilities.dp(20), AndroidUtilities.dp(20),
                AndroidUtilities.dp(20), AndroidUtilities.dp(20),
                0, 0, 0, 0
        });
        bg.setStroke(AndroidUtilities.dp(1), Color.parseColor("#334155"));
        root.setBackground(bg);
        int pad = AndroidUtilities.dp(20);
        root.setPadding(pad, AndroidUtilities.dp(18), pad, AndroidUtilities.dp(24));

        TextView header = new TextView(context);
        header.setText("Offline Chat Analytics");
        header.setTextSize(17);
        header.setTextColor(Color.parseColor("#F1F5F9"));
        root.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));

        TextView sub = new TextView(context);
        sub.setText((titleText == null ? "All tracked dialogs" : titleText) + " · Computed locally from SQLite");
        sub.setTextSize(12);
        sub.setTextColor(Color.parseColor("#94A3B8"));
        root.addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        addRow(context, root, "Total messages tracked", String.valueOf(stats.totalMessages));
        addRow(context, root, "Sent / Received", stats.outgoingCount + " / " + stats.incomingCount);
        addRow(context, root, "Average reply time", ChatAnalyticsEngine.formatDuration(stats.avgReplyTimeSeconds));
        addRow(context, root, "Longest time left on read", ChatAnalyticsEngine.formatDuration(stats.longestLeftOnReadSeconds));
        addRow(context, root, "Peak messaging hour", stats.totalMessages == 0 ? "—" : String.format(Locale.US, "%02d:00", stats.peakHour));

        BottomSheet.Builder builder = new BottomSheet.Builder(context);
        builder.setCustomView(root);
        builder.create().show();
    }

    private static void addRow(Context context, LinearLayout parent, String label, String value) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable card = new GradientDrawable();
        card.setColor(Color.parseColor("#1E293B"));
        card.setCornerRadius(AndroidUtilities.dp(12));
        row.setBackground(card);
        int h = AndroidUtilities.dp(14);
        int v = AndroidUtilities.dp(12);
        row.setPadding(h, v, h, v);

        TextView lbl = new TextView(context);
        lbl.setText(label);
        lbl.setTextSize(14);
        lbl.setTextColor(Color.parseColor("#CBD5E1"));
        row.addView(lbl, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        TextView val = new TextView(context);
        val.setText(value);
        val.setTextSize(14);
        val.setTextColor(Color.parseColor("#2DD4BF"));
        row.addView(val, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        parent.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
    }
}

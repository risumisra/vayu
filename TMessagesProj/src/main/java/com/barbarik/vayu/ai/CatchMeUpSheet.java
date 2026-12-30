package com.barbarik.vayu.ai;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.Components.LayoutHelper;

import java.util.List;

public final class CatchMeUpSheet {

    private CatchMeUpSheet() {
    }

    public static void show(Context context, String chatTitle, List<MessageObject> unreadMessages) {
        BottomSheet.Builder builder = new BottomSheet.Builder(context);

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

        TextView title = new TextView(context);
        title.setText("Catch Me Up — " + (chatTitle == null ? "Chat" : chatTitle));
        title.setTextSize(17);
        title.setTextColor(Color.parseColor("#F1F5F9"));
        root.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

        ProgressBar progress = new ProgressBar(context);
        root.addView(progress, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 12, 0, 12));

        ScrollView scroll = new ScrollView(context);
        TextView content = new TextView(context);
        content.setText("Summarizing " + unreadMessages.size() + " unread messages...");
        content.setTextSize(14);
        content.setLineSpacing(AndroidUtilities.dp(3), 1.0f);
        content.setTextColor(Color.parseColor("#CBD5E1"));
        scroll.addView(content);
        root.addView(scroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, AndroidUtilities.dp(260)));

        builder.setCustomView(root);
        BottomSheet sheet = builder.create();
        sheet.show();

        CatchMeUpClient.summarize(unreadMessages, (summary, error) -> {
            progress.setVisibility(LinearLayout.GONE);
            if (error != null) {
                content.setTextColor(Color.parseColor("#FCA5A5"));
                content.setText(error);
            } else {
                content.setTextColor(Color.parseColor("#E2E8F0"));
                content.setText(summary);
            }
        });
    }
}

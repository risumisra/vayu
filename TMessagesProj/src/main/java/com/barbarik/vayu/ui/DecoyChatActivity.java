package com.barbarik.vayu.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;

public final class DecoyChatActivity extends BaseFragment {

    private final long dialogId;
    private final String chatTitle;
    private final ArrayList<String> localDrafts = new ArrayList<>();
    private LinearLayout messagesContainer;
    private TextView emptyHint;

    public DecoyChatActivity() {
        this(0L, "Saved Notes");
    }

    public DecoyChatActivity(long dialogId, String chatTitle) {
        this.dialogId = dialogId;
        this.chatTitle = TextUtils.isEmpty(chatTitle) ? "Chat" : chatTitle;
    }

    public long getDecoyDialogId() {
        return dialogId;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(chatTitle);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        ScrollView scroll = new ScrollView(context);
        messagesContainer = new LinearLayout(context);
        messagesContainer.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(16);
        messagesContainer.setPadding(pad, pad, pad, AndroidUtilities.dp(72));
        scroll.addView(messagesContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.FILL, 0, 0, 0, 56));

        emptyHint = new TextView(context);
        emptyHint.setText("No messages here yet.");
        emptyHint.setTextSize(15);
        emptyHint.setGravity(Gravity.CENTER);
        emptyHint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        root.addView(emptyHint, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER, 24, 0, 24, 56));

        LinearLayout inputBar = new LinearLayout(context);
        inputBar.setOrientation(LinearLayout.HORIZONTAL);
        inputBar.setGravity(Gravity.CENTER_VERTICAL);
        inputBar.setBackgroundColor(Theme.getColor(Theme.key_chat_messagePanelBackground));
        inputBar.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(6), AndroidUtilities.dp(8), AndroidUtilities.dp(6));

        EditText input = new EditText(context);
        input.setBackground(null);
        input.setHint("Message");
        input.setHintTextColor(Theme.getColor(Theme.key_chat_messagePanelHint));
        input.setTextColor(Theme.getColor(Theme.key_chat_messagePanelText));
        input.setTextSize(16);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setSingleLine(false);
        input.setMaxLines(4);
        inputBar.addView(input, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 8, 0));

        ImageView send = new ImageView(context);
        send.setImageResource(R.drawable.ic_send);
        send.setColorFilter(Theme.getColor(Theme.key_chat_messagePanelSend));
        send.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(8), AndroidUtilities.dp(8), AndroidUtilities.dp(8));
        send.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) {
                return;
            }
            input.setText("");
            appendDecoyBubble(context, text);
        });
        inputBar.addView(send, LayoutHelper.createLinear(40, 40));

        root.addView(inputBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM));

        View divider = new View(context);
        divider.setBackgroundColor(Theme.getColor(Theme.key_divider));
        root.addView(divider, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 1, Gravity.BOTTOM, 0, 0, 0, 52));

        fragmentView = root;
        return fragmentView;
    }

    private void appendDecoyBubble(Context context, String text) {
        localDrafts.add(text);
        if (emptyHint != null) {
            emptyHint.setVisibility(View.GONE);
        }
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.END);
        TextView bubble = new TextView(context);
        bubble.setText(text);
        bubble.setTextSize(15);
        bubble.setTextColor(Theme.getColor(Theme.key_chat_messageTextOut));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Theme.getColor(Theme.key_chat_outBubble));
        bg.setCornerRadius(AndroidUtilities.dp(14));
        bubble.setBackground(bg);
        bubble.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));
        row.addView(bubble, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 48, 4, 0, 4));
        messagesContainer.addView(row);
    }
}

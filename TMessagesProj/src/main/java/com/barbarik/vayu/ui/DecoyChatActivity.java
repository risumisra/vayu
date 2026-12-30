package com.barbarik.vayu.ui;

import android.content.Context;
import android.graphics.drawable.Drawable;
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

import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.data.VayuDatabase.DecoyMessageRecord;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class DecoyChatActivity extends BaseFragment {

    private static final class DisplayItem {
        final String text;
        final boolean outgoing;
        final long timestampMs;

        DisplayItem(String text, boolean outgoing, long timestampMs) {
            this.text = text;
            this.outgoing = outgoing;
            this.timestampMs = timestampMs;
        }
    }

    private final long dialogId;
    private final String chatTitle;
    private final ArrayList<DisplayItem> items = new ArrayList<>();
    private LinearLayout messagesContainer;
    private ScrollView scrollView;
    private TextView emptyHint;

    public DecoyChatActivity() {
        this(0L, "Chat");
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
        Drawable wallpaper = Theme.getCachedWallpaperNonBlocking();
        if (wallpaper != null) {
            root.setBackground(wallpaper);
        } else {
            root.setBackgroundColor(Theme.getColor(Theme.key_chat_wallpaper));
        }

        scrollView = new ScrollView(context);
        messagesContainer = new LinearLayout(context);
        messagesContainer.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(12);
        messagesContainer.setPadding(pad, pad, pad, AndroidUtilities.dp(72));
        scrollView.addView(messagesContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        root.addView(scrollView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.FILL, 0, 0, 0, 56));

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
            long now = System.currentTimeMillis();
            if (VayuConfig.isKeepDecoySentMessagesEnabled() && dialogId != 0L) {
                VayuDatabase.getInstance().insertDecoyMessage(dialogId, text, now);
            }
            DisplayItem item = new DisplayItem(text, true, now);
            items.add(item);
            renderBubble(context, item);
            scrollToBottom();
        });
        inputBar.addView(send, LayoutHelper.createLinear(40, 40));

        root.addView(inputBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM));

        View divider = new View(context);
        divider.setBackgroundColor(Theme.getColor(Theme.key_divider));
        root.addView(divider, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 1, Gravity.BOTTOM, 0, 0, 0, 52));

        loadInitialItems(context);
        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onFragmentDestroy() {
        if (!VayuConfig.isKeepDecoySentMessagesEnabled() && dialogId != 0L) {
            VayuDatabase.getInstance().clearDecoyMessages(dialogId);
        }
        super.onFragmentDestroy();
    }

    private void loadInitialItems(Context context) {
        final int visibleCount = VayuConfig.getDecoyVisibleRecentMessages();
        final long did = dialogId;
        final int account = currentAccount;
        Utilities.globalQueue.postRunnable(() -> {
            ArrayList<DisplayItem> loaded = new ArrayList<>();
            if (did != 0L && visibleCount > 0) {
                try {
                    MessagesStorage storage = MessagesStorage.getInstance(account);
                    storage.getStorageQueue().postRunnable(() -> {
                        ArrayList<DisplayItem> combined = new ArrayList<>();
                        try {
                            SQLiteCursor cursor = storage.getDatabase().queryFinalized(
                                    String.format(Locale.US, "SELECT data, out, date FROM messages_v2 WHERE uid = %d ORDER BY date DESC, mid DESC LIMIT %d", did, visibleCount));
                            try {
                                ArrayList<DisplayItem> recent = new ArrayList<>();
                                while (cursor.next()) {
                                    NativeByteBuffer buf = cursor.byteBufferValue(0);
                                    boolean out = cursor.intValue(1) != 0;
                                    long dateSec = cursor.intValue(2);
                                    String text = "";
                                    if (buf != null) {
                                        try {
                                            TLRPC.Message msg = TLRPC.Message.TLdeserialize(buf, buf.readInt32(false), false);
                                            if (msg != null && !TextUtils.isEmpty(msg.message)) {
                                                text = msg.message;
                                            }
                                        } catch (Throwable ignored) {
                                        } finally {
                                            buf.reuse();
                                        }
                                    }
                                    if (!TextUtils.isEmpty(text)) {
                                        recent.add(new DisplayItem(text, out, dateSec * 1000L));
                                    }
                                }
                                Collections.reverse(recent);
                                combined.addAll(recent);
                            } finally {
                                cursor.dispose();
                            }
                        } catch (Throwable ignored) {
                        }
                        appendSavedDecoyMessages(did, combined);
                        AndroidUtilities.runOnUIThread(() -> applyLoadedItems(context, combined));
                    });
                    return;
                } catch (Throwable ignored) {
                }
            }
            appendSavedDecoyMessages(did, loaded);
            AndroidUtilities.runOnUIThread(() -> applyLoadedItems(context, loaded));
        });
    }

    private void appendSavedDecoyMessages(long did, List<DisplayItem> target) {
        if (did == 0L || !VayuConfig.isKeepDecoySentMessagesEnabled()) {
            return;
        }
        List<DecoyMessageRecord> saved = VayuDatabase.getInstance().getDecoyMessages(did);
        for (DecoyMessageRecord r : saved) {
            target.add(new DisplayItem(r.text, true, r.timestampMs));
        }
    }

    private void applyLoadedItems(Context context, List<DisplayItem> loaded) {
        if (messagesContainer == null) {
            return;
        }
        items.clear();
        items.addAll(loaded);
        messagesContainer.removeAllViews();
        if (items.isEmpty()) {
            if (emptyHint != null) {
                emptyHint.setVisibility(View.VISIBLE);
            }
            return;
        }
        if (emptyHint != null) {
            emptyHint.setVisibility(View.GONE);
        }
        for (DisplayItem item : items) {
            renderBubble(context, item);
        }
        scrollToBottom();
    }

    private void renderBubble(Context context, DisplayItem item) {
        if (emptyHint != null) {
            emptyHint.setVisibility(View.GONE);
        }
        LinearLayout row = new LinearLayout(context);
        row.setGravity(item.outgoing ? Gravity.END : Gravity.START);

        LinearLayout bubble = new LinearLayout(context);
        bubble.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Theme.getColor(item.outgoing ? Theme.key_chat_outBubble : Theme.key_chat_inBubble));
        bg.setCornerRadius(AndroidUtilities.dp(14));
        bubble.setBackground(bg);
        bubble.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(7), AndroidUtilities.dp(12), AndroidUtilities.dp(6));

        TextView tv = new TextView(context);
        tv.setText(item.text);
        tv.setTextSize(15);
        tv.setTextColor(Theme.getColor(item.outgoing ? Theme.key_chat_messageTextOut : Theme.key_chat_messageTextIn));
        bubble.addView(tv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        TextView time = new TextView(context);
        time.setText(formatTime(item.timestampMs));
        time.setTextSize(11);
        time.setGravity(Gravity.END);
        time.setTextColor(Theme.getColor(item.outgoing ? Theme.key_chat_outTimeText : Theme.key_chat_inTimeText));
        bubble.addView(time, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.END, 0, 2, 0, 0));

        int startMargin = item.outgoing ? 56 : 0;
        int endMargin = item.outgoing ? 0 : 56;
        row.addView(bubble, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, startMargin, 3, endMargin, 3));
        messagesContainer.addView(row);
    }

    private String formatTime(long tsMs) {
        if (tsMs <= 0L) {
            return "";
        }
        try {
            return LocaleController.getInstance().getFormatterDay().format(new Date(tsMs));
        } catch (Throwable ignored) {
            return DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(tsMs));
        }
    }

    private void scrollToBottom() {
        if (scrollView != null) {
            scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
        }
    }
}

package com.barbarik.vayu.analytics;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.barbarik.vayu.analytics.ChatAnalyticsEngine.DialogStats;
import com.barbarik.vayu.theme.VayuThemes;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ChatAnalyticsSheet {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_SETTINGS = 1;
    private static final int TYPE_INFO = 2;

    private static final class Row {
        final int type;
        final String title;
        final String value;
        final boolean divider;
        final boolean action;

        Row(int type, String title, String value, boolean divider, boolean action) {
            this.type = type;
            this.title = title;
            this.value = value;
            this.divider = divider;
            this.action = action;
        }
    }

    private ChatAnalyticsSheet() {
    }

    public static void show(Context context, long dialogId, String titleText) {
        final int account = UserConfig.selectedAccount;
        final List<Row> rows = new ArrayList<>();

        FrameLayout container = new FrameLayout(context);
        int outerBg = VayuThemes.isPureBlackActive() ? VayuThemes.PURE_BLACK_CANVAS : Theme.getColor(Theme.key_dialogBackground);
        container.setBackgroundColor(outerBg);

        RecyclerListView listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);

        final RecyclerListView.SelectionAdapter adapter = new RecyclerListView.SelectionAdapter() {
            @Override
            public int getItemCount() {
                return rows.size();
            }

            @Override
            public boolean isEnabled(RecyclerView.ViewHolder holder) {
                int pos = holder.getAdapterPosition();
                return pos >= 0 && pos < rows.size() && rows.get(pos).action;
            }

            @Override
            public int getItemViewType(int position) {
                return rows.get(position).type;
            }

            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                View v;
                if (viewType == TYPE_HEADER) {
                    v = new HeaderCell(context);
                } else if (viewType == TYPE_INFO) {
                    v = new TextInfoPrivacyCell(context);
                } else {
                    v = new TextSettingsCell(context);
                }
                return new RecyclerListView.Holder(v);
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                Row r = rows.get(position);
                int hPad = AndroidUtilities.dp(12);
                RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) holder.itemView.getLayoutParams();
                if (lp == null) {
                    lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                }
                if (r.type == TYPE_HEADER) {
                    lp.leftMargin = hPad;
                    lp.rightMargin = hPad;
                    lp.topMargin = AndroidUtilities.dp(8);
                    lp.bottomMargin = AndroidUtilities.dp(4);
                    holder.itemView.setLayoutParams(lp);
                    holder.itemView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                    HeaderCell hc = (HeaderCell) holder.itemView;
                    hc.setText(r.title);
                    if (VayuThemes.isPureBlackActive()) {
                        hc.setTextColor(VayuThemes.PURE_BLACK_TEXT_SECONDARY);
                    }
                } else if (r.type == TYPE_INFO) {
                    lp.leftMargin = 0;
                    lp.rightMargin = 0;
                    lp.topMargin = AndroidUtilities.dp(4);
                    lp.bottomMargin = AndroidUtilities.dp(8);
                    holder.itemView.setLayoutParams(lp);
                    TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                    cell.setText(r.title);
                    cell.setBackgroundColor(outerBg);
                } else {
                    boolean prevCard = position > 0 && rows.get(position - 1).type == TYPE_SETTINGS;
                    boolean nextCard = position + 1 < rows.size() && rows.get(position + 1).type == TYPE_SETTINGS;
                    lp.leftMargin = hPad;
                    lp.rightMargin = hPad;
                    lp.topMargin = 0;
                    lp.bottomMargin = nextCard ? 0 : AndroidUtilities.dp(4);
                    holder.itemView.setLayoutParams(lp);
                    holder.itemView.setBackground(VayuThemes.createSectionCardDrawable(!prevCard, !nextCard));
                    ((TextSettingsCell) holder.itemView).setTextAndValue(r.title, r.value == null ? "" : r.value, r.divider);
                }
            }
        };

        Runnable populate = () -> {
            DialogStats stats = ChatAnalyticsEngine.computeForDialog(dialogId);
            rows.clear();
            rows.add(new Row(TYPE_HEADER, "Offline Chat Analytics", null, false, false));
            rows.add(new Row(TYPE_SETTINGS, "Total messages tracked", String.valueOf(stats.totalMessages), true, false));
            rows.add(new Row(TYPE_SETTINGS, "Sent / Received", stats.outgoingCount + " / " + stats.incomingCount, true, false));
            rows.add(new Row(TYPE_SETTINGS, "Average reply time", ChatAnalyticsEngine.formatDuration(stats.avgReplyTimeSeconds), true, false));
            rows.add(new Row(TYPE_SETTINGS, "Longest time left on read", ChatAnalyticsEngine.formatDuration(stats.longestLeftOnReadSeconds), true, false));
            rows.add(new Row(TYPE_SETTINGS, "Peak messaging hour", stats.totalMessages == 0 ? "-" : String.format(Locale.US, "%02d:00", stats.peakHour), true, false));
            rows.add(new Row(TYPE_SETTINGS, "Rescan Local History", "Refresh", false, true));
            rows.add(new Row(TYPE_INFO, (titleText == null ? "All Chats" : titleText) + " \u2022 Computed locally on device from SQLite with zero cloud sync.", null, false, false));
            adapter.notifyDataSetChanged();
        };

        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position >= 0 && position < rows.size() && rows.get(position).action) {
                Toast.makeText(context, "Scanning local message history...", Toast.LENGTH_SHORT).show();
                ChatAnalyticsEngine.backfillFromMessagesStorage(account, populate);
            }
        });

        container.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        populate.run();

        BottomSheet.Builder builder = new BottomSheet.Builder(context);
        builder.setCustomView(container);
        builder.create().show();

        ChatAnalyticsEngine.ensureBackfilled(account, populate);
    }
}

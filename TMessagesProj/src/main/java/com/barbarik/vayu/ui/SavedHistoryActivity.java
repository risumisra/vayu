package com.barbarik.vayu.ui;

import android.content.Context;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.data.VayuDatabase.SavedDialogRecord;
import com.barbarik.vayu.data.VayuDatabase.SavedMessageRecord;
import com.barbarik.vayu.theme.VayuThemes;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.utils.glass.BaseFragmentSimpleGlass;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class SavedHistoryActivity extends BaseFragment {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_SETTINGS = 1;
    private static final int TYPE_INFO = 2;

    private static final int ID_VIEW_DIALOGS = 1;
    private static final int ID_VIEW_MESSAGES = 2;
    private static final int ID_PRUNE_DAYS = 3;
    private static final int ID_PRUNE_MB = 4;
    private static final int ID_CLEAR_ALL = 5;

    private static final class Row {
        final int id;
        final int type;
        final String title;
        final String value;
        final boolean divider;
        final boolean red;

        Row(int id, int type, String title, String value, boolean divider, boolean red) {
            this.id = id;
            this.type = type;
            this.title = title;
            this.value = value;
            this.divider = divider;
            this.red = red;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private RecyclerListView listView;
    private Adapter adapter;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Saved History");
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

        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);
        listView.setClipToPadding(false);
        adapter = new Adapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position < 0 || position >= rows.size()) {
                return;
            }
            handleClick(context, rows.get(position));
        });
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            actionBar.setCastShadows(false);
            actionBar.setAddToContainer(false);
            actionBar.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            int headerHeightPx = AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight();
            listView.setPadding(0, headerHeightPx, 0, AndroidUtilities.dp(12));
            BaseFragmentSimpleGlass simpleGlass = getBaseSimpleGlass();
            simpleGlass.setViews(root, listView, null, getResourceProvider());
            View headerFadeView = new View(context);
            headerFadeView.setBackground(simpleGlass.createActionBarFadeDrawable(headerFadeView));
            root.addView(headerFadeView, new FrameLayout.LayoutParams(LayoutHelper.MATCH_PARENT, headerHeightPx, Gravity.TOP));
            root.addView(actionBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));
        } else {
            root.addView(VayuThemes.createProgressiveHeaderScrim(context), LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 24, Gravity.TOP));
        }

        rebuildRows(context);
        fragmentView = root;
        return fragmentView;
    }

    private void rebuildRows(Context context) {
        rows.clear();
        VayuDatabase db = VayuDatabase.getInstance();
        long dbBytes = db.getTotalDatabaseBytes(context);
        long mediaBytes = db.getSavedMediaBytes();
        int deletedCount = db.getDeletedMessageCount();
        int editedCount = db.getEditedMessageCount();
        int dialogCount = db.getDeletedDialogs().size();

        rows.add(new Row(0, TYPE_HEADER, "Local Storage", null, false, false));
        rows.add(new Row(0, TYPE_SETTINGS, "Database Size", formatBytes(dbBytes), true, false));
        rows.add(new Row(0, TYPE_SETTINGS, "Saved Media Size", formatBytes(mediaBytes), true, false));
        rows.add(new Row(ID_VIEW_DIALOGS, TYPE_SETTINGS, "Saved Deleted Chats", String.valueOf(dialogCount), true, false));
        rows.add(new Row(ID_VIEW_MESSAGES, TYPE_SETTINGS, "Saved Deleted Messages", deletedCount + " deleted / " + editedCount + " edits", false, false));
        rows.add(new Row(0, TYPE_INFO, "Stored exclusively on this device in vayu_history.db with zero cloud sync.", null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Retention", null, false, false));
        int days = VayuConfig.getHistoryAutoPruneDays();
        int mb = VayuConfig.getHistoryAutoPruneMaxMb();
        rows.add(new Row(ID_PRUNE_DAYS, TYPE_SETTINGS, "Auto-Prune Age", days == 0 ? "Keep forever" : days + " days", true, false));
        rows.add(new Row(ID_PRUNE_MB, TYPE_SETTINGS, "Auto-Prune Size Cap", mb == 0 ? "Unlimited" : mb + " MB", true, false));
        rows.add(new Row(ID_CLEAR_ALL, TYPE_SETTINGS, "Clear Saved History", "", false, true));
        rows.add(new Row(0, TYPE_INFO, "Auto-prune removes oldest saved records and media when limits are exceeded.", null, false, false));

        if (adapter != null) {
            VayuUiUtils.safeNotifyDataSetChanged(listView, adapter);
        }
    }

    private void handleClick(Context context, Row row) {
        VayuDatabase db = VayuDatabase.getInstance();
        if (row.id == ID_VIEW_DIALOGS) {
            List<SavedDialogRecord> dialogs = db.getDeletedDialogs();
            if (dialogs.isEmpty()) {
                Toast.makeText(context, "No remotely deleted chats saved yet", Toast.LENGTH_SHORT).show();
                return;
            }
            CharSequence[] items = new CharSequence[dialogs.size()];
            DateFormat df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);
            for (int i = 0; i < dialogs.size(); i++) {
                SavedDialogRecord r = dialogs.get(i);
                String name = r.title == null || r.title.isEmpty() ? resolveTitle(r.dialogId) : r.title;
                items[i] = name + " \u2022 " + df.format(new Date(r.deletedAt));
            }
            new AlertDialog.Builder(context)
                    .setTitle("Saved Deleted Chats")
                    .setItems(items, null)
                    .setPositiveButton("Close", null)
                    .show();
        } else if (row.id == ID_VIEW_MESSAGES) {
            List<SavedMessageRecord> msgs = db.getRecentDeletedMessages(50);
            if (msgs.isEmpty()) {
                Toast.makeText(context, "No deleted messages saved yet", Toast.LENGTH_SHORT).show();
                return;
            }
            CharSequence[] items = new CharSequence[msgs.size()];
            for (int i = 0; i < msgs.size(); i++) {
                SavedMessageRecord r = msgs.get(i);
                String body = r.text == null || r.text.isEmpty() ? "[Media]" : r.text;
                if (body.length() > 80) {
                    body = body.substring(0, 80) + "\u2026";
                }
                items[i] = resolveTitle(r.dialogId) + ": " + body;
            }
            new AlertDialog.Builder(context)
                    .setTitle("Recent Deleted Messages")
                    .setItems(items, null)
                    .setPositiveButton("Close", null)
                    .show();
        } else if (row.id == ID_PRUNE_DAYS) {
            CharSequence[] opts = {"Keep forever", "7 days", "30 days", "90 days", "180 days"};
            int[] vals = {0, 7, 30, 90, 180};
            new AlertDialog.Builder(context)
                    .setTitle("Auto-Prune Age")
                    .setItems(opts, (d, which) -> {
                        VayuConfig.setHistoryAutoPruneDays(vals[which]);
                        db.pruneSavedHistory(VayuConfig.getHistoryAutoPruneDays(), VayuConfig.getHistoryAutoPruneMaxMb());
                        rebuildRows(context);
                    })
                    .show();
        } else if (row.id == ID_PRUNE_MB) {
            CharSequence[] opts = {"Unlimited", "50 MB", "100 MB", "250 MB", "500 MB"};
            int[] vals = {0, 50, 100, 250, 500};
            new AlertDialog.Builder(context)
                    .setTitle("Auto-Prune Size Cap")
                    .setItems(opts, (d, which) -> {
                        VayuConfig.setHistoryAutoPruneMaxMb(vals[which]);
                        db.pruneSavedHistory(VayuConfig.getHistoryAutoPruneDays(), VayuConfig.getHistoryAutoPruneMaxMb());
                        rebuildRows(context);
                    })
                    .show();
        } else if (row.id == ID_CLEAR_ALL) {
            new AlertDialog.Builder(context)
                    .setTitle("Clear Saved History")
                    .setMessage("Delete all saved deleted messages, edit revisions, and locally saved media?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Clear", (d, w) -> {
                        db.clearAllSavedHistory();
                        Toast.makeText(context, "Saved history cleared", Toast.LENGTH_SHORT).show();
                        rebuildRows(context);
                    })
                    .show();
        }
    }

    private String resolveTitle(long dialogId) {
        try {
            String name = DialogObject.getName(MessagesController.getInstance(currentAccount).getUserOrChat(dialogId));
            if (name != null && !name.isEmpty()) {
                return name;
            }
        } catch (Throwable ignored) {
        }
        return "Chat " + dialogId;
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024L) {
            return bytes + " B";
        }
        if (bytes < 1024L * 1024L) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024f);
        }
        return String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f));
    }

    private final class Adapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        Adapter(Context context) {
            this.context = context;
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int pos = holder.getAdapterPosition();
            return pos >= 0 && pos < rows.size() && rows.get(pos).id != 0;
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
                v.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == TYPE_INFO) {
                v = new TextInfoPrivacyCell(context);
            } else {
                v = new TextSettingsCell(context);
                v.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            }
            return new RecyclerListView.Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Row row = rows.get(position);
            int hPad = AndroidUtilities.dp(12);
            RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) holder.itemView.getLayoutParams();
            if (lp == null) {
                lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            if (row.type == TYPE_HEADER) {
                lp.leftMargin = hPad;
                lp.rightMargin = hPad;
                lp.topMargin = position == 0 ? AndroidUtilities.dp(8) : AndroidUtilities.dp(12);
                lp.bottomMargin = AndroidUtilities.dp(4);
                holder.itemView.setLayoutParams(lp);
                holder.itemView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                HeaderCell hc = (HeaderCell) holder.itemView;
                hc.setText(row.title);
                hc.setTextColor(VayuThemes.isPureBlackActive() ? VayuThemes.PURE_BLACK_TEXT_SECONDARY : Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
            } else if (row.type == TYPE_INFO) {
                lp.leftMargin = 0;
                lp.rightMargin = 0;
                lp.topMargin = 0;
                lp.bottomMargin = 0;
                holder.itemView.setLayoutParams(lp);
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                cell.setText(row.title);
                if (VayuThemes.isPureBlackActive()) {
                    cell.setBackgroundColor(VayuThemes.PURE_BLACK_CANVAS);
                } else {
                    cell.setBackgroundDrawable(Theme.getThemedDrawableByKey(context, R.drawable.greydivider_bottom, Theme.key_windowBackgroundGrayShadow));
                }
            } else {
                boolean prevInCard = position > 0 && rows.get(position - 1).type == TYPE_SETTINGS;
                boolean nextInCard = position + 1 < rows.size() && rows.get(position + 1).type == TYPE_SETTINGS;
                lp.leftMargin = hPad;
                lp.rightMargin = hPad;
                lp.topMargin = 0;
                lp.bottomMargin = nextInCard ? 0 : AndroidUtilities.dp(2);
                holder.itemView.setLayoutParams(lp);
                holder.itemView.setBackground(VayuThemes.createSectionCardDrawable(!prevInCard, !nextInCard));
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                cell.setTextAndValue(row.title, row.value == null ? "" : row.value, row.divider);
                cell.setTextColor(Theme.getColor(row.red ? Theme.key_text_RedRegular : Theme.key_windowBackgroundWhiteBlackText));
            }
        }
    }
}

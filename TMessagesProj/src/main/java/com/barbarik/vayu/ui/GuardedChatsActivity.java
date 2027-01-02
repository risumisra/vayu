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

import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.guard.WrongChatGuardBar;
import com.barbarik.vayu.theme.VayuThemes;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.utils.glass.BaseFragmentSimpleGlass;

import java.util.ArrayList;
import java.util.List;

public final class GuardedChatsActivity extends BaseFragment {

    private List<Long> guardedIds = new ArrayList<>();
    private RecyclerListView listView;
    private Adapter adapter;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Wrong-Chat Guard");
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
            int idx = position - 1;
            if (idx >= 0 && idx < guardedIds.size()) {
                long did = guardedIds.get(idx);
                WrongChatGuardBar.setGuarded(did, false);
                Toast.makeText(context, "Guard removed", Toast.LENGTH_SHORT).show();
                refresh();
            }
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

        refresh();
        fragmentView = root;
        return fragmentView;
    }

    private void refresh() {
        guardedIds = VayuDatabase.getInstance().getGuardedChatIds();
        if (adapter != null) {
            VayuUiUtils.safeNotifyDataSetChanged(listView, adapter);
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

    private final class Adapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        Adapter(Context context) {
            this.context = context;
        }

        @Override
        public int getItemCount() {
            return Math.max(1, guardedIds.size()) + 2;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int pos = holder.getAdapterPosition();
            return !guardedIds.isEmpty() && pos >= 1 && pos <= guardedIds.size();
        }

        @Override
        public int getItemViewType(int position) {
            if (position == 0) {
                return 0;
            }
            if (position == getItemCount() - 1) {
                return 2;
            }
            return 1;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v;
            if (viewType == 0) {
                v = new HeaderCell(context);
                v.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == 2) {
                v = new TextInfoPrivacyCell(context);
            } else {
                v = new TextSettingsCell(context);
                v.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            }
            return new RecyclerListView.Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            int vt = getItemViewType(position);
            int hPad = AndroidUtilities.dp(12);
            RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) holder.itemView.getLayoutParams();
            if (lp == null) {
                lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            if (vt == 0) {
                lp.leftMargin = hPad;
                lp.rightMargin = hPad;
                lp.topMargin = AndroidUtilities.dp(8);
                lp.bottomMargin = AndroidUtilities.dp(4);
                holder.itemView.setLayoutParams(lp);
                holder.itemView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                HeaderCell hc = (HeaderCell) holder.itemView;
                hc.setText("Guarded Chats");
                hc.setTextColor(VayuThemes.isPureBlackActive() ? VayuThemes.PURE_BLACK_TEXT_SECONDARY : Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
            } else if (vt == 2) {
                lp.leftMargin = 0;
                lp.rightMargin = 0;
                lp.topMargin = 0;
                lp.bottomMargin = 0;
                holder.itemView.setLayoutParams(lp);
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                cell.setText("Guarded chats prompt for confirmation before sending messages, media, voice notes, stickers, GIFs, or forwards.");
                if (VayuThemes.isPureBlackActive()) {
                    cell.setBackgroundColor(VayuThemes.PURE_BLACK_CANVAS);
                } else {
                    cell.setBackgroundDrawable(Theme.getThemedDrawableByKey(context, R.drawable.greydivider_bottom, Theme.key_windowBackgroundGrayShadow));
                }
            } else {
                boolean prevInCard = position > 0 && getItemViewType(position - 1) == 1;
                boolean nextInCard = position + 1 < getItemCount() && getItemViewType(position + 1) == 1;
                lp.leftMargin = hPad;
                lp.rightMargin = hPad;
                lp.topMargin = 0;
                lp.bottomMargin = nextInCard ? 0 : AndroidUtilities.dp(2);
                holder.itemView.setLayoutParams(lp);
                holder.itemView.setBackground(VayuThemes.createSectionCardDrawable(!prevInCard, !nextInCard));
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                if (guardedIds.isEmpty()) {
                    cell.setTextAndValue("No guarded chats", "", false);
                } else {
                    int idx = position - 1;
                    cell.setTextAndValue(resolveTitle(guardedIds.get(idx)), "Remove", idx < guardedIds.size() - 1);
                }
            }
        }
    }
}

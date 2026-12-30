package com.barbarik.vayu.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.guard.WrongChatGuardBar;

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

import java.util.ArrayList;
import java.util.List;

public final class GuardedChatsActivity extends BaseFragment {

    private List<Long> guardedIds = new ArrayList<>();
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

        RecyclerListView listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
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

        refresh();
        fragmentView = root;
        return fragmentView;
    }

    private void refresh() {
        guardedIds = VayuDatabase.getInstance().getGuardedChatIds();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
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
            if (vt == 0) {
                ((HeaderCell) holder.itemView).setText("Guarded Chats");
            } else if (vt == 2) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                cell.setText("Guarded chats prompt for confirmation before sending messages, media, voice notes, stickers, GIFs, or forwards.");
                cell.setBackgroundDrawable(Theme.getThemedDrawableByKey(context, R.drawable.greydivider_bottom, Theme.key_windowBackgroundGrayShadow));
            } else {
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

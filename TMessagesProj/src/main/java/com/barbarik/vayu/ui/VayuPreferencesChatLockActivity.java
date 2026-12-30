package com.barbarik.vayu.ui;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.security.ChatLockManager;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.List;

public final class VayuPreferencesChatLockActivity extends BaseFragment {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_SETTINGS = 2;
    private static final int TYPE_SHADOW = 3;
    private static final int TYPE_INFO = 4;

    private static final class Row {
        final int id;
        final int type;
        final String title;
        final String value;
        final boolean checked;
        final boolean divider;

        Row(int id, int type, String title, String value, boolean checked, boolean divider) {
            this.id = id;
            this.type = type;
            this.title = title;
            this.value = value;
            this.checked = checked;
            this.divider = divider;
        }
    }

    private RecyclerListView listView;
    private Adapter adapter;
    private final List<Row> rows = new ArrayList<>();

    private static final int ID_MASK_PREVIEWS = 1;
    private static final int ID_DECOY_TOGGLE = 2;
    private static final int ID_DECOY_SET = 3;
    private static final int ID_DECOY_ACTION = 4;
    private static final int ID_LOCKED_BASE = 1000;
    private static final int ID_HIDDEN_BASE = 2000;

    private List<Long> lockedIds = new ArrayList<>();
    private List<Long> hiddenIds = new ArrayList<>();

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Chat Lock");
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
        adapter = new Adapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position < 0 || position >= rows.size()) {
                return;
            }
            handleRowClick(context, rows.get(position));
        });
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        rebuildRows();
        fragmentView = root;
        return fragmentView;
    }

    private void rebuildRows() {
        rows.clear();
        VayuDatabase db = VayuDatabase.getInstance();
        lockedIds = db.getLockedChatIds();
        hiddenIds = db.getHiddenLockedChatIds();

        rows.add(new Row(0, TYPE_HEADER, "Privacy", null, false, false));
        rows.add(new Row(ID_MASK_PREVIEWS, TYPE_CHECK, "Mask Locked Chat Previews", null, VayuConfig.isMaskLockedChatPreviewsEnabled(), false));
        rows.add(new Row(0, TYPE_INFO, "Normal previews remain visible by default so locked chats blend into the list.", null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Decoy PIN", null, false, false));
        rows.add(new Row(ID_DECOY_TOGGLE, TYPE_CHECK, "Enable Decoy PIN", null, VayuConfig.isDecoyPinEnabled(), true));
        rows.add(new Row(ID_DECOY_SET, TYPE_SETTINGS, "Set Decoy PIN", VayuConfig.getDecoyPinHash().isEmpty() ? "Not set" : "Configured", false, true));
        String actionLabel = VayuConfig.getDecoyPinAction() == VayuConfig.DECOY_ACTION_HIDE_CHAT ? "Hide Chat from List" : "Empty Decoy View";
        rows.add(new Row(ID_DECOY_ACTION, TYPE_SETTINGS, "Decoy PIN Action", actionLabel, false, false));
        rows.add(new Row(0, TYPE_INFO, "The keypad shows no hints. Cancelling biometrics falls back to the same keypad so either PIN can be entered.", null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Locked Chats", null, false, false));
        if (lockedIds.isEmpty()) {
            rows.add(new Row(0, TYPE_SETTINGS, "No locked chats", "", false, false));
        } else {
            for (int i = 0; i < lockedIds.size(); i++) {
                long did = lockedIds.get(i);
                rows.add(new Row(ID_LOCKED_BASE + i, TYPE_SETTINGS, resolveTitle(did), "Unlock", false, i < lockedIds.size() - 1));
            }
        }
        rows.add(new Row(0, TYPE_SHADOW, null, null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Hidden Chats", null, false, false));
        if (hiddenIds.isEmpty()) {
            rows.add(new Row(0, TYPE_SETTINGS, "No hidden chats", "", false, false));
        } else {
            for (int i = 0; i < hiddenIds.size(); i++) {
                long did = hiddenIds.get(i);
                rows.add(new Row(ID_HIDDEN_BASE + i, TYPE_SETTINGS, resolveTitle(did), "Reveal", false, i < hiddenIds.size() - 1));
            }
        }
        rows.add(new Row(0, TYPE_INFO, "Chats hidden by Decoy PIN stay safe and non-destructive until revealed with your Real PIN.", null, false, false));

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

    private void handleRowClick(Context context, Row row) {
        if (row.id == ID_MASK_PREVIEWS) {
            VayuConfig.setMaskLockedChatPreviewsEnabled(!VayuConfig.isMaskLockedChatPreviewsEnabled());
            rebuildRows();
        } else if (row.id == ID_DECOY_TOGGLE) {
            boolean next = !VayuConfig.isDecoyPinEnabled();
            VayuConfig.setDecoyPinEnabled(next);
            if (next && VayuConfig.getDecoyPinHash().isEmpty()) {
                showDecoyPinDialog(context);
            }
            rebuildRows();
        } else if (row.id == ID_DECOY_SET) {
            showDecoyPinDialog(context);
        } else if (row.id == ID_DECOY_ACTION) {
            CharSequence[] opts = {"Empty Decoy View", "Hide Chat from List"};
            new AlertDialog.Builder(context)
                    .setTitle("Decoy PIN Action")
                    .setItems(opts, (d, which) -> {
                        VayuConfig.setDecoyPinAction(which);
                        rebuildRows();
                    })
                    .show();
        } else if (row.id >= ID_LOCKED_BASE && row.id < ID_HIDDEN_BASE) {
            int idx = row.id - ID_LOCKED_BASE;
            if (idx >= 0 && idx < lockedIds.size()) {
                long did = lockedIds.get(idx);
                ChatLockManager.guardOpenChat(this, did, () -> {
                    ChatLockManager.removeLock(did);
                    Toast.makeText(context, "Chat unlocked", Toast.LENGTH_SHORT).show();
                    rebuildRows();
                });
            }
        } else if (row.id >= ID_HIDDEN_BASE) {
            int idx = row.id - ID_HIDDEN_BASE;
            if (idx >= 0 && idx < hiddenIds.size()) {
                long did = hiddenIds.get(idx);
                ChatLockManager.guardOpenChat(this, did, () -> {
                    ChatLockManager.revealHiddenChat(currentAccount, did);
                    Toast.makeText(context, "Chat revealed", Toast.LENGTH_SHORT).show();
                    rebuildRows();
                });
            }
        }
    }

    private void showDecoyPinDialog(Context context) {
        LinearLayout ll = new LinearLayout(context);
        ll.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        ll.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
        EditText et = new EditText(context);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        et.setHintTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        et.setHint("Enter decoy PIN (min 4 digits)");
        ll.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        new AlertDialog.Builder(context)
                .setTitle("Set Decoy PIN")
                .setView(ll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    String entered = et.getText().toString().trim();
                    if (entered.length() < 4) {
                        Toast.makeText(context, "PIN must be at least 4 digits", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (ChatLockManager.isDecoyPinSameAsAnyReal(entered)) {
                        Toast.makeText(context, "Decoy PIN cannot equal a Real Chat Lock PIN", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (ChatLockManager.setDecoyPin(entered)) {
                        Toast.makeText(context, "Decoy PIN saved", Toast.LENGTH_SHORT).show();
                        rebuildRows();
                    }
                })
                .show();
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
            if (pos < 0 || pos >= rows.size()) {
                return false;
            }
            return rows.get(pos).id != 0;
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            if (viewType == TYPE_HEADER) {
                view = new HeaderCell(context);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == TYPE_CHECK) {
                view = new TextCheckCell(context);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == TYPE_SETTINGS) {
                view = new TextSettingsCell(context);
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == TYPE_INFO) {
                view = new TextInfoPrivacyCell(context);
            } else {
                view = new ShadowSectionCell(context);
            }
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Row row = rows.get(position);
            if (row.type == TYPE_HEADER) {
                ((HeaderCell) holder.itemView).setText(row.title);
            } else if (row.type == TYPE_CHECK) {
                ((TextCheckCell) holder.itemView).setTextAndCheck(row.title, row.checked, row.divider);
            } else if (row.type == TYPE_SETTINGS) {
                ((TextSettingsCell) holder.itemView).setTextAndValue(row.title, row.value == null ? "" : row.value, row.divider);
            } else if (row.type == TYPE_INFO) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                cell.setText(row.title);
                cell.setBackgroundDrawable(Theme.getThemedDrawableByKey(context, R.drawable.greydivider_bottom, Theme.key_windowBackgroundGrayShadow));
            }
        }
    }
}

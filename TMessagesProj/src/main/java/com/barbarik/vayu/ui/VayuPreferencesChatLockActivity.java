package com.barbarik.vayu.ui;

import android.content.Context;
import android.text.InputType;
import android.os.Build;
import android.view.Gravity;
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
import org.telegram.utils.glass.BaseFragmentSimpleGlass;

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

    private static final int ID_PIN_MODE = 1;
    private static final int ID_SET_UNIFIED_PIN = 2;
    private static final int ID_MASK_PREVIEWS = 3;
    private static final int ID_DECOY_TOGGLE = 4;
    private static final int ID_DECOY_SET = 5;
    private static final int ID_DECOY_ACTION = 6;
    private static final int ID_DECOY_VISIBLE_COUNT = 7;
    private static final int ID_KEEP_DECOY_SENT = 8;
    private static final int ID_SHOW_HIDDEN = 9;
    private static final int ID_LOCKED_BASE = 1000;
    private static final int ID_HIDDEN_BASE = 2000;

    private List<Long> lockedIds = new ArrayList<>();
    private List<Long> hiddenIds = new ArrayList<>();
    private boolean hiddenChatsUnlocked = false;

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
        listView.setClipToPadding(false);
        adapter = new Adapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position < 0 || position >= rows.size()) {
                return;
            }
            handleRowClick(context, rows.get(position));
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
            root.addView(com.barbarik.vayu.theme.VayuThemes.createProgressiveHeaderScrim(context), LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 24, Gravity.TOP));
        }

        rebuildRows();
        fragmentView = root;
        return fragmentView;
    }

    private void rebuildRows() {
        rows.clear();
        VayuDatabase db = VayuDatabase.getInstance();
        lockedIds = db.getLockedChatIds();
        hiddenIds = db.getHiddenLockedChatIds();

        rows.add(new Row(0, TYPE_HEADER, "PIN Mode & Privacy", null, false, false));
        String modeLabel = VayuConfig.getPinMode() == VayuConfig.PIN_MODE_UNIFIED ? "Unified PIN" : "Per-Chat Separate PIN";
        rows.add(new Row(ID_PIN_MODE, TYPE_SETTINGS, "PIN Mode", modeLabel, false, true));
        if (VayuConfig.getPinMode() == VayuConfig.PIN_MODE_UNIFIED) {
            rows.add(new Row(ID_SET_UNIFIED_PIN, TYPE_SETTINGS, "Unified Real PIN", ChatLockManager.hasUnifiedPin() ? "Configured" : "Not set", false, true));
        }
        rows.add(new Row(ID_MASK_PREVIEWS, TYPE_CHECK, "Mask Locked Chat Previews", null, VayuConfig.isMaskLockedChatPreviewsEnabled(), false));
        rows.add(new Row(0, TYPE_INFO, "Normal previews remain visible by default so locked chats blend into the list.", null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Decoy PIN", null, false, false));
        rows.add(new Row(ID_DECOY_TOGGLE, TYPE_CHECK, "Enable Decoy PIN", null, VayuConfig.isDecoyPinEnabled(), true));
        rows.add(new Row(ID_DECOY_SET, TYPE_SETTINGS, "Set Decoy PIN", VayuConfig.getDecoyPinHash().isEmpty() ? "Not set" : "Configured", false, true));
        String actionLabel = VayuConfig.getDecoyPinAction() == VayuConfig.DECOY_ACTION_HIDE_CHAT ? "Hide Chat from List" : "Empty Decoy View";
        rows.add(new Row(ID_DECOY_ACTION, TYPE_SETTINGS, "Decoy PIN Action", actionLabel, false, true));
        rows.add(new Row(ID_DECOY_VISIBLE_COUNT, TYPE_SETTINGS, "Visible Recent Messages in Decoy", String.valueOf(VayuConfig.getDecoyVisibleRecentMessages()), false, true));
        rows.add(new Row(ID_KEEP_DECOY_SENT, TYPE_CHECK, "Keep Decoy-Sent Messages", null, VayuConfig.isKeepDecoySentMessagesEnabled(), false));
        rows.add(new Row(0, TYPE_INFO, "The keypad shows no hints. Decoy-sent messages are stored locally in a separate table and never sent to Telegram.", null, false, false));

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
        if (!hiddenChatsUnlocked) {
            rows.add(new Row(ID_SHOW_HIDDEN, TYPE_SETTINGS, "Unlock Hidden Chats", hiddenIds.isEmpty() ? "None" : "Protected", false, false));
        } else if (hiddenIds.isEmpty()) {
            rows.add(new Row(0, TYPE_SETTINGS, "No hidden chats", "", false, false));
        } else {
            for (int i = 0; i < hiddenIds.size(); i++) {
                long did = hiddenIds.get(i);
                rows.add(new Row(ID_HIDDEN_BASE + i, TYPE_SETTINGS, resolveTitle(did), "Reveal", false, i < hiddenIds.size() - 1));
            }
        }
        rows.add(new Row(0, TYPE_INFO, "Hidden chats are excluded from the main list, folders, archive, and search until unlocked with your Real PIN.", null, false, false));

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

    private void handleRowClick(Context context, Row row) {
        if (row.id == ID_PIN_MODE) {
            showPinModeDialog(context);
        } else if (row.id == ID_SET_UNIFIED_PIN) {
            VayuChatMenu.showSetUnifiedPinDialog(context, this::rebuildRows);
        } else if (row.id == ID_MASK_PREVIEWS) {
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
        } else if (row.id == ID_DECOY_VISIBLE_COUNT) {
            showVisibleRecentMessagesDialog(context);
        } else if (row.id == ID_KEEP_DECOY_SENT) {
            VayuConfig.setKeepDecoySentMessagesEnabled(!VayuConfig.isKeepDecoySentMessagesEnabled());
            rebuildRows();
        } else if (row.id == ID_SHOW_HIDDEN) {
            if (hiddenIds.isEmpty() && lockedIds.isEmpty()) {
                hiddenChatsUnlocked = true;
                rebuildRows();
                return;
            }
            ChatLockManager.verifyAnyRealPinOrBiometric(getParentActivity(), () -> {
                hiddenChatsUnlocked = true;
                rebuildRows();
            });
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
                ChatLockManager.revealHiddenChat(currentAccount, did);
                Toast.makeText(context, "Chat revealed", Toast.LENGTH_SHORT).show();
                rebuildRows();
            }
        }
    }

    private void showPinModeDialog(Context context) {
        CharSequence[] opts = {"Unified PIN", "Per-Chat Separate PIN"};
        new AlertDialog.Builder(context)
                .setTitle("PIN Mode")
                .setItems(opts, (d, which) -> {
                    if (which == VayuConfig.getPinMode()) {
                        return;
                    }
                    if (which == VayuConfig.PIN_MODE_UNIFIED) {
                        if (!lockedIds.isEmpty() || !ChatLockManager.hasUnifiedPin()) {
                            VayuChatMenu.showSetUnifiedPinDialog(context, () -> {
                                Toast.makeText(context, "Switched to Unified PIN", Toast.LENGTH_SHORT).show();
                                rebuildRows();
                            });
                        } else {
                            VayuConfig.setPinMode(VayuConfig.PIN_MODE_UNIFIED);
                            rebuildRows();
                        }
                    } else {
                        VayuConfig.setPinMode(VayuConfig.PIN_MODE_PER_CHAT);
                        Toast.makeText(context, "Switched to Per-Chat Separate PIN", Toast.LENGTH_SHORT).show();
                        rebuildRows();
                    }
                })
                .show();
    }

    private void showVisibleRecentMessagesDialog(Context context) {
        CharSequence[] opts = {"0 messages", "1 message", "2 messages", "3 messages", "Custom"};
        new AlertDialog.Builder(context)
                .setTitle("Visible Recent Messages in Decoy")
                .setItems(opts, (d, which) -> {
                    if (which < 4) {
                        VayuConfig.setDecoyVisibleRecentMessages(which);
                        rebuildRows();
                        return;
                    }
                    LinearLayout ll = new LinearLayout(context);
                    ll.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(8), AndroidUtilities.dp(20), 0);
                    EditText et = new EditText(context);
                    et.setInputType(InputType.TYPE_CLASS_NUMBER);
                    et.setText(String.valueOf(VayuConfig.getDecoyVisibleRecentMessages()));
                    et.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
                    et.setHintTextColor(Theme.getColor(Theme.key_dialogTextGray2));
                    ll.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
                    new AlertDialog.Builder(context)
                            .setTitle("Custom Count (0-20)")
                            .setView(ll)
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Save", (d2, w2) -> {
                                try {
                                    VayuConfig.setDecoyVisibleRecentMessages(Integer.parseInt(et.getText().toString().trim()));
                                    rebuildRows();
                                } catch (Exception ignored) {
                                }
                            })
                            .show();
                })
                .show();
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

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("Set Decoy PIN")
                .setView(ll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String entered = et.getText().toString().trim();
            if (entered.length() < 4) {
                Toast.makeText(context, "PIN must be at least 4 digits", Toast.LENGTH_SHORT).show();
                return;
            }
            if (ChatLockManager.isDecoyPinSameAsAnyReal(entered)) {
                Toast.makeText(context, "Decoy PIN cannot match your Real PIN", Toast.LENGTH_SHORT).show();
                return;
            }
            if (ChatLockManager.setDecoyPin(entered)) {
                Toast.makeText(context, "Decoy PIN saved", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                rebuildRows();
            }
        });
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
            } else if (isCardType(row.type)) {
                boolean prevInCard = position > 0 && isCardType(rows.get(position - 1).type);
                boolean nextInCard = position + 1 < rows.size() && isCardType(rows.get(position + 1).type);
                lp.leftMargin = hPad;
                lp.rightMargin = hPad;
                lp.topMargin = 0;
                lp.bottomMargin = nextInCard ? 0 : AndroidUtilities.dp(2);
                holder.itemView.setLayoutParams(lp);
                holder.itemView.setBackground(com.barbarik.vayu.theme.VayuThemes.createSectionCardDrawable(!prevInCard, !nextInCard));
            } else {
                lp.leftMargin = 0;
                lp.rightMargin = 0;
                lp.topMargin = 0;
                lp.bottomMargin = 0;
                holder.itemView.setLayoutParams(lp);
            }
            if (row.type == TYPE_HEADER) {
                HeaderCell hc = (HeaderCell) holder.itemView;
                hc.setText(row.title);
                hc.setTextColor(com.barbarik.vayu.theme.VayuThemes.isPureBlackActive() ? com.barbarik.vayu.theme.VayuThemes.PURE_BLACK_TEXT_SECONDARY : Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
            } else if (row.type == TYPE_CHECK) {
                ((TextCheckCell) holder.itemView).setTextAndCheck(row.title, row.checked, row.divider);
            } else if (row.type == TYPE_SETTINGS) {
                ((TextSettingsCell) holder.itemView).setTextAndValue(row.title, row.value == null ? "" : row.value, row.divider);
            } else if (row.type == TYPE_INFO) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                cell.setText(row.title);
                if (com.barbarik.vayu.theme.VayuThemes.isPureBlackActive()) {
                    cell.setBackgroundColor(com.barbarik.vayu.theme.VayuThemes.PURE_BLACK_CANVAS);
                } else {
                    cell.setBackgroundDrawable(Theme.getThemedDrawableByKey(context, R.drawable.greydivider_bottom, Theme.key_windowBackgroundGrayShadow));
                }
            } else if (row.type == TYPE_SHADOW && com.barbarik.vayu.theme.VayuThemes.isPureBlackActive()) {
                holder.itemView.setBackgroundColor(com.barbarik.vayu.theme.VayuThemes.PURE_BLACK_CANVAS);
            }
        }

        private boolean isCardType(int type) {
            return type == TYPE_CHECK || type == TYPE_SETTINGS;
        }
    }
}

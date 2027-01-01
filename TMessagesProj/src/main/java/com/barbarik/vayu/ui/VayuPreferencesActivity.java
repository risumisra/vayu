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

import com.barbarik.vayu.analytics.ChatAnalyticsSheet;
import com.barbarik.vayu.ayu.AyuFilter;
import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.ghost.LastSeenController;
import com.barbarik.vayu.ghost.ReadReceiptEngine;
import com.barbarik.vayu.panic.PanicController;
import com.barbarik.vayu.push.VayuPushRelay;
import com.barbarik.vayu.theme.VayuThemes;
import com.barbarik.vayu.updater.VayuUpdater;
import com.exteragram.messenger.ExteraConfig;
import com.exteragram.messenger.appicons.ui.AppIconsActivity;
import com.exteragram.messenger.plugins.PluginsController;
import com.exteragram.messenger.plugins.ui.PluginsActivity;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.browser.Browser;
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
import org.telegram.ui.PrivacyControlActivity;
import org.telegram.utils.glass.BaseFragmentSimpleGlass;

import java.util.ArrayList;
import java.util.List;

public final class VayuPreferencesActivity extends BaseFragment {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_SETTINGS = 2;
    private static final int TYPE_SHADOW = 3;
    private static final int TYPE_INFO = 4;

    private static final int ID_READ_MODE = 1;
    private static final int ID_STAY_OFFLINE = 2;
    private static final int ID_NATIVE_LAST_SEEN = 3;
    private static final int ID_PULSE_ONLINE = 4;
    private static final int ID_PULSE_WINDOW = 5;
    private static final int ID_HIDE_TYPING = 6;
    private static final int ID_HIDE_STORIES = 7;
    private static final int ID_KEEP_DELETED = 8;
    private static final int ID_KEEP_EDITED = 9;
    private static final int ID_SAVE_TTL = 10;
    private static final int ID_SAVED_HISTORY = 11;
    private static final int ID_LOCAL_PREMIUM = 12;
    private static final int ID_REGEX_FILTERS = 13;
    private static final int ID_PROTECTED_COPY_SAVE = 14;
    private static final int ID_PROTECTED_FORWARD = 15;
    private static final int ID_PROTECTED_SCREENSHOTS = 16;
    private static final int ID_SECRET_SCREENSHOTS = 17;
    private static final int ID_PLAIN_NAMES = 18;
    private static final int ID_PLAIN_MESSAGES = 19;
    private static final int ID_PLAIN_SCOPE = 20;
    private static final int ID_STRIP_EMOJIS = 21;
    private static final int ID_STRIP_SPACES = 22;
    private static final int ID_STRIP_SIGNS = 23;
    private static final int ID_AGGRESSIVE_LOOKALIKE = 24;
    private static final int ID_CHAT_LOCK_SCREEN = 25;
    private static final int ID_GUARDED_CHATS = 26;
    private static final int ID_PANIC_AVATAR = 27;
    private static final int ID_PANIC_SHAKE = 28;
    private static final int ID_PANIC_SENSITIVITY = 29;
    private static final int ID_PANIC_BAR = 30;
    private static final int ID_PANIC_ACTION = 31;
    private static final int ID_RICH_FORMATTING = 32;
    private static final int ID_ANALYTICS = 33;
    private static final int ID_MEMORY_EVICTION = 34;
    private static final int ID_PLUGINS = 35;
    private static final int ID_THEME_MODE = 36;
    private static final int ID_ACCENT = 37;
    private static final int ID_SEND_FLY = 38;
    private static final int ID_APP_ICONS = 39;
    private static final int ID_SILENT_UPDATE = 40;
    private static final int ID_CHECK_UPDATE = 41;
    private static final int ID_CLEAR_SKIPPED_UPDATE = 46;
    private static final int ID_ABOUT_SITE = 42;
    private static final int ID_ABOUT_REPO = 43;
    private static final int ID_ABOUT_CHANNEL = 44;
    private static final int ID_ABOUT_GROUP = 45;
    private static final int ID_ABOUT_LEGAL = 47;
    private static final int ID_SHOW_BOTTOM_TAB_LABELS = 48;
    private static final int ID_SHOW_CONTACTS_TAB = 49;
    private static final int ID_VAYU_CUSTOM_EMOJIS = 50;
    private static final int ID_QUIET_VIEW_ONCE = 51;
    private static final int ID_ANONYMOUS_STATS = 52;
    private static final int ID_INSTANT_PUSH = 53;
    private static final int ID_PUSH_STATUS = 54;
    private static final int ID_TEST_PUSH = 55;
    private static final int ID_KEEP_ALIVE = 56;
    private static final int ID_CRASH_REPORTS = 57;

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

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Vayu Preferences");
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
            handleClick(context, view, rows.get(position));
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

        rebuildRows();
        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        rebuildRows();
    }

    private void rebuildRows() {
        rows.clear();
        VayuDatabase db = VayuDatabase.getInstance();

        rows.add(new Row(0, TYPE_HEADER, "Ghost Mode & Read Receipts", null, false, false));
        rows.add(new Row(ID_READ_MODE, TYPE_SETTINGS, "Read Receipt Mode", ReadReceiptEngine.getModeLabel(VayuConfig.getGlobalReadReceiptMode()), false, true));
        rows.add(new Row(ID_STAY_OFFLINE, TYPE_CHECK, "Stay Offline", null, VayuConfig.isFreezeLastSeenEnabled(), true));
        rows.add(new Row(ID_NATIVE_LAST_SEEN, TYPE_SETTINGS, "Last Seen & Online", "Privacy", false, true));
        rows.add(new Row(ID_PULSE_ONLINE, TYPE_CHECK, "Pulse Online Scheduler", null, VayuConfig.isPulseOnlineEnabled(), true));
        String pulseWindow = VayuConfig.getPulseStartHour() + ":00-" + VayuConfig.getPulseEndHour() + ":00 \u2022 " + VayuConfig.getPulseIntervalMinutes() + "m";
        rows.add(new Row(ID_PULSE_WINDOW, TYPE_SETTINGS, "Pulse Window", pulseWindow, false, true));
        rows.add(new Row(ID_HIDE_TYPING, TYPE_CHECK, "Hide Typing & Recording", null, VayuConfig.isHideTypingEnabled(), true));
        rows.add(new Row(ID_HIDE_STORIES, TYPE_CHECK, "Hide Story Views", null, VayuConfig.isHideStoryViewsEnabled(), false));
        rows.add(new Row(0, TYPE_INFO, "Stay offline while browsing and go offline right after sending. Telegram's server still updates your last seen minute on live sends.", null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "History & Privacy", null, false, false));
        rows.add(new Row(ID_KEEP_DELETED, TYPE_CHECK, "Keep Deleted Messages", null, VayuConfig.isSaveDeletedMessagesEnabled(), true));
        rows.add(new Row(ID_KEEP_EDITED, TYPE_CHECK, "Keep Edited History", null, VayuConfig.isSaveEditedMessagesEnabled(), true));
        rows.add(new Row(ID_SAVE_TTL, TYPE_CHECK, "Save TTL & Secret Media", null, VayuConfig.isSaveTtlMediaEnabled(), true));
        rows.add(new Row(ID_SAVED_HISTORY, TYPE_SETTINGS, "Saved History", db.getDeletedMessageCount() + " saved", false, true));
        rows.add(new Row(ID_LOCAL_PREMIUM, TYPE_CHECK, "Local Telegram Premium", null, VayuConfig.isLocalPremiumEnabled(), true));
        rows.add(new Row(ID_REGEX_FILTERS, TYPE_SETTINGS, "Regex Message Filters", db.getRegexFilters().size() + " rules", false, false));
        rows.add(new Row(0, TYPE_SHADOW, null, null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Restricted Content", null, false, false));
        rows.add(new Row(ID_PROTECTED_COPY_SAVE, TYPE_CHECK, "Allow Copy & Save Media", null, VayuConfig.isAllowProtectedCopyAndSaveEnabled(), true));
        rows.add(new Row(ID_PROTECTED_FORWARD, TYPE_CHECK, "Allow Forwarding (Clean Copy)", null, VayuConfig.isAllowProtectedForwardEnabled(), true));
        rows.add(new Row(ID_PROTECTED_SCREENSHOTS, TYPE_CHECK, "Allow Protected Screenshots", null, VayuConfig.isAllowProtectedScreenshotsEnabled(), true));
        rows.add(new Row(ID_SECRET_SCREENSHOTS, TYPE_CHECK, "Allow Secret Chat Screenshots", null, VayuConfig.isAllowSecretScreenshotsEnabled(), false));
        rows.add(new Row(0, TYPE_INFO, "Clean copy forwards send text or downloaded media as a new message without the forward tag when a chat restricts forwarding.", null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Plain Fonts", null, false, false));
        String scopeLabel = VayuConfig.getPlainFontsScope() == VayuConfig.PLAIN_FONTS_SCOPE_CHAT_TAB_ONLY ? "Chat Tab Only" : "Everywhere";
        rows.add(new Row(ID_PLAIN_SCOPE, TYPE_SETTINGS, "Normalization Scope", scopeLabel, false, true));
        rows.add(new Row(ID_PLAIN_NAMES, TYPE_CHECK, "Plain Fonts in Names", null, VayuConfig.isPlainFontsNamesEnabled(), true));
        rows.add(new Row(ID_PLAIN_MESSAGES, TYPE_CHECK, "Plain Fonts in Messages", null, VayuConfig.isPlainFontsMessagesEnabled(), true));
        rows.add(new Row(ID_STRIP_EMOJIS, TYPE_CHECK, "Strip Emojis from Names", null, VayuConfig.isStripNameEmojisEnabled(), true));
        rows.add(new Row(ID_STRIP_SPACES, TYPE_CHECK, "Strip Extra Spaces & Padding", null, VayuConfig.isStripNameExtraSpacesEnabled(), true));
        rows.add(new Row(ID_STRIP_SIGNS, TYPE_CHECK, "Strip Extra Signs & Symbols", null, VayuConfig.isStripNameExtraSignsEnabled(), true));
        rows.add(new Row(ID_AGGRESSIVE_LOOKALIKE, TYPE_CHECK, "Aggressive Lookalike Script Filter", null, VayuConfig.isAggressiveLookalikeFilterEnabled(), false));
        rows.add(new Row(0, TYPE_INFO, "Display-only cleanup keeping raw usernames and copy-paste intact. Aggressive Lookalike maps pseudo-English symbols and may affect genuine CJK names.", null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Chat Lock & Guard", null, false, false));
        rows.add(new Row(ID_CHAT_LOCK_SCREEN, TYPE_SETTINGS, "Chat Lock & Decoy PIN", db.getLockedChatCount() + " locked", false, true));
        rows.add(new Row(ID_GUARDED_CHATS, TYPE_SETTINGS, "Wrong-Chat Guard", db.getGuardedChatIds().size() + " guarded", false, false));
        rows.add(new Row(0, TYPE_SHADOW, null, null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Panic Mode", null, false, false));
        rows.add(new Row(ID_PANIC_AVATAR, TYPE_CHECK, "Triple-Tap Top Bar Avatar", null, VayuConfig.isPanicTripleTapAvatarEnabled(), true));
        rows.add(new Row(ID_PANIC_SHAKE, TYPE_CHECK, "Shake Device 3 Times", null, VayuConfig.isPanicShakeEnabled(), true));
        rows.add(new Row(ID_PANIC_SENSITIVITY, TYPE_SETTINGS, "Shake Sensitivity", (int) VayuConfig.getPanicShakeSensitivity() + " m/s\u00B2", false, true));
        rows.add(new Row(ID_PANIC_BAR, TYPE_CHECK, "Double-Tap Top Action Bar", null, VayuConfig.isPanicDoubleTapBarEnabled(), true));
        rows.add(new Row(ID_PANIC_ACTION, TYPE_SETTINGS, "Panic Action", getPanicActionLabel(VayuConfig.getPanicAction()), false, false));
        rows.add(new Row(0, TYPE_SHADOW, null, null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Productivity", null, false, false));
        rows.add(new Row(ID_RICH_FORMATTING, TYPE_CHECK, "Rich Formatting Without Premium", null, VayuConfig.isRichMarkdownFormattingEnabled(), true));
        rows.add(new Row(ID_VAYU_CUSTOM_EMOJIS, TYPE_CHECK, "Vayu Custom Emojis", null, VayuConfig.isVayuCustomEmojisEnabled(), true));
        rows.add(new Row(ID_ANALYTICS, TYPE_SETTINGS, "Offline Chat Analytics", "Local SQLite", false, true));
        rows.add(new Row(ID_MEMORY_EVICTION, TYPE_CHECK, "Idle Chat Memory Eviction", null, VayuConfig.isMemoryEvictionEnabled(), false));
        rows.add(new Row(0, TYPE_INFO, "Use custom emojis inline in chats and profiles without Premium. Animated for Vayu users; standard emoji fallback on official Telegram.", null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Appearance", null, false, false));
        if (PluginsController.isPluginEngineSupported()) {
            rows.add(new Row(ID_PLUGINS, TYPE_SETTINGS, "Plugins", "Local only", false, true));
        }
        rows.add(new Row(ID_THEME_MODE, TYPE_SETTINGS, "Theme Mode", VayuThemes.getThemeModeLabel(VayuConfig.getThemeMode()), false, true));
        rows.add(new Row(ID_ACCENT, TYPE_SETTINGS, "Theme Accent Preset", VayuThemes.getAccentLabel(VayuConfig.getThemeAccentPreset()), false, true));
        rows.add(new Row(ID_SHOW_BOTTOM_TAB_LABELS, TYPE_SETTINGS, "Bottom Pill Bar Style", VayuConfig.getBottomTabDisplayModeLabel(VayuConfig.getBottomTabDisplayMode()), false, true));
        rows.add(new Row(ID_SHOW_CONTACTS_TAB, TYPE_CHECK, "Show Contacts Tab", null, UserConfig.getInstance(currentAccount).showContactsTab, true));
        rows.add(new Row(ID_SEND_FLY, TYPE_CHECK, "Send-Message Fly Animation", null, VayuConfig.isSendFlyAnimationEnabled(), true));
        rows.add(new Row(ID_APP_ICONS, TYPE_SETTINGS, "Launcher App Icons", "", false, false));
        rows.add(new Row(0, TYPE_SHADOW, null, null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Notifications", null, false, false));
        rows.add(new Row(ID_INSTANT_PUSH, TYPE_CHECK, "Instant High-Priority Push", null, VayuConfig.isInstantPushEnabled(), true));
        rows.add(new Row(ID_PUSH_STATUS, TYPE_SETTINGS, "Push Delivery Status", VayuPushRelay.getStatusLabel(getParentActivity()), false, true));
        rows.add(new Row(ID_TEST_PUSH, TYPE_SETTINGS, "Test Instant Push", "Send ping", false, true));
        boolean keepAliveOn = MessagesController.getGlobalNotificationsSettings().getBoolean("pushService", MessagesController.getMainSettings(currentAccount).getBoolean("keepAliveService", false));
        rows.add(new Row(ID_KEEP_ALIVE, TYPE_CHECK, "Keep-Alive Background Service", null, keepAliveOn, false));
        rows.add(new Row(0, TYPE_INFO, "Delivers messages within seconds under normal battery settings without requiring unlimited battery. Keep-Alive is optional for phones without Google Play Services.", null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Advanced", null, false, false));
        rows.add(new Row(ID_QUIET_VIEW_ONCE, TYPE_CHECK, "Quiet View-Once Saving", null, VayuConfig.isQuietViewOnceEnabled(), true));
        rows.add(new Row(ID_ANONYMOUS_STATS, TYPE_CHECK, "Anonymous Usage Stats", null, VayuConfig.isAnonymousStatsEnabled(), true));
        rows.add(new Row(ID_CRASH_REPORTS, TYPE_CHECK, "Crash Reports", null, VayuConfig.isCrashReportsEnabled(), false));
        rows.add(new Row(0, TYPE_INFO, "Quiet View-Once Saving lets you save view-once media in the background without opening it. Anonymous Usage Stats shares app version and feature counts to improve Vayu. Crash Reports detect crashes on next launch and ask before sending technical error details to the developer. Never sends Telegram accounts, chats, or personal data.", null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "Updates", null, false, false));
        String versionLabel = getParentActivity() != null ? VayuUpdater.getCurrentVersionLabel(getParentActivity()) : "";
        rows.add(new Row(0, TYPE_SETTINGS, "Current Version", versionLabel, false, true));
        rows.add(new Row(ID_CHECK_UPDATE, TYPE_SETTINGS, "Check for Updates", VayuConfig.getUpdaterRepoSlug(), false, true));
        String skippedTag = VayuConfig.getSkippedUpdateTag();
        boolean hasSkipped = skippedTag != null && !skippedTag.isEmpty();
        rows.add(new Row(ID_SILENT_UPDATE, TYPE_CHECK, "Auto-Check on Startup", null, VayuConfig.isSilentUpdateCheckEnabled(), hasSkipped));
        if (hasSkipped) {
            rows.add(new Row(ID_CLEAR_SKIPPED_UPDATE, TYPE_SETTINGS, "Clear Skipped Version", skippedTag, false, false));
        }
        rows.add(new Row(0, TYPE_SHADOW, null, null, false, false));

        rows.add(new Row(0, TYPE_HEADER, "About", null, false, false));
        rows.add(new Row(ID_ABOUT_REPO, TYPE_SETTINGS, "Vayu", "GitHub", false, true));
        rows.add(new Row(ID_ABOUT_SITE, TYPE_SETTINGS, "Website", "vayu.barbarik.dev", false, true));
        boolean hasChannel = !VayuConfig.TELEGRAM_CHANNEL_URL.isEmpty();
        boolean hasGroup = !VayuConfig.SUPPORT_GROUP_URL.isEmpty();
        rows.add(new Row(ID_ABOUT_LEGAL, TYPE_SETTINGS, "Legal & Open Source Licenses", "GPLv3", false, hasChannel || hasGroup));
        if (hasChannel) {
            rows.add(new Row(ID_ABOUT_CHANNEL, TYPE_SETTINGS, "Channel", "@" + VayuConfig.CHANNEL_USERNAME, false, hasGroup));
        }
        if (hasGroup) {
            rows.add(new Row(ID_ABOUT_GROUP, TYPE_SETTINGS, "Support Group", "", false, false));
        }
        rows.add(new Row(0, TYPE_INFO, VayuConfig.ATTRIBUTION_TEXT, null, false, false));

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void handleClick(Context context, View view, Row row) {
        switch (row.id) {
            case ID_READ_MODE:
                showReadModePicker(context);
                break;
            case ID_STAY_OFFLINE: {
                boolean next = !VayuConfig.isFreezeLastSeenEnabled();
                VayuConfig.setFreezeLastSeenEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                if (next) {
                    LastSeenController.forceOffline(currentAccount);
                }
                LastSeenController.syncSchedule(context);
                break;
            }
            case ID_NATIVE_LAST_SEEN:
                presentFragment(new PrivacyControlActivity(ContactsController.PRIVACY_RULES_TYPE_LASTSEEN, true));
                break;
            case ID_PULSE_ONLINE: {
                boolean next = !VayuConfig.isPulseOnlineEnabled();
                VayuConfig.setPulseOnlineEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                LastSeenController.syncSchedule(context);
                break;
            }
            case ID_PULSE_WINDOW:
                showPulseWindowDialog(context);
                break;
            case ID_HIDE_TYPING: {
                boolean next = !VayuConfig.isHideTypingEnabled();
                VayuConfig.setHideTypingEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_HIDE_STORIES: {
                boolean next = !VayuConfig.isHideStoryViewsEnabled();
                VayuConfig.setHideStoryViewsEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_KEEP_DELETED: {
                boolean next = !VayuConfig.isSaveDeletedMessagesEnabled();
                VayuConfig.setSaveDeletedMessagesEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_KEEP_EDITED: {
                boolean next = !VayuConfig.isSaveEditedMessagesEnabled();
                VayuConfig.setSaveEditedMessagesEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_SAVE_TTL: {
                boolean next = !VayuConfig.isSaveTtlMediaEnabled();
                VayuConfig.setSaveTtlMediaEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_SAVED_HISTORY:
                presentFragment(new SavedHistoryActivity());
                break;
            case ID_PROTECTED_COPY_SAVE: {
                boolean next = !VayuConfig.isAllowProtectedCopyAndSaveEnabled();
                VayuConfig.setAllowProtectedCopyAndSaveEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_PROTECTED_FORWARD: {
                boolean next = !VayuConfig.isAllowProtectedForwardEnabled();
                VayuConfig.setAllowProtectedForwardEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_PROTECTED_SCREENSHOTS: {
                boolean next = !VayuConfig.isAllowProtectedScreenshotsEnabled();
                VayuConfig.setAllowProtectedScreenshotsEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_SECRET_SCREENSHOTS: {
                boolean next = !VayuConfig.isAllowSecretScreenshotsEnabled();
                VayuConfig.setAllowSecretScreenshotsEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_LOCAL_PREMIUM: {
                boolean next = !VayuConfig.isLocalPremiumEnabled();
                VayuConfig.setLocalPremiumEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_REGEX_FILTERS:
                showRegexFiltersDialog(context);
                break;
            case ID_PLAIN_SCOPE:
                showPlainFontsScopePicker(context);
                break;
            case ID_PLAIN_NAMES: {
                boolean next = !VayuConfig.isPlainFontsNamesEnabled();
                VayuConfig.setPlainFontsNamesEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_PLAIN_MESSAGES: {
                boolean next = !VayuConfig.isPlainFontsMessagesEnabled();
                VayuConfig.setPlainFontsMessagesEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_STRIP_EMOJIS: {
                boolean next = !VayuConfig.isStripNameEmojisEnabled();
                VayuConfig.setStripNameEmojisEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_STRIP_SPACES: {
                boolean next = !VayuConfig.isStripNameExtraSpacesEnabled();
                VayuConfig.setStripNameExtraSpacesEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_STRIP_SIGNS: {
                boolean next = !VayuConfig.isStripNameExtraSignsEnabled();
                VayuConfig.setStripNameExtraSignsEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_AGGRESSIVE_LOOKALIKE: {
                boolean next = !VayuConfig.isAggressiveLookalikeFilterEnabled();
                VayuConfig.setAggressiveLookalikeFilterEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_CHAT_LOCK_SCREEN:
                presentFragment(new VayuPreferencesChatLockActivity());
                break;
            case ID_GUARDED_CHATS:
                presentFragment(new GuardedChatsActivity());
                break;
            case ID_PANIC_AVATAR: {
                boolean next = !VayuConfig.isPanicTripleTapAvatarEnabled();
                VayuConfig.setPanicTripleTapAvatarEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_PANIC_SHAKE: {
                boolean next = !VayuConfig.isPanicShakeEnabled();
                VayuConfig.setPanicShakeEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                PanicController.getInstance().refreshSensorState(context);
                break;
            }
            case ID_PANIC_SENSITIVITY:
                showSensitivityDialog(context);
                break;
            case ID_PANIC_BAR: {
                boolean next = !VayuConfig.isPanicDoubleTapBarEnabled();
                VayuConfig.setPanicDoubleTapBarEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_PANIC_ACTION:
                showPanicActionPicker(context);
                break;
            case ID_RICH_FORMATTING: {
                boolean next = !VayuConfig.isRichMarkdownFormattingEnabled();
                VayuConfig.setRichMarkdownFormattingEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_VAYU_CUSTOM_EMOJIS: {
                boolean next = !VayuConfig.isVayuCustomEmojisEnabled();
                VayuConfig.setVayuCustomEmojisEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_QUIET_VIEW_ONCE: {
                boolean next = !VayuConfig.isQuietViewOnceEnabled();
                VayuConfig.setQuietViewOnceEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_ANONYMOUS_STATS: {
                boolean next = !VayuConfig.isAnonymousStatsEnabled();
                VayuConfig.setAnonymousStatsEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_INSTANT_PUSH: {
                boolean next = !VayuConfig.isInstantPushEnabled();
                VayuConfig.setInstantPushEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                VayuPushRelay.onToggleChanged(context, next);
                rebuildRows();
                break;
            }
            case ID_PUSH_STATUS:
                VayuPushRelay.ensureSynced(context, true, () -> {
                    String err = VayuPushRelay.getLastError(context);
                    String msg = err.isEmpty() ? VayuPushRelay.getStatusLabel(context) : VayuPushRelay.getStatusLabel(context) + " (" + err + ")";
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show();
                    rebuildRows();
                });
                break;
            case ID_TEST_PUSH:
                Toast.makeText(context, "Sending test ping...", Toast.LENGTH_SHORT).show();
                VayuPushRelay.sendTestPing(
                        context,
                        () -> Toast.makeText(context, "Test push dispatched", Toast.LENGTH_SHORT).show(),
                        () -> {
                            String err = VayuPushRelay.getLastError(context);
                            String msg = err.isEmpty() ? "Registering relay, try again..." : "Relay error: " + err;
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show();
                            VayuPushRelay.ensureSynced(context, true, this::rebuildRows);
                        }
                );
                break;
            case ID_KEEP_ALIVE: {
                boolean current = MessagesController.getGlobalNotificationsSettings().getBoolean("pushService", MessagesController.getMainSettings(currentAccount).getBoolean("keepAliveService", false));
                boolean next = !current;
                MessagesController.getGlobalNotificationsSettings().edit().putBoolean("pushService", next).apply();
                MessagesController.getMainSettings(currentAccount).edit().putBoolean("keepAliveService", next).apply();
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                ApplicationLoader.startPushService();
                break;
            }
            case ID_CRASH_REPORTS: {
                boolean next = !VayuConfig.isCrashReportsEnabled();
                VayuConfig.setCrashReportsEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_ANALYTICS:
                ChatAnalyticsSheet.show(context, 0L, "All Chats");
                break;
            case ID_MEMORY_EVICTION: {
                boolean next = !VayuConfig.isMemoryEvictionEnabled();
                VayuConfig.setMemoryEvictionEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_PLUGINS:
                presentFragment(new PluginsActivity());
                break;
            case ID_THEME_MODE:
                showThemeModePicker(context);
                break;
            case ID_ACCENT:
                showAccentPicker(context);
                break;
            case ID_SHOW_BOTTOM_TAB_LABELS: {
                CharSequence[] opts = {"Icons & Text", "Icons Only", "Text Only"};
                new AlertDialog.Builder(context)
                        .setTitle("Bottom Pill Bar Style")
                        .setItems(opts, (d, which) -> {
                            VayuConfig.setBottomTabDisplayMode(which);
                            ExteraConfig.setHideNavigationBarLabels(which == VayuConfig.BOTTOM_TAB_MODE_ICONS_ONLY);
                            NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                            if (parentLayout != null) {
                                parentLayout.rebuildFragments(0);
                            }
                            rebuildRows();
                        })
                        .show();
                break;
            }
            case ID_SHOW_CONTACTS_TAB: {
                boolean next = !UserConfig.getInstance(currentAccount).showContactsTab;
                UserConfig.getInstance(currentAccount).setShowContactsTab(this, next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_SEND_FLY: {
                boolean next = !VayuConfig.isSendFlyAnimationEnabled();
                VayuConfig.setSendFlyAnimationEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_APP_ICONS:
                presentFragment(new AppIconsActivity());
                break;
            case ID_SILENT_UPDATE: {
                boolean next = !VayuConfig.isSilentUpdateCheckEnabled();
                VayuConfig.setSilentUpdateCheckEnabled(next);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(next);
                }
                break;
            }
            case ID_CHECK_UPDATE:
                if (getParentActivity() != null) {
                    VayuUpdater.checkForUpdates(getParentActivity(), true);
                }
                break;
            case ID_CLEAR_SKIPPED_UPDATE:
                VayuConfig.setSkippedUpdateTag("");
                Toast.makeText(context, "Skipped version cleared", Toast.LENGTH_SHORT).show();
                rebuildRows();
                break;
            case ID_ABOUT_SITE:
                Browser.openUrl(getParentActivity(), VayuConfig.WEBSITE_URL);
                break;
            case ID_ABOUT_REPO:
                Browser.openUrl(getParentActivity(), VayuConfig.GITHUB_REPO_URL);
                break;
            case ID_ABOUT_CHANNEL:
                Browser.openUrl(getParentActivity(), VayuConfig.TELEGRAM_CHANNEL_URL);
                break;
            case ID_ABOUT_GROUP:
                Browser.openUrl(getParentActivity(), VayuConfig.SUPPORT_GROUP_URL);
                break;
            case ID_ABOUT_LEGAL:
                VayuLegalDialog.show(getParentActivity() != null ? getParentActivity() : context);
                break;
            default:
                break;
        }
    }

    private String getPanicActionLabel(int action) {
        if (action == VayuConfig.PANIC_ACTION_LOCK) {
            return "Lock Whole App";
        }
        if (action == VayuConfig.PANIC_ACTION_EXIT) {
            return "Instant Exit";
        }
        return "Panic Blur";
    }

    private void showReadModePicker(Context context) {
        CharSequence[] items = {"Normal", "Read on Reply", "Ghost Reply (Never Read)"};
        new AlertDialog.Builder(context)
                .setTitle("Read Receipt Mode")
                .setItems(items, (d, which) -> {
                    VayuConfig.setGlobalReadReceiptMode(which);
                    rebuildRows();
                })
                .show();
    }

    private void showPlainFontsScopePicker(Context context) {
        CharSequence[] items = {"Everywhere", "Chat Tab Only"};
        new AlertDialog.Builder(context)
                .setTitle("Normalization Scope")
                .setItems(items, (d, which) -> {
                    VayuConfig.setPlainFontsScope(which);
                    rebuildRows();
                })
                .show();
    }

    private void showThemeModePicker(Context context) {
        CharSequence[] items = {"Light", "Dark", "Pure Black"};
        new AlertDialog.Builder(context)
                .setTitle("Theme Mode")
                .setItems(items, (d, which) -> {
                    VayuThemes.applyThemeMode(which);
                    rebuildRows();
                })
                .show();
    }

    private void showPanicActionPicker(Context context) {
        CharSequence[] items = {"Panic Blur", "Lock Whole App", "Instant Exit"};
        new AlertDialog.Builder(context)
                .setTitle("Panic Action")
                .setItems(items, (d, which) -> {
                    VayuConfig.setPanicAction(which);
                    rebuildRows();
                })
                .show();
    }

    private void showAccentPicker(Context context) {
        CharSequence[] items = {"Monochrome", "Teal Dark", "Slate Dark"};
        new AlertDialog.Builder(context)
                .setTitle("Theme Accent Preset")
                .setItems(items, (d, which) -> {
                    VayuConfig.setThemeAccentPreset(which);
                    Theme.createCommonResources(context);
                    rebuildRows();
                })
                .show();
    }

    private void showSensitivityDialog(Context context) {
        CharSequence[] items = {"High (11 m/s\u00B2)", "Balanced (15 m/s\u00B2)", "Firm (20 m/s\u00B2)", "Strong (25 m/s\u00B2)"};
        float[] vals = {11f, 15f, 20f, 25f};
        new AlertDialog.Builder(context)
                .setTitle("Shake Sensitivity")
                .setItems(items, (d, which) -> {
                    VayuConfig.setPanicShakeSensitivity(vals[which]);
                    rebuildRows();
                })
                .show();
    }

    private void showPulseWindowDialog(Context context) {
        LinearLayout ll = new LinearLayout(context);
        ll.setOrientation(LinearLayout.VERTICAL);
        int p = AndroidUtilities.dp(20);
        ll.setPadding(p, AndroidUtilities.dp(8), p, 0);

        EditText startEt = themedNumberField(context, "Start hour (0-23)", String.valueOf(VayuConfig.getPulseStartHour()));
        EditText endEt = themedNumberField(context, "End hour (0-23)", String.valueOf(VayuConfig.getPulseEndHour()));
        EditText intEt = themedNumberField(context, "Interval minutes (>=15)", String.valueOf(VayuConfig.getPulseIntervalMinutes()));
        ll.addView(startEt);
        ll.addView(endEt);
        ll.addView(intEt);

        new AlertDialog.Builder(context)
                .setTitle("Pulse Window")
                .setView(ll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    try {
                        VayuConfig.setPulseStartHour(Integer.parseInt(startEt.getText().toString().trim()));
                        VayuConfig.setPulseEndHour(Integer.parseInt(endEt.getText().toString().trim()));
                        VayuConfig.setPulseIntervalMinutes(Integer.parseInt(intEt.getText().toString().trim()));
                        LastSeenController.syncSchedule(context);
                        rebuildRows();
                    } catch (Exception e) {
                        Toast.makeText(context, "Invalid numbers", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private EditText themedNumberField(Context context, String hint, String value) {
        EditText et = new EditText(context);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setHint(hint);
        et.setText(value);
        et.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        et.setHintTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        return et;
    }

    private void showRegexFiltersDialog(Context context) {
        List<String> existing = VayuDatabase.getInstance().getRegexFilters();
        CharSequence[] items = new CharSequence[existing.size() + 2];
        items[0] = VayuConfig.isRegexFiltersEnabled() ? "Disable Regex Filtering" : "Enable Regex Filtering";
        items[1] = "Add Regex Rule";
        for (int i = 0; i < existing.size(); i++) {
            items[i + 2] = "Remove: " + existing.get(i);
        }
        new AlertDialog.Builder(context)
                .setTitle("Regex Message Filters")
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        VayuConfig.setRegexFiltersEnabled(!VayuConfig.isRegexFiltersEnabled());
                        rebuildRows();
                    } else if (which == 1) {
                        LinearLayout ll = new LinearLayout(context);
                        ll.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(8), AndroidUtilities.dp(20), 0);
                        EditText et = new EditText(context);
                        et.setHint("Regex pattern");
                        et.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
                        et.setHintTextColor(Theme.getColor(Theme.key_dialogTextGray2));
                        ll.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
                        new AlertDialog.Builder(context)
                                .setTitle("Add Regex Rule")
                                .setView(ll)
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton("Add", (d2, w2) -> {
                                    VayuDatabase.getInstance().addRegexFilter(et.getText().toString());
                                    AyuFilter.rebuildCache();
                                    rebuildRows();
                                })
                                .show();
                    } else {
                        VayuDatabase.getInstance().removeRegexFilter(existing.get(which - 2));
                        AyuFilter.rebuildCache();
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
            } else if (viewType == TYPE_CHECK) {
                v = new TextCheckCell(context);
                v.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == TYPE_SETTINGS) {
                v = new TextSettingsCell(context);
                v.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == TYPE_INFO) {
                v = new TextInfoPrivacyCell(context);
            } else {
                v = new ShadowSectionCell(context);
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
            } else if (isCardType(row.type)) {
                boolean prevInCard = position > 0 && isCardType(rows.get(position - 1).type);
                boolean nextInCard = position + 1 < rows.size() && isCardType(rows.get(position + 1).type);
                lp.leftMargin = hPad;
                lp.rightMargin = hPad;
                lp.topMargin = 0;
                lp.bottomMargin = nextInCard ? 0 : AndroidUtilities.dp(2);
                holder.itemView.setLayoutParams(lp);
                holder.itemView.setBackground(VayuThemes.createSectionCardDrawable(!prevInCard, !nextInCard));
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
                hc.setTextColor(VayuThemes.isPureBlackActive() ? VayuThemes.PURE_BLACK_TEXT_SECONDARY : Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
            } else if (row.type == TYPE_CHECK) {
                ((TextCheckCell) holder.itemView).setTextAndCheck(row.title, row.checked, row.divider);
            } else if (row.type == TYPE_SETTINGS) {
                ((TextSettingsCell) holder.itemView).setTextAndValue(row.title, row.value == null ? "" : row.value, row.divider);
            } else if (row.type == TYPE_INFO) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                if (position == rows.size() - 1) {
                    cell.setText(buildFooterWithHeart(context));
                } else {
                    cell.setText(row.title);
                }
                if (VayuThemes.isPureBlackActive()) {
                    cell.setBackgroundColor(VayuThemes.PURE_BLACK_CANVAS);
                } else {
                    int bgRes = position == rows.size() - 1 ? R.drawable.greydivider_bottom : R.drawable.greydivider;
                    cell.setBackgroundDrawable(Theme.getThemedDrawableByKey(context, bgRes, Theme.key_windowBackgroundGrayShadow));
                }
            } else if (row.type == TYPE_SHADOW && VayuThemes.isPureBlackActive()) {
                holder.itemView.setBackgroundColor(VayuThemes.PURE_BLACK_CANVAS);
            }
        }

        private boolean isCardType(int type) {
            return type == TYPE_CHECK || type == TYPE_SETTINGS;
        }
    }

    private CharSequence buildFooterWithHeart(Context context) {
        return "Vayu " + VayuConfig.DISPLAY_VERSION_NAME;
    }
}

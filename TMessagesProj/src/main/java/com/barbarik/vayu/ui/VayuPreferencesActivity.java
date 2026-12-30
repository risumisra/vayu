package com.barbarik.vayu.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.barbarik.vayu.ai.CatchMeUpClient;
import com.barbarik.vayu.ai.KeystoreSecretStore;
import com.barbarik.vayu.analytics.ChatAnalyticsSheet;
import com.barbarik.vayu.ayu.AyuFilter;
import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.ghost.LastSeenController;
import com.barbarik.vayu.ghost.ReadReceiptEngine;
import com.barbarik.vayu.panic.PanicController;
import com.barbarik.vayu.security.ChatLockManager;
import com.barbarik.vayu.theme.VayuThemes;
import com.barbarik.vayu.updater.VayuUpdater;
import com.exteragram.messenger.appicons.ui.AppIconsActivity;
import com.exteragram.messenger.plugins.PluginsController;
import com.exteragram.messenger.plugins.ui.PluginsActivity;
import org.telegram.messenger.browser.Browser;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.LayoutHelper;

import java.util.List;

public final class VayuPreferencesActivity extends BaseFragment {

    private LinearLayout contentLayout;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Vayu Preferences");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setBackgroundColor(VayuThemes.BG_DARK);
        actionBar.setTitleColor(Color.parseColor("#F1F5F9"));
        actionBar.setItemsColor(Color.parseColor("#CBD5E1"), false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(VayuThemes.BG_DARK);
        contentLayout = new LinearLayout(context);
        contentLayout.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(16);
        contentLayout.setPadding(pad, AndroidUtilities.dp(12), pad, AndroidUtilities.dp(28));
        scroll.addView(contentLayout);

        rebuild(context);

        fragmentView = scroll;
        return fragmentView;
    }

    private void rebuild(Context context) {
        contentLayout.removeAllViews();

        addSectionHeader(context, "GHOST MODE & READ RECEIPTS");
        LinearLayout ghostCard = createCard(context);
        addActionRow(context, ghostCard, R.drawable.msg_seen,
                "Global Read Receipt Mode",
                ReadReceiptEngine.getModeLabel(VayuConfig.getGlobalReadReceiptMode()),
                () -> showReadModePicker(context));
        addToggleRow(context, ghostCard, R.drawable.msg_secret,
                "Freeze Last Seen",
                "Stay offline while browsing & go offline instantly after sending",
                VayuConfig.isFreezeLastSeenEnabled(),
                checked -> {
                    VayuConfig.setFreezeLastSeenEnabled(checked);
                    if (checked) {
                        LastSeenController.forceOffline(currentAccount);
                    }
                    LastSeenController.syncSchedule(context);
                });
        addToggleRow(context, ghostCard, R.drawable.msg_autodelete,
                "Pulse Online Scheduler",
                "Window " + VayuConfig.getPulseStartHour() + ":00–" + VayuConfig.getPulseEndHour() + ":00 · every " + VayuConfig.getPulseIntervalMinutes() + "m",
                VayuConfig.isPulseOnlineEnabled(),
                checked -> {
                    VayuConfig.setPulseOnlineEnabled(checked);
                    LastSeenController.syncSchedule(context);
                });
        addActionRow(context, ghostCard, R.drawable.msg_settings,
                "Configure Pulse Window",
                "Set active hours and interval",
                () -> showPulseWindowDialog(context));
        addToggleRow(context, ghostCard, R.drawable.msg_edit,
                "Hide Typing & Recording",
                "Suppress typing, voice, and video indicators",
                VayuConfig.isHideTypingEnabled(),
                VayuConfig::setHideTypingEnabled);
        addToggleRow(context, ghostCard, R.drawable.msg_stories_closefriends,
                "Hide Story Views",
                "View stories without marking them read",
                VayuConfig.isHideStoryViewsEnabled(),
                VayuConfig::setHideStoryViewsEnabled);
        addToggleRow(context, ghostCard, R.drawable.msg_delete,
                "Keep Deleted Messages",
                "Badge label: " + VayuConfig.getDeletedBadgeLabel(),
                VayuConfig.isSaveDeletedMessagesEnabled(),
                VayuConfig::setSaveDeletedMessagesEnabled);
        addToggleRow(context, ghostCard, R.drawable.msg_edit,
                "Keep Edited History",
                "Badge label: " + VayuConfig.getEditedBadgeLabel(),
                VayuConfig.isSaveEditedMessagesEnabled(),
                VayuConfig::setSaveEditedMessagesEnabled);
        addToggleRow(context, ghostCard, R.drawable.msg_download,
                "Save TTL & Secret Media",
                "Preserve disappearing photos and files locally",
                VayuConfig.isSaveTtlMediaEnabled(),
                VayuConfig::setSaveTtlMediaEnabled);
        addToggleRow(context, ghostCard, R.drawable.msg_permissions,
                "Allow Secret Chat Screenshots",
                "Disable FLAG_SECURE restriction in secret chats",
                VayuConfig.isAllowSecretScreenshotsEnabled(),
                VayuConfig::setAllowSecretScreenshotsEnabled);
        addToggleRow(context, ghostCard, R.drawable.msg_fave,
                "Local Telegram Premium",
                "Unlock client-side visual features locally",
                VayuConfig.isLocalPremiumEnabled(),
                VayuConfig::setLocalPremiumEnabled);
        addActionRow(context, ghostCard, R.drawable.msg_search,
                "Regex Message Filters",
                (VayuConfig.isRegexFiltersEnabled() ? "Enabled · " : "Disabled · ") + VayuDatabase.getInstance().getRegexFilters().size() + " rule(s)",
                () -> showRegexFiltersDialog(context));
        contentLayout.addView(ghostCard);

        addSectionHeader(context, "CHAT LOCK, DECOY PIN & SNOOZE");
        LinearLayout lockCard = createCard(context);
        addToggleRow(context, lockCard, R.drawable.msg_seen,
                "Mask Locked Chat Previews",
                "Keep normal previews by default so locked chats blend in",
                VayuConfig.isMaskLockedChatPreviewsEnabled(),
                VayuConfig::setMaskLockedChatPreviewsEnabled);
        addToggleRow(context, lockCard, R.drawable.msg_secret,
                "Decoy PIN",
                VayuConfig.isDecoyPinEnabled() ? "Opens harmless empty decoy chat" : "Off by default",
                VayuConfig.isDecoyPinEnabled(),
                checked -> {
                    VayuConfig.setDecoyPinEnabled(checked);
                    if (checked && VayuConfig.getDecoyPinHash().isEmpty()) {
                        showDecoyPinDialog(context);
                    }
                });
        addActionRow(context, lockCard, R.drawable.msg_settings,
                "Set / Change Decoy PIN",
                VayuConfig.getDecoyPinHash().isEmpty() ? "Not configured" : "Configured",
                () -> showDecoyPinDialog(context));
        addActionRow(context, lockCard, R.drawable.msg_autodelete,
                "Active Snoozed & Locked Chats",
                VayuDatabase.getInstance().getActiveSnoozes().size() + " snoozed · " + VayuDatabase.getInstance().getLockedChatCount() + " locked",
                null);
        contentLayout.addView(lockCard);

        addSectionHeader(context, "PANIC MODE");
        LinearLayout panicCard = createCard(context);
        addToggleRow(context, panicCard, R.drawable.msg_photo_settings,
                "Triple-Tap Top Bar Avatar",
                "Trigger panic action on 3 quick taps",
                VayuConfig.isPanicTripleTapAvatarEnabled(),
                VayuConfig::setPanicTripleTapAvatarEnabled);
        addToggleRow(context, panicCard, R.drawable.msg_speed,
                "Shake Device 3 Times",
                "Sensitivity threshold: " + (int) VayuConfig.getPanicShakeSensitivity(),
                VayuConfig.isPanicShakeEnabled(),
                checked -> {
                    VayuConfig.setPanicShakeEnabled(checked);
                    PanicController.getInstance().refreshSensorState(context);
                });
        addActionRow(context, panicCard, R.drawable.msg_settings,
                "Adjust Shake Sensitivity",
                "Current: " + (int) VayuConfig.getPanicShakeSensitivity() + " m/s²",
                () -> showSensitivityDialog(context));
        addToggleRow(context, panicCard, R.drawable.msg_list,
                "Double-Tap Top Action Bar",
                "Trigger panic action on double tap",
                VayuConfig.isPanicDoubleTapBarEnabled(),
                VayuConfig::setPanicDoubleTapBarEnabled);
        addActionRow(context, panicCard, R.drawable.msg_report,
                "Panic Action",
                getPanicActionLabel(VayuConfig.getPanicAction()),
                () -> showPanicActionPicker(context));
        contentLayout.addView(panicCard);

        addSectionHeader(context, "PRODUCTIVITY & TOOLS");
        LinearLayout powerCard = createCard(context);
        addToggleRow(context, powerCard, R.drawable.msg_edit,
                "Rich Formatting Without Premium",
                "Convert Markdown lists, headings and tables neatly",
                VayuConfig.isRichMarkdownFormattingEnabled(),
                VayuConfig::setRichMarkdownFormattingEnabled);
        addActionRow(context, powerCard, R.drawable.msg_info,
                "AI Catch Me Up Settings",
                (VayuConfig.isAiGeminiMode() ? "Gemini" : "OpenAI-compatible") + " · " + (KeystoreSecretStore.getSecret(CatchMeUpClient.SECRET_API_KEY).isEmpty() ? "Key missing" : "Key stored"),
                () -> showAiConfigDialog(context));
        addActionRow(context, powerCard, R.drawable.msg_data,
                "Offline Chat Analytics",
                "Reply times, ghosting stats & peak hours",
                () -> ChatAnalyticsSheet.show(context, 0L, "All Chats"));
        addToggleRow(context, powerCard, R.drawable.msg_clearcache,
                "Idle Chat Memory Eviction",
                "Evict cached data after " + VayuConfig.getMemoryEvictionMinutes() + " min closed",
                VayuConfig.isMemoryEvictionEnabled(),
                VayuConfig::setMemoryEvictionEnabled);
        contentLayout.addView(powerCard);

        addSectionHeader(context, "APPEARANCE, PLUGINS & UPDATES");
        LinearLayout styleCard = createCard(context);
        if (PluginsController.isPluginEngineSupported()) {
            addActionRow(context, styleCard, R.drawable.msg_plugins,
                    "Plugins",
                    "Manage Python plugins and extensions",
                    () -> presentFragment(new PluginsActivity()));
        }
        addActionRow(context, styleCard, R.drawable.msg_theme,
                "Theme Accent Preset",
                VayuThemes.getAccentLabel(VayuConfig.getThemeAccentPreset()),
                () -> showAccentPicker(context));
        addToggleRow(context, styleCard, R.drawable.msg_send,
                "Send-Message Fly Animation",
                "Native frame-rate bubble transition",
                VayuConfig.isSendFlyAnimationEnabled(),
                VayuConfig::setSendFlyAnimationEnabled);
        addActionRow(context, styleCard, R.drawable.msg_media,
                "Launcher App Icons",
                "Choose between alternate Vayu icons",
                () -> presentFragment(new AppIconsActivity()));
        addToggleRow(context, styleCard, R.drawable.msg_autodelete,
                "Silent Startup Update Check",
                "Check GitHub Releases automatically on launch",
                VayuConfig.isSilentUpdateCheckEnabled(),
                VayuConfig::setSilentUpdateCheckEnabled);
        addActionRow(context, styleCard, R.drawable.msg_download,
                "Check for Updates",
                "Releases: " + VayuConfig.getUpdaterRepoSlug(),
                () -> {
                    if (getParentActivity() != null) {
                        VayuUpdater.checkForUpdates(getParentActivity(), true);
                    }
                });
        addActionRow(context, styleCard, R.drawable.msg_link,
                "Configure Update Repository",
                VayuConfig.getUpdaterRepoSlug(),
                () -> showUpdaterRepoDialog(context));
        contentLayout.addView(styleCard);

        addSectionHeader(context, "ABOUT");
        LinearLayout aboutCard = createCard(context);
        addActionRow(context, aboutCard, R.drawable.msg_info,
                "Vayu — Made with love by Barbarik",
                "Open-source GPLv3 · Zero telemetry",
                () -> Browser.openUrl(getParentActivity(), VayuConfig.WEBSITE_URL));
        addActionRow(context, aboutCard, R.drawable.msg_link,
                "Source Code",
                VayuConfig.GITHUB_REPO_URL,
                () -> Browser.openUrl(getParentActivity(), VayuConfig.GITHUB_REPO_URL));
        if (!VayuConfig.TELEGRAM_CHANNEL_URL.isEmpty()) {
            addActionRow(context, aboutCard, R.drawable.msg_channel,
                    "Official Channel",
                    VayuConfig.TELEGRAM_CHANNEL_URL,
                    () -> Browser.openUrl(getParentActivity(), VayuConfig.TELEGRAM_CHANNEL_URL));
        }
        if (!VayuConfig.SUPPORT_GROUP_URL.isEmpty()) {
            addActionRow(context, aboutCard, R.drawable.msg_groups,
                    "Support Group",
                    VayuConfig.SUPPORT_GROUP_URL,
                    () -> Browser.openUrl(getParentActivity(), VayuConfig.SUPPORT_GROUP_URL));
        }
        contentLayout.addView(aboutCard);
    }

    private void addSectionHeader(Context context, String title) {
        TextView tv = new TextView(context);
        tv.setText(title);
        tv.setTextSize(12);
        tv.setLetterSpacing(0.06f);
        tv.setTextColor(VayuThemes.getActiveAccentColor());
        tv.setPadding(AndroidUtilities.dp(6), AndroidUtilities.dp(18), AndroidUtilities.dp(6), AndroidUtilities.dp(8));
        contentLayout.addView(tv);
    }

    private LinearLayout createCard(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(VayuThemes.SURFACE_DARK);
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setStroke(AndroidUtilities.dp(1), VayuThemes.BORDER_DARK);
        card.setBackground(bg);
        card.setPadding(AndroidUtilities.dp(4), AndroidUtilities.dp(4), AndroidUtilities.dp(4), AndroidUtilities.dp(4));
        return card;
    }

    private void addToggleRow(Context context, LinearLayout parent, int iconRes, String title, String subtitle, boolean initial, java.util.function.Consumer<Boolean> onToggle) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12));

        ImageView icon = new ImageView(context);
        icon.setImageResource(iconRes);
        icon.setColorFilter(Color.parseColor("#94A3B8"));
        row.addView(icon, LayoutHelper.createLinear(22, 22, 0, 0, 14, 0));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(context);
        t.setText(title);
        t.setTextSize(15);
        t.setTextColor(Color.parseColor("#F1F5F9"));
        texts.addView(t);
        TextView s = new TextView(context);
        s.setText(subtitle);
        s.setTextSize(12);
        s.setTextColor(Color.parseColor("#94A3B8"));
        texts.addView(s);
        row.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 0, 0, 8, 0));

        Switch sw = new Switch(context);
        sw.setChecked(initial);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> onToggle.accept(isChecked));
        row.addView(sw);

        row.setOnClickListener(v -> sw.setChecked(!sw.isChecked()));
        parent.addView(row);
    }

    private void addActionRow(Context context, LinearLayout parent, int iconRes, String title, String subtitle, Runnable onClick) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12));

        ImageView icon = new ImageView(context);
        icon.setImageResource(iconRes);
        icon.setColorFilter(VayuThemes.getActiveAccentColor());
        row.addView(icon, LayoutHelper.createLinear(22, 22, 0, 0, 14, 0));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(context);
        t.setText(title);
        t.setTextSize(15);
        t.setTextColor(Color.parseColor("#F1F5F9"));
        texts.addView(t);
        TextView s = new TextView(context);
        s.setText(subtitle);
        s.setTextSize(12);
        s.setTextColor(Color.parseColor("#94A3B8"));
        texts.addView(s);
        row.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

        if (onClick != null) {
            row.setOnClickListener(v -> onClick.run());
        }
        parent.addView(row);
    }

    private String getPanicActionLabel(int action) {
        if (action == VayuConfig.PANIC_ACTION_LOCK) {
            return "Lock Whole App";
        }
        if (action == VayuConfig.PANIC_ACTION_EXIT) {
            return "Instant Exit (Remove from Recents)";
        }
        return "Panic Blur Overlay";
    }

    private void showReadModePicker(Context context) {
        CharSequence[] items = {"Normal", "Read on Reply", "Ghost Reply (Never Read)"};
        new AlertDialog.Builder(context)
                .setTitle("Global Read Receipt Mode")
                .setItems(items, (d, which) -> {
                    VayuConfig.setGlobalReadReceiptMode(which);
                    rebuild(context);
                })
                .show();
    }

    private void showPanicActionPicker(Context context) {
        CharSequence[] items = {"Panic Blur Overlay", "Lock Whole App", "Instant Exit (Remove from Recents)"};
        new AlertDialog.Builder(context)
                .setTitle("Panic Action")
                .setItems(items, (d, which) -> {
                    VayuConfig.setPanicAction(which);
                    rebuild(context);
                })
                .show();
    }

    private void showAccentPicker(Context context) {
        CharSequence[] items = {"Monochrome (Default)", "Teal Dark (#14B8A6)", "Slate Dark (#94A3B8)"};
        new AlertDialog.Builder(context)
                .setTitle("Accent Preset")
                .setItems(items, (d, which) -> {
                    VayuConfig.setThemeAccentPreset(which);
                    rebuild(context);
                })
                .show();
    }

    private void showSensitivityDialog(Context context) {
        CharSequence[] items = {"High (11 m/s²)", "Balanced (15 m/s²)", "Firm (20 m/s²)", "Strong (25 m/s²)"};
        float[] vals = {11f, 15f, 20f, 25f};
        new AlertDialog.Builder(context)
                .setTitle("Shake Sensitivity")
                .setItems(items, (d, which) -> {
                    VayuConfig.setPanicShakeSensitivity(vals[which]);
                    rebuild(context);
                })
                .show();
    }

    private void showPulseWindowDialog(Context context) {
        LinearLayout ll = new LinearLayout(context);
        ll.setOrientation(LinearLayout.VERTICAL);
        int p = AndroidUtilities.dp(20);
        ll.setPadding(p, AndroidUtilities.dp(8), p, 0);

        EditText startEt = new EditText(context);
        startEt.setInputType(InputType.TYPE_CLASS_NUMBER);
        startEt.setHint("Start hour (0-23)");
        startEt.setText(String.valueOf(VayuConfig.getPulseStartHour()));
        ll.addView(startEt);

        EditText endEt = new EditText(context);
        endEt.setInputType(InputType.TYPE_CLASS_NUMBER);
        endEt.setHint("End hour (0-23)");
        endEt.setText(String.valueOf(VayuConfig.getPulseEndHour()));
        ll.addView(endEt);

        EditText intEt = new EditText(context);
        intEt.setInputType(InputType.TYPE_CLASS_NUMBER);
        intEt.setHint("Interval minutes (>=15)");
        intEt.setText(String.valueOf(VayuConfig.getPulseIntervalMinutes()));
        ll.addView(intEt);

        new AlertDialog.Builder(context)
                .setTitle("Pulse Online Window")
                .setView(ll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    try {
                        VayuConfig.setPulseStartHour(Integer.parseInt(startEt.getText().toString().trim()));
                        VayuConfig.setPulseEndHour(Integer.parseInt(endEt.getText().toString().trim()));
                        VayuConfig.setPulseIntervalMinutes(Integer.parseInt(intEt.getText().toString().trim()));
                        LastSeenController.syncSchedule(context);
                        rebuild(context);
                    } catch (Exception e) {
                        Toast.makeText(context, "Invalid numbers", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void showDecoyPinDialog(Context context) {
        EditText et = new EditText(context);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setHint("Enter decoy PIN (min 4 digits)");
        int p = AndroidUtilities.dp(20);
        LinearLayout ll = new LinearLayout(context);
        ll.setPadding(p, AndroidUtilities.dp(8), p, 0);
        ll.addView(et, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        new AlertDialog.Builder(context)
                .setTitle("Set Decoy PIN")
                .setView(ll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    if (ChatLockManager.setDecoyPin(et.getText().toString())) {
                        Toast.makeText(context, "Decoy PIN saved", Toast.LENGTH_SHORT).show();
                        rebuild(context);
                    } else {
                        Toast.makeText(context, "PIN must be at least 4 digits", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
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
                        rebuild(context);
                    } else if (which == 1) {
                        EditText et = new EditText(context);
                        et.setHint("Regex pattern");
                        new AlertDialog.Builder(context)
                                .setTitle("Add Regex Rule")
                                .setView(et)
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton("Add", (d2, w2) -> {
                                    VayuDatabase.getInstance().addRegexFilter(et.getText().toString());
                                    AyuFilter.rebuildCache();
                                    rebuild(context);
                                })
                                .show();
                    } else {
                        VayuDatabase.getInstance().removeRegexFilter(existing.get(which - 2));
                        AyuFilter.rebuildCache();
                        rebuild(context);
                    }
                })
                .show();
    }

    private void showAiConfigDialog(Context context) {
        LinearLayout ll = new LinearLayout(context);
        ll.setOrientation(LinearLayout.VERTICAL);
        int p = AndroidUtilities.dp(20);
        ll.setPadding(p, AndroidUtilities.dp(8), p, 0);

        EditText urlEt = new EditText(context);
        urlEt.setHint("Endpoint URL");
        urlEt.setText(VayuConfig.getAiEndpointUrl());
        ll.addView(urlEt);

        EditText modelEt = new EditText(context);
        modelEt.setHint("Model (e.g. gpt-4o-mini)");
        modelEt.setText(VayuConfig.getAiModel());
        ll.addView(modelEt);

        EditText keyEt = new EditText(context);
        keyEt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyEt.setHint("API Key (stored encrypted)");
        keyEt.setText(KeystoreSecretStore.getSecret(CatchMeUpClient.SECRET_API_KEY));
        ll.addView(keyEt);

        Switch geminiSw = new Switch(context);
        geminiSw.setText("Use Gemini REST format");
        geminiSw.setTextColor(Color.parseColor("#CBD5E1"));
        geminiSw.setChecked(VayuConfig.isAiGeminiMode());
        ll.addView(geminiSw);

        new AlertDialog.Builder(context)
                .setTitle("AI Catch Me Up")
                .setView(ll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    VayuConfig.setAiEndpointUrl(urlEt.getText().toString());
                    VayuConfig.setAiModel(modelEt.getText().toString());
                    VayuConfig.setAiGeminiMode(geminiSw.isChecked());
                    KeystoreSecretStore.putSecret(CatchMeUpClient.SECRET_API_KEY, keyEt.getText().toString().trim());
                    Toast.makeText(context, "AI configuration saved securely", Toast.LENGTH_SHORT).show();
                    rebuild(context);
                })
                .show();
    }

    private void showUpdaterRepoDialog(Context context) {
        EditText et = new EditText(context);
        et.setHint("owner/repo");
        et.setText(VayuConfig.getUpdaterRepoSlug());
        new AlertDialog.Builder(context)
                .setTitle("GitHub Releases Repo")
                .setView(et)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    VayuConfig.setUpdaterRepoSlug(et.getText().toString());
                    rebuild(context);
                })
                .show();
    }
}

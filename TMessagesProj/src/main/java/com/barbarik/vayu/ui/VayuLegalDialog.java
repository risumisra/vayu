package com.barbarik.vayu.ui;

import android.app.Activity;
import android.content.Context;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;

public final class VayuLegalDialog {

    private static final String EXTERAGRAM_REPO_URL = "https://github.com/exteraSquad/exteraGram";

    private VayuLegalDialog() {
    }

    public static void show(Context context) {
        if (context == null) {
            return;
        }
        String message = "Vayu\n"
                + "Copyright (c) 2026 Barbarik\n"
                + "Licensed under GNU GPL v3.0 or later.\n\n"
                + "Open Source Attribution:\n"
                + "- Built on exteraGram for Android (https://github.com/exteraSquad/exteraGram)\n"
                + "- Based on Telegram for Android (GNU GPL v2/v3)\n"
                + "- Subject to repository LICENSE and ADDITIONAL_TERMS.md";
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Legal & Open Source Licenses");
        builder.setMessage(message);
        builder.setPositiveButton("Close", null);
        if (context instanceof Activity) {
            builder.setNeutralButton("GPLv3 License", (d, w) -> Browser.openUrl(context, VayuConfig.LICENSE_URL));
            builder.setNegativeButton("exteraGram", (d, w) -> Browser.openUrl(context, EXTERAGRAM_REPO_URL));
        }
        builder.show();
    }
}

package com.barbarik.vayu.ui;

import android.app.Activity;
import android.content.Context;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;

public final class VayuLegalDialog {

    private VayuLegalDialog() {
    }

    public static void show(Context context) {
        if (context == null) {
            return;
        }
        String message = "Vayu\n"
                + "Copyright (c) 2026 Barbarik\n"
                + "Licensed under GNU GPL v3.0 or later.";
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Legal & Open Source Licenses");
        builder.setMessage(message);
        builder.setPositiveButton("Close", null);
        if (context instanceof Activity) {
            builder.setNeutralButton("GPLv3 License", (d, w) -> Browser.openUrl(context, VayuConfig.LICENSE_URL));
            builder.setNegativeButton("Website", (d, w) -> Browser.openUrl(context, VayuConfig.WEBSITE_URL));
        }
        builder.show();
    }
}

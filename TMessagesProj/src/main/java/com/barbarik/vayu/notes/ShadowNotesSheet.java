package com.barbarik.vayu.notes;

import android.content.Context;
import android.graphics.Color;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.data.VayuDatabase.ShadowNoteRecord;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.List;

public final class ShadowNotesSheet {

    private ShadowNotesSheet() {
    }

    public static void showEditor(Context context, long dialogId, int msgId, String title) {
        String existing = VayuDatabase.getInstance().getShadowNote(dialogId, msgId);

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        layout.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(4));

        TextView desc = new TextView(context);
        desc.setText(msgId == 0 ? "Private local note for this profile. Never synced." : "Private local note attached to this message. Never synced.");
        desc.setTextSize(13);
        desc.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        layout.addView(desc, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        EditText input = new EditText(context);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMinLines(3);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setHint("Write a private shadow note...");
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Color.parseColor("#64748B"));
        if (existing != null) {
            input.setText(existing);
            input.setSelection(existing.length());
        }
        layout.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(title == null ? "Shadow Note" : title);
        builder.setView(layout);
        builder.setPositiveButton("Save", (d, w) -> {
            VayuDatabase.getInstance().upsertShadowNote(dialogId, msgId, input.getText().toString());
            Toast.makeText(context, "Shadow note saved locally", Toast.LENGTH_SHORT).show();
        });
        if (existing != null && !existing.isEmpty()) {
            builder.setNeutralButton("Delete", (d, w) -> {
                VayuDatabase.getInstance().deleteShadowNote(dialogId, msgId);
                Toast.makeText(context, "Shadow note removed", Toast.LENGTH_SHORT).show();
            });
        }
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    public static void showDialogNotesList(Context context, long dialogId) {
        List<ShadowNoteRecord> notes = VayuDatabase.getInstance().getShadowNotesForDialog(dialogId);
        if (notes.isEmpty()) {
            showEditor(context, dialogId, 0, "Add Shadow Note");
            return;
        }
        CharSequence[] items = new CharSequence[notes.size() + 1];
        for (int i = 0; i < notes.size(); i++) {
            ShadowNoteRecord n = notes.get(i);
            String prefix = n.messageId == 0 ? "Profile: " : ("Msg #" + n.messageId + ": ");
            items[i] = prefix + n.noteText;
        }
        items[notes.size()] = "Add new profile note";

        new AlertDialog.Builder(context)
                .setTitle("Shadow Notes")
                .setItems(items, (d, which) -> {
                    if (which == notes.size()) {
                        showEditor(context, dialogId, 0, "Profile Shadow Note");
                    } else {
                        ShadowNoteRecord selected = notes.get(which);
                        showEditor(context, dialogId, selected.messageId, selected.messageId == 0 ? "Profile Shadow Note" : "Message Note");
                    }
                })
                .show();
    }
}

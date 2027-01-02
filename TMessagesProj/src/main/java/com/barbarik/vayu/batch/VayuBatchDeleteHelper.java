package com.barbarik.vayu.batch;

import android.app.Activity;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

public final class VayuBatchDeleteHelper {

    private static final int SEARCH_PAGE_SIZE = 100;
    private static final int DELETE_BATCH_SIZE = 100;
    private static final long BATCH_DELAY_MS = 400L;

    private VayuBatchDeleteHelper() {
    }

    public static boolean canOfferDeleteAllMyMessages(int account, long dialogId) {
        if (!DialogObject.isChatDialog(dialogId)) {
            return false;
        }
        long chatId = -dialogId;
        TLRPC.Chat chat = MessagesController.getInstance(account).getChat(chatId);
        if (chat == null || chat.left || chat.kicked) {
            return false;
        }
        if (chat.broadcast) {
            return chat.creator || (chat.admin_rights != null && chat.admin_rights.delete_messages);
        }
        return true;
    }

    public static void promptAndDeleteAllMyMessages(Activity activity, int account, long dialogId, int topicId) {
        if (activity == null || activity.isFinishing() || !canOfferDeleteAllMyMessages(account, dialogId)) {
            return;
        }
        String scope = topicId > 0 ? "only this topic" : "this entire group";
        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle("Delete All My Messages")
                .setMessage("This will permanently delete your sent messages in " + scope + " for everyone. Continue?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete All", (d, w) -> startDeletion(activity, account, dialogId, topicId));
        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private static void startDeletion(Activity activity, int account, long dialogId, int topicId) {
        AtomicBoolean cancelled = new AtomicBoolean(false);
        AlertDialog progress = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
        progress.setTitle("Deleting Messages");
        progress.setMessage("Scanning your messages...");
        progress.setCanCancel(true);
        progress.setNegativeButton("Cancel", (d, w) -> cancelled.set(true));
        progress.setOnCancelListener(d -> cancelled.set(true));
        progress.show();

        ArrayList<Integer> collectedIds = new ArrayList<>();
        fetchNextPage(activity, account, dialogId, topicId, 0, collectedIds, cancelled, progress);
    }

    private static void fetchNextPage(
            Activity activity,
            int account,
            long dialogId,
            int topicId,
            int offsetId,
            ArrayList<Integer> collectedIds,
            AtomicBoolean cancelled,
            AlertDialog progress
    ) {
        if (cancelled.get() || activity.isFinishing() || activity.isDestroyed()) {
            dismissSafe(progress);
            return;
        }
        MessagesController mc = MessagesController.getInstance(account);
        TLRPC.InputPeer peer = mc.getInputPeer(dialogId);
        TLRPC.TL_inputPeerSelf selfPeer = new TLRPC.TL_inputPeerSelf();
        TLRPC.TL_messages_search req = new TLRPC.TL_messages_search();
        req.peer = peer;
        req.q = "";
        req.filter = new TLRPC.TL_inputMessagesFilterEmpty();
        req.from_id = selfPeer;
        req.flags |= 1;
        req.offset_id = offsetId;
        req.limit = SEARCH_PAGE_SIZE;
        if (topicId > 0) {
            req.top_msg_id = topicId;
            req.flags |= 2;
        }
        ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> {
            if (cancelled.get() || activity.isFinishing() || activity.isDestroyed()) {
                AndroidUtilities.runOnUIThread(() -> dismissSafe(progress));
                return;
            }
            if (error != null) {
                if (error.code == 420 && error.text != null && error.text.startsWith("FLOOD_WAIT_")) {
                    long waitMs = parseFloodWaitMs(error.text);
                    AndroidUtilities.runOnUIThread(() ->
                            progress.setMessage("Rate limited. Resuming shortly..."));
                    AndroidUtilities.runOnUIThread(() ->
                            fetchNextPage(activity, account, dialogId, topicId, offsetId, collectedIds, cancelled, progress), waitMs);
                    return;
                }
                AndroidUtilities.runOnUIThread(() -> {
                    dismissSafe(progress);
                    Toast.makeText(activity, "Scan failed: " + error.text, Toast.LENGTH_SHORT).show();
                });
                return;
            }
            if (!(response instanceof TLRPC.messages_Messages)) {
                beginDeleteBatches(activity, account, dialogId, collectedIds, cancelled, progress);
                return;
            }
            TLRPC.messages_Messages res = (TLRPC.messages_Messages) response;
            long selfId = UserConfig.getInstance(account).getClientUserId();
            int nextOffset = offsetId;
            int added = 0;
            for (int i = 0; i < res.messages.size(); i++) {
                TLRPC.Message msg = res.messages.get(i);
                if (msg == null || msg.id <= 0) {
                    continue;
                }
                if (nextOffset == 0 || msg.id < nextOffset) {
                    nextOffset = msg.id;
                }
                boolean mine = msg.out || (msg.from_id != null && msg.from_id.user_id == selfId);
                if (mine && !collectedIds.contains(msg.id)) {
                    collectedIds.add(msg.id);
                    added++;
                }
            }
            int foundCount = collectedIds.size();
            AndroidUtilities.runOnUIThread(() ->
                    progress.setMessage("Found " + foundCount + " messages..."));
            if (res.messages.size() < SEARCH_PAGE_SIZE || nextOffset == offsetId || added == 0 && res.messages.isEmpty()) {
                AndroidUtilities.runOnUIThread(() ->
                        beginDeleteBatches(activity, account, dialogId, collectedIds, cancelled, progress));
                return;
            }
            int finalNextOffset = nextOffset;
            AndroidUtilities.runOnUIThread(() ->
                    fetchNextPage(activity, account, dialogId, topicId, finalNextOffset, collectedIds, cancelled, progress), 250L);
        });
    }

    private static void beginDeleteBatches(
            Activity activity,
            int account,
            long dialogId,
            ArrayList<Integer> ids,
            AtomicBoolean cancelled,
            AlertDialog progress
    ) {
        if (cancelled.get() || activity.isFinishing() || activity.isDestroyed()) {
            dismissSafe(progress);
            return;
        }
        if (ids.isEmpty()) {
            dismissSafe(progress);
            Toast.makeText(activity, "No messages found to delete", Toast.LENGTH_SHORT).show();
            return;
        }
        int total = ids.size();
        progress.setMessage("Deleting messages: 0 / " + total);
        deleteNextBatch(activity, account, dialogId, ids, 0, 0, cancelled, progress);
    }

    private static void deleteNextBatch(
            Activity activity,
            int account,
            long dialogId,
            ArrayList<Integer> ids,
            int index,
            int deletedSoFar,
            AtomicBoolean cancelled,
            AlertDialog progress
    ) {
        int total = ids.size();
        if (cancelled.get() || activity.isFinishing() || activity.isDestroyed()) {
            dismissSafe(progress);
            Toast.makeText(activity, "Deleted " + deletedSoFar + " messages", Toast.LENGTH_SHORT).show();
            return;
        }
        if (index >= total) {
            dismissSafe(progress);
            MessagesStorage.getInstance(account).markMessagesAsDeleted(dialogId, ids, false, false, 0, 0);
            Toast.makeText(activity, "Deleted " + deletedSoFar + " messages", Toast.LENGTH_SHORT).show();
            return;
        }
        int end = Math.min(total, index + DELETE_BATCH_SIZE);
        ArrayList<Integer> batch = new ArrayList<>(ids.subList(index, end));
        MessagesController mc = MessagesController.getInstance(account);
        TLRPC.Chat chat = mc.getChat(-dialogId);
        boolean isChannel = chat != null && (chat.megagroup || chat.broadcast || chat.id > 0 && chat.access_hash != 0);
        if (isChannel) {
            TLRPC.TL_channels_deleteMessages req = new TLRPC.TL_channels_deleteMessages();
            req.channel = mc.getInputChannel(-dialogId);
            req.id = batch;
            ConnectionsManager.getInstance(account).sendRequest(req, (response, error) ->
                    handleBatchResult(activity, account, dialogId, ids, index, end, deletedSoFar, batch, error, cancelled, progress));
        } else {
            TLRPC.TL_messages_deleteMessages req = new TLRPC.TL_messages_deleteMessages();
            req.revoke = true;
            req.id = batch;
            ConnectionsManager.getInstance(account).sendRequest(req, (response, error) ->
                    handleBatchResult(activity, account, dialogId, ids, index, end, deletedSoFar, batch, error, cancelled, progress));
        }
    }

    private static void handleBatchResult(
            Activity activity,
            int account,
            long dialogId,
            ArrayList<Integer> ids,
            int index,
            int end,
            int deletedSoFar,
            ArrayList<Integer> batch,
            TLRPC.TL_error error,
            AtomicBoolean cancelled,
            AlertDialog progress
    ) {
        if (error != null && error.code == 420 && error.text != null && error.text.startsWith("FLOOD_WAIT_")) {
            long waitMs = parseFloodWaitMs(error.text);
            AndroidUtilities.runOnUIThread(() -> {
                progress.setMessage("Rate limited. Deleting messages: " + deletedSoFar + " / " + ids.size());
                AndroidUtilities.runOnUIThread(() ->
                        deleteNextBatch(activity, account, dialogId, ids, index, deletedSoFar, cancelled, progress), waitMs);
            });
            return;
        }
        int nextDeleted = error == null ? (deletedSoFar + batch.size()) : deletedSoFar;
        if (error == null) {
            MessagesStorage.getInstance(account).markMessagesAsDeleted(dialogId, batch, false, false, 0, 0);
        }
        AndroidUtilities.runOnUIThread(() -> {
            progress.setMessage("Deleting messages: " + nextDeleted + " / " + ids.size());
            AndroidUtilities.runOnUIThread(() ->
                    deleteNextBatch(activity, account, dialogId, ids, end, nextDeleted, cancelled, progress), BATCH_DELAY_MS);
        });
    }

    private static long parseFloodWaitMs(String text) {
        try {
            int sec = Integer.parseInt(text.replaceAll("[^0-9]", ""));
            return Math.max(1000L, Math.min(60_000L, (sec + 1L) * 1000L));
        } catch (Exception e) {
            return 3000L;
        }
    }

    private static void dismissSafe(AlertDialog dialog) {
        try {
            if (dialog != null && dialog.isShowing()) {
                dialog.dismiss();
            }
        } catch (Throwable ignored) {
        }
    }
}

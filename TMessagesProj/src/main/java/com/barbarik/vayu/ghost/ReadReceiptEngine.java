package com.barbarik.vayu.ghost;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.support.LongSparseIntArray;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stories;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ReadReceiptEngine {

    private static final class PendingRead {
        final long dialogId;
        final int maxId;
        final TLObject request;

        PendingRead(long dialogId, int maxId, TLObject request) {
            this.dialogId = dialogId;
            this.maxId = maxId;
            this.request = request;
        }
    }

    private static final Map<String, PendingRead> pendingReads = new ConcurrentHashMap<>();
    private static final AtomicBoolean bypassOnce = new AtomicBoolean(false);

    private ReadReceiptEngine() {
    }

    private static String key(int account, long dialogId) {
        return account + ":" + dialogId;
    }

    public static long extractDialogId(TLObject request) {
        if (request instanceof TLRPC.TL_messages_readHistory) {
            return peerToDialogId(((TLRPC.TL_messages_readHistory) request).peer);
        }
        if (request instanceof TLRPC.TL_channels_readHistory) {
            TLRPC.InputChannel ch = ((TLRPC.TL_channels_readHistory) request).channel;
            return ch != null ? -ch.channel_id : 0L;
        }
        if (request instanceof TLRPC.TL_messages_readDiscussion) {
            return peerToDialogId(((TLRPC.TL_messages_readDiscussion) request).peer);
        }
        if (request instanceof TLRPC.TL_messages_readEncryptedHistory) {
            TLRPC.TL_messages_readEncryptedHistory req = (TLRPC.TL_messages_readEncryptedHistory) request;
            return req.peer != null ? ((long) req.peer.chat_id) << 32 : 0L;
        }
        return 0L;
    }

    private static int extractMaxId(TLObject request) {
        if (request instanceof TLRPC.TL_messages_readHistory) {
            return ((TLRPC.TL_messages_readHistory) request).max_id;
        }
        if (request instanceof TLRPC.TL_channels_readHistory) {
            return ((TLRPC.TL_channels_readHistory) request).max_id;
        }
        if (request instanceof TLRPC.TL_messages_readDiscussion) {
            return ((TLRPC.TL_messages_readDiscussion) request).read_max_id;
        }
        if (request instanceof TLRPC.TL_messages_readEncryptedHistory) {
            return ((TLRPC.TL_messages_readEncryptedHistory) request).max_date;
        }
        return 0;
    }

    private static long peerToDialogId(TLRPC.InputPeer peer) {
        if (peer == null) {
            return 0L;
        }
        if (peer.chat_id != 0) {
            return -peer.chat_id;
        }
        if (peer.channel_id != 0) {
            return -peer.channel_id;
        }
        return peer.user_id;
    }

    public static boolean isReadRequest(TLObject request) {
        return request instanceof TLRPC.TL_messages_readHistory
                || request instanceof TLRPC.TL_channels_readHistory
                || request instanceof TLRPC.TL_messages_readDiscussion
                || request instanceof TLRPC.TL_messages_readEncryptedHistory
                || request instanceof TLRPC.TL_messages_readMessageContents
                || request instanceof TLRPC.TL_channels_readMessageContents;
    }

    public static boolean shouldInterceptRequest(int account, TLObject request) {
        if (request == null) {
            return false;
        }

        if (LastSeenController.shouldBlockStatusRequest(request)) {
            return true;
        }

        if (VayuConfig.isHideTypingEnabled() &&
                (request instanceof TLRPC.TL_messages_setTyping
                        || request instanceof TLRPC.TL_messages_setEncryptedTyping)) {
            return true;
        }

        if (VayuConfig.isHideStoryViewsEnabled() && request instanceof TL_stories.TL_stories_readStories) {
            return true;
        }

        if (request instanceof TLRPC.TL_messages_sendMessage) {
            long outDialogId = peerToDialogId(((TLRPC.TL_messages_sendMessage) request).peer);
            if (outDialogId != 0L) {
                onOutgoingMessageSent(account, outDialogId);
            }
            return false;
        }
        if (request instanceof TLRPC.TL_messages_sendMedia) {
            long outDialogId = peerToDialogId(((TLRPC.TL_messages_sendMedia) request).peer);
            if (outDialogId != 0L) {
                onOutgoingMessageSent(account, outDialogId);
            }
            return false;
        }
        if (request instanceof TLRPC.TL_messages_sendMultiMedia) {
            long outDialogId = peerToDialogId(((TLRPC.TL_messages_sendMultiMedia) request).peer);
            if (outDialogId != 0L) {
                onOutgoingMessageSent(account, outDialogId);
            }
            return false;
        }

        if (!isReadRequest(request)) {
            return false;
        }

        if (bypassOnce.compareAndSet(true, false)) {
            return false;
        }

        long dialogId = extractDialogId(request);
        int mode = dialogId != 0L
                ? VayuConfig.getDialogReadReceiptMode(dialogId)
                : VayuConfig.getGlobalReadReceiptMode();

        if (mode == VayuConfig.READ_MODE_NORMAL) {
            return false;
        }

        if (dialogId != 0L) {
            int maxId = extractMaxId(request);
            PendingRead existing = pendingReads.get(key(account, dialogId));
            if (existing == null || maxId >= existing.maxId) {
                pendingReads.put(key(account, dialogId), new PendingRead(dialogId, maxId, request));
            }
            markReadLocally(account, dialogId, maxId);
        }
        return true;
    }

    public static boolean hasPendingRead(int account, long dialogId) {
        return pendingReads.containsKey(key(account, dialogId));
    }

    public static void onOutgoingMessageSent(int account, long dialogId) {
        if (dialogId != 0L) {
            try {
                com.barbarik.vayu.data.VayuDatabase.getInstance().recordMessageEvent(
                        dialogId, (int) (System.currentTimeMillis() / 1000L), true, System.currentTimeMillis());
            } catch (Throwable ignored) {
            }
        }
        int mode = VayuConfig.getDialogReadReceiptMode(dialogId);
        if (mode == VayuConfig.READ_MODE_ON_REPLY) {
            sendManualReadReceipt(account, dialogId);
        }
        LastSeenController.onOutgoingMessageSent(account);
    }

    public static void sendManualReadReceipt(int account, long dialogId) {
        PendingRead pending = pendingReads.remove(key(account, dialogId));
        if (pending == null || pending.request == null) {
            return;
        }
        bypassOnce.set(true);
        ConnectionsManager.getInstance(account).sendRequest(pending.request, (response, error) -> {
            if (error == null && response instanceof TLRPC.TL_messages_affectedMessages) {
                TLRPC.TL_messages_affectedMessages res = (TLRPC.TL_messages_affectedMessages) response;
                MessagesController.getInstance(account).processNewDifferenceParams(-1, res.pts, -1, res.pts_count);
            }
        });
    }

    public static void markReadLocally(int account, long dialogId, int untilId) {
        if (untilId <= 0) {
            return;
        }
        try {
            MessagesController controller = MessagesController.getInstance(account);
            MessagesStorage storage = MessagesStorage.getInstance(account);
            LongSparseIntArray inbox = new LongSparseIntArray();
            LongSparseIntArray unread = new LongSparseIntArray();
            inbox.put(dialogId, untilId);
            unread.put(dialogId, 0);
            controller.dialogs_read_inbox_max.put(dialogId, untilId);
            storage.updateDialogsWithReadMessages(inbox, null, null, unread, true);
            storage.markMessagesAsRead(inbox, null, null, true);
        } catch (Throwable ignored) {
        }
    }

    public static String getModeLabel(int mode) {
        if (mode == VayuConfig.READ_MODE_ON_REPLY) {
            return "Read on Reply";
        }
        if (mode == VayuConfig.READ_MODE_GHOST_REPLY) {
            return "Ghost Reply (Never Read)";
        }
        return "Normal";
    }
}

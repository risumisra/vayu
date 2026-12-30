package com.barbarik.vayu.ayu;

import android.text.TextUtils;
import android.util.SparseArray;

import androidx.collection.LongSparseArray;

import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.data.VayuDatabase.SavedMessageRecord;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AyuHistoryHook {

    private static final Set<String> deletedKeys = Collections.synchronizedSet(new HashSet<>());

    private AyuHistoryHook() {
    }

    private static String msgKey(long dialogId, int msgId) {
        return dialogId + ":" + msgId;
    }

    public static boolean isMessageDeleted(long dialogId, int msgId) {
        return deletedKeys.contains(msgKey(dialogId, msgId));
    }

    public static boolean hasEditedRevisions(int account, long dialogId, int msgId) {
        long userId = UserConfig.getInstance(account).clientUserId;
        return VayuDatabase.getInstance().hasEditedRevisions(userId, dialogId, msgId);
    }

    public static String getBadgeSuffix(int account, MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return null;
        }
        long dialogId = messageObject.getDialogId();
        int msgId = messageObject.getId();
        if (isMessageDeleted(dialogId, msgId)) {
            return VayuConfig.getDeletedBadgeLabel();
        }
        if (messageObject.messageOwner.edit_date > 0 || hasEditedRevisions(account, dialogId, msgId)) {
            return VayuConfig.getEditedBadgeLabel();
        }
        return null;
    }

    public static void doHook(
            int currentAccount,
            ArrayList<MessageObject> messArr,
            SparseArray<MessageObject>[] messagesDict,
            int startId,
            int endId,
            long dialogId,
            int limit,
            long topicId,
            boolean isSecretChat
    ) {
        if (!VayuConfig.isSaveDeletedMessagesEnabled() || messArr == null || messArr.size() <= 1) {
            return;
        }
        long userId = UserConfig.getInstance(currentAccount).clientUserId;
        VayuDatabase db = VayuDatabase.getInstance();
        List<SavedMessageRecord> saved = db.getDeletedMessages(userId, dialogId, topicId, startId, endId, limit);
        if (saved.isEmpty()) {
            return;
        }

        LongSparseArray<TLRPC.Message> injected = new LongSparseArray<>();
        ArrayList<Long> groupedIds = new ArrayList<>();
        ArrayList<Integer> replyIds = new ArrayList<>();
        ArrayList<Long> usersToLoad = new ArrayList<>();
        ArrayList<Long> chatsToLoad = new ArrayList<>();

        for (SavedMessageRecord rec : saved) {
            if (rec == null || (TextUtils.isEmpty(rec.text) && TextUtils.isEmpty(rec.mediaPath) && rec.documentSerialized == null)) {
                continue;
            }
            if (messagesDict != null && messagesDict.length > 0 && messagesDict[0] != null && messagesDict[0].get(rec.messageId) != null) {
                continue;
            }
            try {
                TLRPC.TL_message msg = new TLRPC.TL_message();
                AyuMessageUtils.mapToTelegramMessage(rec, msg, currentAccount);
                if (msg.peer_id == null) {
                    continue;
                }
                deletedKeys.add(msgKey(dialogId, msg.id));
                injected.put(msg.id, msg);
                if (msg.grouped_id != 0 && !groupedIds.contains(msg.grouped_id)) {
                    groupedIds.add(msg.grouped_id);
                }
                if (msg.reply_to != null && !replyIds.contains(msg.reply_to.reply_to_msg_id)) {
                    replyIds.add(msg.reply_to.reply_to_msg_id);
                }
                MessagesStorage.addUsersAndChatsFromMessage(msg, usersToLoad, chatsToLoad, null);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }

        for (Long gid : groupedIds) {
            for (SavedMessageRecord rec : db.getDeletedMessagesGrouped(userId, dialogId, gid)) {
                if (rec == null || injected.containsKey(rec.messageId)) {
                    continue;
                }
                try {
                    TLRPC.TL_message msg = new TLRPC.TL_message();
                    AyuMessageUtils.mapToTelegramMessage(rec, msg, currentAccount);
                    if (msg.peer_id == null) {
                        continue;
                    }
                    deletedKeys.add(msgKey(dialogId, msg.id));
                    injected.put(msg.id, msg);
                    MessagesStorage.addUsersAndChatsFromMessage(msg, usersToLoad, chatsToLoad, null);
                } catch (Throwable e) {
                    FileLog.e(e);
                }
            }
        }

        for (Integer rid : replyIds) {
            if (rid == null || injected.containsKey(rid)) {
                continue;
            }
            SavedMessageRecord rec = db.getDeletedMessage(userId, dialogId, rid);
            if (rec == null) {
                continue;
            }
            try {
                TLRPC.TL_message msg = new TLRPC.TL_message();
                AyuMessageUtils.mapToTelegramMessage(rec, msg, currentAccount);
                if (msg.peer_id == null) {
                    continue;
                }
                deletedKeys.add(msgKey(dialogId, msg.id));
                injected.put(msg.id, msg);
                MessagesStorage.addUsersAndChatsFromMessage(msg, usersToLoad, chatsToLoad, null);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }

        if (injected.size() == 0) {
            return;
        }

        MessagesStorage storage = MessagesStorage.getInstance(currentAccount);
        ArrayList<TLRPC.User> users = new ArrayList<>();
        ArrayList<TLRPC.Chat> chats = new ArrayList<>();
        try {
            if (!usersToLoad.isEmpty()) {
                storage.getUsersInternal(usersToLoad, users);
            }
            if (!chatsToLoad.isEmpty()) {
                storage.getChatsInternal(TextUtils.join(",", chatsToLoad), chats);
            }
        } catch (Exception e) {
            FileLog.e(e);
        }

        LongSparseArray<TLRPC.User> userMap = new LongSparseArray<>();
        LongSparseArray<TLRPC.Chat> chatMap = new LongSparseArray<>();
        for (TLRPC.User u : users) {
            userMap.put(u.id, u);
        }
        for (TLRPC.Chat c : chats) {
            chatMap.put(c.id, c);
        }

        for (int i = 0; i < injected.size(); i++) {
            try {
                TLRPC.Message msg = injected.valueAt(i);
                if (msg == null || msg.peer_id == null) {
                    continue;
                }
                MessageObject mo = new MessageObject(currentAccount, msg, userMap, chatMap, false, true);
                messArr.add(mo);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }

        try {
            Collections.sort(messArr, (a, b) -> {
                if (a == null && b == null) {
                    return 0;
                }
                if (a == null) {
                    return 1;
                }
                if (b == null) {
                    return -1;
                }
                int cmp = compareMessages(a, b);
                return isSecretChat ? -cmp : cmp;
            });
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    private static int compareMessages(MessageObject a, MessageObject b) {
        int idA = a.getId();
        int idB = b.getId();
        int dateA = a.messageOwner != null ? a.messageOwner.date : 0;
        int dateB = b.messageOwner != null ? b.messageOwner.date : 0;
        if (idA > 0 && idB > 0) {
            return Integer.compare(idB, idA);
        }
        if (idA >= 0 || idB >= 0) {
            return Integer.compare(dateB, dateA);
        }
        return Integer.compare(idA, idB);
    }
}

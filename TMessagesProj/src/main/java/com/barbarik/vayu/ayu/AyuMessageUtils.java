package com.barbarik.vayu.ayu;

import android.graphics.BitmapFactory;
import android.os.Environment;
import android.text.TextUtils;

import com.barbarik.vayu.config.VayuConfig;
import com.barbarik.vayu.data.VayuDatabase;
import com.barbarik.vayu.data.VayuDatabase.SavedMessageRecord;
import com.barbarik.vayu.data.VayuDatabase.SavedReactionRecord;

import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.secretmedia.EncryptedFileInputStream;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class AyuMessageUtils {

    private static final String ATTACHMENTS_FOLDER = "vayu_saved_media";

    private AyuMessageUtils() {
    }

    public static File getAttachmentsDirectory() {
        File dir = new File(org.telegram.messenger.ApplicationLoader.applicationContext.getFilesDir(), ATTACHMENTS_FOLDER);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static byte[] serializeSingle(TLObject object) {
        if (object == null) {
            return null;
        }
        NativeByteBuffer buffer = null;
        try {
            int size = object.getObjectSize();
            buffer = new NativeByteBuffer(size);
            object.serializeToStream(buffer);
            buffer.buffer.flip();
            byte[] out = new byte[buffer.buffer.remaining()];
            buffer.buffer.get(out);
            return out;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        } finally {
            if (buffer != null) {
                buffer.reuse();
            }
        }
    }

    public static <T extends TLObject> byte[] serializeMultiple(List<T> items) {
        if (items == null || items.isEmpty()) {
            return new byte[0];
        }
        NativeByteBuffer buffer = null;
        try {
            int totalSize = 0;
            for (T item : items) {
                if (item != null) {
                    totalSize += item.getObjectSize();
                }
            }
            if (totalSize <= 0) {
                return new byte[0];
            }
            buffer = new NativeByteBuffer(totalSize);
            for (T item : items) {
                if (item != null) {
                    item.serializeToStream(buffer);
                }
            }
            buffer.buffer.flip();
            byte[] out = new byte[buffer.buffer.remaining()];
            buffer.buffer.get(out);
            return out;
        } catch (Exception e) {
            FileLog.e(e);
            return new byte[0];
        } finally {
            if (buffer != null) {
                buffer.reuse();
            }
        }
    }

    public static <T extends TLObject> ArrayList<T> deserializeMultiple(byte[] data, Function<NativeByteBuffer, T> decoder) {
        ArrayList<T> out = new ArrayList<>();
        if (data == null || data.length == 0) {
            return out;
        }
        NativeByteBuffer buffer = null;
        try {
            buffer = new NativeByteBuffer(data.length);
            buffer.put(ByteBuffer.wrap(data));
            buffer.rewind();
            while (buffer.buffer.position() < buffer.buffer.limit()) {
                T item = decoder.apply(buffer);
                if (item != null) {
                    out.add(item);
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            if (buffer != null) {
                buffer.reuse();
            }
        }
        return out;
    }

    public static SavedMessageRecord fromTelegramMessage(long userId, long dialogId, long topicId, TLRPC.Message message, int catchTimeSeconds) {
        SavedMessageRecord r = new SavedMessageRecord();
        r.userId = userId;
        r.dialogId = dialogId;
        r.topicId = topicId;
        r.groupedId = message.grouped_id;
        r.peerId = MessageObject.getPeerId(message.peer_id);
        r.fromId = MessageObject.getPeerId(message.from_id);
        r.messageId = message.id;
        r.date = message.date;
        r.editDate = message.edit_date;
        r.flags = message.flags;
        r.views = message.views;
        r.entityCreateDate = catchTimeSeconds;
        r.text = message.message;
        if (VayuConfig.isSaveFormattingEnabled() && message.entities != null) {
            r.textEntities = serializeMultiple(message.entities);
        }
        if (message.fwd_from != null) {
            r.fwdFlags = message.fwd_from.flags;
            r.fwdFromId = MessageObject.getPeerId(message.fwd_from.from_id);
            r.fwdName = message.fwd_from.from_name;
            r.fwdDate = message.fwd_from.date;
            r.fwdPostAuthor = message.fwd_from.post_author;
        }
        if (message.reply_to != null) {
            r.replyFlags = message.reply_to.flags;
            r.replyMessageId = message.reply_to.reply_to_msg_id;
            r.replyPeerId = MessageObject.getPeerId(message.reply_to.reply_to_peer_id);
            r.replyTopId = message.reply_to.reply_to_top_id;
            r.replyForumTopic = message.reply_to.forum_topic;
        }
        if (message.reactions != null && message.reactions.results != null) {
            for (TLRPC.ReactionCount rc : message.reactions.results) {
                if (rc == null || rc.reaction == null || rc.reaction instanceof TLRPC.TL_reactionEmpty) {
                    continue;
                }
                SavedReactionRecord sr = new SavedReactionRecord();
                sr.count = rc.count;
                sr.selfSelected = rc.chosen;
                if (rc.reaction instanceof TLRPC.TL_reactionEmoji) {
                    sr.emoticon = ((TLRPC.TL_reactionEmoji) rc.reaction).emoticon;
                    sr.isCustom = false;
                } else if (rc.reaction instanceof TLRPC.TL_reactionCustomEmoji) {
                    sr.documentId = ((TLRPC.TL_reactionCustomEmoji) rc.reaction).document_id;
                    sr.isCustom = true;
                } else {
                    continue;
                }
                r.reactions.add(sr);
            }
        }
        return r;
    }

    public static void captureMedia(int account, TLRPC.Message message, SavedMessageRecord record) {
        if (!VayuConfig.isSaveMediaEnabled() || message == null || message.media == null) {
            return;
        }
        boolean isTtl = message.ttl > 0 || message.media.ttl_seconds > 0;
        if (isTtl && !VayuConfig.isSaveTtlMediaEnabled()) {
            return;
        }
        if (message.media instanceof TLRPC.TL_messageMediaPhoto && message.media.photo != null) {
            record.documentType = 1;
            File saved = copyMediaFile(account, message, message.media.photo);
            if (saved != null) {
                record.mediaPath = saved.getAbsolutePath();
            }
        } else if (message.media instanceof TLRPC.TL_messageMediaDocument && message.media.document != null) {
            if (MessageObject.isStickerMessage(message) || "application/x-tgsticker".equals(message.media.document.mime_type)) {
                record.documentType = 2;
                record.mimeType = message.media.document.mime_type;
                record.documentSerialized = serializeSingle(message.media);
            } else {
                record.documentType = 3;
                record.mimeType = message.media.document.mime_type;
                record.documentAttributesSerialized = serializeMultiple(message.media.document.attributes);
                record.thumbsSerialized = serializeMultiple(message.media.document.thumbs);
                File saved = copyMediaFile(account, message, message.media.document);
                if (saved != null) {
                    record.mediaPath = saved.getAbsolutePath();
                }
            }
        }
    }

    public static File copyMediaFile(int account, TLRPC.Message message, TLObject attach) {
        try {
            File src = FileLoader.getInstance(account).getPathToMessage(message);
            if (src == null || !src.exists()) {
                src = FileLoader.getInstance(account).getPathToAttach(attach);
            }
            String name = src != null ? src.getName() : ("vayu_" + message.id + "_" + System.currentTimeMillis());
            File dst = new File(getAttachmentsDirectory(), "vayu_" + message.id + "_" + name);
            if (src != null && src.exists()) {
                copyStream(src, dst);
                return dst;
            }
            File cacheDir = FileLoader.getDirectory(4);
            File encFile = new File(cacheDir, name + ".enc");
            File keyFile = new File(FileLoader.getInternalCacheDir(), encFile.getName() + ".key");
            if (encFile.exists() && keyFile.exists()) {
                try (EncryptedFileInputStream in = new EncryptedFileInputStream(encFile, keyFile);
                     FileOutputStream out = new FileOutputStream(dst)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = in.read(buf)) != -1) {
                        out.write(buf, 0, len);
                    }
                    return dst;
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return null;
    }

    private static void copyStream(File src, File dst) throws Exception {
        try (FileInputStream in = new FileInputStream(src);
             FileOutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) != -1) {
                out.write(buf, 0, len);
            }
        }
    }

    public static void mapToTelegramMessage(SavedMessageRecord r, TLRPC.Message msg, int account) {
        MessagesController mc = MessagesController.getInstance(account);
        msg.dialog_id = r.dialogId;
        msg.grouped_id = r.groupedId;
        long safePeerId = r.peerId != 0 ? r.peerId : r.dialogId;
        msg.peer_id = safePeerId != 0 ? mc.getPeer(safePeerId) : new TLRPC.TL_peerUser();
        if (r.fromId != 0) {
            msg.from_id = mc.getPeer(r.fromId);
        } else if (r.dialogId > 0) {
            msg.from_id = mc.getPeer(r.dialogId);
        }
        msg.id = r.messageId;
        msg.realId = r.messageId;
        msg.date = r.date;
        msg.flags = r.flags;
        msg.edit_date = r.editDate;
        msg.views = r.views;
        msg.out = (r.flags & 2) != 0;
        msg.unread = (r.flags & 1) != 0;
        msg.mentioned = (r.flags & 16) != 0;
        msg.media_unread = (r.flags & 32) != 0;
        msg.post = (r.flags & 16384) != 0;
        msg.pinned = (r.flags & 16777216) != 0;
        msg.noforwards = false;
        msg.message = r.text == null ? "" : r.text;
        msg.entities = deserializeMultiple(r.textEntities,
                buf -> TLRPC.MessageEntity.TLdeserialize(buf, buf.readInt32(false), false));
        if (msg.entities != null && !msg.entities.isEmpty()) {
            int maxLen = msg.message.length();
            ArrayList<TLRPC.MessageEntity> safeEntities = new ArrayList<>();
            for (int i = 0; i < msg.entities.size(); i++) {
                TLRPC.MessageEntity e = msg.entities.get(i);
                if (e == null || e.offset < 0 || e.length <= 0 || e.offset >= maxLen) {
                    continue;
                }
                if (e.offset + e.length > maxLen) {
                    e.length = maxLen - e.offset;
                }
                if (e.length > 0) {
                    safeEntities.add(e);
                }
            }
            msg.entities = safeEntities;
        }
        if ((r.flags & 4) != 0) {
            TLRPC.TL_messageFwdHeader fwd = new TLRPC.TL_messageFwdHeader();
            fwd.flags = r.fwdFlags;
            fwd.from_id = mc.getPeer(r.fwdFromId);
            fwd.from_name = r.fwdName;
            fwd.date = r.fwdDate;
            fwd.post_author = r.fwdPostAuthor;
            msg.fwd_from = fwd;
        }
        if ((r.flags & 8) != 0 && r.replyMessageId != 0) {
            TLRPC.TL_messageReplyHeader reply = new TLRPC.TL_messageReplyHeader();
            reply.flags = r.replyFlags;
            reply.reply_to_msg_id = r.replyMessageId;
            if (r.replyPeerId != 0) {
                reply.reply_to_peer_id = mc.getPeer(r.replyPeerId);
            }
            reply.reply_to_top_id = r.replyTopId;
            reply.forum_topic = r.replyForumTopic;
            msg.reply_to = reply;
        }
        try {
            mapMediaBack(r, msg);
        } catch (Throwable e) {
            FileLog.e(e);
        }
        if (r.reactions != null && !r.reactions.isEmpty()) {
            TLRPC.TL_messageReactions mr = new TLRPC.TL_messageReactions();
            int order = 0;
            for (SavedReactionRecord sr : r.reactions) {
                TLRPC.TL_reactionCount rc = new TLRPC.TL_reactionCount();
                rc.count = sr.count;
                rc.chosen = sr.selfSelected;
                rc.chosen_order = ++order;
                if (sr.isCustom) {
                    TLRPC.TL_reactionCustomEmoji ce = new TLRPC.TL_reactionCustomEmoji();
                    ce.document_id = sr.documentId;
                    rc.reaction = ce;
                } else {
                    TLRPC.TL_reactionEmoji re = new TLRPC.TL_reactionEmoji();
                    re.emoticon = sr.emoticon;
                    rc.reaction = re;
                }
                mr.results.add(rc);
            }
            msg.reactions = mr;
        }
    }

    private static void mapMediaBack(SavedMessageRecord r, TLRPC.Message msg) {
        if (r.documentType == 2 && r.documentSerialized != null && r.documentSerialized.length > 0) {
            NativeByteBuffer buf = null;
            try {
                buf = new NativeByteBuffer(r.documentSerialized.length);
                buf.put(ByteBuffer.wrap(r.documentSerialized));
                buf.rewind();
                msg.media = TLRPC.MessageMedia.TLdeserialize(buf, buf.readInt32(false), false);
            } catch (Exception e) {
                FileLog.e(e);
            } finally {
                if (buf != null) {
                    buf.reuse();
                }
            }
            return;
        }
        if (TextUtils.isEmpty(r.mediaPath)) {
            return;
        }
        File file = new File(r.mediaPath);
        if (!file.exists()) {
            return;
        }
        msg.attachPath = r.mediaPath;
        if (r.documentType == 1) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(r.mediaPath, opts);
            TLRPC.TL_messageMediaPhoto media = new TLRPC.TL_messageMediaPhoto();
            media.flags = 1;
            media.photo = new TLRPC.TL_photo();
            media.photo.date = r.date;
            TLRPC.TL_photoSize ps = new TLRPC.TL_photoSize();
            ps.size = (int) file.length();
            ps.w = opts.outWidth > 0 ? opts.outWidth : 512;
            ps.h = opts.outHeight > 0 ? opts.outHeight : 512;
            ps.type = "y";
            media.photo.sizes.add(ps);
            msg.media = media;
        } else if (r.documentType == 3) {
            TLRPC.TL_messageMediaDocument media = new TLRPC.TL_messageMediaDocument();
            media.flags = 1;
            media.document = new TLRPC.TL_document();
            media.document.date = r.date;
            media.document.localPath = r.mediaPath;
            media.document.file_name = file.getName();
            media.document.file_name_fixed = file.getName();
            media.document.size = file.length();
            media.document.mime_type = r.mimeType == null ? "application/octet-stream" : r.mimeType;
            media.document.attributes = deserializeMultiple(r.documentAttributesSerialized,
                    buf -> TLRPC.DocumentAttribute.TLdeserialize(buf, buf.readInt32(false), false));
            msg.media = media;
        }
    }

    public static void saveDeletedMessage(int account, long userId, long dialogId, long topicId, TLRPC.Message message) {
        if (!VayuConfig.isSaveDeletedMessagesEnabled() || message == null) {
            return;
        }
        VayuDatabase db = VayuDatabase.getInstance();
        if (db.deletedMessageExists(userId, dialogId, topicId, message.id)) {
            return;
        }
        int nowSec = (int) (System.currentTimeMillis() / 1000L);
        SavedMessageRecord record = fromTelegramMessage(userId, dialogId, topicId, message, nowSec);
        captureMedia(account, message, record);
        long rowId = db.insertDeletedMessage(record);
        for (SavedReactionRecord sr : record.reactions) {
            sr.deletedMessageRowId = rowId;
            db.insertDeletedReaction(sr);
        }
    }

    public static void saveEditedMessage(int account, long userId, long dialogId, long topicId, TLRPC.Message oldMessage, TLRPC.Message newMessage) {
        if (!VayuConfig.isSaveEditedMessagesEnabled() || oldMessage == null || newMessage == null) {
            return;
        }
        if (TextUtils.equals(oldMessage.message, newMessage.message) && oldMessage.media == newMessage.media) {
            return;
        }
        int nowSec = (int) (System.currentTimeMillis() / 1000L);
        SavedMessageRecord record = fromTelegramMessage(userId, dialogId, topicId, oldMessage, nowSec);
        captureMedia(account, oldMessage, record);
        VayuDatabase.getInstance().insertEditedMessage(record);
    }
}

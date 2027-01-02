package com.barbarik.vayu.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.telegram.messenger.ApplicationLoader;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class VayuDatabase extends SQLiteOpenHelper {

    public static final String DB_NAME = "vayu_history.db";
    private static final int DB_VERSION = 4;
    private static volatile VayuDatabase instance;
    private static final ExecutorService DB_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "vayu-db");
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });
    private final ConcurrentHashMap<Long, ChatLockRecord> lockCache = new ConcurrentHashMap<>();
    private final CopyOnWriteArraySet<Long> hiddenCache = new CopyOnWriteArraySet<>();
    private final CopyOnWriteArraySet<Long> guardedCache = new CopyOnWriteArraySet<>();
    private final ConcurrentHashMap<Long, Long> snoozeCache = new ConcurrentHashMap<>();
    private volatile boolean cachesHydrated = false;

    public static final class DecoyMessageRecord {
        public long id;
        public long dialogId;
        public String text;
        public long timestampMs;
    }

    public static final class SavedMessageRecord {
        public long id;
        public long userId;
        public long dialogId;
        public long topicId;
        public long groupedId;
        public long peerId;
        public long fromId;
        public int messageId;
        public int date;
        public int editDate;
        public int flags;
        public int views;
        public int fwdFlags;
        public long fwdFromId;
        public String fwdName;
        public int fwdDate;
        public String fwdPostAuthor;
        public int replyFlags;
        public int replyMessageId;
        public long replyPeerId;
        public int replyTopId;
        public boolean replyForumTopic;
        public int entityCreateDate;
        public String text;
        public byte[] textEntities;
        public String mediaPath;
        public String hqThumbPath;
        public int documentType;
        public byte[] documentSerialized;
        public byte[] thumbsSerialized;
        public byte[] documentAttributesSerialized;
        public String mimeType;
        public List<SavedReactionRecord> reactions = new ArrayList<>();
    }

    public static final class SavedReactionRecord {
        public long id;
        public long deletedMessageRowId;
        public String emoticon;
        public long documentId;
        public boolean isCustom;
        public int count;
        public boolean selfSelected;
    }

    public static final class SavedDialogRecord {
        public long dialogId;
        public String title;
        public long deletedAt;
    }

    public static final class ShadowNoteRecord {
        public long id;
        public long dialogId;
        public int messageId;
        public String noteText;
        public long updatedAt;
    }

    public static final class ChatLockRecord {
        public long dialogId;
        public String pinHash;
        public String pinSalt;
        public boolean useBiometric;
    }

    public static final class SnoozeRecord {
        public long dialogId;
        public long wakeTimestamp;
    }

    public static final class MessageEventRecord {
        public long dialogId;
        public int messageId;
        public boolean outgoing;
        public long timestampMs;
    }

    public static VayuDatabase getInstance() {
        if (instance == null) {
            synchronized (VayuDatabase.class) {
                if (instance == null) {
                    instance = new VayuDatabase(ApplicationLoader.applicationContext);
                }
            }
        }
        return instance;
    }

    private VayuDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        DB_EXECUTOR.execute(this::ensureCachesHydrated);
    }

    private void ensureCachesHydrated() {
        if (cachesHydrated) {
            return;
        }
        synchronized (this) {
            if (cachesHydrated) {
                return;
            }
            try {
                SQLiteDatabase db = getReadableDatabase();
                lockCache.clear();
                try (Cursor c = db.rawQuery("SELECT dialog_id, pin_hash, pin_salt, use_biometric FROM chat_locks", null)) {
                    while (c.moveToNext()) {
                        ChatLockRecord r = new ChatLockRecord();
                        r.dialogId = c.getLong(0);
                        r.pinHash = c.getString(1);
                        r.pinSalt = c.getString(2);
                        r.useBiometric = c.getInt(3) != 0;
                        lockCache.put(r.dialogId, r);
                    }
                }
                hiddenCache.clear();
                try (Cursor c = db.rawQuery("SELECT dialog_id FROM hidden_locked_chats", null)) {
                    while (c.moveToNext()) {
                        hiddenCache.add(c.getLong(0));
                    }
                }
                guardedCache.clear();
                try (Cursor c = db.rawQuery("SELECT dialog_id FROM guarded_chats", null)) {
                    while (c.moveToNext()) {
                        guardedCache.add(c.getLong(0));
                    }
                }
                snoozeCache.clear();
                long now = System.currentTimeMillis();
                try (Cursor c = db.rawQuery("SELECT dialog_id, wake_timestamp FROM snoozed_chats", null)) {
                    while (c.moveToNext()) {
                        long did = c.getLong(0);
                        long wake = c.getLong(1);
                        if (wake > now) {
                            snoozeCache.put(did, wake);
                        }
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                cachesHydrated = true;
            }
        }
    }

    public void hydrateAsync() {
        DB_EXECUTOR.execute(this::ensureCachesHydrated);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS deleted_messages (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER, dialog_id INTEGER, topic_id INTEGER, grouped_id INTEGER," +
                "peer_id INTEGER, from_id INTEGER, message_id INTEGER, date INTEGER, edit_date INTEGER," +
                "flags INTEGER, views INTEGER, fwd_flags INTEGER, fwd_from_id INTEGER, fwd_name TEXT," +
                "fwd_date INTEGER, fwd_post_author TEXT, reply_flags INTEGER, reply_message_id INTEGER," +
                "reply_peer_id INTEGER, reply_top_id INTEGER, reply_forum_topic INTEGER," +
                "entity_create_date INTEGER, text TEXT, text_entities BLOB, media_path TEXT," +
                "hq_thumb_path TEXT, document_type INTEGER, document_serialized BLOB," +
                "thumbs_serialized BLOB, document_attributes_serialized BLOB, mime_type TEXT)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_del_lookup ON deleted_messages(user_id, dialog_id, message_id)");

        db.execSQL("CREATE TABLE IF NOT EXISTS edited_messages (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER, dialog_id INTEGER, topic_id INTEGER, grouped_id INTEGER," +
                "peer_id INTEGER, from_id INTEGER, message_id INTEGER, date INTEGER, edit_date INTEGER," +
                "flags INTEGER, views INTEGER, fwd_flags INTEGER, fwd_from_id INTEGER, fwd_name TEXT," +
                "fwd_date INTEGER, fwd_post_author TEXT, reply_flags INTEGER, reply_message_id INTEGER," +
                "reply_peer_id INTEGER, reply_top_id INTEGER, reply_forum_topic INTEGER," +
                "entity_create_date INTEGER, text TEXT, text_entities BLOB, media_path TEXT," +
                "hq_thumb_path TEXT, document_type INTEGER, document_serialized BLOB," +
                "thumbs_serialized BLOB, document_attributes_serialized BLOB, mime_type TEXT)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_edit_lookup ON edited_messages(user_id, dialog_id, message_id)");

        db.execSQL("CREATE TABLE IF NOT EXISTS deleted_reactions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "deleted_message_row_id INTEGER, emoticon TEXT, document_id INTEGER," +
                "is_custom INTEGER, count INTEGER, self_selected INTEGER)");

        db.execSQL("CREATE TABLE IF NOT EXISTS regex_filters (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "pattern TEXT UNIQUE NOT NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS snoozed_chats (" +
                "dialog_id INTEGER PRIMARY KEY," +
                "wake_timestamp INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS shadow_notes (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "dialog_id INTEGER NOT NULL," +
                "msg_id INTEGER NOT NULL DEFAULT 0," +
                "note_text TEXT NOT NULL," +
                "updated_at INTEGER NOT NULL," +
                "UNIQUE(dialog_id, msg_id))");

        db.execSQL("CREATE TABLE IF NOT EXISTS message_events (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "dialog_id INTEGER NOT NULL," +
                "msg_id INTEGER NOT NULL," +
                "is_outgoing INTEGER NOT NULL," +
                "timestamp_ms INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_evt_dialog_time ON message_events(dialog_id, timestamp_ms)");

        db.execSQL("CREATE TABLE IF NOT EXISTS guarded_chats (" +
                "dialog_id INTEGER PRIMARY KEY)");

        db.execSQL("CREATE TABLE IF NOT EXISTS deleted_dialogs (" +
                "dialog_id INTEGER PRIMARY KEY," +
                "title TEXT," +
                "deleted_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS hidden_locked_chats (" +
                "dialog_id INTEGER PRIMARY KEY," +
                "hidden_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS chat_locks (" +
                "dialog_id INTEGER PRIMARY KEY," +
                "pin_hash TEXT NOT NULL," +
                "pin_salt TEXT NOT NULL," +
                "use_biometric INTEGER NOT NULL DEFAULT 1)");

        db.execSQL("CREATE TABLE IF NOT EXISTS vayu_decoy_messages (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "dialog_id INTEGER NOT NULL," +
                "text TEXT NOT NULL," +
                "timestamp_ms INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_decoy_dialog ON vayu_decoy_messages(dialog_id, timestamp_ms)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS deleted_dialogs (" +
                    "dialog_id INTEGER PRIMARY KEY," +
                    "title TEXT," +
                    "deleted_at INTEGER NOT NULL)");
        }
        if (oldVersion < 3) {
            db.execSQL("CREATE TABLE IF NOT EXISTS hidden_locked_chats (" +
                    "dialog_id INTEGER PRIMARY KEY," +
                    "hidden_at INTEGER NOT NULL)");
        }
        if (oldVersion < 4) {
            db.execSQL("CREATE TABLE IF NOT EXISTS vayu_decoy_messages (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "dialog_id INTEGER NOT NULL," +
                    "text TEXT NOT NULL," +
                    "timestamp_ms INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_decoy_dialog ON vayu_decoy_messages(dialog_id, timestamp_ms)");
        }
    }

    public void markDialogPreserved(long dialogId, String title) {
        ContentValues cv = new ContentValues();
        cv.put("dialog_id", dialogId);
        cv.put("title", title == null ? "" : title);
        cv.put("deleted_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("deleted_dialogs", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void removeDialogPreserved(long dialogId) {
        getWritableDatabase().delete("deleted_dialogs", "dialog_id=?", new String[]{String.valueOf(dialogId)});
    }

    public boolean isDialogPreserved(long dialogId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM deleted_dialogs WHERE dialog_id=? LIMIT 1",
                new String[]{String.valueOf(dialogId)});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    public List<SavedDialogRecord> getDeletedDialogs() {
        List<SavedDialogRecord> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT dialog_id, title, deleted_at FROM deleted_dialogs ORDER BY deleted_at DESC", null);
        try {
            while (c.moveToNext()) {
                SavedDialogRecord r = new SavedDialogRecord();
                r.dialogId = c.getLong(0);
                r.title = c.getString(1);
                r.deletedAt = c.getLong(2);
                list.add(r);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public void setChatHiddenByDecoy(long dialogId, boolean hidden) {
        ensureCachesHydrated();
        if (hidden) {
            hiddenCache.add(dialogId);
        } else {
            hiddenCache.remove(dialogId);
        }
        final long now = System.currentTimeMillis();
        DB_EXECUTOR.execute(() -> {
            if (hidden) {
                ContentValues cv = new ContentValues();
                cv.put("dialog_id", dialogId);
                cv.put("hidden_at", now);
                getWritableDatabase().insertWithOnConflict("hidden_locked_chats", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            } else {
                getWritableDatabase().delete("hidden_locked_chats", "dialog_id=?", new String[]{String.valueOf(dialogId)});
            }
        });
    }

    public boolean isChatHiddenByDecoy(long dialogId) {
        if (!cachesHydrated) {
            return false;
        }
        return hiddenCache.contains(dialogId);
    }

    public List<Long> getHiddenLockedChatIds() {
        ensureCachesHydrated();
        return new ArrayList<>(hiddenCache);
    }

    private ContentValues toMessageValues(SavedMessageRecord r) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", r.userId);
        cv.put("dialog_id", r.dialogId);
        cv.put("topic_id", r.topicId);
        cv.put("grouped_id", r.groupedId);
        cv.put("peer_id", r.peerId);
        cv.put("from_id", r.fromId);
        cv.put("message_id", r.messageId);
        cv.put("date", r.date);
        cv.put("edit_date", r.editDate);
        cv.put("flags", r.flags);
        cv.put("views", r.views);
        cv.put("fwd_flags", r.fwdFlags);
        cv.put("fwd_from_id", r.fwdFromId);
        cv.put("fwd_name", r.fwdName);
        cv.put("fwd_date", r.fwdDate);
        cv.put("fwd_post_author", r.fwdPostAuthor);
        cv.put("reply_flags", r.replyFlags);
        cv.put("reply_message_id", r.replyMessageId);
        cv.put("reply_peer_id", r.replyPeerId);
        cv.put("reply_top_id", r.replyTopId);
        cv.put("reply_forum_topic", r.replyForumTopic ? 1 : 0);
        cv.put("entity_create_date", r.entityCreateDate);
        cv.put("text", r.text);
        cv.put("text_entities", r.textEntities);
        cv.put("media_path", r.mediaPath);
        cv.put("hq_thumb_path", r.hqThumbPath);
        cv.put("document_type", r.documentType);
        cv.put("document_serialized", r.documentSerialized);
        cv.put("thumbs_serialized", r.thumbsSerialized);
        cv.put("document_attributes_serialized", r.documentAttributesSerialized);
        cv.put("mime_type", r.mimeType);
        return cv;
    }

    private SavedMessageRecord readMessageRecord(Cursor c) {
        SavedMessageRecord r = new SavedMessageRecord();
        r.id = c.getLong(c.getColumnIndexOrThrow("id"));
        r.userId = c.getLong(c.getColumnIndexOrThrow("user_id"));
        r.dialogId = c.getLong(c.getColumnIndexOrThrow("dialog_id"));
        r.topicId = c.getLong(c.getColumnIndexOrThrow("topic_id"));
        r.groupedId = c.getLong(c.getColumnIndexOrThrow("grouped_id"));
        r.peerId = c.getLong(c.getColumnIndexOrThrow("peer_id"));
        r.fromId = c.getLong(c.getColumnIndexOrThrow("from_id"));
        r.messageId = c.getInt(c.getColumnIndexOrThrow("message_id"));
        r.date = c.getInt(c.getColumnIndexOrThrow("date"));
        r.editDate = c.getInt(c.getColumnIndexOrThrow("edit_date"));
        r.flags = c.getInt(c.getColumnIndexOrThrow("flags"));
        r.views = c.getInt(c.getColumnIndexOrThrow("views"));
        r.fwdFlags = c.getInt(c.getColumnIndexOrThrow("fwd_flags"));
        r.fwdFromId = c.getLong(c.getColumnIndexOrThrow("fwd_from_id"));
        r.fwdName = c.getString(c.getColumnIndexOrThrow("fwd_name"));
        r.fwdDate = c.getInt(c.getColumnIndexOrThrow("fwd_date"));
        r.fwdPostAuthor = c.getString(c.getColumnIndexOrThrow("fwd_post_author"));
        r.replyFlags = c.getInt(c.getColumnIndexOrThrow("reply_flags"));
        r.replyMessageId = c.getInt(c.getColumnIndexOrThrow("reply_message_id"));
        r.replyPeerId = c.getLong(c.getColumnIndexOrThrow("reply_peer_id"));
        r.replyTopId = c.getInt(c.getColumnIndexOrThrow("reply_top_id"));
        r.replyForumTopic = c.getInt(c.getColumnIndexOrThrow("reply_forum_topic")) != 0;
        r.entityCreateDate = c.getInt(c.getColumnIndexOrThrow("entity_create_date"));
        r.text = c.getString(c.getColumnIndexOrThrow("text"));
        r.textEntities = c.getBlob(c.getColumnIndexOrThrow("text_entities"));
        r.mediaPath = c.getString(c.getColumnIndexOrThrow("media_path"));
        r.hqThumbPath = c.getString(c.getColumnIndexOrThrow("hq_thumb_path"));
        r.documentType = c.getInt(c.getColumnIndexOrThrow("document_type"));
        r.documentSerialized = c.getBlob(c.getColumnIndexOrThrow("document_serialized"));
        r.thumbsSerialized = c.getBlob(c.getColumnIndexOrThrow("thumbs_serialized"));
        r.documentAttributesSerialized = c.getBlob(c.getColumnIndexOrThrow("document_attributes_serialized"));
        r.mimeType = c.getString(c.getColumnIndexOrThrow("mime_type"));
        return r;
    }

    public boolean deletedMessageExists(long userId, long dialogId, long topicId, int messageId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM deleted_messages WHERE user_id=? AND dialog_id=? AND topic_id=? AND message_id=? LIMIT 1",
                new String[]{String.valueOf(userId), String.valueOf(dialogId), String.valueOf(topicId), String.valueOf(messageId)});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    public long insertDeletedMessage(SavedMessageRecord record) {
        return getWritableDatabase().insert("deleted_messages", null, toMessageValues(record));
    }

    public void insertDeletedReaction(SavedReactionRecord r) {
        ContentValues cv = new ContentValues();
        cv.put("deleted_message_row_id", r.deletedMessageRowId);
        cv.put("emoticon", r.emoticon);
        cv.put("document_id", r.documentId);
        cv.put("is_custom", r.isCustom ? 1 : 0);
        cv.put("count", r.count);
        cv.put("self_selected", r.selfSelected ? 1 : 0);
        getWritableDatabase().insert("deleted_reactions", null, cv);
    }

    private List<SavedReactionRecord> getReactionsForRow(long rowId) {
        List<SavedReactionRecord> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM deleted_reactions WHERE deleted_message_row_id=?",
                new String[]{String.valueOf(rowId)});
        try {
            while (c.moveToNext()) {
                SavedReactionRecord r = new SavedReactionRecord();
                r.id = c.getLong(c.getColumnIndexOrThrow("id"));
                r.deletedMessageRowId = rowId;
                r.emoticon = c.getString(c.getColumnIndexOrThrow("emoticon"));
                r.documentId = c.getLong(c.getColumnIndexOrThrow("document_id"));
                r.isCustom = c.getInt(c.getColumnIndexOrThrow("is_custom")) != 0;
                r.count = c.getInt(c.getColumnIndexOrThrow("count"));
                r.selfSelected = c.getInt(c.getColumnIndexOrThrow("self_selected")) != 0;
                list.add(r);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public SavedMessageRecord getDeletedMessage(long userId, long dialogId, int messageId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM deleted_messages WHERE user_id=? AND dialog_id=? AND message_id=? LIMIT 1",
                new String[]{String.valueOf(userId), String.valueOf(dialogId), String.valueOf(messageId)});
        try {
            if (!c.moveToFirst()) {
                return null;
            }
            SavedMessageRecord rec = readMessageRecord(c);
            rec.reactions = getReactionsForRow(rec.id);
            return rec;
        } finally {
            c.close();
        }
    }

    public List<SavedMessageRecord> getDeletedMessages(long userId, long dialogId, long topicId, int startId, int endId, int limit) {
        List<SavedMessageRecord> result = new ArrayList<>();
        int lo = Math.min(startId, endId);
        int hi = Math.max(startId, endId);
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM deleted_messages WHERE user_id=? AND dialog_id=? AND topic_id=? AND message_id BETWEEN ? AND ? ORDER BY date DESC LIMIT ?",
                new String[]{String.valueOf(userId), String.valueOf(dialogId), String.valueOf(topicId), String.valueOf(lo), String.valueOf(hi), String.valueOf(Math.max(1, limit))});
        try {
            while (c.moveToNext()) {
                SavedMessageRecord rec = readMessageRecord(c);
                rec.reactions = getReactionsForRow(rec.id);
                result.add(rec);
            }
        } finally {
            c.close();
        }
        return result;
    }

    public List<SavedMessageRecord> getDeletedMessagesForDialog(long userId, long dialogId, int limit) {
        List<SavedMessageRecord> result = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM deleted_messages WHERE user_id=? AND dialog_id=? ORDER BY date DESC LIMIT ?",
                new String[]{String.valueOf(userId), String.valueOf(dialogId), String.valueOf(Math.max(1, limit))});
        try {
            while (c.moveToNext()) {
                SavedMessageRecord rec = readMessageRecord(c);
                rec.reactions = getReactionsForRow(rec.id);
                result.add(rec);
            }
        } finally {
            c.close();
        }
        return result;
    }

    public List<SavedMessageRecord> getRecentDeletedMessages(int limit) {
        List<SavedMessageRecord> result = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM deleted_messages ORDER BY id DESC LIMIT ?",
                new String[]{String.valueOf(Math.max(1, limit))});
        try {
            while (c.moveToNext()) {
                result.add(readMessageRecord(c));
            }
        } finally {
            c.close();
        }
        return result;
    }

    public List<SavedMessageRecord> getDeletedMessagesGrouped(long userId, long dialogId, long groupedId) {
        List<SavedMessageRecord> result = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM deleted_messages WHERE user_id=? AND dialog_id=? AND grouped_id=?",
                new String[]{String.valueOf(userId), String.valueOf(dialogId), String.valueOf(groupedId)});
        try {
            while (c.moveToNext()) {
                SavedMessageRecord rec = readMessageRecord(c);
                rec.reactions = getReactionsForRow(rec.id);
                result.add(rec);
            }
        } finally {
            c.close();
        }
        return result;
    }

    public int getDeletedMessageCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM deleted_messages", null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public int getEditedMessageCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM edited_messages", null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public long insertEditedMessage(SavedMessageRecord record) {
        return getWritableDatabase().insert("edited_messages", null, toMessageValues(record));
    }

    public boolean hasEditedRevisions(long userId, long dialogId, int messageId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM edited_messages WHERE user_id=? AND dialog_id=? AND message_id=? LIMIT 1",
                new String[]{String.valueOf(userId), String.valueOf(dialogId), String.valueOf(messageId)});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    public List<SavedMessageRecord> getEditedRevisions(long userId, long dialogId, int messageId) {
        List<SavedMessageRecord> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM edited_messages WHERE user_id=? AND dialog_id=? AND message_id=? ORDER BY entity_create_date DESC",
                new String[]{String.valueOf(userId), String.valueOf(dialogId), String.valueOf(messageId)});
        try {
            while (c.moveToNext()) {
                list.add(readMessageRecord(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public long getTotalDatabaseBytes(Context context) {
        if (context == null) {
            return 0L;
        }
        long total = 0L;
        File dbFile = context.getDatabasePath(DB_NAME);
        if (dbFile != null && dbFile.exists()) {
            total += dbFile.length();
        }
        File walFile = context.getDatabasePath(DB_NAME + "-wal");
        if (walFile != null && walFile.exists()) {
            total += walFile.length();
        }
        File shmFile = context.getDatabasePath(DB_NAME + "-shm");
        if (shmFile != null && shmFile.exists()) {
            total += shmFile.length();
        }
        return total;
    }

    public long getSavedMediaBytes() {
        long bytes = 0L;
        File mediaDir = new File(ApplicationLoader.applicationContext.getFilesDir(), "vayu_saved_media");
        if (mediaDir.exists() && mediaDir.isDirectory()) {
            bytes += dirSize(mediaDir);
        }
        return bytes;
    }

    private long dirSize(File dir) {
        long total = 0L;
        File[] files = dir.listFiles();
        if (files == null) {
            return 0L;
        }
        for (File f : files) {
            if (f.isDirectory()) {
                total += dirSize(f);
            } else {
                total += f.length();
            }
        }
        return total;
    }

    public void pruneSavedHistory(int maxDays, int maxMb) {
        SQLiteDatabase db = getWritableDatabase();
        if (maxDays > 0) {
            long cutoffSec = (System.currentTimeMillis() / 1000L) - ((long) maxDays * 86400L);
            db.delete("deleted_messages", "date > 0 AND date < ?", new String[]{String.valueOf(cutoffSec)});
            db.delete("edited_messages", "entity_create_date > 0 AND entity_create_date < ?", new String[]{String.valueOf(cutoffSec)});
            db.delete("deleted_dialogs", "deleted_at < ?", new String[]{String.valueOf(cutoffSec * 1000L)});
            db.delete("deleted_reactions", "deleted_message_row_id NOT IN (SELECT id FROM deleted_messages)", null);
        }
        if (maxMb > 0) {
            long maxBytes = (long) maxMb * 1024L * 1024L;
            File mediaDir = new File(ApplicationLoader.applicationContext.getFilesDir(), "vayu_saved_media");
            if (mediaDir.exists() && getSavedMediaBytes() > maxBytes) {
                File[] files = mediaDir.listFiles();
                if (files != null) {
                    java.util.Arrays.sort(files, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
                    long cur = getSavedMediaBytes();
                    for (File f : files) {
                        if (cur <= maxBytes) {
                            break;
                        }
                        long len = f.length();
                        if (f.delete()) {
                            cur -= len;
                        }
                    }
                }
            }
            if (getTotalDatabaseBytes(ApplicationLoader.applicationContext) > maxBytes) {
                db.execSQL("DELETE FROM deleted_messages WHERE id IN (SELECT id FROM deleted_messages ORDER BY id ASC LIMIT 200)");
                db.execSQL("DELETE FROM edited_messages WHERE id IN (SELECT id FROM edited_messages ORDER BY id ASC LIMIT 200)");
                db.execSQL("DELETE FROM deleted_reactions WHERE deleted_message_row_id NOT IN (SELECT id FROM deleted_messages)");
                db.execSQL("VACUUM");
            }
        }
    }

    public void clearAllSavedHistory() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("deleted_messages", null, null);
        db.delete("edited_messages", null, null);
        db.delete("deleted_reactions", null, null);
        db.delete("deleted_dialogs", null, null);
        File mediaDir = new File(ApplicationLoader.applicationContext.getFilesDir(), "vayu_saved_media");
        deleteRecursive(mediaDir);
        try {
            db.execSQL("VACUUM");
        } catch (Throwable ignored) {
        }
    }

    private void deleteRecursive(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        file.delete();
    }

    public void addRegexFilter(String pattern) {
        if (pattern == null || pattern.trim().isEmpty()) {
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("pattern", pattern.trim());
        getWritableDatabase().insertWithOnConflict("regex_filters", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public void removeRegexFilter(String pattern) {
        getWritableDatabase().delete("regex_filters", "pattern=?", new String[]{pattern});
    }

    public List<String> getRegexFilters() {
        List<String> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT pattern FROM regex_filters ORDER BY id ASC", null);
        try {
            while (c.moveToNext()) {
                list.add(c.getString(0));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public void upsertSnooze(long dialogId, long wakeTimestampMs) {
        snoozeCache.put(dialogId, wakeTimestampMs);
        DB_EXECUTOR.execute(() -> {
            ContentValues cv = new ContentValues();
            cv.put("dialog_id", dialogId);
            cv.put("wake_timestamp", wakeTimestampMs);
            getWritableDatabase().insertWithOnConflict("snoozed_chats", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        });
    }

    public void removeSnooze(long dialogId) {
        snoozeCache.remove(dialogId);
        DB_EXECUTOR.execute(() -> getWritableDatabase().delete("snoozed_chats", "dialog_id=?", new String[]{String.valueOf(dialogId)}));
    }

    public boolean isSnoozed(long dialogId) {
        if (!cachesHydrated) {
            return false;
        }
        Long wake = snoozeCache.get(dialogId);
        if (wake == null) {
            return false;
        }
        if (wake <= System.currentTimeMillis()) {
            removeSnooze(dialogId);
            return false;
        }
        return true;
    }

    public List<SnoozeRecord> getActiveSnoozes() {
        List<SnoozeRecord> list = new ArrayList<>();
        long now = System.currentTimeMillis();
        getWritableDatabase().delete("snoozed_chats", "wake_timestamp<=?", new String[]{String.valueOf(now)});
        Cursor c = getReadableDatabase().rawQuery("SELECT dialog_id, wake_timestamp FROM snoozed_chats", null);
        try {
            while (c.moveToNext()) {
                SnoozeRecord r = new SnoozeRecord();
                r.dialogId = c.getLong(0);
                r.wakeTimestamp = c.getLong(1);
                list.add(r);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public void upsertShadowNote(long dialogId, int msgId, String noteText) {
        if (noteText == null || noteText.trim().isEmpty()) {
            deleteShadowNote(dialogId, msgId);
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("dialog_id", dialogId);
        cv.put("msg_id", msgId);
        cv.put("note_text", noteText.trim());
        cv.put("updated_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("shadow_notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void deleteShadowNote(long dialogId, int msgId) {
        getWritableDatabase().delete("shadow_notes", "dialog_id=? AND msg_id=?",
                new String[]{String.valueOf(dialogId), String.valueOf(msgId)});
    }

    public String getShadowNote(long dialogId, int msgId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT note_text FROM shadow_notes WHERE dialog_id=? AND msg_id=? LIMIT 1",
                new String[]{String.valueOf(dialogId), String.valueOf(msgId)});
        try {
            return c.moveToFirst() ? c.getString(0) : null;
        } finally {
            c.close();
        }
    }

    public List<ShadowNoteRecord> getShadowNotesForDialog(long dialogId) {
        List<ShadowNoteRecord> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, dialog_id, msg_id, note_text, updated_at FROM shadow_notes WHERE dialog_id=? ORDER BY updated_at DESC",
                new String[]{String.valueOf(dialogId)});
        try {
            while (c.moveToNext()) {
                ShadowNoteRecord r = new ShadowNoteRecord();
                r.id = c.getLong(0);
                r.dialogId = c.getLong(1);
                r.messageId = c.getInt(2);
                r.noteText = c.getString(3);
                r.updatedAt = c.getLong(4);
                list.add(r);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public void recordMessageEvent(long dialogId, int msgId, boolean outgoing, long timestampMs) {
        if (dialogId == 0L || timestampMs <= 0L) {
            return;
        }
        DB_EXECUTOR.execute(() -> {
            if (msgId != 0) {
                try (Cursor c = getReadableDatabase().rawQuery(
                        "SELECT 1 FROM message_events WHERE dialog_id=? AND msg_id=? LIMIT 1",
                        new String[]{String.valueOf(dialogId), String.valueOf(msgId)})) {
                    if (c.moveToFirst()) {
                        return;
                    }
                }
            }
            ContentValues cv = new ContentValues();
            cv.put("dialog_id", dialogId);
            cv.put("msg_id", msgId);
            cv.put("is_outgoing", outgoing ? 1 : 0);
            cv.put("timestamp_ms", timestampMs);
            getWritableDatabase().insert("message_events", null, cv);
        });
    }

    public void insertDecoyMessage(long dialogId, String text, long timestampMs) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        final String trimmed = text.trim();
        DB_EXECUTOR.execute(() -> {
            ContentValues cv = new ContentValues();
            cv.put("dialog_id", dialogId);
            cv.put("text", trimmed);
            cv.put("timestamp_ms", timestampMs);
            getWritableDatabase().insert("vayu_decoy_messages", null, cv);
        });
    }

    public List<DecoyMessageRecord> getDecoyMessages(long dialogId) {
        List<DecoyMessageRecord> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, dialog_id, text, timestamp_ms FROM vayu_decoy_messages WHERE dialog_id=? ORDER BY timestamp_ms ASC",
                new String[]{String.valueOf(dialogId)});
        try {
            while (c.moveToNext()) {
                DecoyMessageRecord r = new DecoyMessageRecord();
                r.id = c.getLong(0);
                r.dialogId = c.getLong(1);
                r.text = c.getString(2);
                r.timestampMs = c.getLong(3);
                list.add(r);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public void clearDecoyMessages(long dialogId) {
        DB_EXECUTOR.execute(() -> getWritableDatabase().delete("vayu_decoy_messages", "dialog_id=?", new String[]{String.valueOf(dialogId)}));
    }

    public int getMessageEventCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM message_events", null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public boolean hasIncomingMessageSince(long dialogId, long sinceTimestampMs) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM message_events WHERE dialog_id=? AND is_outgoing=0 AND timestamp_ms>? LIMIT 1",
                new String[]{String.valueOf(dialogId), String.valueOf(sinceTimestampMs)});
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    public List<MessageEventRecord> getMessageEvents(long dialogId) {
        List<MessageEventRecord> list = new ArrayList<>();
        String sql = dialogId == 0
                ? "SELECT dialog_id, msg_id, is_outgoing, timestamp_ms FROM message_events ORDER BY timestamp_ms ASC"
                : "SELECT dialog_id, msg_id, is_outgoing, timestamp_ms FROM message_events WHERE dialog_id=? ORDER BY timestamp_ms ASC";
        String[] args = dialogId == 0 ? null : new String[]{String.valueOf(dialogId)};
        Cursor c = getReadableDatabase().rawQuery(sql, args);
        try {
            while (c.moveToNext()) {
                MessageEventRecord r = new MessageEventRecord();
                r.dialogId = c.getLong(0);
                r.messageId = c.getInt(1);
                r.outgoing = c.getInt(2) != 0;
                r.timestampMs = c.getLong(3);
                list.add(r);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public void setChatGuarded(long dialogId, boolean guarded) {
        if (guarded) {
            guardedCache.add(dialogId);
        } else {
            guardedCache.remove(dialogId);
        }
        DB_EXECUTOR.execute(() -> {
            if (guarded) {
                ContentValues cv = new ContentValues();
                cv.put("dialog_id", dialogId);
                getWritableDatabase().insertWithOnConflict("guarded_chats", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
            } else {
                getWritableDatabase().delete("guarded_chats", "dialog_id=?", new String[]{String.valueOf(dialogId)});
            }
        });
    }

    public boolean isChatGuarded(long dialogId) {
        if (!cachesHydrated) {
            return false;
        }
        return guardedCache.contains(dialogId);
    }

    public List<Long> getGuardedChatIds() {
        ensureCachesHydrated();
        return new ArrayList<>(guardedCache);
    }

    public void setChatLock(long dialogId, String pinHash, String pinSalt, boolean useBiometric) {
        ChatLockRecord r = new ChatLockRecord();
        r.dialogId = dialogId;
        r.pinHash = pinHash;
        r.pinSalt = pinSalt;
        r.useBiometric = useBiometric;
        lockCache.put(dialogId, r);
        DB_EXECUTOR.execute(() -> {
            ContentValues cv = new ContentValues();
            cv.put("dialog_id", dialogId);
            cv.put("pin_hash", pinHash);
            cv.put("pin_salt", pinSalt);
            cv.put("use_biometric", useBiometric ? 1 : 0);
            getWritableDatabase().insertWithOnConflict("chat_locks", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        });
    }

    public void removeChatLock(long dialogId) {
        lockCache.remove(dialogId);
        hiddenCache.remove(dialogId);
        DB_EXECUTOR.execute(() -> {
            SQLiteDatabase db = getWritableDatabase();
            db.delete("chat_locks", "dialog_id=?", new String[]{String.valueOf(dialogId)});
            db.delete("hidden_locked_chats", "dialog_id=?", new String[]{String.valueOf(dialogId)});
        });
    }

    public ChatLockRecord getChatLock(long dialogId) {
        if (!cachesHydrated) {
            return null;
        }
        return lockCache.get(dialogId);
    }

    public List<Long> getLockedChatIds() {
        ensureCachesHydrated();
        return new ArrayList<>(lockCache.keySet());
    }

    public int getLockedChatCount() {
        if (!cachesHydrated) {
            return 0;
        }
        return lockCache.size();
    }
}

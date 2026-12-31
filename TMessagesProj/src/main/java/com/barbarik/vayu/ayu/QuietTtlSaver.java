package com.barbarik.vayu.ayu;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.widget.Toast;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Locale;

public final class QuietTtlSaver {

    private static final long LOAD_TIMEOUT_MS = 60000L;

    private QuietTtlSaver() {
    }

    public static boolean isViewOnceOrTtlMedia(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null || messageObject.messageOwner.media == null) {
            return false;
        }
        TLRPC.Message msg = messageObject.messageOwner;
        boolean hasTtl = msg.ttl > 0 || msg.media.ttl_seconds > 0;
        if (!hasTtl) {
            return false;
        }
        return msg.media instanceof TLRPC.TL_messageMediaPhoto || msg.media instanceof TLRPC.TL_messageMediaDocument;
    }

    public static void saveQuietly(Context context, int account, MessageObject messageObject) {
        if (!VayuConfig.isQuietViewOnceEnabled()) {
            return;
        }
        final Context appContext = ApplicationLoader.applicationContext != null ? ApplicationLoader.applicationContext : context;
        if (appContext == null || messageObject == null || messageObject.messageOwner == null) {
            return;
        }
        TLRPC.Message msg = messageObject.messageOwner;
        if (msg.media == null
                || msg.media.photo instanceof TLRPC.TL_photoEmpty
                || msg.media.document instanceof TLRPC.TL_documentEmpty) {
            showToast(appContext, "Media unavailable or expired");
            return;
        }
        final boolean isVideo = msg.media instanceof TLRPC.TL_messageMediaDocument
                && (messageObject.isVideo() || messageObject.isRoundVideo());
        final boolean isVoice = msg.media instanceof TLRPC.TL_messageMediaDocument && messageObject.isVoice();
        final String mime = resolveMimeType(messageObject, isVideo, isVoice);
        final String ext = resolveExtension(mime, isVideo, isVoice);
        final File existing = FileLoader.getInstance(account).getPathToMessage(msg);
        if (existing != null && existing.exists() && existing.length() > 0L) {
            persistToMediaStoreAndVault(appContext, msg, existing, isVideo, isVoice, mime, ext);
            return;
        }
        final boolean encrypted = DialogObject.isEncryptedDialog(msg.dialog_id);
        if (msg.media instanceof TLRPC.TL_messageMediaPhoto && msg.media.photo != null) {
            TLRPC.PhotoSize best = FileLoader.getClosestPhotoSizeWithSize(msg.media.photo.sizes, 1280, false, null, true);
            if (best == null || best.location == null) {
                best = FileLoader.getClosestPhotoSizeWithSize(msg.media.photo.sizes, 1280);
            }
            if (best == null || best.location == null) {
                showToast(appContext, "Media unavailable or expired");
                return;
            }
            final ImageLocation loc = ImageLocation.getForPhoto(best, msg.media.photo);
            if (loc == null || loc.location == null) {
                showToast(appContext, "Media unavailable or expired");
                return;
            }
            final int cacheType = (encrypted || loc.isEncrypted()) ? 1 : 0;
            final String nameA = FileLoader.getAttachFileName(best);
            final String nameB = FileLoader.getAttachFileName(best, "jpg");
            final TLRPC.PhotoSize targetSize = best;
            observeAndSave(appContext, account, msg, targetSize, nameA, nameB, false, false, "image/jpeg", ".jpg");
            FileLoader.getInstance(account).loadFile(loc, msg, "jpg", FileLoader.PRIORITY_HIGH, cacheType);
        } else if (msg.media instanceof TLRPC.TL_messageMediaDocument && msg.media.document != null) {
            final TLRPC.Document doc = msg.media.document;
            final ImageLocation loc = ImageLocation.getForDocument(doc);
            if (loc == null) {
                showToast(appContext, "Media unavailable or expired");
                return;
            }
            final int cacheType = (encrypted || doc.key != null || loc.isEncrypted()) ? 1 : 0;
            final String nameA = FileLoader.getAttachFileName(doc);
            observeAndSave(appContext, account, msg, doc, nameA, nameA, isVideo, isVoice, mime, ext);
            FileLoader.getInstance(account).loadFile(loc, msg, null, FileLoader.PRIORITY_HIGH, cacheType);
        } else {
            showToast(appContext, "Media unavailable or expired");
        }
    }

    private static void observeAndSave(
            Context appContext,
            int account,
            TLRPC.Message msg,
            org.telegram.tgnet.TLObject attach,
            String nameA,
            String nameB,
            boolean isVideo,
            boolean isVoice,
            String mime,
            String ext
    ) {
        final NotificationCenter.NotificationCenterDelegate[] holder = new NotificationCenter.NotificationCenterDelegate[1];
        final Runnable[] timeoutHolder = new Runnable[1];
        final boolean[] done = new boolean[]{false};
        final Runnable cleanup = () -> {
            if (timeoutHolder[0] != null) {
                AndroidUtilities.cancelRunOnUIThread(timeoutHolder[0]);
            }
            if (holder[0] != null) {
                NotificationCenter.getInstance(account).removeObserver(holder[0], NotificationCenter.fileLoaded);
                NotificationCenter.getInstance(account).removeObserver(holder[0], NotificationCenter.fileLoadFailed);
            }
        };
        holder[0] = (id, acc, args) -> {
            if (done[0] || args == null || args.length == 0) {
                return;
            }
            String loadedName = String.valueOf(args[0]);
            if (!TextUtils.equals(nameA, loadedName) && !TextUtils.equals(nameB, loadedName)) {
                return;
            }
            done[0] = true;
            cleanup.run();
            if (id == NotificationCenter.fileLoaded) {
                File f = args.length > 1 && args[1] instanceof File ? (File) args[1] : FileLoader.getInstance(account).getPathToAttach(attach);
                if (f != null && f.exists() && f.length() > 0L) {
                    persistToMediaStoreAndVault(appContext, msg, f, isVideo, isVoice, mime, ext);
                } else {
                    showToast(appContext, "Media unavailable or expired");
                }
            } else {
                showToast(appContext, "Media unavailable or expired");
            }
        };
        timeoutHolder[0] = () -> {
            if (done[0]) {
                return;
            }
            done[0] = true;
            cleanup.run();
            showToast(appContext, "Media unavailable or expired");
        };
        NotificationCenter.getInstance(account).addObserver(holder[0], NotificationCenter.fileLoaded);
        NotificationCenter.getInstance(account).addObserver(holder[0], NotificationCenter.fileLoadFailed);
        AndroidUtilities.runOnUIThread(timeoutHolder[0], LOAD_TIMEOUT_MS);
    }

    private static String resolveMimeType(MessageObject mo, boolean isVideo, boolean isVoice) {
        String mime = mo.getMimeType();
        if (!TextUtils.isEmpty(mime)) {
            return mime;
        }
        if (isVideo) {
            return "video/mp4";
        }
        if (isVoice) {
            return "audio/ogg";
        }
        return "image/jpeg";
    }

    private static String resolveExtension(String mime, boolean isVideo, boolean isVoice) {
        if (isVideo) {
            return mime.contains("webm") ? ".webm" : ".mp4";
        }
        if (isVoice) {
            return ".ogg";
        }
        if (mime.contains("png")) {
            return ".png";
        }
        if (mime.contains("webp")) {
            return ".webp";
        }
        return ".jpg";
    }

    private static void persistToMediaStoreAndVault(
            Context appContext,
            TLRPC.Message msg,
            File source,
            boolean isVideo,
            boolean isVoice,
            String mime,
            String ext
    ) {
        new Thread(() -> {
            boolean saved = false;
            try {
                String fileName = String.format(Locale.US, "Vayu_%d_%d%s", msg.id, System.currentTimeMillis(), ext);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentResolver resolver = appContext.getContentResolver();
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                    cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                    String baseDir = isVideo ? Environment.DIRECTORY_MOVIES : (isVoice ? Environment.DIRECTORY_MUSIC : Environment.DIRECTORY_PICTURES);
                    cv.put(MediaStore.MediaColumns.RELATIVE_PATH, baseDir + "/Vayu");
                    cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                    Uri collection = isVideo
                            ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                            : (isVoice ? MediaStore.Audio.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                    Uri itemUri = resolver.insert(collection, cv);
                    if (itemUri != null) {
                        try (FileInputStream in = new FileInputStream(source);
                             OutputStream out = resolver.openOutputStream(itemUri)) {
                            if (out != null) {
                                copy(in, out);
                                saved = true;
                            }
                        }
                        cv.clear();
                        cv.put(MediaStore.MediaColumns.IS_PENDING, 0);
                        resolver.update(itemUri, cv, null, null);
                    }
                } else {
                    String baseDir = isVideo ? Environment.DIRECTORY_MOVIES : (isVoice ? Environment.DIRECTORY_MUSIC : Environment.DIRECTORY_PICTURES);
                    File base = Environment.getExternalStoragePublicDirectory(baseDir);
                    File dir = new File(base, "Vayu");
                    if (!dir.exists()) {
                        dir.mkdirs();
                    }
                    File dst = new File(dir, fileName);
                    try (FileInputStream in = new FileInputStream(source);
                         FileOutputStream out = new FileOutputStream(dst)) {
                        copy(in, out);
                        saved = true;
                    }
                }
                if (VayuConfig.isSaveTtlMediaEnabled()) {
                    File vaultDir = AyuMessageUtils.getAttachmentsDirectory();
                    if (vaultDir != null) {
                        if (!vaultDir.exists()) {
                            vaultDir.mkdirs();
                        }
                        File vaultDst = new File(vaultDir, "ttl_" + msg.id + "_" + source.getName());
                        try (FileInputStream in = new FileInputStream(source);
                             FileOutputStream out = new FileOutputStream(vaultDst)) {
                            copy(in, out);
                        }
                    }
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
            final boolean ok = saved;
            final String label = ok ? (isVideo || isVoice ? "Media downloaded" : "Image downloaded") : "Media unavailable or expired";
            showToast(appContext, label);
        }).start();
    }

    private static void showToast(Context context, String text) {
        AndroidUtilities.runOnUIThread(() -> {
            try {
                Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
            } catch (Throwable ignored) {
            }
        });
    }

    private static void copy(FileInputStream in, OutputStream out) throws Exception {
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
    }
}

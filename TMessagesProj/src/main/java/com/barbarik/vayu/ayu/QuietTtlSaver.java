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
        if (context == null || messageObject == null || messageObject.messageOwner == null) {
            return;
        }
        TLRPC.Message msg = messageObject.messageOwner;
        if (msg.media == null) {
            Toast.makeText(context, "Media unavailable or expired", Toast.LENGTH_SHORT).show();
            return;
        }
        if (msg.media.photo instanceof TLRPC.TL_photoEmpty || msg.media.document instanceof TLRPC.TL_documentEmpty) {
            Toast.makeText(context, "Media unavailable or expired", Toast.LENGTH_SHORT).show();
            return;
        }
        final boolean isVideo = msg.media instanceof TLRPC.TL_messageMediaDocument && messageObject.isVideo();
        final String mime = resolveMimeType(messageObject, isVideo);
        File existing = FileLoader.getInstance(account).getPathToMessage(msg);
        if (existing != null && existing.exists() && existing.length() > 0L) {
            persistToMediaStoreAndVault(context, account, msg, existing, isVideo, mime);
            return;
        }
        if (msg.media instanceof TLRPC.TL_messageMediaPhoto && msg.media.photo != null) {
            TLRPC.PhotoSize best = FileLoader.getClosestPhotoSizeWithSize(msg.media.photo.sizes, 1280);
            if (best == null) {
                Toast.makeText(context, "Media unavailable or expired", Toast.LENGTH_SHORT).show();
                return;
            }
            String expectedName = FileLoader.getAttachFileName(best);
            NotificationCenter.NotificationCenterDelegate[] holder = new NotificationCenter.NotificationCenterDelegate[1];
            holder[0] = (id, acc, args) -> {
                if (id == NotificationCenter.fileLoaded && args != null && args.length > 0 && TextUtils.equals(expectedName, String.valueOf(args[0]))) {
                    NotificationCenter.getInstance(account).removeObserver(holder[0], NotificationCenter.fileLoaded);
                    NotificationCenter.getInstance(account).removeObserver(holder[0], NotificationCenter.fileLoadFailed);
                    File f = args.length > 1 && args[1] instanceof File ? (File) args[1] : FileLoader.getInstance(account).getPathToAttach(best);
                    if (f != null && f.exists()) {
                        persistToMediaStoreAndVault(context, account, msg, f, false, "image/jpeg");
                    } else {
                        AndroidUtilities.runOnUIThread(() -> Toast.makeText(context, "Media unavailable or expired", Toast.LENGTH_SHORT).show());
                    }
                } else if (id == NotificationCenter.fileLoadFailed && args != null && args.length > 0 && TextUtils.equals(expectedName, String.valueOf(args[0]))) {
                    NotificationCenter.getInstance(account).removeObserver(holder[0], NotificationCenter.fileLoaded);
                    NotificationCenter.getInstance(account).removeObserver(holder[0], NotificationCenter.fileLoadFailed);
                    AndroidUtilities.runOnUIThread(() -> Toast.makeText(context, "Media unavailable or expired", Toast.LENGTH_SHORT).show());
                }
            };
            NotificationCenter.getInstance(account).addObserver(holder[0], NotificationCenter.fileLoaded);
            NotificationCenter.getInstance(account).addObserver(holder[0], NotificationCenter.fileLoadFailed);
            FileLoader.getInstance(account).loadFile(ImageLocation.getForPhoto(best, msg.media.photo), msg, "jpg", FileLoader.PRIORITY_HIGH, 0);
        } else if (msg.media instanceof TLRPC.TL_messageMediaDocument && msg.media.document != null) {
            TLRPC.Document doc = msg.media.document;
            String expectedName = FileLoader.getAttachFileName(doc);
            NotificationCenter.NotificationCenterDelegate[] holder = new NotificationCenter.NotificationCenterDelegate[1];
            holder[0] = (id, acc, args) -> {
                if (id == NotificationCenter.fileLoaded && args != null && args.length > 0 && TextUtils.equals(expectedName, String.valueOf(args[0]))) {
                    NotificationCenter.getInstance(account).removeObserver(holder[0], NotificationCenter.fileLoaded);
                    NotificationCenter.getInstance(account).removeObserver(holder[0], NotificationCenter.fileLoadFailed);
                    File f = args.length > 1 && args[1] instanceof File ? (File) args[1] : FileLoader.getInstance(account).getPathToAttach(doc);
                    if (f != null && f.exists()) {
                        persistToMediaStoreAndVault(context, account, msg, f, isVideo, mime);
                    } else {
                        AndroidUtilities.runOnUIThread(() -> Toast.makeText(context, "Media unavailable or expired", Toast.LENGTH_SHORT).show());
                    }
                } else if (id == NotificationCenter.fileLoadFailed && args != null && args.length > 0 && TextUtils.equals(expectedName, String.valueOf(args[0]))) {
                    NotificationCenter.getInstance(account).removeObserver(holder[0], NotificationCenter.fileLoaded);
                    NotificationCenter.getInstance(account).removeObserver(holder[0], NotificationCenter.fileLoadFailed);
                    AndroidUtilities.runOnUIThread(() -> Toast.makeText(context, "Media unavailable or expired", Toast.LENGTH_SHORT).show());
                }
            };
            NotificationCenter.getInstance(account).addObserver(holder[0], NotificationCenter.fileLoaded);
            NotificationCenter.getInstance(account).addObserver(holder[0], NotificationCenter.fileLoadFailed);
            FileLoader.getInstance(account).loadFile(doc, msg, FileLoader.PRIORITY_HIGH, 0);
        } else {
            Toast.makeText(context, "Media unavailable or expired", Toast.LENGTH_SHORT).show();
        }
    }

    private static String resolveMimeType(MessageObject mo, boolean isVideo) {
        String mime = mo.getMimeType();
        if (!TextUtils.isEmpty(mime)) {
            return mime;
        }
        return isVideo ? "video/mp4" : "image/jpeg";
    }

    private static void persistToMediaStoreAndVault(Context context, int account, TLRPC.Message msg, File source, boolean isVideo, String mime) {
        new Thread(() -> {
            boolean saved = false;
            try {
                String ext = isVideo ? ".mp4" : ".jpg";
                String fileName = String.format(Locale.US, "Vayu_%d_%d%s", msg.id, System.currentTimeMillis(), ext);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentResolver resolver = ApplicationLoader.applicationContext.getContentResolver();
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                    cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                    cv.put(MediaStore.MediaColumns.RELATIVE_PATH, (isVideo ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_PICTURES) + "/Vayu");
                    cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                    Uri collection = isVideo ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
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
                    File base = Environment.getExternalStoragePublicDirectory(isVideo ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_PICTURES);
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
                    File vaultDst = new File(AyuMessageUtils.getAttachmentsDirectory(), "ttl_" + msg.id + "_" + source.getName());
                    try (FileInputStream in = new FileInputStream(source);
                         FileOutputStream out = new FileOutputStream(vaultDst)) {
                        copy(in, out);
                    }
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
            final boolean ok = saved;
            AndroidUtilities.runOnUIThread(() -> Toast.makeText(
                    context,
                    ok ? (isVideo ? "Media downloaded" : "Image downloaded") : "Media unavailable or expired",
                    Toast.LENGTH_SHORT
            ).show());
        }).start();
    }

    private static void copy(FileInputStream in, OutputStream out) throws Exception {
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
    }
}

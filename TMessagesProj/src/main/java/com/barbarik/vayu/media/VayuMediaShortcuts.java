package com.barbarik.vayu.media;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.barbarik.vayu.config.VayuConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

public final class VayuMediaShortcuts {

    private VayuMediaShortcuts() {
    }

    public static boolean isTtlMedia(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return false;
        }
        TLRPC.MessageMedia media = messageObject.messageOwner.media;
        if (media != null && media.ttl_seconds > 0) {
            return true;
        }
        return messageObject.messageOwner.ttl > 0 && messageObject.isSecretMedia();
    }

    public static void copyPhotoToClipboard(Context context, MessageObject messageObject) {
        if (context == null || messageObject == null) {
            return;
        }
        if (isTtlMedia(messageObject) && !VayuConfig.isQuietViewOnceEnabled()) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            File src = FileLoader.getInstance(UserConfig.selectedAccount).getPathToMessage(messageObject.messageOwner);
            copyImageFileToClipboard(context, src);
        });
    }

    public static void copyImageFileToClipboard(Context context, File src) {
        if (context == null || src == null || !src.exists()) {
            AndroidUtilities.runOnUIThread(() ->
                    Toast.makeText(context, "Photo not downloaded yet", Toast.LENGTH_SHORT).show());
            return;
        }
        try {
            File tempDir = new File(context.getFilesDir(), "temp");
            if (!tempDir.exists()) {
                tempDir.mkdirs();
            }
            File copy = new File(tempDir, "vayu_clip_" + System.currentTimeMillis() + ".jpg");
            try (InputStream in = new FileInputStream(src); OutputStream out = new FileOutputStream(copy)) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            }
            Uri uri = FileProvider.getUriForFile(context, BuildConfig.APPLICATION_ID + ".updater.provider", copy);
            AndroidUtilities.runOnUIThread(() -> {
                try {
                    ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        ClipData clip = ClipData.newUri(context.getContentResolver(), "Vayu Photo", uri);
                        cm.setPrimaryClip(clip);
                        Toast.makeText(context, "Photo copied to clipboard", Toast.LENGTH_SHORT).show();
                    }
                } catch (Throwable t) {
                    Toast.makeText(context, "Failed to copy photo", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Throwable t) {
            AndroidUtilities.runOnUIThread(() ->
                    Toast.makeText(context, "Failed to copy photo", Toast.LENGTH_SHORT).show());
        }
    }

    public static void quickSavePhoto(Context context, MessageObject messageObject) {
        if (context == null || messageObject == null) {
            return;
        }
        if (isTtlMedia(messageObject) && !VayuConfig.isQuietViewOnceEnabled()) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            File src = FileLoader.getInstance(UserConfig.selectedAccount).getPathToMessage(messageObject.messageOwner);
            saveImageFile(context, src, "jpg", "image/jpeg", "Photo saved to Pictures/Vayu");
        });
    }

    public static void saveImageFile(Context context, File src, String ext, String mime, String successToast) {
        if (context == null || src == null || !src.exists()) {
            AndroidUtilities.runOnUIThread(() ->
                    Toast.makeText(context, "Media not downloaded yet", Toast.LENGTH_SHORT).show());
            return;
        }
        String name = "VAYU_" + System.currentTimeMillis() + "." + ext;
        boolean ok = writeStreamToPictures(context, name, mime, out -> {
            try (InputStream in = new FileInputStream(src)) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            }
        });
        AndroidUtilities.runOnUIThread(() ->
                Toast.makeText(context, ok ? successToast : "Save failed", Toast.LENGTH_SHORT).show());
    }

    public static void saveStickerAsPng(Context context, MessageObject messageObject) {
        if (context == null || messageObject == null) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            File src = FileLoader.getInstance(UserConfig.selectedAccount).getPathToMessage(messageObject.messageOwner);
            if (src == null || !src.exists()) {
                AndroidUtilities.runOnUIThread(() ->
                        Toast.makeText(context, "Sticker not cached yet", Toast.LENGTH_SHORT).show());
                return;
            }
            Bitmap bmp = BitmapFactory.decodeFile(src.getAbsolutePath());
            if (bmp == null) {
                AndroidUtilities.runOnUIThread(() ->
                        Toast.makeText(context, "Cannot export animated sticker frame", Toast.LENGTH_SHORT).show());
                return;
            }
            saveBitmapAsPng(context, bmp);
            bmp.recycle();
        });
    }

    public static void saveBitmapAsPng(Context context, Bitmap bitmap) {
        if (context == null || bitmap == null || bitmap.isRecycled()) {
            return;
        }
        String name = String.format(Locale.US, "VAYU_STICKER_%d.png", System.currentTimeMillis());
        boolean ok = writeStreamToPictures(context, name, "image/png", out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out));
        AndroidUtilities.runOnUIThread(() ->
                Toast.makeText(context, ok ? "Sticker saved to Pictures/Vayu" : "Failed to save sticker", Toast.LENGTH_SHORT).show());
    }

    private interface StreamWriter {
        void write(OutputStream out) throws Exception;
    }

    private static boolean writeStreamToPictures(Context context, String fileName, String mime, StreamWriter writer) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver cr = context.getContentResolver();
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            cv.put(MediaStore.Images.Media.MIME_TYPE, mime);
            cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Vayu");
            cv.put(MediaStore.Images.Media.IS_PENDING, 1);
            Uri uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) {
                return false;
            }
            try (OutputStream out = cr.openOutputStream(uri)) {
                if (out == null) {
                    cr.delete(uri, null, null);
                    return false;
                }
                writer.write(out);
                out.flush();
            } catch (Exception e) {
                cr.delete(uri, null, null);
                return false;
            }
            ContentValues done = new ContentValues();
            done.put(MediaStore.Images.Media.IS_PENDING, 0);
            cr.update(uri, done, null, null);
            return true;
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Vayu");
        if (!dir.exists() && !dir.mkdirs()) {
            return false;
        }
        File target = new File(dir, fileName);
        try (OutputStream out = new FileOutputStream(target)) {
            writer.write(out);
            out.flush();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

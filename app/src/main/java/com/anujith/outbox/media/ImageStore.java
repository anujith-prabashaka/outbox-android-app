package com.anujith.outbox.media;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.LruCache;

import androidx.core.content.FileProvider;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Date;
import java.util.Locale;

/**
 * Saves message photos into the app's private storage (files/images).
 * Every picked or captured image is resized and re-saved as JPEG, so
 * PNG, WEBP, HEIC etc. all end up in one format the app can always read.
 */
public final class ImageStore {

    private static final int MAX_SIDE = 1600;
    private static final int JPEG_QUALITY = 85;

    // small cache so list thumbnails don't decode the file again on every scroll
    private static final LruCache<String, Bitmap> THUMBS = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private ImageStore() {
    }

    public static String authority(Context context) {
        return context.getPackageName() + ".fileprovider";
    }

    private static File imagesDir(Context context) {
        File dir = new File(context.getFilesDir(), "images");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    /** Temp file the camera app writes the photo into. */
    public static Uri newCameraUri(Context context) throws IOException {
        File dir = new File(context.getCacheDir(), "camera");
        if (!dir.exists()) dir.mkdirs();
        File file = new File(dir, "capture_tmp.jpg");
        if (file.exists()) file.delete();
        file.createNewFile();
        return FileProvider.getUriForFile(context, authority(context), file);
    }

    public static void clearCameraTemp(Context context) {
        File file = new File(new File(context.getCacheDir(), "camera"), "capture_tmp.jpg");
        if (file.exists()) file.delete();
    }

    /**
     * Copies the image behind the uri into private storage.
     * Run this off the main thread - decoding a camera photo can be slow.
     */
    public static File saveFromUri(Context context, Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("Not a readable image");
        }

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_SIDE);
        Bitmap bitmap;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bitmap == null) throw new IOException("Could not decode image");

        bitmap = scaleDown(rotateFromExif(context, uri, bitmap), MAX_SIDE);

        String name = "IMG_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date()) + ".jpg";
        File out = new File(imagesDir(context), name);
        try (OutputStream os = new FileOutputStream(out)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, os);
        }
        bitmap.recycle();
        return out;
    }

    public static void delete(String path) {
        if (path == null) return;
        THUMBS.remove(path);
        File file = new File(path);
        if (file.exists()) file.delete();
    }

    /** Loads a bitmap scaled to roughly the given size in pixels. */
    public static Bitmap load(String path, int targetPx) {
        if (path == null || !new File(path).exists()) return null;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, bounds);

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, targetPx);
        return BitmapFactory.decodeFile(path, opts);
    }

    public static Bitmap thumbnail(String path, int targetPx) {
        Bitmap cached = THUMBS.get(path);
        if (cached != null) return cached;
        Bitmap bitmap = load(path, targetPx);
        if (bitmap != null) THUMBS.put(path, bitmap);
        return bitmap;
    }

    /**
     * Smaller JPEG copy as base64, embedded in the Blogger post
     * (the Blogger API has no separate image upload).
     */
    public static String encodeForUpload(String path, int maxSide, int quality) {
        Bitmap bitmap = load(path, maxSide);
        if (bitmap == null) return null;
        bitmap = scaleDown(bitmap, maxSide);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out);
        bitmap.recycle();
        return Base64.getEncoder().encodeToString(out.toByteArray());
    }

    public static Uri shareUri(Context context, String path) {
        return FileProvider.getUriForFile(context, authority(context), new File(path));
    }

    /** "1.2 MB" / "640 KB" */
    public static String readableSize(long bytes) {
        if (bytes >= 1024 * 1024) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f));
        }
        return Math.max(1, bytes / 1024) + " KB";
    }

    /** Total size of the database file plus all saved photos. */
    public static long storageUsed(Context context, String dbName) {
        long total = context.getDatabasePath(dbName).length();
        File[] files = imagesDir(context).listFiles();
        if (files != null) {
            for (File f : files) total += f.length();
        }
        return total;
    }

    // ---- helpers ----

    private static int sampleSize(int width, int height, int target) {
        int sample = 1;
        while (width / (sample * 2) >= target || height / (sample * 2) >= target) {
            sample *= 2;
        }
        return sample;
    }

    // Camera photos are often stored sideways with an EXIF flag, so fix that here
    private static Bitmap rotateFromExif(Context context, Uri uri, Bitmap bitmap) {
        int degrees = 0;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in != null) {
                int o = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL);
                if (o == ExifInterface.ORIENTATION_ROTATE_90) degrees = 90;
                else if (o == ExifInterface.ORIENTATION_ROTATE_180) degrees = 180;
                else if (o == ExifInterface.ORIENTATION_ROTATE_270) degrees = 270;
            }
        } catch (IOException ignored) {
            // no EXIF data - keep as is
        }
        if (degrees == 0) return bitmap;
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        if (rotated != bitmap) bitmap.recycle();
        return rotated;
    }

    private static Bitmap scaleDown(Bitmap bitmap, int maxSide) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        if (w <= maxSide && h <= maxSide) return bitmap;
        float scale = (float) maxSide / Math.max(w, h);
        Bitmap scaled = Bitmap.createScaledBitmap(bitmap, Math.round(w * scale), Math.round(h * scale), true);
        if (scaled != bitmap) bitmap.recycle();
        return scaled;
    }
}

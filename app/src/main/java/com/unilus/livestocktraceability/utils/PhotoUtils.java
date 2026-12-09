package com.unilus.livestocktraceability.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.LruCache;

import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Animal photos live only on the device, in the app's private storage (never uploaded). */
public final class PhotoUtils {
    private static final int MAX_SIDE = 1024;
    private static final int JPEG_QUALITY = 80;
    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(24);

    private PhotoUtils() {
    }

    private static File dir(Context c) {
        File d = new File(c.getFilesDir(), "animal_photos");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    /** Decodes, rotates upright, downsizes to max 1024px and saves as JPEG. Returns the new file path. */
    public static String saveCompressed(Context c, Uri source, String animalId) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = c.getContentResolver().openInputStream(source)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bmp;
        try (InputStream in = c.getContentResolver().openInputStream(source)) {
            bmp = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bmp == null) {
            throw new IOException("Couldn't read that image");
        }

        int rotation = 0;
        try (InputStream in = c.getContentResolver().openInputStream(source)) {
            int o = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            rotation = o == ExifInterface.ORIENTATION_ROTATE_90 ? 90
                    : o == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                    : o == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
        } catch (Exception ignored) {
        }
        float scale = Math.min(1f, (float) MAX_SIDE / Math.max(bmp.getWidth(), bmp.getHeight()));
        if (rotation != 0 || scale < 1f) {
            Matrix m = new Matrix();
            m.postRotate(rotation);
            m.postScale(scale, scale);
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
        }

        // Unique name per save so cached thumbnails never go stale; remove the previous photo.
        File[] old = dir(c).listFiles((d, n) -> n.startsWith(animalId + "_"));
        File out = new File(dir(c), animalId + "_" + System.currentTimeMillis() + ".jpg");
        try (FileOutputStream fos = new FileOutputStream(out)) {
            bmp.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos);
        }
        if (old != null) {
            for (File f : old) {
                f.delete();
            }
        }
        return out.getAbsolutePath();
    }

    /** Small decoded copy for lists / avatars, or null if there is no (readable) photo on this device. */
    public static Bitmap loadThumb(String path, int px) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        String key = path + "@" + px;
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        File f = new File(path);
        if (!f.exists()) {
            return null; // e.g. record synced from another phone
        }
        BitmapFactory.Options b = new BitmapFactory.Options();
        b.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, b);
        int sample = 1;
        while (Math.min(b.outWidth, b.outHeight) / (sample * 2) >= px) {
            sample *= 2;
        }
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        Bitmap bmp = BitmapFactory.decodeFile(path, o);
        if (bmp != null) {
            CACHE.put(key, bmp);
        }
        return bmp;
    }
}

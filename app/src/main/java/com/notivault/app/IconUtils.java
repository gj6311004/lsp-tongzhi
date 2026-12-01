package com.notivault.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import java.security.MessageDigest;
import java.util.Locale;

/** Drawable -> Bitmap，以及包名到文件名的稳定映射 */
public final class IconUtils {

    private IconUtils() {
    }

    public static Bitmap toBitmap(Drawable drawable, int size) {
        if (drawable == null || size <= 0) {
            return null;
        }
        try {
            if (drawable instanceof BitmapDrawable) {
                Bitmap src = ((BitmapDrawable) drawable).getBitmap();
                if (src != null && src.getWidth() > 0 && src.getHeight() > 0) {
                    return Bitmap.createScaledBitmap(src, size, size, true);
                }
            }
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            drawable.setBounds(0, 0, size, size);
            drawable.draw(canvas);
            return bitmap;
        } catch (Throwable t) {
            return null;
        }
    }

    public static String hash(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(value.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format(Locale.US, "%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(Math.abs(value.hashCode()));
        }
    }
}

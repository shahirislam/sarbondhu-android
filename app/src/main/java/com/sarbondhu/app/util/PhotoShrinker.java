package com.sarbondhu.app.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.exifinterface.media.ExifInterface;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Makes a phone photo small enough to upload quickly: long side at most 1200 px, JPEG. */
public final class PhotoShrinker {

    public static final int MAX_SIDE = 1200;
    private static final int QUALITY = 85;

    private PhotoShrinker() {
    }

    /** Largest power of two that keeps the decoded photo at least maxSide on its long side. */
    public static int sampleSize(int width, int height, int maxSide) {
        int longSide = Math.max(width, height);
        int sample = 1;
        while (longSide / (sample * 2) >= maxSide) {
            sample *= 2;
        }
        return sample;
    }

    /** Final width and height: long side maxSide, aspect kept, never enlarged. */
    public static int[] targetSize(int width, int height, int maxSide) {
        int longSide = Math.max(width, height);
        if (longSide <= maxSide) {
            return new int[]{width, height};
        }
        double scale = (double) maxSide / longSide;
        return new int[]{
                Math.max(1, (int) Math.round(width * scale)),
                Math.max(1, (int) Math.round(height * scale))};
    }

    /** Reads the photo, shrinks it, turns it upright and returns JPEG bytes. Runs off the main thread. */
    public static byte[] shrink(Context context, Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = open(context, uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("Not a readable image");
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_SIDE);
        Bitmap decoded;
        try (InputStream in = open(context, uri)) {
            decoded = BitmapFactory.decodeStream(in, null, options);
        }
        if (decoded == null) {
            throw new IOException("Not a readable image");
        }

        int[] size = targetSize(decoded.getWidth(), decoded.getHeight(), MAX_SIDE);
        Matrix matrix = new Matrix();
        matrix.postScale((float) size[0] / decoded.getWidth(), (float) size[1] / decoded.getHeight());
        int rotation = rotation(context, uri);
        if (rotation != 0) {
            matrix.postRotate(rotation);
        }
        Bitmap result = Bitmap.createBitmap(decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), matrix, true);
        if (result.hasAlpha()) {
            // JPEG has no see-through parts; without this they turn black (e.g. a cut-out bag picture).
            Bitmap flat = Bitmap.createBitmap(result.getWidth(), result.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(flat);
            canvas.drawColor(Color.WHITE);
            canvas.drawBitmap(result, 0, 0, null);
            if (result != decoded) {
                result.recycle();
            }
            result = flat;
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        result.compress(Bitmap.CompressFormat.JPEG, QUALITY, out);
        if (result != decoded) {
            result.recycle();
        }
        decoded.recycle();
        return out.toByteArray();
    }

    private static int rotation(Context context, Uri uri) {
        try (InputStream in = open(context, uri)) {
            switch (new ExifInterface(in).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (IOException e) {
            return 0;
        }
    }

    private static InputStream open(Context context, Uri uri) throws IOException {
        InputStream in = context.getContentResolver().openInputStream(uri);
        if (in == null) {
            throw new IOException("Cannot open " + uri);
        }
        return in;
    }
}

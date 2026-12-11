package com.example.gymtracker.util;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.net.Uri;

import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Копирование выбранного изображения во внутреннее хранилище приложения.
 * Файлы живут в app files dir и удаляются вместе с записью, на которую они привязаны.
 */
public final class PhotoStore {
    private static final int MAX_DIMENSION = 1024;
    private static final int JPEG_QUALITY = 80;
    private static final String PHOTOS_DIR = "set_photos";

    private PhotoStore() {
    }

    public static String save(Context context, Uri sourceUri) throws IOException {
        Bitmap bitmap = decodeScaled(context, sourceUri);
        File dir = new File(context.getFilesDir(), PHOTOS_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Не удалось создать директорию для фото");
        }
        File outFile = new File(dir, "set_" + System.currentTimeMillis() + "_"
                + UUID.randomUUID().toString().substring(0, 6) + ".jpg");
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)) {
                throw new IOException("Не удалось сохранить изображение");
            }
            fos.flush();
        } finally {
            bitmap.recycle();
        }
        return outFile.getAbsolutePath();
    }

    public static void delete(String path) {
        if (path == null || path.isEmpty()) {
            return;
        }
        new File(path).delete();
    }

    public static List<String> all(Context context) {
        File dir = new File(context.getFilesDir(), PHOTOS_DIR);
        List<String> paths = new ArrayList<>();
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                paths.add(file.getAbsolutePath());
            }
        }
        return paths;
    }

    private static Bitmap decodeScaled(Context context, Uri sourceUri) throws IOException {
        ContentResolver resolver = context.getContentResolver();
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream is = resolver.openInputStream(sourceUri)) {
            if (is == null) {
                throw new IOException("Не удалось открыть поток изображения");
            }
            BitmapFactory.decodeStream(is, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("Некорректное изображение");
        }

        int sampleSize = 1;
        int maxSide = Math.max(bounds.outWidth, bounds.outHeight);
        while (sampleSize * 2 <= MAX_DIMENSION / maxSide) {
            sampleSize *= 2;
        }
        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
        decodeOpts.inSampleSize = sampleSize;
        Bitmap bitmap;
        try (InputStream is = resolver.openInputStream(sourceUri)) {
            if (is == null) {
                throw new IOException("Не удалось открыть поток изображения");
            }
            bitmap = BitmapFactory.decodeStream(is, null, decodeOpts);
        }
        if (bitmap == null) {
            throw new IOException("Ошибка декодирования Bitmap");
        }
        return rotateIfRequired(context, sourceUri, bitmap);
    }

    private static Bitmap rotateIfRequired(Context context, Uri sourceUri, Bitmap bitmap)
            throws IOException {
        int orientation = ExifInterface.ORIENTATION_NORMAL;
        try (InputStream exifStream = context.getContentResolver()
                .openInputStream(sourceUri)) {
            if (exifStream != null) {
                ExifInterface exif = new ExifInterface(exifStream);
                orientation = exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            }
        } catch (IOException ignored) {
            // EXIF отсутствует — считаем изображение ориентацией по умолчанию
        }
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                return rotate(bitmap, 90);
            case ExifInterface.ORIENTATION_ROTATE_180:
                return rotate(bitmap, 180);
            case ExifInterface.ORIENTATION_ROTATE_270:
                return rotate(bitmap, 270);
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                Matrix flipH = new Matrix();
                flipH.postScale(-1, 1);
                return transform(bitmap, flipH);
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                Matrix flipV = new Matrix();
                flipV.postRotate(180);
                return transform(bitmap, flipV);
            default:
                return bitmap;
        }
    }

    private static Bitmap rotate(Bitmap bitmap, int degrees) {
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        return transform(bitmap, matrix);
    }

    private static Bitmap transform(Bitmap bitmap, Matrix matrix) {
        RectF rect = new RectF(0, 0, bitmap.getWidth(), bitmap.getHeight());
        matrix.mapRect(rect);
        int width = Math.max(1, Math.round(Math.abs(rect.width())));
        int height = Math.max(1, Math.round(Math.abs(rect.height())));
        Bitmap result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        canvas.drawBitmap(bitmap, matrix, null);
        return result;
    }
}



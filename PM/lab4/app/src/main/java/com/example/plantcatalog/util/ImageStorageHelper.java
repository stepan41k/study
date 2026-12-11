package com.example.plantcatalog.util;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.UUID;

public final class ImageStorageHelper {

    public static final int MAX_DIMENSION = 1024;
    public static final int JPEG_QUALITY = 80;
    private static final String IMAGES_DIR = "images";
    private static final String CAMERA_CACHE_DIR = "camera";

    private ImageStorageHelper() {
    }

    /**
     * Two-stage decoding + EXIF rotation + proportional scaling + JPEG 80% compression
     * into internal app storage (Context.getFilesDir/images/).
     */
    public static String saveCompressedImage(Context context, Uri sourceUri) throws IOException {
        ContentResolver resolver = context.getContentResolver();

        // Step 1: Read dimensions without allocating pixel memory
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

        // Read EXIF orientation if available
        int exifOrientation = ExifInterface.ORIENTATION_NORMAL;
        try (InputStream exifStream = resolver.openInputStream(sourceUri)) {
            if (exifStream != null) {
                ExifInterface exif = new ExifInterface(exifStream);
                exifOrientation = exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                );
            }
        } catch (IOException ignored) {
            // Non-JPEG or missing EXIF is fine
        }

        // Step 2: Decode subsampled bitmap directly
        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
        decodeOpts.inSampleSize = calculateInSampleSize(bounds, MAX_DIMENSION, MAX_DIMENSION);
        Bitmap decoded;
        try (InputStream is = resolver.openInputStream(sourceUri)) {
            if (is == null) {
                throw new IOException("Не удалось декодировать изображение");
            }
            decoded = BitmapFactory.decodeStream(is, null, decodeOpts);
        }

        if (decoded == null) {
            throw new IOException("Ошибка декодирования Bitmap");
        }

        Bitmap oriented = applyExifOrientation(decoded, exifOrientation);
        if (oriented != decoded) {
            decoded.recycle();
        }

        Bitmap finalBitmap = scaleDownIfNeeded(oriented, MAX_DIMENSION);
        if (finalBitmap != oriented) {
            oriented.recycle();
        }

        // Step 3: Compress and write to internal storage
        File imagesDir = new File(context.getFilesDir(), IMAGES_DIR);
        if (!imagesDir.exists() && !imagesDir.mkdirs()) {
            finalBitmap.recycle();
            throw new IOException("Не удалось создать директорию изображений");
        }

        File outFile = new File(imagesDir, "plant_" + System.currentTimeMillis() + "_"
                + UUID.randomUUID().toString().substring(0, 6) + ".jpg");
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            if (!finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)) {
                throw new IOException("Ошибка сжатия JPEG");
            }
            fos.flush();
        } finally {
            finalBitmap.recycle();
        }

        return outFile.getAbsolutePath();
    }

    public static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        int height = options.outHeight;
        int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            int halfHeight = height / 2;
            int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight
                    && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    private static Bitmap scaleDownIfNeeded(Bitmap bitmap, int maxDimension) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int maxSide = Math.max(width, height);
        if (maxSide <= maxDimension) {
            return bitmap;
        }
        float scale = (float) maxDimension / maxSide;
        int targetW = Math.max(1, Math.round(width * scale));
        int targetH = Math.max(1, Math.round(height * scale));
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true);
    }

    private static Bitmap applyExifOrientation(Bitmap bitmap, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.postRotate(90);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.postRotate(180);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.postRotate(270);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.postScale(1, -1);
                break;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                matrix.postRotate(90);
                matrix.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                matrix.postRotate(270);
                matrix.postScale(-1, 1);
                break;
            default:
                return bitmap;
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    public static void deleteImageFile(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) {
            return;
        }
        File file = new File(imagePath);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }

    public static Uri createTempCameraUri(Context context) throws IOException {
        File cacheDir = new File(context.getCacheDir(), CAMERA_CACHE_DIR);
        if (!cacheDir.exists() && !cacheDir.mkdirs()) {
            throw new IOException("Не удалось создать временную папку камеры");
        }
        File tempFile = new File(cacheDir, "cam_" + System.currentTimeMillis() + ".jpg");
        return FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".fileprovider",
                tempFile
        );
    }

    public static void cleanupTempCameraUri(Context context, Uri tempUri) {
        if (tempUri == null) return;
        try {
            context.getContentResolver().delete(tempUri, null, null);
        } catch (Exception ignored) {
            // FileProvider does not support delete(); fall back to the real file below.
        }
        String fileName = tempUri.getLastPathSegment();
        if (fileName != null) {
            File tempFile = new File(new File(context.getCacheDir(), CAMERA_CACHE_DIR), fileName);
            if (tempFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                tempFile.delete();
            }
        }
    }

    public static String formatFileSize(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) {
            return "";
        }
        File file = new File(imagePath);
        if (!file.exists()) {
            return "";
        }
        long bytes = file.length();
        if (bytes < 1024) {
            return bytes + " Б";
        }
        double kb = bytes / 1024.0;
        return String.format(Locale.getDefault(), "%.0f КБ", kb);
    }
}

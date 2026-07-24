package com.cybersafety.guardian.features.scan;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.CancellationSignal;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Size;

import java.io.InputStream;
import java.util.Locale;

final class SelectedImageFile {
    final Uri uri;
    final String name;
    final String mimeType;
    final long sizeBytes;

    private SelectedImageFile(Uri uri, String name, String mimeType, long sizeBytes) {
        this.uri = uri;
        this.name = name;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
    }

    static SelectedImageFile read(Context context, Uri uri) throws Exception {
        ContentResolver resolver = context.getContentResolver();
        String name = "screenshot.jpg";
        long size = 0L;
        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) name = cursor.getString(nameIndex);
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex);
            }
        }
        String mime = resolver.getType(uri);
        if (mime == null || !mime.startsWith("image/")) mime = "image/jpeg";
        try (InputStream stream = resolver.openInputStream(uri)) {
            if (stream == null) throw new IllegalStateException("The selected image cannot be opened.");
        }
        return new SelectedImageFile(uri, name, mime, size);
    }

    Bitmap thumbnail(Context context, int width, int height) {
        try {
            Bitmap bitmap;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                bitmap = context.getContentResolver().loadThumbnail(
                        uri, new Size(width, height), new CancellationSignal());
            } else {
                bitmap = MediaStore.Images.Media.getBitmap(context.getContentResolver(), uri);
            }
            if (bitmap == null) return null;
            if (bitmap.getWidth() <= width && bitmap.getHeight() <= height) return bitmap;
            float scale = Math.min(width / (float) bitmap.getWidth(), height / (float) bitmap.getHeight());
            int scaledWidth = Math.max(1, Math.round(bitmap.getWidth() * scale));
            int scaledHeight = Math.max(1, Math.round(bitmap.getHeight() * scale));
            return Bitmap.createScaledBitmap(bitmap, scaledWidth, scaledHeight, true);
        } catch (Exception ignored) {
            return null;
        }
    }

    String readableSize() {
        if (sizeBytes <= 0) return "Unknown";
        if (sizeBytes >= 1024L * 1024L) {
            return String.format(Locale.getDefault(), "%.1f MB", sizeBytes / (1024d * 1024d));
        }
        return String.format(Locale.getDefault(), "%.0f KB", sizeBytes / 1024d);
    }
}

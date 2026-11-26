package com.festival.flyer.postermaker.utils;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.provider.BaseColumns;
import android.provider.MediaStore;
import android.util.Log;

import com.festival.flyer.postermaker.MyApplication;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

public class MailER_SignatureFileUtils {

    private final Context context;
    private final List<String> FILE_EXTN = new ArrayList<>();

    public MailER_SignatureFileUtils(Context context) {
        this.context = context;
    }

    public static Uri getContentUriForImageFromMediaStore(Context context, String path) {
        ContentResolver resolver = context.getContentResolver();
        //Uri photoUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        // to handle hidden images
        Uri photoUri = MediaStore.Files.getContentUri("external");
        Cursor cursor = resolver.query(photoUri, new String[]{BaseColumns._ID}, MediaStore.MediaColumns.DATA + " = ?", new String[]{path}, null);
        if (cursor == null) {
            return Uri.parse(path);
        }
        cursor.moveToFirst();
        if (cursor.isAfterLast()) {
            cursor.close();
            // insert system media db
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DATA, path);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/*");
            return context.getContentResolver().insert(photoUri, values);
        } else {
            @SuppressLint("Range") long id = cursor.getLong(cursor.getColumnIndex(BaseColumns._ID));
            Uri uri = ContentUris.withAppendedId(photoUri, id);
            cursor.close();
            return uri;
        }
    }

    public ArrayList<String> getFilePaths() {
        FILE_EXTN.clear();
        FILE_EXTN.add("png");
        FILE_EXTN.add("PNG");
        FILE_EXTN.add("jpg");
        FILE_EXTN.add("JPG");
        FILE_EXTN.add("jpeg");
        FILE_EXTN.add("JPEG");

        LinkedHashSet<String> uniquePaths = new LinkedHashSet<>();
        java.util.Set<String> seenFileNames = new java.util.HashSet<>();

        // 1. Scan primary app storage directory
        try {
            File directory = new File(MyApplication.getInstance().GetMainPath());
            if (directory.exists() && directory.isDirectory()) {
                File[] listFiles = directory.listFiles();
                if (listFiles != null && listFiles.length > 0) {
                    for (File listFile : listFiles) {
                        String filePath = listFile.getAbsolutePath();
                        String fName = listFile.getName();
                        if (IsSupportedFile(filePath) && !seenFileNames.contains(fName)) {
                            seenFileNames.add(fName);
                            uniquePaths.add(filePath);
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e("SignatureFileUtils", "Error scanning app directory: " + e.getMessage());
        }

        // 2. Scan legacy public Pictures directory (if accessible/existing)
        try {
            String appName = context.getString(com.festival.flyer.postermaker.R.string.app_name);
            File publicDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), appName);
            if (publicDir.exists() && publicDir.isDirectory()) {
                File[] listFiles = publicDir.listFiles();
                if (listFiles != null && listFiles.length > 0) {
                    for (File listFile : listFiles) {
                        String filePath = listFile.getAbsolutePath();
                        String fName = listFile.getName();
                        if (IsSupportedFile(filePath) && !seenFileNames.contains(fName)) {
                            seenFileNames.add(fName);
                            uniquePaths.add(filePath);
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e("SignatureFileUtils", "Error scanning public directory: " + e.getMessage());
        }

        // 3. Scan MediaStore for saved posters (guaranteed on Android 10+ / modern Scoped Storage)
        try {
            Uri collection;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL);
            } else {
                collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            }

            String[] projection = new String[]{
                    MediaStore.Images.Media._ID,
                    MediaStore.Images.Media.DATA
            };

            String appName = context.getString(com.festival.flyer.postermaker.R.string.app_name);
            String selection = MediaStore.Images.Media.DATA + " LIKE ?";
            String[] selectionArgs = new String[]{"%" + appName + "%"};

            try (Cursor cursor = context.getContentResolver().query(collection, projection, selection, selectionArgs, MediaStore.Images.Media.DATE_MODIFIED + " DESC")) {
                if (cursor != null) {
                    int dataColumn = cursor.getColumnIndex(MediaStore.Images.Media.DATA);
                    if (dataColumn != -1) {
                        while (cursor.moveToNext()) {
                            String p = cursor.getString(dataColumn);
                            if (p != null) {
                                String fName = new File(p).getName();
                                if (new File(p).exists() && IsSupportedFile(p) && !seenFileNames.contains(fName)) {
                                    seenFileNames.add(fName);
                                    uniquePaths.add(p);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e("SignatureFileUtils", "Error scanning MediaStore: " + e.getMessage());
        }

        ArrayList<String> filePaths = new ArrayList<>(uniquePaths);
        // Sort newest first (highest lastModified timestamp first)
        filePaths.sort((p1, p2) -> Long.compare(new File(p2).lastModified(), new File(p1).lastModified()));

        return filePaths;
    }

    private boolean IsSupportedFile(String filePath) {
        String ext = filePath.substring((filePath.lastIndexOf(".") + 1)
        );

        return FILE_EXTN.contains(ext.toLowerCase(Locale.getDefault()));

    }

}
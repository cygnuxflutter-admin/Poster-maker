package com.festival.flyer.postermaker.threadTask;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.AsyncTask;
import android.util.Log;

import com.festival.flyer.postermaker.utils.MailER_FileUtils;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;

public class MailER_DlTemplateAsync extends AsyncTask<String, String, String> {

    private static final String TAG = "MailER_DlTemplateAsync";

    @SuppressLint("StaticFieldLeak")
    private final Activity activity;
    private final ArrayList<String> stringArrayList;
    private final OnDownloadTemplateListener onDownloadTemplateListener;

    public interface OnDownloadTemplateListener {
        void onDownloadComplete();
        void onError();
    }

    public MailER_DlTemplateAsync(Activity activity, ArrayList<String> stringArrayList, OnDownloadTemplateListener onDownloadTemplateListener) {
        this.activity = activity;
        this.stringArrayList = stringArrayList;
        this.onDownloadTemplateListener = onDownloadTemplateListener;
    }

    @Override
    protected void onPreExecute() {
        super.onPreExecute();
    }

    @Override
    protected String doInBackground(String... strings) {
        if (stringArrayList == null || stringArrayList.isEmpty()) {
            return "success";
        }
        try {
            File dir = MailER_FileUtils.getRootPath(activity);
            if (dir != null && !dir.exists()) {
                dir.mkdirs();
            }

            for (int i = 0; i < stringArrayList.size(); i++) {
                String uri = stringArrayList.get(i);
                if (uri == null || uri.trim().isEmpty()) {
                    continue;
                }

                String fileName = MailER_FileUtils.getFileName(uri);
                if (fileName == null || fileName.trim().isEmpty()) {
                    continue;
                }

                File file = new File(dir, fileName);

                if (!file.exists()) {
                    try {
                        URL url = new URL(uri);
                        URLConnection urlConnection = url.openConnection();
                        urlConnection.setConnectTimeout(10000);
                        urlConnection.setReadTimeout(15000);
                        urlConnection.connect();

                        try (InputStream input = new BufferedInputStream(url.openStream());
                             OutputStream output = new FileOutputStream(file)) {
                            byte[] data = new byte[1024];
                            int count;
                            while ((count = input.read(data)) != -1) {
                                output.write(data, 0, count);
                            }
                            output.flush();
                        }
                    } catch (Exception fileEx) {
                        Log.e(TAG, "Failed downloading file [" + i + "]: " + uri + " -> " + fileEx.getMessage());
                        // Only fail completely if background image (index 0) fails
                        if (i == 0) {
                            return "error";
                        }
                    }
                }
            }
            return "success";
        } catch (Exception e) {
            Log.e(TAG, "Fatal error in doInBackground: " + e.getMessage());
            return "error";
        }
    }

    @Override
    protected void onPostExecute(String result) {
        super.onPostExecute(result);
        if ("success".equals(result)) {
            onDownloadTemplateListener.onDownloadComplete();
        } else {
            onDownloadTemplateListener.onError();
        }
    }

}

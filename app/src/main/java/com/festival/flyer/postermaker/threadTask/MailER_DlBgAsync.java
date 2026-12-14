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

public class MailER_DlBgAsync extends AsyncTask<String, String, String> {

    private static final String TAG = "MailER_DlBgAsync";

    @SuppressLint("StaticFieldLeak")
    private final Activity activity;
    private final ArrayList<String> stringArrayList;
    private final OnDownloadTemplateListener onDownloadTemplateListener;

    public interface OnDownloadTemplateListener {
        void onDownloadComplete();
        void onError();
    }

    public MailER_DlBgAsync(Activity activity, ArrayList<String> stringArrayList, OnDownloadTemplateListener onDownloadTemplateListener) {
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

                if (!file.exists() || file.length() == 0) {
                    // Download into a temp file and rename only when complete. Before, the data was read from a
                    // second connection (url.openStream()) that ignored the timeouts, and an interrupted download
                    // left a partial file that "file.exists()" then reused forever as a broken background.
                    File tmp = new File(dir, fileName + ".part");
                    try {
                        URL url = new URL(uri);
                        URLConnection urlConnection = url.openConnection();
                        urlConnection.setConnectTimeout(10000);
                        urlConnection.setReadTimeout(15000);

                        try (InputStream input = new BufferedInputStream(urlConnection.getInputStream());
                             OutputStream output = new FileOutputStream(tmp)) {
                            byte[] data = new byte[8192];
                            int count;
                            while ((count = input.read(data)) != -1) {
                                if (isCancelled()) throw new java.io.IOException("cancelled");
                                output.write(data, 0, count);
                            }
                            output.flush();
                        }
                        if (tmp.length() == 0 || (file.exists() && !file.delete()) || !tmp.renameTo(file)) {
                            throw new java.io.IOException("could not finalize " + fileName);
                        }
                    } catch (Exception fileEx) {
                        //noinspection ResultOfMethodCallIgnored
                        tmp.delete();
                        Log.e(TAG, "Failed downloading background: " + uri + " -> " + fileEx.getMessage());
                        return "error";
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

package com.festival.flyer.postermaker.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.activities.MailER_SplashScreen;
import com.festival.flyer.postermaker.models.MailER_NotificationModel;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

public class PostermakerFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "PostermakerFCM";
    private static final String CHANNEL_ID = "postermaker_general";
    private static final String CHANNEL_NAME = "Poster Maker Updates";

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "New FCM Token received: " + token);
        registerTokenWithBackend(token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        Log.d(TAG, "FCM message received from: " + remoteMessage.getFrom());

        Map<String, String> data = remoteMessage.getData();
        RemoteMessage.Notification notification = remoteMessage.getNotification();

        // 1. Extract content safely from notification payload or data payload
        String title = "Poster Maker";
        String body = "";
        String imageUrl = null;
        String campaignId = null;
        String targetScreen = "home";
        String catId = "10";
        String notifId = String.valueOf(System.currentTimeMillis());

        if (notification != null) {
            if (notification.getTitle() != null && !notification.getTitle().isEmpty()) {
                title = notification.getTitle();
            }
            if (notification.getBody() != null && !notification.getBody().isEmpty()) {
                body = notification.getBody();
            }
            if (notification.getImageUrl() != null) {
                imageUrl = notification.getImageUrl().toString();
            }
        }

        if (data != null && !data.isEmpty()) {
            if (data.containsKey("title") && (notification == null || notification.getTitle() == null)) {
                title = data.get("title");
            }
            if (data.containsKey("body") && (notification == null || notification.getBody() == null)) {
                body = data.get("body");
            }
            if (data.containsKey("message") && (body == null || body.isEmpty())) {
                body = data.get("message");
            }
            if (data.containsKey("image_url") && (imageUrl == null || imageUrl.isEmpty())) {
                imageUrl = data.get("image_url");
            }
            if (data.containsKey("big_picture") && (imageUrl == null || imageUrl.isEmpty())) {
                imageUrl = data.get("big_picture");
            }
            if (data.containsKey("image") && (imageUrl == null || imageUrl.isEmpty())) {
                imageUrl = data.get("image");
            }
            if (data.containsKey("campaign_id")) {
                campaignId = data.get("campaign_id");
            }
            if (data.containsKey("notification_id")) {
                notifId = data.get("notification_id");
            }
            if (data.containsKey("target_screen")) {
                targetScreen = data.get("target_screen");
            }
            if (data.containsKey("cat_id")) {
                catId = data.get("cat_id");
            }
        }

        // 2. Persist notification to internal app history
        MailER_NotificationModel model = new MailER_NotificationModel(
                notifId,
                title,
                body,
                imageUrl,
                System.currentTimeMillis()
        );
        MailER_NotificationHelper.saveNotification(getApplicationContext(), model);

        // 3. Display System Notification with rich BigPictureStyle
        showNotification(title, body, imageUrl, campaignId, targetScreen, catId, notifId);

        // 4. Send Confirmed Delivery Telemetry (DISPLAYED) to server
        if (campaignId != null && !campaignId.trim().isEmpty()) {
            MailER_NotificationHelper.trackNotificationEvent(getApplicationContext(), campaignId, "DISPLAYED");
        }
    }

    private void showNotification(String title, String body, String imageUrl, String campaignId,
                                  String targetScreen, String catId, String notifId) {
        createNotificationChannel();

        Intent intent = new Intent(this, MailER_SplashScreen.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("is_from_notification", true);
        intent.putExtra("campaign_id", campaignId != null ? campaignId : "");
        intent.putExtra("target_screen", targetScreen != null ? targetScreen : "");
        intent.putExtra("cat_id", catId != null ? catId : "");
        intent.putExtra("title", title);
        intent.putExtra("body", body);
        intent.putExtra("image_url", imageUrl != null ? imageUrl : "");

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        int reqCode = (int) (System.currentTimeMillis() % 100000);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, reqCode, intent, flags);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.spawner_ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent);

        // Download rich image for BigPictureStyle preview
        Bitmap bitmap = null;
        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            bitmap = downloadBitmap(imageUrl);
        }

        if (bitmap != null) {
            builder.setLargeIcon(bitmap);
            builder.setStyle(new NotificationCompat.BigPictureStyle()
                    .bigPicture(bitmap)
                    .setSummaryText(body));
        } else {
            builder.setStyle(new NotificationCompat.BigTextStyle().bigText(body));
        }

        NotificationManagerCompat manager = NotificationManagerCompat.from(this);
        try {
            manager.notify(reqCode, builder.build());
        } catch (SecurityException se) {
            Log.e(TAG, "Notification permission not granted: " + se.getMessage());
        } catch (Exception e) {
            Log.e(TAG, "Error posting notification: " + e.getMessage());
        }
    }

    private Bitmap downloadBitmap(String urlStr) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(urlStr);
            connection = (HttpURLConnection) url.openConnection();
            connection.setDoInput(true);
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(6000);
            connection.connect();
            InputStream input = connection.getInputStream();
            return BitmapFactory.decodeStream(input);
        } catch (Exception e) {
            Log.w(TAG, "Failed to download notification image: " + e.getMessage());
            return null;
        } finally {
            if (connection != null) {
                try {
                    connection.disconnect();
                } catch (Exception ignored) {}
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Scheduled and promotional updates from Poster Maker");
            channel.enableVibration(true);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private void registerTokenWithBackend(String token) {
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String deviceId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
                URL url = new URL("https://cygnux.in/postermaker/API/V1/DeviceToken/register");
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setDoOutput(true);

                String postData = "device_id=" + java.net.URLEncoder.encode(deviceId != null ? deviceId : "unknown", "UTF-8")
                        + "&fcm_token=" + java.net.URLEncoder.encode(token, "UTF-8")
                        + "&app_version=" + java.net.URLEncoder.encode(com.festival.flyer.postermaker.BuildConfig.VERSION_NAME, "UTF-8")
                        + "&language=en"
                        + "&is_test_device=" + (com.festival.flyer.postermaker.BuildConfig.DEBUG ? "1" : "0");

                try (java.io.OutputStream os = conn.getOutputStream()) {
                    byte[] input = postData.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                int code = conn.getResponseCode();
                Log.d(TAG, "Token registered with backend HTTP code: " + code);
            } catch (Exception e) {
                Log.e(TAG, "Failed to register token with backend: " + e.getMessage());
            } finally {
                if (conn != null) {
                    try {
                        conn.disconnect();
                    } catch (Exception ignored) {}
                }
            }
        }).start();
    }
}

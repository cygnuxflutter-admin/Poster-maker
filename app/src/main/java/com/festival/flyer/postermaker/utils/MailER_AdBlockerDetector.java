package com.festival.flyer.postermaker.utils;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Window;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.festival.flyer.postermaker.R;

import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MailER_AdBlockerDetector {

    public interface AdBlockerCallback {
        void onResult(boolean isAdBlockerActive);
    }

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static Dialog activeDialog = null;

    /**
     * Checks if AdBlocker detection & blocking is enabled in Remote Config
     * Key: "ad_blocker_detection_enabled" (default: false)
     */
    public static boolean isDetectionEnabled(Context context) {
        if (context == null) return false;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("ad_blocker_detection_enabled")) {
                        return root.optBoolean("ad_blocker_detection_enabled", false);
                    }
                    if (root.has("ad_blocker_block_enabled")) {
                        return root.optBoolean("ad_blocker_block_enabled", false);
                    }
                    if (root.has("anti_adblock_enabled")) {
                        return root.optBoolean("anti_adblock_enabled", false);
                    }
                }
                if (rc.getKeysByPrefix("").contains("ad_blocker_detection_enabled")) {
                    return rc.getBoolean("ad_blocker_detection_enabled");
                }
            }
        } catch (Exception ignored) {}
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        return pref.getBoolean("ad_blocker_detection_enabled", false);
    }

    /**
     * Asynchronously tests whether an Ad Blocker or Private DNS is blocking AdMob endpoints
     */
    public static void checkAdBlocker(final Context context, final AdBlockerCallback callback) {
        if (!isDetectionEnabled(context)) {
            deliverResult(callback, false);
            return;
        }

        executor.execute(() -> {
            boolean isBlocked = false;
            try {
                // 1. Verify general internet connectivity
                boolean hasInternet = checkGeneralConnectivity();
                if (!hasInternet) {
                    deliverResult(callback, false);
                    return;
                }

                // 2. Check AdMob domain accessibility
                isBlocked = checkAdMobDomainBlocked();
            } catch (Exception e) {
                isBlocked = false;
            }
            final boolean finalResult = isBlocked;
            deliverResult(callback, finalResult);
        });
    }

    private static boolean checkGeneralConnectivity() {
        try {
            URL url = new URL("https://clients3.google.com/generate_204");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(2500);
            conn.setReadTimeout(2500);
            conn.setRequestMethod("GET");
            conn.connect();
            int code = conn.getResponseCode();
            return (code == 200 || code == 204);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean checkAdMobDomainBlocked() {
        String[] adHosts = {
                "pagead2.googlesyndication.com",
                "googleads.g.doubleclick.net"
        };

        for (String host : adHosts) {
            try {
                InetAddress address = InetAddress.getByName(host);
                if (address == null) return true;
                String ip = address.getHostAddress();
                if (ip == null || ip.equals("0.0.0.0") || ip.equals("127.0.0.1") || address.isLoopbackAddress()) {
                    return true; // Sinkholed to local host by Private DNS or hosts file
                }

                URL url = new URL("https://" + host + "/pagead/js/adsbygoogle.js");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(2000);
                conn.setReadTimeout(2000);
                conn.connect();
                conn.getResponseCode();
            } catch (java.net.UnknownHostException e) {
                return true; // Domain resolution blocked by AdBlocker DNS
            } catch (java.net.ConnectException e) {
                return true; // Connection refused by AdBlocker VPN
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    private static void deliverResult(AdBlockerCallback callback, boolean result) {
        if (callback != null) {
            mainHandler.post(() -> callback.onResult(result));
        }
    }

    /**
     * Displays a strict, non-cancelable dialog blocking access until AdBlocker is disabled
     */
    public static void showAdBlockerDialog(@NonNull final Activity activity, @NonNull final Runnable onResolved) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        mainHandler.post(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;

            if (activeDialog != null && activeDialog.isShowing()) {
                return;
            }

            try {
                Dialog dialog = new Dialog(activity);
                dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
                dialog.setContentView(R.layout.spawner_dialog_ad_blocker);
                dialog.setCancelable(false);
                dialog.setCanceledOnTouchOutside(false);

                if (dialog.getWindow() != null) {
                    dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                    DisplayMetrics dm = activity.getResources().getDisplayMetrics();
                    int width = (int) (dm.widthPixels * 0.90);
                    dialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
                }

                TextView btnSettings = dialog.findViewById(R.id.btn_adblock_settings);
                TextView btnRetry = dialog.findViewById(R.id.btn_adblock_retry);
                TextView btnExit = dialog.findViewById(R.id.btn_adblock_exit);

                if (btnSettings != null) {
                    btnSettings.setOnClickListener(v -> {
                        try {
                            Intent intent = new Intent(Settings.ACTION_WIRELESS_SETTINGS);
                            activity.startActivity(intent);
                        } catch (Exception e1) {
                            try {
                                Intent intent = new Intent(Settings.ACTION_SETTINGS);
                                activity.startActivity(intent);
                            } catch (Exception ignored) {}
                        }
                    });
                }

                if (btnRetry != null) {
                    btnRetry.setOnClickListener(v -> {
                        btnRetry.setEnabled(false);
                        btnRetry.setText("Checking...");

                        checkAdBlocker(activity, isStillBlocked -> {
                            if (activity.isFinishing() || activity.isDestroyed()) return;

                            if (isStillBlocked) {
                                btnRetry.setEnabled(true);
                                btnRetry.setText("Check Again");
                                Toast.makeText(activity, "Ad Blocker is still active. Please turn it off to continue.", Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(activity, "Ad Blocker disabled! Welcome.", Toast.LENGTH_SHORT).show();
                                try {
                                    if (dialog.isShowing()) {
                                        dialog.dismiss();
                                    }
                                } catch (Exception ignored) {}
                                activeDialog = null;
                                onResolved.run();
                            }
                        });
                    });
                }

                if (btnExit != null) {
                    btnExit.setOnClickListener(v -> {
                        try {
                            if (dialog.isShowing()) {
                                dialog.dismiss();
                            }
                        } catch (Exception ignored) {}
                        activeDialog = null;
                        activity.finishAffinity();
                        System.exit(0);
                    });
                }

                activeDialog = dialog;
                dialog.show();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    public static void dismissDialog() {
        mainHandler.post(() -> {
            try {
                if (activeDialog != null && activeDialog.isShowing()) {
                    activeDialog.dismiss();
                }
            } catch (Exception ignored) {}
            activeDialog = null;
        });
    }
}

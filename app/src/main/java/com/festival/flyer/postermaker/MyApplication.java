package com.festival.flyer.postermaker;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.View;
import android.view.Display;
import android.view.WindowManager;

import androidx.annotation.NonNull;

import com.facebook.ads.AudienceNetworkAds;
import com.festival.flyer.postermaker.activities.MailER_SplashScreen;
import com.festival.flyer.postermaker.adManager.MailER_AppOpenManager;
import com.festival.flyer.postermaker.adManager.MailER_InterstitialAdManager;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.RequestConfiguration;
import com.onesignal.OneSignal;
import com.onesignal.debug.LogLevel;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class MyApplication extends android.app.Application {

    public static Context context;
    public static MyApplication myApplication;

    public static boolean isShowingAppOpen = true, isAdsSplash = true;
    public MailER_AppOpenManager appOpenManager;
    private MailER_InterstitialAdManager interstitialAdManager;
    public static MyApplication mInstance;

    public static void showInterstitialAd(Activity activity, MailER_InterstitialAdManager.OnAdLoadInterface onAdLoadInterface) {
        if (activity == null || activity.isFinishing()) {
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }
        MailER_InterstitialAdManager manager = ((MyApplication) activity.getApplication()).getInterstitialAdManager();
        if (manager == null) {
            android.util.Log.e("[ADS_LOG]", "CRITICAL: InterstitialAdManager is NULL! loadInterstitialAd() was not called.");
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }
        manager.showAdIfAvailable(activity, onAdLoadInterface);
    }

    /** Use for Back navigation: controlled separately by Remote Config "back_press_interstitial" (default off). */
    public static void showBackPressInterstitialAd(Activity activity, MailER_InterstitialAdManager.OnAdLoadInterface onAdLoadInterface) {
        if (activity == null || activity.isFinishing()) {
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }
        ((MyApplication) activity.getApplication()).getInterstitialAdManager().showBackPressAdIfAvailable(activity, onAdLoadInterface);
    }

    public static void showInterstitialAdWithOutCount(Activity activity, MailER_InterstitialAdManager.OnAdLoadInterface onAdLoadInterface) {
        if (activity == null || activity.isFinishing()) {
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }
        MailER_InterstitialAdManager manager = ((MyApplication) activity.getApplication()).getInterstitialAdManager();
        if (manager == null) {
            android.util.Log.e("[ADS_LOG]", "CRITICAL: InterstitialAdManager is NULL! loadInterstitialAd() was not called.");
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }
        manager.showInterstitialAd(activity, onAdLoadInterface);
    }

    public static void showEditInterstitialAd(Activity activity, MailER_InterstitialAdManager.OnAdLoadInterface onAdLoadInterface) {
        if (activity == null || activity.isFinishing()) {
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }
        MailER_InterstitialAdManager manager = ((MyApplication) activity.getApplication()).getInterstitialAdManager();
        if (manager == null) {
            android.util.Log.e("[ADS_LOG]", "CRITICAL: Edit InterstitialAdManager is NULL!");
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }
        manager.showEDitAdIfAvailable(activity, onAdLoadInterface);
    }

    public static void showSearchInterstitialAd(Activity activity, MailER_InterstitialAdManager.OnAdLoadInterface onAdLoadInterface) {
        if (activity == null || activity.isFinishing()) {
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }
        MailER_InterstitialAdManager manager = ((MyApplication) activity.getApplication()).getInterstitialAdManager();
        if (manager == null) {
            android.util.Log.e("[ADS_LOG]", "CRITICAL: Search InterstitialAdManager is NULL!");
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }
        manager.showSearchAdIfAvailable(activity, onAdLoadInterface);
    }

    public MailER_InterstitialAdManager getInterstitialAdManager() {
        if (interstitialAdManager == null) {
            interstitialAdManager = new MailER_InterstitialAdManager(this);
        }
        return interstitialAdManager;
    }

    public void loadInterstitialAd() {
        android.util.Log.e("[ADS_LOG]", ">>> loadInterstitialAd() called. Manager is " + (interstitialAdManager == null ? "NULL (will create)" : "ALREADY EXISTS"));
        if (interstitialAdManager == null)
            interstitialAdManager = new MailER_InterstitialAdManager(MyApplication.this);
        interstitialAdManager.loadAd();
    }

    public static boolean isScreenshotAllowed(Context ctx) {
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                // 1. Check Master Config JSON (postermaker / app_ad_config)
                String masterJson = com.festival.flyer.postermaker.utils.MailER_PreferenceClass.getMasterConfigJson(rc);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("screenshot_enabled")) {
                        return root.optBoolean("screenshot_enabled", true);
                    } else if (root.has("screenshot")) {
                        org.json.JSONObject scObj = root.optJSONObject("screenshot");
                        if (scObj != null) {
                            return scObj.optBoolean("enabled", true);
                        }
                    } else if (root.has("allow_screenshot")) {
                        return root.optBoolean("allow_screenshot", true);
                    } else if (root.has("disable_screenshots")) {
                        return !root.optBoolean("disable_screenshots", false);
                    }
                }

                // 2. Standalone Remote Key (ONLY if from remote server, not just in defaults)
                if (rc.getValue("screenshot_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean("screenshot_enabled");
                }
                if (rc.getValue("allow_screenshot").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean("allow_screenshot");
                }
                if (rc.getValue("disable_screenshots").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return !rc.getBoolean("disable_screenshots");
                }
            }
        } catch (Exception ignored) {}

        try {
            com.festival.flyer.postermaker.utils.MailER_PreferenceClass pref = new com.festival.flyer.postermaker.utils.MailER_PreferenceClass(ctx);
            // Default: true (screenshots allowed/enabled by default)
            return pref.getBoolean("screenshot_enabled", true);
        } catch (Exception e) {
            return true;
        }
    }

    public static void applyScreenshotSecurity(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        activity.runOnUiThread(() -> {
            try {
                boolean isAllowed = isScreenshotAllowed(activity);
                if (isAllowed) {
                    // Remote Config has true: Screenshot is allowed / enabled (chalu)
                    activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
                } else {
                    // Remote Config has false: Screenshot is blocked / disabled (banth)
                    activity.getWindow().setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE
                    );
                }
            } catch (Exception ignored) {}
        });
    }

    private Activity currentActivity;
    private android.app.Dialog noInternetDialog;

    /**
     * Banner lifecycle for every screen in one place: pause refresh when the screen is covered (screens in the back
     * stack kept refreshing banners nobody could see), resume on return, destroy with the screen (most screens never
     * destroyed their AdView). Pause/resume/destroy are safe to call more than once.
     */
    private static void forEachBanner(Activity activity, java.util.function.Consumer<com.google.android.gms.ads.AdView> action) {
        try {
            if (activity == null || activity.getWindow() == null) return;
            if (activity.getClass().getName().contains("com.google.android.gms.ads")) return;
            java.util.ArrayDeque<android.view.View> queue = new java.util.ArrayDeque<>();
            queue.add(activity.getWindow().getDecorView());
            while (!queue.isEmpty()) {
                android.view.View v = queue.poll();
                if (v instanceof com.google.android.gms.ads.AdView) {
                    action.accept((com.google.android.gms.ads.AdView) v);
                } else if (v instanceof android.view.ViewGroup) {
                    android.view.ViewGroup g = (android.view.ViewGroup) v;
                    for (int i = 0; i < g.getChildCount(); i++) queue.add(g.getChildAt(i));
                }
            }
        } catch (Exception ignored) {}
    }

    private static void destroyNativeAdViews(Activity activity) {
        try {
            if (activity == null || activity.getWindow() == null) return;
            if (activity.getClass().getName().contains("com.google.android.gms.ads")) return;
            java.util.ArrayDeque<android.view.View> queue = new java.util.ArrayDeque<>();
            queue.add(activity.getWindow().getDecorView());
            while (!queue.isEmpty()) {
                android.view.View v = queue.poll();
                if (v instanceof com.google.android.gms.ads.nativead.NativeAdView) {
                    ((com.google.android.gms.ads.nativead.NativeAdView) v).destroy();
                } else if (v instanceof android.view.ViewGroup) {
                    android.view.ViewGroup g = (android.view.ViewGroup) v;
                    for (int i = 0; i < g.getChildCount(); i++) queue.add(g.getChildAt(i));
                }
            }
        } catch (Exception ignored) {}
    }

    public static boolean isActivityInForegroundOrUnderAd(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return false;
        }
        if (mInstance == null) {
            return true;
        }
        if (mInstance.currentActivity == null) {
            // No started activity: the app is in the background (Gallery/Camera/Share/Home screen). A native ad that
            // arrives now would get no impression, so report "not visible" and let the caller park it for reuse.
            return false;
        }
        if (mInstance.currentActivity == activity) {
            return true;
        }
        String curName = mInstance.currentActivity.getClass().getName();
        return curName.contains("AdActivity") || curName.contains("com.google.android.gms.ads");
    }

    @Override
    public void onCreate() {
        super.onCreate();
        mInstance = this;

        myApplication = this;
        context = this;


        // Create Global Push Notification Channel (Android 8.0+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            android.app.NotificationChannel channel = new android.app.NotificationChannel(
                    "postermaker_general",
                    "Poster Maker Updates",
                    android.app.NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Poster Maker Push Notifications");
            channel.enableVibration(true);
            android.app.NotificationManager manager = getSystemService(android.app.NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        // OneSignal Initialization
        OneSignal.getDebug().setLogLevel(LogLevel.VERBOSE);
        OneSignal.initWithContext(this, "43959a09-0f52-41be-a5b7-eda74bdbc1b6");

        // OneSignal Notification Click Handler to redirect inside app
        OneSignal.getNotifications().addClickListener(event -> {
            if (event.getNotification() != null) {
                String notifId = event.getNotification().getNotificationId();
                if (notifId != null) {
                    com.festival.flyer.postermaker.utils.MailER_NotificationHelper.markNotificationAsRead(context, notifId);
                }
            }
            Intent intent = new Intent(context, MailER_SplashScreen.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            context.startActivity(intent);
        });

        if (BuildConfig.DEBUG) {
            List<String> testDeviceIds = Arrays.asList(
                    AdRequest.DEVICE_ID_EMULATOR,
                    "9EB1C89D5458256B2C93F844BAAC93F5"
            );
            RequestConfiguration configuration = new RequestConfiguration.Builder()
                    .setTestDeviceIds(testDeviceIds)
                    .build();
            MobileAds.setRequestConfiguration(configuration);
        }

        // Initialize the Mobile Ads SDK only once consent allows ads (returning users / no consent needed).
        // New users who must see the consent form are initialized by MailER_ConsentGate after they answer.
        com.festival.flyer.postermaker.adManager.MailER_ConsentGate.initializeAdsIfAllowed(this);

        // Reward ad preload removed from here — now preloads only in screens that use reward ads
        // (PosterEditActivity, TemplateSelectionActivity, BackgroundSelectionActivity, LikedTemplatesActivity)

        appOpenManager = new MailER_AppOpenManager(this);
        com.festival.flyer.postermaker.utils.MailER_FestivalIconJobService.schedule(this);

        AudienceNetworkAds.initialize(this);

        // Fetch & Print Firebase FCM Token prominently in Logcat
        com.google.firebase.messaging.FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                String token = task.getResult();
                if (com.festival.flyer.postermaker.BuildConfig.DEBUG) android.util.Log.e("FCM_TOKEN", "🔥🔥🔥 FIREBASE FCM TOKEN: " + token);
                if (com.festival.flyer.postermaker.BuildConfig.DEBUG) android.util.Log.e("FCM_TOKEN", "TOKEN_ONLY: " + token);
            } else {
                android.util.Log.e("FCM_TOKEN", "Failed to get FCM Token: ", task.getException());
            }
        });

        // Global Network Monitor Registration
        com.festival.flyer.postermaker.utils.MailER_NetworkMonitor.getInstance().startMonitoring(this);
        com.festival.flyer.postermaker.utils.MailER_NetworkMonitor.getInstance().addListener(isConnected -> {
            if (currentActivity != null && !currentActivity.isFinishing() && !currentActivity.isDestroyed()) {
                if (currentActivity.getClass().getSimpleName().contains("Splash")) {
                    return;
                }
                if (!isConnected) {
                    showNoInternetDialog(currentActivity);
                } else {
                    dismissNoInternetDialog();
                }
            }
        });

        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(@NonNull Activity activity, Bundle savedInstanceState) {
                // Apply Remote Config screenshot security (true = chalu / allowed, false = banth / blocked)
                applyScreenshotSecurity(activity);

                View rootView = activity.getWindow().getDecorView().findViewById(android.R.id.content);
                if (rootView != null) {
                    androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
                        androidx.core.graphics.Insets systemBars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
                        // Don't pad Splash Screen or Crop Activity if we want them full screen
                        if (activity.getClass().getSimpleName().contains("Splash") ) {
                            return insets;
                        }
                        v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                        return androidx.core.view.WindowInsetsCompat.CONSUMED;
                    });
                }
            }
            @Override
            public void onActivityStarted(@NonNull Activity activity) {
                currentActivity = activity;
                applyScreenshotSecurity(activity);
            }
            @Override
            public void onActivityResumed(@NonNull Activity activity) {
                currentActivity = activity;
                applyScreenshotSecurity(activity);

                // Comprehensive Screen View Analytics Tracking (Automatic & Deduplicated)
                try {
                    String screenName = com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getNormalizedScreenName(activity);
                    com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackScreenView(activity, screenName, activity.getClass().getSimpleName());
                } catch (Exception ignored) {}
                // A banner already on screen would keep refreshing (= new requests) while its format is blocked.
                if (com.festival.flyer.postermaker.adManager.MailER_AdClickProtectionManager.isFormatBlocked(
                        activity, com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.FORMAT_BANNER)) {
                    forEachBanner(activity, com.festival.flyer.postermaker.adManager.MailER_LoadAds::removeBanner);
                } else {
                    forEachBanner(activity, com.google.android.gms.ads.AdView::resume);
                }
                if (activity.getClass().getSimpleName().contains("Splash")) {
                    return;
                }
                if (!com.festival.flyer.postermaker.utils.MailER_NetworkUtils.isNetworkAvailable(activity)) {
                    showNoInternetDialog(activity);
                } else {
                    dismissNoInternetDialog();
                }
            }
            @Override
            public void onActivityPaused(@NonNull Activity activity) {
                forEachBanner(activity, com.google.android.gms.ads.AdView::pause);
                if (currentActivity == activity) {
                    dismissNoInternetDialog();
                }
            }
            @Override
            public void onActivityStopped(@NonNull Activity activity) {
                if (currentActivity == activity) {
                    currentActivity = null;
                }
            }
            @Override public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {}
            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
                forEachBanner(activity, com.google.android.gms.ads.AdView::destroy);
                destroyNativeAdViews(activity); // screens without their own cleanup kept these alive
                if (activity.isFinishing()) {
                    try {
                        String screenName = com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getNormalizedScreenName(activity);
                        com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackScreenBack(activity, screenName, null);
                    } catch (Exception ignored) {}
                }
                if (currentActivity == activity) {
                    currentActivity = null;
                    dismissNoInternetDialog();
                }
            }
        });
    }

    public synchronized void showNoInternetDialog(@NonNull Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        if (activity.getClass().getSimpleName().contains("Splash")) return;
        if (noInternetDialog != null && noInternetDialog.isShowing()) return;

        try {
            noInternetDialog = new android.app.Dialog(activity);
            noInternetDialog.setContentView(R.layout.spawner_dialog_no_internet);
            noInternetDialog.setCancelable(false);
            noInternetDialog.setCanceledOnTouchOutside(false);

            if (noInternetDialog.getWindow() != null) {
                int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.90);
                noInternetDialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
                noInternetDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            }
            noInternetDialog.show();
        } catch (Exception e) {
            Log.e("MyApplication", "Error showing No-Internet dialog: " + e.getMessage());
        }
    }

    public synchronized void dismissNoInternetDialog() {
        if (noInternetDialog != null) {
            try {
                if (noInternetDialog.isShowing()) {
                    noInternetDialog.dismiss();
                }
            } catch (Exception e) {
                Log.e("MyApplication", "Error dismissing No-Internet dialog: " + e.getMessage());
            } finally {
                noInternetDialog = null;
            }
        }
    }

    public static synchronized MyApplication getInstance() {
        MyApplication myApp;
        synchronized (MyApplication.class) {
            myApp = mInstance;
        }
        return myApp;
    }

    public interface OnShowAdCompleteListener {
        void onShowAdComplete();
    }

    public void showAdIfAvailable(@NonNull Activity activity, @NonNull OnShowAdCompleteListener onShowAdCompleteListener) {
        appOpenManager.showAdIfSplashAvailable(activity, onShowAdCompleteListener);
    }

    public void showAdIfHomeAvailable(@NonNull Activity activity, @NonNull OnShowAdCompleteListener onShowAdCompleteListener) {
        appOpenManager.showAdIfAvailable(activity, onShowAdCompleteListener);
    }

    public void sendRequest() {
        appOpenManager.sendRequest();
    }

    public boolean isAdAvailable() {
        return appOpenManager.isAdAvailable();
    }

    public String GetMainPath() {
        String folderName = getString(R.string.app_name);
        File extDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (extDir != null) {
            File appFolder = new File(extDir, folderName);
            if (!appFolder.exists()) {
                appFolder.mkdirs();
            }
            return appFolder.getAbsolutePath();
        }
        return getFilesDir().getAbsolutePath() + File.separator + folderName;
    }

    public static Display getDefaultDisplay() {
        WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        Display display = wm.getDefaultDisplay();
        return display;
    }

}
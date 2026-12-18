package com.festival.flyer.postermaker.adManager;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.festival.flyer.postermaker.BuildConfig;
import com.festival.flyer.postermaker.MyApplication;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;
import com.festival.flyer.postermaker.utils.MailER_AnalyticsManager;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.appopen.AppOpenAd;

import java.util.Date;

public class MailER_AppOpenManager implements DefaultLifecycleObserver, Application.ActivityLifecycleCallbacks {

    private static final String LOG_TAG = "AppOpenManager";
    private AppOpenAd appOpenAd = null;
    private AppOpenAd.AppOpenAdLoadCallback loadCallback;
    private final MyApplication myApplication;
    private static boolean isShowingAd = false;

    public static void setIsShowingAd(boolean showing) {
        isShowingAd = showing;
        Log.d("[ADS_LOG]", "isShowingAd updated to: " + showing);
    }

    public static boolean isShowingAd() {
        return isShowingAd;
    }

    public static boolean isAdActivity(Activity activity) {
        if (activity == null) return false;
        String name = activity.getClass().getName();
        return name.contains("AdActivity") || name.contains("com.google.android.gms.ads") || name.contains("AudienceNetworkActivity");
    }
    private Activity currentActivity;
    private long loadTime = 0;
    public static Integer AppOpenAdShow = 1;
    private static MailER_PreferenceClass preferenceClass;
    private String AD_UNIT_ID1, AD_UNIT_ID2;
    private static long lastAppOpenShowTime = 0;
    private static long lastGalleryAppOpenShowTime = 0;
    public static long lastInterstitialShowTime = 0;
    public static long lastAdClickTime = 0;
    public static long lastIntentActionTime = 0;
    private static long returnIntentActionTime = 0; // copy for the current foreground return
    private static long returnAdClickTime = 0;
    public static long APPOPEN_COOLDOWN_MS = 15000; // Default 15 sec, overridden by Remote Config JSON
    public static long INTERSTITIAL_CLASH_MS = 10000; // Default 10 sec, overridden by Remote Config JSON

    private static final int MAX_FOCUS_WAIT_ATTEMPTS = 5; // 5 x 150ms
    private int focusWaitAttempts = 0;

    public interface OnSplashAdListener {
        void onAdLoaded();
        void onAdFailed();
    }
    public static OnSplashAdListener splashAdListener = null;

    public static void notifyAdClicked() {
        lastAdClickTime = System.currentTimeMillis();
        Log.d("[ADS_LOG]", "👉 Ad Click Logged! AppOpen ad will be suppressed on return.");
    }

    public static void notifyExternalActionStarted() {
        lastIntentActionTime = System.currentTimeMillis();
        Log.d("[ADS_LOG]", "📷 External Action (Camera/Gallery/Share) Started! AppOpen ad will be suppressed on return.");
    }

    /**
     * Constructor
     */
    public MailER_AppOpenManager(MyApplication myApplication) {
        this.myApplication = myApplication;
        this.myApplication.registerActivityLifecycleCallbacks(this);
        ProcessLifecycleOwner.get().getLifecycle().addObserver(this);
    }

    private static boolean isLoadingAd = false;
    private static final long BACKOFF_BASE_MS = 25_000L;
    private static int consecutiveLoadFailures = 0;
    private static long nextLoadAllowedAt = 0; // elapsedRealtime

    private long backgroundedAt = 0; // elapsedRealtime
    private long lastBackgroundMs = 0;

    private boolean isClickBlocked() {
        return MailER_AdClickProtectionManager.isFormatBlocked(myApplication, MailER_AnalyticsManager.FORMAT_APP_OPEN);
    }

    public static boolean isLoading() {
        return isLoadingAd;
    }

    private static final class ForegroundConfig {
        boolean enabled;
        long cooldownSec;
        long galleryCooldownSec;
    }

    private boolean isSplashAppOpenAllowed() {
        boolean enabled = preferenceClass.getBoolean("splash_app_open_enabled", true)
                && (preferenceClass.getInt("SplashAppOpen", 1) == 1)
                && (AppOpenAdShow == 1);
        try {
            org.json.JSONObject root = MailER_AdPacing.activeConfig(myApplication);
            if (root != null && root.has("splash")) {
                org.json.JSONObject splashObj = root.optJSONObject("splash");
                if (splashObj != null) {
                    if (splashObj.has("app_open_ad")) {
                        enabled = splashObj.getJSONObject("app_open_ad").optBoolean("enabled", enabled);
                    } else if (splashObj.has("app_open_enabled")) {
                        enabled = splashObj.optBoolean("app_open_enabled", enabled);
                    }
                }
            }
        } catch (Exception ignored) {}
        return enabled;
    }

    private ForegroundConfig readForegroundConfig() {
        ForegroundConfig cfg = new ForegroundConfig();
        cfg.enabled = preferenceClass.getBoolean("foreground_app_open_enabled", true);
        cfg.cooldownSec = preferenceClass.getInt("foreground_app_open_cooldown", 0);
        cfg.galleryCooldownSec = 0;
        try {
            org.json.JSONObject root = MailER_AdPacing.activeConfig(myApplication);
            org.json.JSONObject resumeObj = findResumeConfigFromRoot(root);
            if (resumeObj != null) {
                cfg.enabled = resumeObj.optBoolean("enabled", cfg.enabled);
                cfg.cooldownSec = resumeObj.optLong("cooldown_seconds", cfg.cooldownSec);
                cfg.galleryCooldownSec = resumeObj.optLong("gallery_cooldown_seconds", cfg.galleryCooldownSec);
            }
            if (root != null && root.has("gallery_cooldown_seconds")) {
                cfg.galleryCooldownSec = root.optLong("gallery_cooldown_seconds", cfg.galleryCooldownSec);
            }
        } catch (Exception ignored) {}
        return cfg;
    }

    /**
     * Request an ad
     */
    public void fetchAd() {
        if (preferenceClass == null) {
            preferenceClass = new MailER_PreferenceClass(myApplication);
        }
        if (!MailER_ConsentGate.canRequestAds(myApplication)) {
            return; // no ad requests before UMP consent is available
        }
        if (isClickBlocked()) {
            Log.d("[ADS_LOG]", "🛡️ AppOpen request skipped: ad click protection is active.");
            if (MyApplication.isAdsSplash && splashAdListener != null) {
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    if (splashAdListener != null) splashAdListener.onAdFailed();
                });
            }
            return;
        }
        if (MyApplication.isAdsSplash) {
            if (!isSplashAppOpenAllowed() || isAdAvailable() || isLoadingAd) {
                return;
            }
        } else {
            ForegroundConfig fg = readForegroundConfig();
            if (!fg.enabled || !MyApplication.isShowingAppOpen || isAdAvailable() || isLoadingAd) {
                return;
            }
            if (MailER_AdPacing.isAppOpenCapReached(myApplication)) {
                Log.d("[ADS_LOG]", "🛑 AppOpen fetchAd skipped: hourly/daily limit reached.");
                return;
            }
            if (fg.cooldownSec > 0 && lastAppOpenShowTime > 0
                    && (System.currentTimeMillis() - lastAppOpenShowTime) < (fg.cooldownSec * 1000L)) {
                Log.d("[ADS_LOG]", "⏳ AppOpen fetchAd skipped: cooldown active.");
                return;
            }
            if (MailER_AdPacing.appOpenGapRemainingMs(myApplication, fg.cooldownSec) > 0) {
                Log.d("[ADS_LOG]", "⏳ AppOpen fetchAd skipped: full-screen gap active.");
                return;
            }
            // Back off after failed loads (25s, 50s, 100s ... up to 10 min) instead of asking again and again.
            long waitMs = nextLoadAllowedAt - android.os.SystemClock.elapsedRealtime();
            if (waitMs > 0) {
                Log.d("[ADS_LOG]", "⏳ AppOpen fetchAd throttled: " + consecutiveLoadFailures + " failed load(s), next try in " + (waitMs / 1000) + "s.");
                return;
            }
        }
        isLoadingAd = true;
        final long loadStartTime = System.currentTimeMillis();
        final String placement = MyApplication.isAdsSplash ? "splash_app_open" : "foreground_app_open";

        loadCallback = new AppOpenAd.AppOpenAdLoadCallback() {
            @Override
            public void onAdLoaded(AppOpenAd ad) {
                isLoadingAd = false;
                consecutiveLoadFailures = 0;
                nextLoadAllowedAt = 0;
                long durationMs = System.currentTimeMillis() - loadStartTime;
                Log.d("AdTracker", "AppOpen Ad (AdMob) Loaded Successfully using ID: " + AD_UNIT_ID1);
                MailER_AppOpenManager.this.appOpenAd = ad;
                MailER_AppOpenManager.this.loadTime = (new Date()).getTime();

                MailER_AnalyticsManager.getInstance().trackAdLoaded(myApplication, MailER_AnalyticsManager.FORMAT_APP_OPEN, AD_UNIT_ID1, placement, null, durationMs, false);

                // Real-time Ad Revenue Tracking (ILRD)
                ad.setOnPaidEventListener(adValue -> {
                    MailER_AnalyticsManager.getInstance().trackAdRevenue(myApplication, MailER_AnalyticsManager.FORMAT_APP_OPEN, AD_UNIT_ID1, placement, null, adValue);
                });

                if (MyApplication.isAdsSplash && splashAdListener != null) {
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        if (splashAdListener != null) {
                            splashAdListener.onAdLoaded();
                        }
                    });
                }
            }

            @Override
            public void onAdFailedToLoad(LoadAdError loadAdError) {
                isLoadingAd = false;
                consecutiveLoadFailures++;
                nextLoadAllowedAt = android.os.SystemClock.elapsedRealtime()
                        + MailER_AdPacing.backoffMs(BACKOFF_BASE_MS, consecutiveLoadFailures);
                long durationMs = System.currentTimeMillis() - loadStartTime;
                Log.d("AdTracker", "AppOpen Ad (AdMob) Failed to Load! Error: " + loadAdError.getMessage());
                MailER_AnalyticsManager.getInstance().trackAdLoadFailed(myApplication, MailER_AnalyticsManager.FORMAT_APP_OPEN, AD_UNIT_ID1, placement, null, loadAdError, durationMs);
                
                if (MyApplication.isAdsSplash && splashAdListener != null) {
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        if (splashAdListener != null) {
                            splashAdListener.onAdFailed();
                        }
                    });
                }
            }
        };

        if (MyApplication.isAdsSplash) {
            AD_UNIT_ID1 = preferenceClass.getAdsId("AppOpenID");
        } else {
            String customForegroundId = preferenceClass.getAdsId("ForegroundAppOpenID");
            if (customForegroundId != null && !customForegroundId.trim().isEmpty()) {
                AD_UNIT_ID1 = customForegroundId.trim();
            } else {
                AD_UNIT_ID1 = preferenceClass.getAdsId("AppOpenID");
            }
        }
        AD_UNIT_ID2 = preferenceClass.getAdsId("AdxAppOpenID");

        AD_UNIT_ID1 = MailER_PreferenceClass.getSafeAdUnitId(AD_UNIT_ID1, "appopen");
        AD_UNIT_ID2 = MailER_PreferenceClass.getSafeAdUnitId(AD_UNIT_ID2, "appopen");

        AdRequest request = getAdRequest();
        Log.d("AdTracker", "Requesting AppOpen Ad (AdMob) with Firebase ID: " + AD_UNIT_ID1);
        MailER_AnalyticsManager.getInstance().trackAdRequest(myApplication, MailER_AnalyticsManager.FORMAT_APP_OPEN, AD_UNIT_ID1, placement, null);
        AppOpenAd.load(myApplication, AD_UNIT_ID1, request, AppOpenAd.APP_OPEN_AD_ORIENTATION_PORTRAIT, loadCallback);
    }

    public void fetchAdX() {
        if (isAdAvailable() || isClickBlocked()) {
            return;
        }
        if (preferenceClass == null) {
            preferenceClass = new MailER_PreferenceClass(myApplication);
        }
        if (MyApplication.isAdsSplash) {
            if (!isSplashAppOpenAllowed()) return;
        } else {
            ForegroundConfig fg = readForegroundConfig();
            if (!fg.enabled || !MyApplication.isShowingAppOpen) return;
        }
        loadCallback = new AppOpenAd.AppOpenAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull AppOpenAd ad) {
                Log.d("AdTracker", "AppOpen Ad (AdX) Loaded Successfully using ID: " + AD_UNIT_ID2);
                MailER_AppOpenManager.this.appOpenAd = ad;
                MailER_AppOpenManager.this.loadTime = new Date().getTime();
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                Log.d("AdTracker", "AppOpen Ad (AdX) Failed to Load! Error: " + loadAdError.getMessage());
            }
        };
        if (preferenceClass == null) {
            preferenceClass = new MailER_PreferenceClass(myApplication);
        }
        AD_UNIT_ID1 = MailER_PreferenceClass.getSafeAdUnitId(preferenceClass.getAdsId("AppOpenID"), "appopen");
        AD_UNIT_ID2 = MailER_PreferenceClass.getSafeAdUnitId(preferenceClass.getAdsId("AdxAppOpenID"), "appopen");

        AdRequest request = getAdRequest();
        Log.d("AdTracker", "Requesting AppOpen Ad (AdX) with Firebase ID: " + AD_UNIT_ID2);
        AppOpenAd.load(myApplication, AD_UNIT_ID2, request, AppOpenAd.APP_OPEN_AD_ORIENTATION_PORTRAIT, loadCallback);
    }

    /**
     * Creates and returns ad request.
     */
    private AdRequest getAdRequest() {
        return new AdRequest.Builder().build();
    }

    /**
     * Utility method that checks if ad exists and can be shown.
     */
    public boolean isAdAvailable() {
        return appOpenAd != null && wasLoadTimeLessThanNHoursAgo(4);
    }

    public void sendRequest() {
        if (!isShowingAd && isAdAvailable()) {
            if (MyApplication.isShowingAppOpen) {

            }
        } else {
            fetchAd();
        }
    }

    /**
     * Shows the ad if one isn't already showing.
     */
    public void showAdIfAvailable() {
        if (preferenceClass == null) {
            preferenceClass = new MailER_PreferenceClass(myApplication);
        }
        ForegroundConfig fg = readForegroundConfig();
        boolean isForegroundEnabled = fg.enabled;
        long cooldownSec = fg.cooldownSec;
        // Gallery/camera/share return and ad-click return rules: Remote Config controlled (see readResumeRules).
        ResumeRules rules = readResumeRules();
        boolean showOnGalleryCamera = rules.showOnGalleryCamera;
        long galleryCooldownSec = rules.galleryCooldownSec;
        boolean showOnAdClick = rules.showOnAdClick;

        if (!isForegroundEnabled || !MyApplication.isShowingAppOpen) {
            Log.d("[ADS_LOG]", "⚠️ Foreground/Background AppOpen Ad Disabled via Remote Config.");
            return;
        }
        if (isClickBlocked()) {
            Log.d("[ADS_LOG]", "🛡️ Foreground AppOpen Ad Skipped: ad click protection is active.");
            return;
        }
        if (MailER_AdPacing.isAppOpenCapReached(myApplication)) {
            Log.d("[ADS_LOG]", "🛑 Foreground AppOpen Ad Skipped: hourly/daily limit reached.");
            return;
        }
        int minBackgroundSec = MailER_AdPacing.minBackgroundSeconds(MailER_AdPacing.activeConfig(myApplication));
        if (lastBackgroundMs < minBackgroundSec * 1000L) {
            Log.d("[ADS_LOG]", "⏳ Foreground AppOpen Ad Skipped: only " + (lastBackgroundMs / 1000) + "s in background (min " + minBackgroundSec + "s).");
            return;
        }
        long gapMs = MailER_AdPacing.appOpenGapRemainingMs(myApplication, cooldownSec);
        if (gapMs > 0) {
            Log.d("[ADS_LOG]", "⏳ Foreground AppOpen Ad Skipped: an interstitial was just shown (" + (gapMs / 1000) + "s left).");
            return;
        }

        if (preferenceClass != null) {
            if (isForceUpdateRequiredForThisVersion()) {
                Log.d("[ADS_LOG]", "🛑 Force update active. Suppressing Foreground AppOpen Ad.");
                return;
            }
        }
        if (!isShowingAd && isAdAvailable()) {
            if (isAdActivity(currentActivity) || MailER_RewardVideoManager.isShowingRewardAd || MailER_InterstitialAdManager.isAdCurrentlyActive()) {
                Log.d("[ADS_LOG]", "⚠️ Foreground AppOpen Ad Skipped: Another ad (Rewarded/Interstitial/AdActivity) is already active.");
                return;
            }
            if (currentActivity == null || currentActivity.isFinishing() || currentActivity.isDestroyed()) {
                Log.d("[ADS_LOG]", "⚠️ Foreground AppOpen Ad Skipped: currentActivity is null or finishing.");
                return;
            }
            if (currentActivity.getClass().getSimpleName().contains("Splash")) {
                return;
            }

            // Wait for focus FIRST: the retry must still see the "returned from Gallery / ad click" stamps below.
            // Safe window focus verification for Android 13/Samsung One UI
            android.view.View decorView = (currentActivity.getWindow() != null) ? currentActivity.getWindow().getDecorView() : null;
            if (decorView != null && !currentActivity.hasWindowFocus()) {
                // Bounded wait: if focus never arrives (e.g. a dialog or permission prompt owns it), give up
                // instead of retrying forever and popping the ad the moment the user closes that dialog.
                if (++focusWaitAttempts > MAX_FOCUS_WAIT_ATTEMPTS) {
                    focusWaitAttempts = 0;
                    Log.d("[ADS_LOG]", "⏳ Foreground AppOpen Ad Skipped: window focus not available (dialog on screen?).");
                    return;
                }
                Log.d("[ADS_LOG]", "⏳ Activity window focus not yet ready. Waiting 150ms before showing AppOpen Ad...");
                decorView.postDelayed(() -> {
                    if (isCurrentActivityResumed && currentActivity != null && !currentActivity.isFinishing() && !currentActivity.isDestroyed()) {
                        showAdIfAvailable();
                    }
                }, 150);
                return;
            }
            focusWaitAttempts = 0;

            long now = System.currentTimeMillis();
            boolean isReturningFromIntent = false;

            // 1. Check if returning from Camera / Gallery / Share
            if (returnIntentActionTime > 0) {
                long timeSinceIntent = now - returnIntentActionTime;
                returnIntentActionTime = 0; // Consume intent timestamp
                if (timeSinceIntent < 120000L) { // Only if action started within last 2 minutes
                    isReturningFromIntent = true;
                    if (!showOnGalleryCamera) {
                        Log.d("[ADS_LOG]", "⏳ Foreground AppOpen Ad Skipped! Returning from an external app (gallery/camera/share).");
                        return;
                    }
                    if (galleryCooldownSec > 0 && lastGalleryAppOpenShowTime > 0) {
                        long timeSinceLastGalleryAd = now - lastGalleryAppOpenShowTime;
                        if (timeSinceLastGalleryAd < (galleryCooldownSec * 1000L)) {
                            Log.d("[ADS_LOG]", "⏳ Foreground AppOpen Ad Skipped! Gallery cooldown active (" + (timeSinceLastGalleryAd / 1000) + "s / " + galleryCooldownSec + "s)");
                            return;
                        }
                    }
                }
            }

            // 2. Check if returning from an Ad click (Play Store, Browser, etc.)
            if (returnAdClickTime > 0) {
                long timeSinceAdClick = now - returnAdClickTime;
                returnAdClickTime = 0; // Consume click timestamp
                if (timeSinceAdClick < 60000L) { // Only if clicked within last 1 minute
                    if (!showOnAdClick) {
                        Log.d("[ADS_LOG]", "⏳ Foreground AppOpen Ad Skipped! Returning from an ad click.");
                        return;
                    }
                }
            }

            // 3. General Cooldown check (only for standard foreground/background when cooldownSec > 0)
            if (!isReturningFromIntent && cooldownSec > 0 && lastAppOpenShowTime > 0) {
                long timeSinceLastAppOpen = now - lastAppOpenShowTime;
                if (timeSinceLastAppOpen < (cooldownSec * 1000L)) {
                    Log.d("[ADS_LOG]", "⏳ Foreground AppOpen Ad Skipped! General cooldown active (" + (timeSinceLastAppOpen / 1000) + "s / " + cooldownSec + "s)");
                    return;
                }
            }

            final String fgScreenName = (currentActivity != null) ? MailER_AnalyticsManager.getNormalizedScreenName(currentActivity) : "foreground_screen";
            final String fgAdUnit = AD_UNIT_ID1;
            MailER_AnalyticsManager.getInstance().trackAdShowAttempt(currentActivity, MailER_AnalyticsManager.FORMAT_APP_OPEN, fgAdUnit, "foreground_app_open", fgScreenName, true);
            MailER_AnalyticsManager.getInstance().trackAdCacheHit(currentActivity, MailER_AnalyticsManager.FORMAT_APP_OPEN, fgAdUnit, "foreground_app_open", fgScreenName);

            appOpenAd.setOnPaidEventListener(adValue -> {
                MailER_AnalyticsManager.getInstance().trackAdRevenue(currentActivity, MailER_AnalyticsManager.FORMAT_APP_OPEN, fgAdUnit, "foreground_app_open", fgScreenName, adValue);
            });

            final boolean wasFromIntent = isReturningFromIntent;
            FullScreenContentCallback fullScreenContentCallback = new FullScreenContentCallback() {
                @Override
                public void onAdDismissedFullScreenContent() {
                    MailER_AdPacing.markAppOpen();
                    Log.d("[ADS_LOG]", "❌ AppOpen Ad Dismissed by User.");
                    MailER_AnalyticsManager.getInstance().trackAdDismissed(currentActivity, MailER_AnalyticsManager.FORMAT_APP_OPEN, fgAdUnit, "foreground_app_open", fgScreenName);
                    MailER_AppOpenManager.this.appOpenAd = null;
                    isShowingAd = false;
                    // Note: Ad is pre-fetched on-demand when app is backgrounded (onAppBackgrounded) to prevent wasted requests
                }

                @Override
                public void onAdFailedToShowFullScreenContent(AdError adError) {
                    Log.d("[ADS_LOG]", "🔴 AppOpen Ad Failed to Show: " + adError.getMessage());
                    MailER_AnalyticsManager.getInstance().trackAdShowFailed(currentActivity, MailER_AnalyticsManager.FORMAT_APP_OPEN, fgAdUnit, "foreground_app_open", fgScreenName, adError);
                    MailER_AppOpenManager.this.appOpenAd = null;
                    isShowingAd = false;
                }

                @Override
                public void onAdShowedFullScreenContent() {
                    MailER_AdPacing.markAppOpen();
                    Log.d("[ADS_LOG]", "📺 AppOpen Ad Displayed on Screen!");
                    isShowingAd = true;
                    lastAppOpenShowTime = System.currentTimeMillis();
                    MailER_AdPacing.recordForegroundAppOpenShown(myApplication);
                    if (wasFromIntent) {
                        lastGalleryAppOpenShowTime = System.currentTimeMillis();
                    }
                    MailER_AnalyticsManager.getInstance().trackAdShown(currentActivity, MailER_AnalyticsManager.FORMAT_APP_OPEN, fgAdUnit, "foreground_app_open", fgScreenName);
                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    MailER_AnalyticsManager.getInstance().trackAdImpression(currentActivity, MailER_AnalyticsManager.FORMAT_APP_OPEN, fgAdUnit, "foreground_app_open", fgScreenName);
                    Log.d("[ADS_LOG]", "🟢 SUCCESS: AppOpen Ad IMPRESSION Logged!");
                }

                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    MailER_AdClickProtectionManager.recordAdClick(myApplication, MailER_AnalyticsManager.FORMAT_APP_OPEN);
                    MailER_AnalyticsManager.getInstance().trackAdClicked(currentActivity, MailER_AnalyticsManager.FORMAT_APP_OPEN, fgAdUnit, "foreground_app_open", fgScreenName);
                    notifyAdClicked();
                }
            };

            appOpenAd.setFullScreenContentCallback(fullScreenContentCallback);
            appOpenAd.show(currentActivity);
        }
    }

    public void showAdIfSplashAvailable(@NonNull final Activity activity, @NonNull MyApplication.OnShowAdCompleteListener onShowAdCompleteListener) {
        if (!isShowingAd && isAdAvailable() && !isClickBlocked()) {
            final String splashAdUnit = AD_UNIT_ID1;
            MailER_AnalyticsManager.getInstance().trackAdShowAttempt(activity, MailER_AnalyticsManager.FORMAT_APP_OPEN, splashAdUnit, "splash_app_open", "splash_screen", true);
            MailER_AnalyticsManager.getInstance().trackAdCacheHit(activity, MailER_AnalyticsManager.FORMAT_APP_OPEN, splashAdUnit, "splash_app_open", "splash_screen");

            appOpenAd.setOnPaidEventListener(adValue -> {
                MailER_AnalyticsManager.getInstance().trackAdRevenue(activity, MailER_AnalyticsManager.FORMAT_APP_OPEN, splashAdUnit, "splash_app_open", "splash_screen", adValue);
            });

            FullScreenContentCallback fullScreenContentCallback = new FullScreenContentCallback() {
                @Override
                public void onAdDismissedFullScreenContent() {
                    MailER_AdPacing.markAppOpen();
                    Log.d("[ADS_LOG]", "❌ Splash AppOpen Ad Dismissed by User.");
                    MailER_AnalyticsManager.getInstance().trackAdDismissed(activity, MailER_AnalyticsManager.FORMAT_APP_OPEN, splashAdUnit, "splash_app_open", "splash_screen");
                    MailER_AppOpenManager.this.appOpenAd = null;
                    isShowingAd = false;
                    onShowAdCompleteListener.onShowAdComplete();
                }

                @Override
                public void onAdFailedToShowFullScreenContent(AdError adError) {
                    Log.d("[ADS_LOG]", "🔴 Splash AppOpen Ad Failed to Show: " + adError.getMessage());
                    MailER_AnalyticsManager.getInstance().trackAdShowFailed(activity, MailER_AnalyticsManager.FORMAT_APP_OPEN, splashAdUnit, "splash_app_open", "splash_screen", adError);
                    MailER_AppOpenManager.this.appOpenAd = null;
                    isShowingAd = false;
                    onShowAdCompleteListener.onShowAdComplete();
                }

                @Override
                public void onAdShowedFullScreenContent() {
                    MailER_AdPacing.markAppOpen();
                    Log.d("[ADS_LOG]", "📺 Splash AppOpen Ad Displayed on Screen!");
                    isShowingAd = true;
                    lastAppOpenShowTime = System.currentTimeMillis();
                    MailER_AnalyticsManager.getInstance().trackAdShown(activity, MailER_AnalyticsManager.FORMAT_APP_OPEN, splashAdUnit, "splash_app_open", "splash_screen");
                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    MailER_AnalyticsManager.getInstance().trackAdImpression(activity, MailER_AnalyticsManager.FORMAT_APP_OPEN, splashAdUnit, "splash_app_open", "splash_screen");
                    Log.d("[ADS_LOG]", "🟢 SUCCESS: Splash AppOpen Ad IMPRESSION Logged!");
                }

                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    MailER_AdClickProtectionManager.recordAdClick(myApplication, MailER_AnalyticsManager.FORMAT_APP_OPEN);
                    MailER_AnalyticsManager.getInstance().trackAdClicked(activity, MailER_AnalyticsManager.FORMAT_APP_OPEN, splashAdUnit, "splash_app_open", "splash_screen");
                    notifyAdClicked();
                }
            };
            appOpenAd.setFullScreenContentCallback(fullScreenContentCallback);
            appOpenAd.show(activity);
        } else {
            onShowAdCompleteListener.onShowAdComplete();
        }
    }

    public void showAdIfAvailable(@NonNull final Activity activity, @NonNull MyApplication.OnShowAdCompleteListener onShowAdCompleteListener) {
        if (!isShowingAd && isAdAvailable() && !isClickBlocked()) {
            FullScreenContentCallback fullScreenContentCallback = new FullScreenContentCallback() {
                @Override
                public void onAdDismissedFullScreenContent() {
                    MailER_AdPacing.markAppOpen();
                    Log.d("[ADS_LOG]", "❌ AppOpen Ad (Overload) Dismissed by User.");
                    MailER_AppOpenManager.this.appOpenAd = null;
                    isShowingAd = false;
                    onShowAdCompleteListener.onShowAdComplete();
                }

                @Override
                public void onAdFailedToShowFullScreenContent(AdError adError) {
                    Log.d("[ADS_LOG]", "🔴 AppOpen Ad (Overload) Failed to Show: " + adError.getMessage());
                    MailER_AppOpenManager.this.appOpenAd = null;
                    isShowingAd = false;
                    onShowAdCompleteListener.onShowAdComplete();
                }

                @Override
                public void onAdShowedFullScreenContent() {
                    MailER_AdPacing.markAppOpen();
                    Log.d("[ADS_LOG]", "📺 AppOpen Ad (Overload) Displayed on Screen!");
                    isShowingAd = true;
                    lastAppOpenShowTime = System.currentTimeMillis();
                    MailER_AnalyticsManager.getInstance().trackAdShown(activity, MailER_AnalyticsManager.FORMAT_APP_OPEN, AD_UNIT_ID1, "app_open_overload", "app_open");
                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    Log.d("[ADS_LOG]", "🟢 SUCCESS: AppOpen Ad (Overload) IMPRESSION Logged!");
                }

                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    MailER_AdClickProtectionManager.recordAdClick(myApplication, MailER_AnalyticsManager.FORMAT_APP_OPEN);
                    notifyAdClicked();
                }
            };
            appOpenAd.setFullScreenContentCallback(fullScreenContentCallback);
            appOpenAd.show(activity);
        } else {
            onShowAdCompleteListener.onShowAdComplete();
        }
    }

    /**
     * ActivityLifecycleCallback methods
     */
    @Override
    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
    }

    private static boolean isCurrentActivityResumed = false;
    private long lastForegroundTriggerTime = 0;

    @Override
    public void onActivityStarted(Activity activity) {
        if (isAdActivity(activity)) {
            Log.d("[ADS_LOG]", "AdActivity started, setting isShowingAd = true to prevent AppOpen ad collision.");
            isShowingAd = true;
            return;
        }
        currentActivity = activity;
        if (activity != null && !activity.getClass().getSimpleName().contains("Splash") && !activity.getClass().getSimpleName().contains("AdActivity")) {
            MyApplication.isAdsSplash = false;
        }
    }

    @Override
    public void onActivityResumed(Activity activity) {
        if (isAdActivity(activity)) {
            Log.d("[ADS_LOG]", "AdActivity resumed, holding isShowingAd = true lock.");
            isShowingAd = true;
            return;
        }
        currentActivity = activity;
        isCurrentActivityResumed = true;
        if (activity != null && !activity.getClass().getSimpleName().contains("Splash") && !activity.getClass().getSimpleName().contains("AdActivity")) {
            MyApplication.isAdsSplash = false;
        }
    }

    @Override
    public void onActivityStopped(Activity activity) {
        if (currentActivity == activity) {
            isCurrentActivityResumed = false;
        }
    }

    @Override
    public void onActivityPaused(Activity activity) {
        if (currentActivity == activity) {
            isCurrentActivityResumed = false;
        }
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle bundle) {
    }

    @Override
    public void onActivityDestroyed(Activity activity) {
        if (isAdActivity(activity)) {
            Log.d("[ADS_LOG]", "AdActivity destroyed, releasing isShowingAd lock.");
            isShowingAd = false;
        }
        if (currentActivity == activity) {
            currentActivity = null;
            isCurrentActivityResumed = false;
        }
    }

    private void onAppForegrounded() {
        if (backgroundedAt > 0) {
            lastBackgroundMs = android.os.SystemClock.elapsedRealtime() - backgroundedAt;
            backgroundedAt = 0;
        }
        if (MyApplication.isAdsSplash) {
            return;
        }
        if (isShowingAd || isAdActivity(currentActivity) || MailER_RewardVideoManager.isShowingRewardAd || MailER_InterstitialAdManager.isAdCurrentlyActive()) {
            Log.d("[ADS_LOG]", "⚠️ App foregrounded while another ad is active. Suppressing Foreground AppOpen Ad.");
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastForegroundTriggerTime < 1000) {
            return; // Debounce rapid triggers
        }
        lastForegroundTriggerTime = now;
        focusWaitAttempts = 0;
        // Hand the "left for Gallery/Share/ad click" timestamps to THIS return and clear them. They used to stay set
        // whenever no App Open ad was cached, which then blocked the next background preload (and the festival icon
        // switch) for up to 2 minutes and could suppress a later, normal return.
        returnIntentActionTime = lastIntentActionTime;
        returnAdClickTime = lastAdClickTime;
        lastIntentActionTime = 0;
        lastAdClickTime = 0;

        Log.d("[ADS_LOG]", "📱 App returned to Foreground! Checking AppOpen Ad with safe timing...");
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (!MyApplication.isAdsSplash && isCurrentActivityResumed && currentActivity != null && !currentActivity.isFinishing() && !currentActivity.isDestroyed()
                    && !isShowingAd && !isAdActivity(currentActivity) && !MailER_RewardVideoManager.isShowingRewardAd && !MailER_InterstitialAdManager.isAdCurrentlyActive()) {
                showAdIfAvailable();
            }
        }, 150);
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        onAppForegrounded();
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        onAppBackgrounded();
    }

    /**
     * True only when Remote Config forces an update AND its version is newer than this installed version, the
     * same rule the Splash and Home use. Before, only the two flags were checked, so with force_update=true for
     * 6.8 every user already ON 6.8 lost foreground App Open ads.
     */
    private boolean isForceUpdateRequiredForThisVersion() {
        if (preferenceClass == null) preferenceClass = new MailER_PreferenceClass(myApplication);
        int uAv = preferenceClass.getInt("UpdateAvailable", 0);
        int fUp = preferenceClass.getInt("ForceUpdate", 0);
        if (uAv != 1 || fUp != 1) return false;
        String fbVer = preferenceClass.getDataType("UpdateVersionName", "0");
        return com.festival.flyer.postermaker.activities.MailER_SplashScreen.isVersionHigher(
                fbVer, com.festival.flyer.postermaker.BuildConfig.VERSION_NAME);
    }

    private boolean isAdSuppressionActiveForBackground() {
        long now = System.currentTimeMillis();
        boolean isIntentActive = (lastIntentActionTime > 0 && (now - lastIntentActionTime < 120000L));
        boolean isAdClickActive = (lastAdClickTime > 0 && (now - lastAdClickTime < 60000L));
        if (!isIntentActive && !isAdClickActive) {
            return false;
        }
        // Same rules as the foreground check (it used to read fewer key names, so the two could disagree).
        ResumeRules rules = readResumeRules();
        if (isIntentActive && !rules.showOnGalleryCamera) {
            return true;
        }
        return isAdClickActive && !rules.showOnAdClick;
    }

    /** Remote Config rules for App Open when the user returns from an external app or from an ad click. */
    static final class ResumeRules {
        boolean showOnGalleryCamera;
        boolean showOnAdClick;
        long galleryCooldownSec;
    }

    /** The App Open "resume" object of the master JSON, under any of its supported names. */
    private static org.json.JSONObject findResumeConfig(com.google.firebase.remoteconfig.FirebaseRemoteConfig rc) {
        org.json.JSONObject root = rc != null ? MailER_PreferenceClass.getMasterConfigRoot(rc, null) : null;
        return findResumeConfigFromRoot(root);
    }

    private static org.json.JSONObject findResumeConfigFromRoot(org.json.JSONObject root) {
        if (root == null) return null;
        String[] names = {"foreground_app_open", "background_app_open", "app_resume_ad", "app_open_resume", "app_resume"};
        for (String n : names) {
            org.json.JSONObject o = root.optJSONObject(n);
            if (o != null) return o;
        }
        return null;
    }

    /** Reads a boolean that must really be a boolean (or "true"/"false"); anything else returns null. */
    private static Boolean strictBool(org.json.JSONObject o, String key) {
        if (o == null || !o.has(key)) return null;
        Object v = o.opt(key);
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof String) {
            String sv = ((String) v).trim();
            if ("true".equalsIgnoreCase(sv)) return Boolean.TRUE;
            if ("false".equalsIgnoreCase(sv)) return Boolean.FALSE;
        }
        return null; // invalid type: ignore, keep the safe value
    }

    /**
     * Fully Remote Config controlled. Key precedence (unchanged): show_on_* over suppress_on_* over
     * suppress_app_open_on_*, inside the resume object, then the same keys at the JSON root, then standalone
     * RC keys when there is no master JSON. Missing or invalid values keep the SAFE value (= suppress), the
     * same default the Splash already stores in "suppress_app_open_on_ad_click" / "suppress_app_open_on_intent".
     */
    ResumeRules readResumeRules() {
        ResumeRules r = new ResumeRules();
        MailER_PreferenceClass p = preferenceClass != null ? preferenceClass : new MailER_PreferenceClass(myApplication);
        r.showOnGalleryCamera = !p.getBoolean("suppress_app_open_on_intent", true);
        r.showOnAdClick = !p.getBoolean("suppress_app_open_on_ad_click", true);
        r.galleryCooldownSec = 0;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc == null) return r;
            org.json.JSONObject root = MailER_PreferenceClass.getMasterConfigRoot(rc, null);
            if (root != null) {
                org.json.JSONObject resumeObj = findResumeConfig(rc);
                Boolean v;
                // Root first, then the foreground_app_open object, so the specific App Open setting wins over a
                // generic root key when both exist.
                for (org.json.JSONObject o : new org.json.JSONObject[]{root, resumeObj}) {
                    if (o == null) continue;
                    if ((v = strictBool(o, "show_on_gallery_camera")) != null) r.showOnGalleryCamera = v;
                    else if ((v = strictBool(o, "suppress_on_intent")) != null) r.showOnGalleryCamera = !v;
                    else if ((v = strictBool(o, "suppress_app_open_on_intent")) != null) r.showOnGalleryCamera = !v;

                    if ((v = strictBool(o, "show_on_ad_click")) != null) r.showOnAdClick = v;
                    else if ((v = strictBool(o, "suppress_on_ad_click")) != null) r.showOnAdClick = !v;
                    else if ((v = strictBool(o, "suppress_app_open_on_ad_click")) != null) r.showOnAdClick = !v;

                    long gc = o.optLong("gallery_cooldown_seconds", -1);
                    if (gc >= 0) r.galleryCooldownSec = gc;
                }
            } else {
                java.util.Set<String> keys = rc.getKeysByPrefix("");
                if (keys.contains("show_on_gallery_camera")) r.showOnGalleryCamera = rc.getBoolean("show_on_gallery_camera");
                else if (keys.contains("suppress_app_open_on_intent")) r.showOnGalleryCamera = !rc.getBoolean("suppress_app_open_on_intent");
                if (keys.contains("gallery_cooldown_seconds")) r.galleryCooldownSec = Math.max(0, rc.getLong("gallery_cooldown_seconds"));
                if (keys.contains("show_on_ad_click")) r.showOnAdClick = rc.getBoolean("show_on_ad_click");
                else if (keys.contains("suppress_app_open_on_ad_click")) r.showOnAdClick = !rc.getBoolean("suppress_app_open_on_ad_click");
            }
        } catch (Exception ignored) {}
        return r;
    }

    private void onAppBackgrounded() {
        backgroundedAt = android.os.SystemClock.elapsedRealtime();
        // Switching the launcher icon (activity-alias) can make some launchers restart the app. Do not switch while
        // the user only stepped out to Gallery/Camera/Share/Play Store/an ad and is coming back to unsaved work;
        // the next real exit (or the 12-hour festival job) applies it instead.
        long now = System.currentTimeMillis();
        boolean temporaryLeave = isShowingAd
                || (lastIntentActionTime > 0 && now - lastIntentActionTime < 120_000L)
                || (lastAdClickTime > 0 && now - lastAdClickTime < 120_000L);
        if (!temporaryLeave) {
            com.festival.flyer.postermaker.utils.MailER_AppIconManager.applyPendingIconOnBackground(myApplication);
        }
        if (MyApplication.isAdsSplash) {
            return;
        }
        if (preferenceClass == null) {
            preferenceClass = new MailER_PreferenceClass(myApplication);
        }
        // Do not pre-fetch if user hasn't completed onboarding or is actively exiting the app
        if (!preferenceClass.getRateSubmited("isOnboardingDone")) {
            return;
        }
        if (currentActivity == null || currentActivity.isFinishing() || currentActivity.isDestroyed()) {
            Log.d("[ADS_LOG]", "🛑 App backgrounded while exiting/finishing activity. Skipping AppOpen pre-fetch to protect Show Rate!");
            return;
        }
        if (isShowingAd || isAdActivity(currentActivity) || MailER_RewardVideoManager.isShowingRewardAd || MailER_InterstitialAdManager.isAdCurrentlyActive()) {
            return;
        }
        if (isForceUpdateRequiredForThisVersion()) {
            return;
        }
        if (isAdSuppressionActiveForBackground()) {
            Log.d("[ADS_LOG]", "🛑 App backgrounded due to Camera/Gallery/AdClick with suppression active. Pre-fetch suppressed to protect Show Rate!");
            return;
        }
        if (isClickBlocked() || MailER_AdPacing.isAppOpenCapReached(myApplication)) {
            Log.d("[ADS_LOG]", "🛑 AppOpen click-blocked or hourly/daily limit reached. Skipping background pre-fetch!");
            return;
        }
        ForegroundConfig fg = readForegroundConfig();
        boolean isForegroundEnabled = fg.enabled;
        long cooldownSec = fg.cooldownSec;
        long galleryCooldownSec = fg.galleryCooldownSec;

        if (!isForegroundEnabled || !MyApplication.isShowingAppOpen) {
            return;
        }
        if (lastIntentActionTime > 0 && (System.currentTimeMillis() - lastIntentActionTime < 120000L)
                && galleryCooldownSec > 0 && lastGalleryAppOpenShowTime > 0
                && (System.currentTimeMillis() - lastGalleryAppOpenShowTime) < (galleryCooldownSec * 1000L)) {
            Log.d("[ADS_LOG]", "⏳ Gallery cooldown active during backgrounding. Skipping pre-fetch to protect Show Rate!");
            return;
        }
        if (cooldownSec > 0 && lastAppOpenShowTime > 0 && (System.currentTimeMillis() - lastAppOpenShowTime) < (cooldownSec * 1000L)) {
            Log.d("[ADS_LOG]", "⏳ Foreground AppOpen cooldown active during backgrounding. Skipping pre-fetch to protect Show Rate!");
            return;
        }
        if (MailER_AdPacing.appOpenGapRemainingMs(myApplication, cooldownSec) > 0) {
            Log.d("[ADS_LOG]", "⏳ Interstitial was just shown. Skipping AppOpen pre-fetch to protect Show Rate!");
            return;
        }
        if (!isAdAvailable() && !isLoadingAd) {
            Log.d("[ADS_LOG]", "📱 App moved to Background! Pre-fetching AppOpen ad for upcoming foreground return...");
            fetchAd();
        }
    }

    /**
     * Utility method to check if ad was loaded more than n hours ago.
     */
    private boolean wasLoadTimeLessThanNHoursAgo(long numHours) {
        long dateDifference = (new Date()).getTime() - this.loadTime;
        long numMilliSecondsPerHour = 3600000;
        return (dateDifference < (numMilliSecondsPerHour * numHours));
    }

}
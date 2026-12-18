package com.festival.flyer.postermaker.adManager;

import android.app.Activity;
import android.content.Context;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;

import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;
import com.festival.flyer.postermaker.utils.MailER_AnalyticsManager;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public class MailER_InterstitialAdManager {
    private static final String TAG = "AdTracker";
    private final Context context;
    private final MailER_PreferenceClass preferenceClass;
    private String admobInterstitialAdId;
    private android.app.Dialog progressDialog;
    
    private InterstitialAd mInterstitialAd;
    private boolean isLoading = false;
    private Activity pendingActivity = null;
    private OnAdLoadInterface pendingInterface = null;

    private boolean isADTimer = true;
    public static long InterAdTimer = 2000;

    // App-wide Double-Click & Full-Screen Transition Protection
    public static volatile boolean isShowingFullScreenAd = false;
    private static long adShowStartTime = 0;
    private static long lastAdCallTime = 0;
    private static final long DEBOUNCE_DELAY_MS = 400; // 400ms standard debounce protection across all triggers

    public static boolean isAdCurrentlyActive() {
        if (!isShowingFullScreenAd) {
            return false;
        }
        if (adShowStartTime > 0 && (SystemClock.elapsedRealtime() - adShowStartTime > 45000)) {
            Log.w(TAG, "Safety watchdog: isShowingFullScreenAd was true for > 45s, resetting lock.");
            isShowingFullScreenAd = false;
            return false;
        }
        return true;
    }

    public MailER_InterstitialAdManager(Context context) {
        this.context = context;
        preferenceClass = new MailER_PreferenceClass(context);
        admobInterstitialAdId = getAdUnitId();
    }

    private String getAdUnitId() {
        if (com.festival.flyer.postermaker.BuildConfig.DEBUG) {
            return "ca-app-pub-3940256099942544/1033173712";
        }
        if (preferenceClass == null) return "";
        boolean isOnboardingDone = preferenceClass.getRateSubmited("isOnboardingDone");
        String id = "";
        if (!isOnboardingDone) {
            id = preferenceClass.getAdsId("OnboardingInterAdID");
        }
        if (id == null || id.trim().isEmpty()) {
            id = preferenceClass.getAdsId("interstitial_ad_id");
        }
        if (id == null || id.trim().isEmpty()) {
            id = preferenceClass.getAdsId("OnboardingInterAdID");
        }
        if (id == null || id.trim().isEmpty()) {
            id = preferenceClass.getAdsId("InterstitalAdunitID");
        }
        if (id == null || id.trim().isEmpty()) {
            id = preferenceClass.getDataType("InterstitalAdunitID");
        }
        return MailER_PreferenceClass.getSafeAdUnitId(id, "interstitial");
    }

    // =========================================================================
    // TIME-BASED FREQUENCY CAPPING & CAPACITY CONTROLS (REMOTE CONFIG DRIVEN)
    // =========================================================================

    public static boolean isInterstitialEnabled(Context context) {
        if (context == null) return true;
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        try {
            FirebaseRemoteConfig rc = FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, context);
                if (masterJson != null && !masterJson.trim().isEmpty()) {
                    JSONObject root = new JSONObject(masterJson);
                    JSONObject interObj = root.optJSONObject("interstitial_ad");
                    if (interObj == null) interObj = root.optJSONObject("interstitial");
                    if (interObj != null && interObj.has("enabled")) {
                        return interObj.optBoolean("enabled", true);
                    }
                }
                if (rc.getKeysByPrefix("").contains("interstitial_enabled")) {
                    return rc.getBoolean("interstitial_enabled");
                }
            }
        } catch (Exception ignored) {}
        return pref.getBoolean("interstitial_enabled", pref.getBoolean("interstitial_global_enabled", true));
    }

    public static int getTargetClickCount(Context context) {
        if (context == null) return 4;
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        try {
            FirebaseRemoteConfig rc = FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, context);
                if (masterJson != null && !masterJson.trim().isEmpty()) {
                    JSONObject root = new JSONObject(masterJson);
                    JSONObject interObj = root.optJSONObject("interstitial_ad");
                    if (interObj == null) interObj = root.optJSONObject("interstitial");
                    if (interObj != null) {
                        if (interObj.has("count")) return interObj.optInt("count", 4);
                        if (interObj.has("click_interval")) return interObj.optInt("click_interval", 4);
                        if (interObj.has("default_click_interval")) return interObj.optInt("default_click_interval", 4);
                    }
                }
                if (rc.getKeysByPrefix("").contains("interstitial_ad_count")) {
                    return (int) rc.getLong("interstitial_ad_count");
                }
                if (rc.getKeysByPrefix("").contains("interstitial_count")) {
                    return (int) rc.getLong("interstitial_count");
                }
            }
        } catch (Exception ignored) {}
        int count = pref.getInt("interstitial_count", 0);
        if (count <= 0) count = pref.getAdsStatus("interstitalAdStatus");
        return (count > 0) ? count : 4;
    }

    public static int getCooldownSeconds(Context context) {
        if (context == null) return 60;
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        try {
            FirebaseRemoteConfig rc = FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, context);
                if (masterJson != null && !masterJson.trim().isEmpty()) {
                    JSONObject root = new JSONObject(masterJson);
                    JSONObject interObj = root.optJSONObject("interstitial_ad");
                    if (interObj == null) interObj = root.optJSONObject("interstitial");
                    if (interObj != null) {
                        if (interObj.has("cooldown_seconds")) return interObj.optInt("cooldown_seconds", 60);
                        if (interObj.has("cooldown_sec")) return interObj.optInt("cooldown_sec", 60);
                    }
                }
                if (rc.getKeysByPrefix("").contains("interstitial_cooldown_seconds")) {
                    return (int) rc.getLong("interstitial_cooldown_seconds");
                }
                if (rc.getKeysByPrefix("").contains("interstitial_cooldown")) {
                    return (int) rc.getLong("interstitial_cooldown");
                }
            }
        } catch (Exception ignored) {}
        return pref.getInt("interstitial_cooldown_seconds", 60);
    }

    public static int getDailyCap(Context context) {
        if (context == null) return 7;
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        try {
            FirebaseRemoteConfig rc = FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, context);
                if (masterJson != null && !masterJson.trim().isEmpty()) {
                    JSONObject root = new JSONObject(masterJson);
                    JSONObject interObj = root.optJSONObject("interstitial_ad");
                    if (interObj == null) interObj = root.optJSONObject("interstitial");
                    if (interObj != null) {
                        if (interObj.has("daily_cap")) return interObj.optInt("daily_cap", 7);
                        if (interObj.has("max_daily_ads")) return interObj.optInt("max_daily_ads", 7);
                    }
                }
                if (rc.getKeysByPrefix("").contains("interstitial_daily_cap")) {
                    return (int) rc.getLong("interstitial_daily_cap");
                }
            }
        } catch (Exception ignored) {}
        return pref.getInt("interstitial_daily_cap", 7);
    }

    public static int getHourlyCap(Context context) {
        if (context == null) return 3;
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        try {
            FirebaseRemoteConfig rc = FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, context);
                if (masterJson != null && !masterJson.trim().isEmpty()) {
                    JSONObject root = new JSONObject(masterJson);
                    JSONObject interObj = root.optJSONObject("interstitial_ad");
                    if (interObj == null) interObj = root.optJSONObject("interstitial");
                    if (interObj != null) {
                        if (interObj.has("hourly_cap")) return interObj.optInt("hourly_cap", 3);
                        if (interObj.has("max_hourly_ads")) return interObj.optInt("max_hourly_ads", 3);
                    }
                }
                if (rc.getKeysByPrefix("").contains("interstitial_hourly_cap")) {
                    return (int) rc.getLong("interstitial_hourly_cap");
                }
            }
        } catch (Exception ignored) {}
        return pref.getInt("interstitial_hourly_cap", 3);
    }

    public static long getLastInterstitialShowTime(Context context) {
        if (context == null) return 0L;
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        return pref.getLong("last_interstitial_show_time", 0L);
    }

    /** True during the interstitial cooldown, and during full_screen_min_gap_seconds after an App Open ad. */
    /** A preload may start this long before the cooldown ends, so the ad is ready when the user's tap is due. */
    private static final int PRELOAD_AHEAD_SECONDS = 60;

    private static boolean isTooEarlyToPreload(Context context) {
        return isCooldownActive(context) && getRemainingCooldownSeconds(context) > PRELOAD_AHEAD_SECONDS;
    }

    private static void dismissQuietly(android.app.Dialog dialog) {
        try {
            if (dialog != null && dialog.isShowing()) dialog.dismiss();
        } catch (Exception ignored) {
            // the activity that owned the dialog is gone
        }
    }

    public static boolean isCooldownActive(Context context) {
        if (MailER_AdPacing.interstitialGapRemainingMs(context) > 0) return true;
        int cooldownSec = getCooldownSeconds(context);
        if (cooldownSec <= 0) return false;
        long lastShowTime = getLastInterstitialShowTime(context);
        if (lastShowTime <= 0) return false;
        long elapsed = System.currentTimeMillis() - lastShowTime;
        return (elapsed < cooldownSec * 1000L);
    }

    public static int getRemainingCooldownSeconds(Context context) {
        long gapMs = MailER_AdPacing.interstitialGapRemainingMs(context);
        long cooldownMs = MailER_AdPacing.remainingMs(System.currentTimeMillis(),
                getLastInterstitialShowTime(context), getCooldownSeconds(context));
        return (int) (Math.max(gapMs, cooldownMs) / 1000L);
    }

    public static int getDailyCount(Context context) {
        if (context == null) return 0;
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String savedDate = pref.getDataType("interstitial_daily_date", "");
        if (!today.equals(savedDate)) {
            // Calendar date changed: automatically reset count
            pref.setDataType("interstitial_daily_date", today);
            pref.setInt("interstitial_daily_count", 0);
            return 0;
        }
        return pref.getInt("interstitial_daily_count", 0);
    }

    public static boolean isDailyCapReached(Context context) {
        int dailyCap = getDailyCap(context);
        if (dailyCap <= 0) return false; // 0 = unlimited
        return getDailyCount(context) >= dailyCap;
    }

    public static int getHourlyCount(Context context) {
        if (context == null) return 0;
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        long now = System.currentTimeMillis();
        long windowStart = pref.getLong("interstitial_hourly_window_start", 0L);
        if (windowStart <= 0 || (now - windowStart >= 3600000L)) {
            // 1-hour rolling window elapsed: automatically reset count
            pref.setLong("interstitial_hourly_window_start", now);
            pref.setInt("interstitial_hourly_count", 0);
            return 0;
        }
        return pref.getInt("interstitial_hourly_count", 0);
    }

    public static boolean isHourlyCapReached(Context context) {
        int hourlyCap = getHourlyCap(context);
        if (hourlyCap <= 0) return false; // 0 = unlimited
        return getHourlyCount(context) >= hourlyCap;
    }

    public static void recordInterstitialShown(Context context) {
        if (context == null) return;
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        long now = System.currentTimeMillis();

        // 1. Record last shown timestamp for cooldown tracking
        pref.setLong("last_interstitial_show_time", now);

        // Do NOT count Onboarding or Splash ads against in-app Daily/Hourly caps!
        boolean isOnboarding = false;
        if (context instanceof Activity) {
            String actName = context.getClass().getSimpleName();
            if (actName.contains("Onboarding") || actName.contains("SplashScreen")) {
                isOnboarding = true;
            }
        }
        if (!pref.getRateSubmited("isOnboardingDone")) {
            isOnboarding = true;
        }
        if (isOnboarding) {
            Log.d(TAG, "ℹ️ Onboarding/Splash Interstitial shown: Not counted against in-app Daily/Hourly caps.");
            return;
        }

        // 2. Increment Daily Count
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(now));
        String savedDate = pref.getDataType("interstitial_daily_date", "");
        int daily = 0;
        if (today.equals(savedDate)) {
            daily = pref.getInt("interstitial_daily_count", 0);
        } else {
            pref.setDataType("interstitial_daily_date", today);
        }
        daily++;
        pref.setInt("interstitial_daily_count", daily);

        // 3. Increment Hourly Count (rolling window)
        long windowStart = pref.getLong("interstitial_hourly_window_start", 0L);
        int hourly = 0;
        if (windowStart > 0 && (now - windowStart < 3600000L)) {
            hourly = pref.getInt("interstitial_hourly_count", 0);
        } else {
            pref.setLong("interstitial_hourly_window_start", now);
        }
        hourly++;
        pref.setInt("interstitial_hourly_count", hourly);

        Log.d(TAG, "📊 In-App Interstitial Shown Recorded: Daily (" + daily + "/" + getDailyCap(context)
                + "), Hourly (" + hourly + "/" + getHourlyCap(context)
                + "), Cooldown=" + getCooldownSeconds(context) + "s");
    }

    // =========================================================================
    // AD LOADING & PRE-FETCHING (SMART JIT & REQUEST PROTECTION)
    // =========================================================================

    public void loadAd() {
        dropExpiredInterstitial();
        if (mInterstitialAd != null || isLoading) {
            return;
        }
        if (!MailER_ConsentGate.canRequestAds(context)) {
            return; // no ad requests before UMP consent is available
        }
        if (isClickBlocked()) {
            Log.d(TAG, "🛡️ Interstitial request skipped: ad click protection is active.");
            return;
        }

        boolean isEnabled = isInterstitialEnabled(context);
        boolean isOnboardingDone = preferenceClass.getRateSubmited("isOnboardingDone");
        boolean isOnbEnabled = preferenceClass.getBoolean("is_onboarding_inter_enabled", true);
        boolean isAllowedToLoad = isOnboardingDone ? isEnabled : (isOnbEnabled || isEnabled);
        String adType = preferenceClass.getDataType("interstitial_ad_type", "interstitial");
        if (!isAllowedToLoad || "none".equalsIgnoreCase(adType) || "off".equalsIgnoreCase(adType) || "false".equalsIgnoreCase(adType)) {
            Log.d(TAG, "Interstitial Ad is disabled or type is none. Skipping load.");
            return;
        }

        // SMART REQUEST PROTECTION: If caps are reached or cooldown is active, DO NOT request ad from AdMob!
        // This ensures zero wasted requests and protects Show Rate (85%+)!
        if (isOnboardingDone) {
            long waitMs = nextLoadAllowedAt - SystemClock.elapsedRealtime();
            if (waitMs > 0) {
                Log.d(TAG, "⏳ Interstitial load throttled: " + consecutiveLoadFailures + " failed load(s), next try in " + (waitMs / 1000) + "s.");
                return;
            }
            if (isDailyCapReached(context)) {
                Log.d(TAG, "🛑 Interstitial Daily Cap reached (" + getDailyCount(context) + "/" + getDailyCap(context) + "). Aborting loadAd() to protect Show Rate!");
                return;
            }
            if (isHourlyCapReached(context)) {
                Log.d(TAG, "🛑 Interstitial Hourly Cap reached (" + getHourlyCount(context) + "/" + getHourlyCap(context) + "). Aborting loadAd() to protect Show Rate!");
                return;
            }
            if (isTooEarlyToPreload(context)) {
                Log.d(TAG, "🛑 Interstitial Cooldown active (" + getRemainingCooldownSeconds(context) + "s remaining). Aborting loadAd() to protect Show Rate!");
                return;
            }
        }

        admobInterstitialAdId = getAdUnitId();
        if (admobInterstitialAdId.isEmpty()) {
            Log.d(TAG, "Interstitial Ad ID is empty. Skipping load.");
            return;
        }

        isLoading = true;
        final long loadStartTime = System.currentTimeMillis();
        final String finalAdUnitId = admobInterstitialAdId;
        MailER_AnalyticsManager.getInstance().trackAdRequest(context, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, finalAdUnitId, "interstitial_global", "interstitial_preload");

        AdRequest request = new AdRequest.Builder().build();
        Log.d(TAG, "Preloading Interstitial Ad (AdMob)... ID: " + admobInterstitialAdId);
        
        InterstitialAd.load(context, admobInterstitialAdId, request, new InterstitialAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull InterstitialAd ad) {
                long durationMs = System.currentTimeMillis() - loadStartTime;
                Log.d(TAG, "AdMob Interstitial Ad Preloaded Successfully!");
                mInterstitialAd = ad;
                mInterstitialLoadTime = System.currentTimeMillis();
                isLoading = false;
                consecutiveLoadFailures = 0;
                nextLoadAllowedAt = 0L;

                MailER_AnalyticsManager.getInstance().trackAdLoaded(context, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, finalAdUnitId, "interstitial_global", "interstitial_preload", durationMs, false);
                ad.setOnPaidEventListener(adValue -> {
                    MailER_AnalyticsManager.getInstance().trackAdRevenue(context, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, finalAdUnitId, "interstitial_global", "interstitial_preload", adValue);
                });

                com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logAdEvent(context, "ad_load_success", "interstitial", admobInterstitialAdId, null, null);
                
                if (pendingActivity != null && pendingInterface != null) {
                    dismissQuietly(progressDialog);
                    Activity act = pendingActivity;
                    OnAdLoadInterface inf = pendingInterface;
                    pendingActivity = null;
                    pendingInterface = null;
                    loadAndShowAdmob(act, inf);
                }
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                long durationMs = System.currentTimeMillis() - loadStartTime;
                Log.d(TAG, "AdMob Interstitial Ad Failed to Preload: " + loadAdError.getMessage());
                mInterstitialAd = null;
                isLoading = false;
                consecutiveLoadFailures++;
                nextLoadAllowedAt = SystemClock.elapsedRealtime()
                        + MailER_AdPacing.backoffMs(BACKOFF_BASE_MS, consecutiveLoadFailures);
                MailER_AnalyticsManager.getInstance().trackAdLoadFailed(context, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, finalAdUnitId, "interstitial_global", "interstitial_preload", loadAdError, durationMs);
                com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logAdEvent(context, "ad_load_failed", "interstitial", admobInterstitialAdId, null, loadAdError.getMessage());
                
                if (pendingActivity != null && pendingInterface != null) {
                    dismissQuietly(progressDialog);
                    OnAdLoadInterface inf = pendingInterface;
                    pendingActivity = null;
                    pendingInterface = null;
                    isShowingFullScreenAd = false; // Release lock on load failure
                    inf.onAdClose();
                }
            }
        });
    }

    private void loadAndShowAdmob(Activity activity, OnAdLoadInterface onAdLoadInterface) {
        if (activity == null || activity.isFinishing()) {
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }

        final OnAdLoadInterface safeCallback = (onAdLoadInterface instanceof SingleUseAdCallback)
                ? onAdLoadInterface
                : new SingleUseAdCallback(onAdLoadInterface);

        final String screenName = MailER_AnalyticsManager.getNormalizedScreenName(activity);
        final String currentAdId = admobInterstitialAdId;
        dropExpiredInterstitial();
        final boolean isCached = (mInterstitialAd != null);

        MailER_AnalyticsManager.getInstance().trackAdShowAttempt(activity, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, currentAdId, "interstitial_global", screenName, isCached);
        if (isCached) {
            MailER_AnalyticsManager.getInstance().trackAdCacheHit(activity, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, currentAdId, "interstitial_global", screenName);
        } else {
            MailER_AnalyticsManager.getInstance().trackAdCacheMiss(activity, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, currentAdId, "interstitial_global", screenName);
        }

        if (mInterstitialAd != null) {
            if (!canShowOnScreenNow(activity)) {
                // The user left the app or this screen (e.g. while the loading dialog was up). Showing now would
                // put a full-screen ad over whatever they return to, so keep the ad cached and continue the flow.
                Log.d(TAG, "Interstitial not shown: app/screen is not in the foreground. Ad kept for the next placement.");
                isShowingFullScreenAd = false;
                safeCallback.onAdClose();
                return;
            }
            isShowingFullScreenAd = true;
            adShowStartTime = SystemClock.elapsedRealtime();

            final String currentScreen = screenName;
            mInterstitialAd.setOnPaidEventListener(adValue -> {
                MailER_AnalyticsManager.getInstance().trackAdRevenue(activity, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, currentAdId, "interstitial_global", currentScreen, adValue);
            });
            mInterstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override
                public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                    Log.d(TAG, "Failed to show AdMob Interstitial: " + adError.getMessage());
                    isShowingFullScreenAd = false;
                    MailER_AppOpenManager.setIsShowingAd(false);
                    MailER_AnalyticsManager.getInstance().trackAdShowFailed(activity, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, currentAdId, "interstitial_global", screenName, adError);
                    mInterstitialAd = null;
                    safeCallback.onAdClose();
                }

                @Override
                public void onAdShowedFullScreenContent() {
                    lastAttemptShown = true;
                    MailER_AdPacing.markInterstitial();
                    isShowingFullScreenAd = true;
                    MailER_AppOpenManager.setIsShowingAd(true);
                    MailER_AppOpenManager.lastInterstitialShowTime = System.currentTimeMillis();
                    recordInterstitialShown(activity != null ? activity : context);
                    MailER_AnalyticsManager.getInstance().trackAdShown(activity, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, currentAdId, "interstitial_global", screenName);
                }

                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    MailER_AnalyticsManager.getInstance().trackAdImpression(activity, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, currentAdId, "interstitial_global", screenName);
                }

                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    MailER_AdClickProtectionManager.recordAdClick(context, MailER_AnalyticsManager.FORMAT_INTERSTITIAL);
                    MailER_AnalyticsManager.getInstance().trackAdClicked(activity, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, currentAdId, "interstitial_global", screenName);
                    MailER_AppOpenManager.notifyAdClicked();
                }

                @Override
                public void onAdDismissedFullScreenContent() {
                    Log.d(TAG, "AdMob Interstitial Dismissed by user.");
                    MailER_AdPacing.markInterstitial();
                    isShowingFullScreenAd = false;
                    MailER_AppOpenManager.setIsShowingAd(false);
                    MailER_AnalyticsManager.getInstance().trackAdDismissed(activity, MailER_AnalyticsManager.FORMAT_INTERSTITIAL, currentAdId, "interstitial_global", screenName);
                    mInterstitialAd = null;
                    safeCallback.onAdClose();
                    isADTimer = false;
                    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> isADTimer = true, InterAdTimer);
                }
            });
            mInterstitialAd.show(activity);
        } else {
            if (activity.getClass().getSimpleName().contains("SplashScreen")) {
                Log.d(TAG, "Fallback Interstitial not preloaded on Splash Screen. Skipping wait to protect UX & Show Rate!");
                safeCallback.onAdClose();
                return;
            }

            isShowingFullScreenAd = true;
            adShowStartTime = SystemClock.elapsedRealtime();
            pendingActivity = activity;
            pendingInterface = safeCallback;

            boolean isDialogDisabled = (activity.getClass().getSimpleName().contains("SplashScreen")
                    || activity.getClass().getSimpleName().contains("Onboarding"));
            if (!isDialogDisabled) {
                if (progressDialog == null || !progressDialog.isShowing()) {
                    progressDialog = com.festival.flyer.postermaker.utils.MailER_MaterialDialogUtils.getInstance().createAnimationDialog(activity);
                    progressDialog.setCancelable(false);
                    progressDialog.show();
                }
            }
            final int myWaitToken = ++pendingWaitToken;
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                // Token check: a timeout left over from an earlier wait must not cancel a newer one.
                if (myWaitToken == pendingWaitToken && pendingActivity != null && pendingInterface != null) {
                    if (progressDialog != null && progressDialog.isShowing()) {
                        try { progressDialog.dismiss(); } catch (Exception ignored) {}
                    }
                    OnAdLoadInterface inf = pendingInterface;
                    pendingActivity = null;
                    pendingInterface = null;
                    isShowingFullScreenAd = false;
                    if (inf != null) inf.onAdClose();
                }
            }, 5500);
            if (!isLoading) {
                loadAd();
            }
            if (!isLoading && mInterstitialAd == null && pendingInterface == safeCallback) {
                // loadAd() refused to make a request (disabled, cap/cooldown, empty ID or no consent).
                // Nothing is coming, so don't hold the user on the loading dialog for 5.5 seconds.
                if (progressDialog != null && progressDialog.isShowing()) {
                    try { progressDialog.dismiss(); } catch (Exception ignored) {}
                }
                pendingActivity = null;
                pendingInterface = null;
                pendingWaitToken++;
                isShowingFullScreenAd = false;
                safeCallback.onAdClose();
            }
        }
    }

    private int pendingWaitToken = 0;

    // A completed count whose ad could not be shown (not loaded in time / no fill) is kept for the next tap.
    private boolean hasMissedAd = false;
    private boolean lastAttemptShown = false;

    // Failed loads: wait 30s, 60s, 120s ... up to 10 min before the next request. A successful load resets it.
    private static final long BACKOFF_BASE_MS = 30_000L;
    private int consecutiveLoadFailures = 0;
    private long nextLoadAllowedAt = 0L;

    private boolean isClickBlocked() {
        return MailER_AdClickProtectionManager.isFormatBlocked(context, MailER_AnalyticsManager.FORMAT_INTERSTITIAL);
    }

    /**
     * A missed ad is retried quietly: while it is still loading (or just failed) the user continues without the
     * loading dialog, and the ad is shown on the first counted tap after it is ready.
     */
    private boolean waitQuietlyForMissedAd() {
        if (!hasMissedAd || mInterstitialAd != null) return false;
        loadAd(); // does nothing while loading or backing off after a failure
        return true;
    }

    /** Shows the ad for a completed count; the count starts again from 0 only when the ad really appeared. */
    private void showForCompletedCount(Activity activity, String countKey, int targetInterval, OnAdLoadInterface callback) {
        preferenceClass.setInt(countKey, 0);
        lastAttemptShown = false;
        loadAndShowAdmob(activity, new SingleUseAdCallback(() -> {
            hasMissedAd = !lastAttemptShown;
            if (hasMissedAd) {
                Log.d(TAG, "Interstitial was not ready; count kept at " + (targetInterval - 1) + "/" + targetInterval + " for the next tap.");
                preferenceClass.setInt(countKey, Math.max(0, targetInterval - 1));
            }
            callback.onAdClose();
        }));
    }

    /** True only when the app is in the foreground and this activity is at least started (not paused in the background). */
    private static boolean canShowOnScreenNow(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return false;
        try {
            if (!androidx.lifecycle.ProcessLifecycleOwner.get().getLifecycle().getCurrentState()
                    .isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
                return false;
            }
            if (activity instanceof androidx.lifecycle.LifecycleOwner) {
                return ((androidx.lifecycle.LifecycleOwner) activity).getLifecycle().getCurrentState()
                        .isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED);
            }
        } catch (Exception ignored) {}
        return true;
    }

    // =========================================================================
    // INTERSTITIAL DISPLAY TRIGGERS WITH FREQUENCY CAPPING & CLICK RETENTION
    // =========================================================================

    // Google: interstitials expire about 1 hour after loading. An older ad fails to show / earns no impression.
    private long mInterstitialLoadTime = 0L;
    private static final long INTERSTITIAL_MAX_AGE_MS = 55L * 60L * 1000L;

    private java.lang.ref.WeakReference<Activity> lastAdCallActivity = new java.lang.ref.WeakReference<>(null);

    private boolean isSameScreenAsLastCall(Activity activity) {
        Activity last = lastAdCallActivity.get();
        return activity != null && last == activity;
    }

    private void dropExpiredInterstitial() {
        if (mInterstitialAd != null && mInterstitialLoadTime > 0
                && System.currentTimeMillis() - mInterstitialLoadTime > INTERSTITIAL_MAX_AGE_MS) {
            Log.d(TAG, "Cached interstitial is older than 55 min; discarding it (would not count as an impression).");
            mInterstitialAd = null;
            mInterstitialLoadTime = 0L;
        }
    }

    /** Back press: no ad and no click counting unless "back_press_interstitial" is true for this user's segment. */
    public void showBackPressAdIfAvailable(Activity activity, OnAdLoadInterface onAdLoadInterface) {
        if (MailER_AdPacing.backPressInterstitial(MailER_AdPacing.activeConfig(context))) {
            showAdIfAvailable(activity, onAdLoadInterface);
        } else if (onAdLoadInterface != null) {
            onAdLoadInterface.onAdClose();
        }
    }

    public void showAdIfAvailable(Activity activity, OnAdLoadInterface onAdLoadInterface) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastAdCallTime < DEBOUNCE_DELAY_MS || isAdCurrentlyActive()) {
            Log.d(TAG, "⚠️ Rapid double-tap or ad already showing! Ignoring duplicate call to prevent skipping ad. (diff=" + (now - lastAdCallTime) + "ms, isShowing=" + isShowingFullScreenAd + ")");
            // Duplicate tap on the SAME screen: drop it (running the callback opened the next screen twice).
            // A call from a different screen keeps the old behaviour and continues without an ad.
            if (!isSameScreenAsLastCall(activity) && onAdLoadInterface != null) {
                onAdLoadInterface.onAdClose();
            }
            return;
        }
        lastAdCallTime = now;
        lastAdCallActivity = new java.lang.ref.WeakReference<>(activity);

        if (activity == null || activity.isFinishing()) {
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }

        final OnAdLoadInterface safeCallback = new SingleUseAdCallback(onAdLoadInterface);

        if (isClickBlocked()) {
            Log.d(TAG, "🛡️ Interstitial suppressed: ad click protection is active.");
            safeCallback.onAdClose();
            return;
        }

        if (!isADTimer) {
            safeCallback.onAdClose();
            return;
        }

        // 1. Check Global Interstitial Enabled & Ad Type from Firebase Remote Config
        boolean isEnabled = isInterstitialEnabled(activity);
        String adType = preferenceClass.getDataType("interstitial_ad_type", "interstitial");

        if (!isEnabled || "none".equalsIgnoreCase(adType) || "off".equalsIgnoreCase(adType) || "false".equalsIgnoreCase(adType)) {
            Log.d(TAG, "Interstitial Ad is disabled via Remote Config (enabled=" + isEnabled + ", adType=" + adType + ")");
            safeCallback.onAdClose();
            return;
        }

        // 2. Frequency Capping: Daily Cap Check
        if (isDailyCapReached(activity)) {
            Log.d(TAG, "🚫 Interstitial Daily Cap reached (" + getDailyCount(activity) + "/" + getDailyCap(activity) + "). Suppressing interstitial.");
            safeCallback.onAdClose();
            return;
        }

        // 3. Frequency Capping: Hourly Cap Check
        if (isHourlyCapReached(activity)) {
            Log.d(TAG, "🚫 Interstitial Hourly Cap reached (" + getHourlyCount(activity) + "/" + getHourlyCap(activity) + "). Suppressing interstitial.");
            safeCallback.onAdClose();
            return;
        }

        // 4. Editing Screen Exemption:
        // Editing screens have NO role in the global click counter and are managed via Reward Timer
        boolean isEditorScreen = (activity.getClass().getSimpleName().contains("PosterEdit"));
        if (isEditorScreen) {
            Log.d(TAG, "Editor screen requested interstitial - bypassing global click counter");
            if (isCooldownActive(activity)) {
                Log.d(TAG, "⏳ Editor screen interstitial skipped due to cooldown.");
                safeCallback.onAdClose();
                return;
            }
            loadAndShowAdmob(activity, safeCallback);
            return;
        }

        // 5. Target Click Count from Remote Config (default 4)
        int targetInterval = getTargetClickCount(activity);

        // 6. Global Click Counter across all other screens in the app
        int currentCount = preferenceClass.getInt("getClickCount", 0) + 1;
        Log.d(TAG, "▶️ Global Interstitial Click Count: " + currentCount + " / " + targetInterval);

        // Smart JIT Preload Trigger: Exactly at (targetInterval - 1)
        // ONLY pre-fetch if cooldown is NOT active and caps are NOT reached!
        int preloadTrigger = Math.max(1, targetInterval - 1);
        dropExpiredInterstitial();
        // ">=" so the early preload still happens when the trigger click fell inside a cooldown (the count is then
        // held at target-1). loadAd() itself refuses during cooldown/caps or when an ad is loaded or loading.
        if (!hasMissedAd && currentCount >= preloadTrigger && mInterstitialAd == null && !isLoading) {
            if (!isTooEarlyToPreload(activity)) {
                Log.d(TAG, "⚡ Smart JIT Preload triggered at click " + currentCount + " (target=" + targetInterval + "). Preloading ad silently...");
                loadAd();
            } else {
                Log.d(TAG, "⏳ Preload skipped at click " + currentCount + " because cooldown is active (" + getRemainingCooldownSeconds(activity) + "s remaining). No wasted request!");
            }
        }

        if (currentCount < targetInterval) {
            preferenceClass.setInt("getClickCount", currentCount);
            safeCallback.onAdClose();
            return;
        }

        // 7. Target Reached! Verify Cooldown before showing
        if (isCooldownActive(activity)) {
            int remainingSec = getRemainingCooldownSeconds(activity);
            Log.d(TAG, "⏳ Interstitial Target Reached (" + targetInterval + ") BUT Cooldown is active (" + remainingSec + "s remaining)!");
            // CLICK RETENTION: Retain click count at (targetInterval - 1) so next click after cooldown triggers smoothly!
            preferenceClass.setInt("getClickCount", targetInterval - 1);
            safeCallback.onAdClose();
            return;
        }

        // Target reached AND Cooldown is clear! Reset global counter to 0 and show the ad
        if (waitQuietlyForMissedAd()) {
            preferenceClass.setInt("getClickCount", targetInterval - 1);
            safeCallback.onAdClose();
            return;
        }
        Log.d(TAG, "⚡ Global Interstitial Target Reached (" + targetInterval + ") & Cooldown Clear! Showing Ad...");
        showForCompletedCount(activity, "getClickCount", targetInterval, safeCallback);
    }

    public void showInterstitialAd(Activity activity, OnAdLoadInterface onAdLoadInterface) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastAdCallTime < DEBOUNCE_DELAY_MS || isAdCurrentlyActive()) {
            Log.d(TAG, "⚠️ Rapid double-tap or ad already showing in showInterstitialAd! Ignoring duplicate call.");
            // Duplicate tap on the SAME screen: drop it (running the callback opened the next screen twice).
            // A call from a different screen keeps the old behaviour and continues without an ad.
            if (!isSameScreenAsLastCall(activity) && onAdLoadInterface != null) {
                onAdLoadInterface.onAdClose();
            }
            return;
        }
        lastAdCallTime = now;
        lastAdCallActivity = new java.lang.ref.WeakReference<>(activity);

        if (activity == null || activity.isFinishing()) {
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }

        final OnAdLoadInterface safeCallback = new SingleUseAdCallback(onAdLoadInterface);

        if (isClickBlocked()) {
            Log.d(TAG, "🛡️ Interstitial suppressed: ad click protection is active.");
            safeCallback.onAdClose();
            return;
        }

        boolean isOnboarding = (activity.getClass().getSimpleName().contains("Onboarding")
                || activity.getClass().getSimpleName().contains("SplashScreen"));
        if (isOnboarding) {
            boolean isOnbEnabled = preferenceClass.getBoolean("is_onboarding_inter_enabled", true);
            if (!isOnbEnabled) {
                safeCallback.onAdClose();
                return;
            }
        } else {
            boolean isEnabled = isInterstitialEnabled(activity);
            String adType = preferenceClass.getDataType("interstitial_ad_type", "interstitial");

            if (!isEnabled || "none".equalsIgnoreCase(adType) || "off".equalsIgnoreCase(adType) || "false".equalsIgnoreCase(adType)) {
                safeCallback.onAdClose();
                return;
            }

            // Frequency Capping: Daily Cap Check
            if (isDailyCapReached(activity)) {
                Log.d(TAG, "🚫 Direct Interstitial suppressed: Daily cap reached (" + getDailyCount(activity) + "/" + getDailyCap(activity) + ").");
                safeCallback.onAdClose();
                return;
            }

            // Frequency Capping: Hourly Cap Check
            if (isHourlyCapReached(activity)) {
                Log.d(TAG, "🚫 Direct Interstitial suppressed: Hourly cap reached (" + getHourlyCount(activity) + "/" + getHourlyCap(activity) + ").");
                safeCallback.onAdClose();
                return;
            }

            // Frequency Capping: Cooldown Check
            if (isCooldownActive(activity)) {
                Log.d(TAG, "⏳ Direct Interstitial suppressed: Cooldown active (" + getRemainingCooldownSeconds(activity) + "s remaining).");
                safeCallback.onAdClose();
                return;
            }
        }
        loadAndShowAdmob(activity, safeCallback);
    }

    public void showEDitAdIfAvailable(Activity activity, OnAdLoadInterface onAdLoadInterface) {
        // Disabled: Edit screen click-based interstitial ads removed as requested.
        // The edit screen is controlled via the Firebase Reward Video Timer.
        long now = SystemClock.elapsedRealtime();
        if (now - lastAdCallTime < 500) {
            return;
        }
        lastAdCallTime = now;
        lastAdCallActivity = new java.lang.ref.WeakReference<>(activity);
        if (onAdLoadInterface != null) {
            onAdLoadInterface.onAdClose();
        }
    }

    public void showSearchAdIfAvailable(Activity activity, OnAdLoadInterface onAdLoadInterface) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastAdCallTime < DEBOUNCE_DELAY_MS || isAdCurrentlyActive()) {
            Log.d(TAG, "⚠️ Rapid double-tap or ad already showing in showSearchAdIfAvailable! Ignoring duplicate call.");
            // Duplicate tap on the SAME screen: drop it (running the callback opened the next screen twice).
            // A call from a different screen keeps the old behaviour and continues without an ad.
            if (!isSameScreenAsLastCall(activity) && onAdLoadInterface != null) {
                onAdLoadInterface.onAdClose();
            }
            return;
        }
        lastAdCallTime = now;
        lastAdCallActivity = new java.lang.ref.WeakReference<>(activity);

        if (activity == null || activity.isFinishing()) {
            if (onAdLoadInterface != null) onAdLoadInterface.onAdClose();
            return;
        }

        final OnAdLoadInterface safeCallback = new SingleUseAdCallback(onAdLoadInterface);

        if (isClickBlocked()) {
            Log.d(TAG, "🛡️ Interstitial suppressed: ad click protection is active.");
            safeCallback.onAdClose();
            return;
        }

        if (!isADTimer) {
            safeCallback.onAdClose();
            return;
        }

        // 1. Check if Search Interstitial is enabled in Remote Config
        boolean isGlobalEnabled = isInterstitialEnabled(activity);
        boolean isSearchEnabled = preferenceClass.getBoolean("search_interstitial_enabled", isGlobalEnabled);
        String adType = preferenceClass.getDataType("interstitial_ad_type", "interstitial");

        if (!isSearchEnabled || "none".equalsIgnoreCase(adType) || "off".equalsIgnoreCase(adType) || "false".equalsIgnoreCase(adType)) {
            Log.d(TAG, "Search Interstitial Ad is disabled via Remote Config");
            safeCallback.onAdClose();
            return;
        }

        // 2. Frequency Capping: Daily Cap Check
        if (isDailyCapReached(activity)) {
            Log.d(TAG, "🚫 Search Interstitial suppressed: Daily cap reached (" + getDailyCount(activity) + "/" + getDailyCap(activity) + ").");
            safeCallback.onAdClose();
            return;
        }

        // 3. Frequency Capping: Hourly Cap Check
        if (isHourlyCapReached(activity)) {
            Log.d(TAG, "🚫 Search Interstitial suppressed: Hourly cap reached (" + getHourlyCount(activity) + "/" + getHourlyCap(activity) + ").");
            safeCallback.onAdClose();
            return;
        }

        // 4. Target Count from Remote Config (default 3)
        int targetInterval = preferenceClass.getInt("search_interstitial_count", 0);
        if (targetInterval <= 0) {
            targetInterval = preferenceClass.getAdsStatus("search_interstitial_count");
        }
        if (targetInterval <= 0) {
            targetInterval = 3;
        }

        // 5. Increment Search Action Counter (Shared across all Search screen actions)
        int getSearchClickCount = preferenceClass.getInt("getSearchClickCount", 0) + 1;
        Log.d(TAG, "▶️ Search Interstitial Action Count: " + getSearchClickCount + " / " + targetInterval);

        int searchPreloadTrigger = Math.max(1, targetInterval - 1);
        dropExpiredInterstitial();
        if (!hasMissedAd && getSearchClickCount >= searchPreloadTrigger && mInterstitialAd == null && !isLoading) {
            if (!isTooEarlyToPreload(activity)) {
                Log.d(TAG, "⚡ Search Smart JIT Preload triggered at click " + getSearchClickCount + " / " + targetInterval);
                loadAd();
            } else {
                Log.d(TAG, "⏳ Search preload skipped due to cooldown.");
            }
        }

        if (getSearchClickCount < targetInterval) {
            preferenceClass.setInt("getSearchClickCount", getSearchClickCount);
            safeCallback.onAdClose();
            return;
        }

        // 6. Check Cooldown with Click Retention
        if (isCooldownActive(activity)) {
            int remainingSec = getRemainingCooldownSeconds(activity);
            Log.d(TAG, "⏳ Search Interstitial Target Reached BUT Cooldown active (" + remainingSec + "s). Retaining count at " + (targetInterval - 1));
            preferenceClass.setInt("getSearchClickCount", targetInterval - 1);
            safeCallback.onAdClose();
            return;
        }

        if (waitQuietlyForMissedAd()) {
            preferenceClass.setInt("getSearchClickCount", targetInterval - 1);
            safeCallback.onAdClose();
            return;
        }
        Log.d(TAG, "⚡ Search Interstitial Target Reached (" + targetInterval + ")! Showing Ad...");
        showForCompletedCount(activity, "getSearchClickCount", targetInterval, safeCallback);
    }

    public static class SingleUseAdCallback implements OnAdLoadInterface {
        private final OnAdLoadInterface delegate;
        private final AtomicBoolean called = new AtomicBoolean(false);

        public SingleUseAdCallback(OnAdLoadInterface delegate) {
            this.delegate = delegate;
        }

        @Override
        public void onAdClose() {
            if (called.compareAndSet(false, true)) {
                if (delegate != null) {
                    delegate.onAdClose();
                }
            } else {
                Log.d(TAG, "SingleUseAdCallback: Prevented duplicate onAdClose invocation.");
            }
        }
    }

    public interface OnAdLoadInterface {
        void onAdClose();
    }

    public interface OnRewardAdLoadInterface {
        void onAdClose();
    }
}

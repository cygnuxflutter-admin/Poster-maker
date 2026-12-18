package com.festival.flyer.postermaker.adManager;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.facebook.ads.Ad;
import com.facebook.ads.InterstitialAdListener;
import com.festival.flyer.postermaker.BuildConfig;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;
import com.festival.flyer.postermaker.utils.MailER_AnalyticsManager;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

import android.widget.Toast;
import com.festival.flyer.postermaker.MyApplication;

public class MailER_RewardVideoManager {
    private static MailER_PreferenceClass preferenceClass;
    private static String AD_google_Rw;
    private static AlertDialog alertDialog;
    public static com.facebook.ads.InterstitialAd interstitialFB;
    private static boolean isLoading = false;
    public static volatile boolean isShowingRewardAd = false;

    public interface OnRewardVideoResultListener {
        void onRewardEarned();
        void onRewardSkipped();
    }

    public static void showRewardVideoAd(final Activity context, MailER_InterstitialAdManager.OnRewardAdLoadInterface onAdLoadInterface) {
        showRewardVideoAd(context, null, onAdLoadInterface);
    }

    public static void showRewardVideoAd(final Activity context, String customAdId, MailER_InterstitialAdManager.OnRewardAdLoadInterface onAdLoadInterface) {
        showRewardVideoAd(context, customAdId, new OnRewardVideoResultListener() {
            @Override
            public void onRewardEarned() {
                if (onAdLoadInterface != null) {
                    onAdLoadInterface.onAdClose();
                }
            }

            @Override
            public void onRewardSkipped() {
                // Legacy interface skipped
            }
        });
    }

    public static void showRewardVideoAd(final Activity context, OnRewardVideoResultListener resultListener) {
        showRewardVideoAd(context, null, resultListener);
    }

    public static int getRewardAdTimeoutSeconds(Context context) {
        int timeoutSec = 5; // Default 5 seconds
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc);
                if (masterJson != null && !masterJson.trim().isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("reward_ad_timeout_seconds")) {
                        timeoutSec = root.optInt("reward_ad_timeout_seconds", timeoutSec);
                    } else if (root.has("reward_timeout_seconds")) {
                        timeoutSec = root.optInt("reward_timeout_seconds", timeoutSec);
                    } else if (root.has("reward_timer_seconds")) {
                        timeoutSec = root.optInt("reward_timer_seconds", timeoutSec);
                    } else if (root.has("reward_ad")) {
                        org.json.JSONObject rwObj = root.optJSONObject("reward_ad");
                        if (rwObj != null) {
                            timeoutSec = rwObj.optInt("timeout_seconds", rwObj.optInt("timer_seconds", timeoutSec));
                        }
                    } else if (root.has("reward")) {
                        org.json.JSONObject rwObj = root.optJSONObject("reward");
                        if (rwObj != null) {
                            timeoutSec = rwObj.optInt("timeout_seconds", rwObj.optInt("timer_seconds", timeoutSec));
                        }
                    }
                } else {
                    if (rc.getKeysByPrefix("").contains("reward_ad_timeout_seconds")) {
                        timeoutSec = (int) rc.getLong("reward_ad_timeout_seconds");
                    } else if (rc.getKeysByPrefix("").contains("reward_timeout_seconds")) {
                        timeoutSec = (int) rc.getLong("reward_timeout_seconds");
                    } else if (rc.getKeysByPrefix("").contains("reward_timer_seconds")) {
                        timeoutSec = (int) rc.getLong("reward_timer_seconds");
                    }
                }
            }
        } catch (Exception ignored) {}
        if (context != null) {
            MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
            timeoutSec = pref.getInt("reward_ad_timeout_seconds", pref.getInt("reward_timeout_seconds", timeoutSec));
        }
        return Math.max(2, Math.min(timeoutSec, 30));
    }

    // A rewarded ad that finished loading after the wait timed out (user already got access). Kept and used for the
    // user's NEXT reward request instead of a new request, so a paid-for load is not wasted. Rewarded ads are valid
    // for about 1 hour; 55 minutes is used to stay safe.
    private static RewardedAd sLateRewardAd = null;
    private static String sLateRewardAdUnit = "";
    private static long sLateRewardAdTime = 0L;
    private static final long LATE_REWARD_MAX_AGE_MS = 55L * 60L * 1000L;

    private static RewardedAd takeLateRewardAd(String adUnitId) {
        if (sLateRewardAd == null) return null;
        boolean fresh = System.currentTimeMillis() - sLateRewardAdTime < LATE_REWARD_MAX_AGE_MS;
        RewardedAd ad = (fresh && sLateRewardAdUnit.equals(adUnitId)) ? sLateRewardAd : null;
        if (ad != null || !fresh) {
            sLateRewardAd = null;
            sLateRewardAdUnit = "";
            sLateRewardAdTime = 0L;
        }
        return ad;
    }

    private static String resolveAdUnit(MailER_PreferenceClass pref, String customAdId) {
        String id = customAdId != null ? customAdId.trim() : "";
        for (String key : new String[]{"premium_reward_ad_id", "RewardVideoUnitID", "editor_reward_ad_id", "google_Rw_ID"}) {
            if (id != null && !id.isEmpty()) break;
            id = pref.getAdsId(key);
        }
        return MailER_PreferenceClass.getSafeAdUnitId(id, "reward");
    }

    // Request started when a reward popup opens. If the user taps "Watch Ad" before it finishes, the tap waits for
    // this same request instead of sending a second one.
    private static String sPreloadUnit = "";
    private static RewardedAdLoadCallback sPreloadWaiter = null;

    /** Starts loading while the user reads a reward popup, so the ad is ready on tap. Unused ads are kept ~1 hour. */
    public static void preload(final Activity context, String customAdId) {
        if (context == null || isLoading || !sPreloadUnit.isEmpty() || !MailER_ConsentGate.canRequestAds(context)
                || MailER_AdClickProtectionManager.isFormatBlocked(context, MailER_AnalyticsManager.FORMAT_REWARDED)) return;
        final String unit = resolveAdUnit(new MailER_PreferenceClass(context), customAdId);
        if (unit == null || unit.isEmpty()) return;
        if (sLateRewardAd != null && sLateRewardAdUnit.equals(unit)
                && System.currentTimeMillis() - sLateRewardAdTime < LATE_REWARD_MAX_AGE_MS) return;
        sPreloadUnit = unit;
        final Context app = context.getApplicationContext();
        final String screenName = MailER_AnalyticsManager.getNormalizedScreenName(context);
        final long startedAt = System.currentTimeMillis();
        MailER_AnalyticsManager.getInstance().trackAdRequest(app, MailER_AnalyticsManager.FORMAT_REWARDED, unit, "reward_video", screenName);
        RewardedAd.load(app, unit, new AdRequest.Builder().build(), new RewardedAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull RewardedAd ad) {
                RewardedAdLoadCallback waiter = sPreloadWaiter;
                sPreloadUnit = "";
                sPreloadWaiter = null;
                if (waiter != null) {
                    waiter.onAdLoaded(ad);
                    return;
                }
                MailER_AnalyticsManager.getInstance().trackAdLoaded(app, MailER_AnalyticsManager.FORMAT_REWARDED, unit, "reward_video", screenName, System.currentTimeMillis() - startedAt, false);
                sLateRewardAd = ad;
                sLateRewardAdUnit = unit;
                sLateRewardAdTime = System.currentTimeMillis();
                Log.d("[ADS_LOG]", "🟢 Reward Video ready before the tap.");
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError error) {
                RewardedAdLoadCallback waiter = sPreloadWaiter;
                sPreloadUnit = "";
                sPreloadWaiter = null;
                if (waiter != null) {
                    waiter.onAdFailedToLoad(error);
                    return;
                }
                MailER_AnalyticsManager.getInstance().trackAdLoadFailed(app, MailER_AnalyticsManager.FORMAT_REWARDED, unit, "reward_video", screenName, error, System.currentTimeMillis() - startedAt);
            }
        });
    }

    /** Shows the ad now if the screen is in front, otherwise when the user comes back to it (never over another app). */
    private static void presentWhenVisible(final Activity context, final RewardedAd ad, final String unit,
                                           final String screenName, final OnRewardVideoResultListener resultListener) {
        if (context.isFinishing() || context.isDestroyed()) {
            keepForLater(ad, unit);
            return;
        }
        if (MyApplication.isActivityInForegroundOrUnderAd(context)) {
            presentRewardAd(context, ad, unit, screenName, resultListener);
            return;
        }
        Log.d("[ADS_LOG]", "Reward Video loaded while the app is in the background; it will be shown when the user returns.");
        final android.app.Application app = context.getApplication();
        app.registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityResumed(@NonNull Activity a) {
                if (a != context) return;
                app.unregisterActivityLifecycleCallbacks(this);
                presentRewardAd(context, ad, unit, screenName, resultListener);
            }
            @Override public void onActivityDestroyed(@NonNull Activity a) {
                if (a != context) return;
                app.unregisterActivityLifecycleCallbacks(this);
                keepForLater(ad, unit);
            }
            @Override public void onActivityCreated(@NonNull Activity a, android.os.Bundle b) {}
            @Override public void onActivityStarted(@NonNull Activity a) {}
            @Override public void onActivityPaused(@NonNull Activity a) {}
            @Override public void onActivityStopped(@NonNull Activity a) {}
            @Override public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull android.os.Bundle b) {}
        });
    }

    private static void keepForLater(RewardedAd ad, String unit) {
        sLateRewardAd = ad;
        sLateRewardAdUnit = unit;
        sLateRewardAdTime = System.currentTimeMillis();
        Log.d("[ADS_LOG]", "Reward Video kept for the next reward request (its screen was closed).");
    }

    private static void presentRewardAd(final Activity context, final RewardedAd ad, final String finalRewardAdId,
                                        final String screenName, final OnRewardVideoResultListener resultListener) {
        final boolean[] isEarned = new boolean[]{false};
        // Real-time Ad Revenue Tracking (ILRD): set here so that cached ads are reported too.
        ad.setOnPaidEventListener(adValue -> {
            MailER_AnalyticsManager.getInstance().trackAdRevenue(context, MailER_AnalyticsManager.FORMAT_REWARDED, finalRewardAdId, "reward_video", screenName, adValue);
        });
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdDismissedFullScreenContent() {
                super.onAdDismissedFullScreenContent();
                isShowingRewardAd = false;
                MailER_AppOpenManager.setIsShowingAd(false);
                isLoading = false;
                Log.d("[ADS_LOG]", "❌ Reward Video Ad Closed by User.");
                MailER_AnalyticsManager.getInstance().trackAdDismissed(context, MailER_AnalyticsManager.FORMAT_REWARDED, finalRewardAdId, "reward_video", screenName);
                if (isEarned[0]) {
                    Log.d("[ADS_LOG]", "✅ User earned reward! Proceeding...");
                    if (context instanceof Activity) {
                        Activity act = (Activity) context;
                        if (!act.isFinishing() && !act.isDestroyed()) {
                            com.festival.flyer.postermaker.utils.MailER_ConfettiView.show(act);
                        }
                    }
                    if (resultListener != null) resultListener.onRewardEarned();
                } else {
                    Log.d("[ADS_LOG]", "⚠️ User skipped Ad! Reward not given.");
                    Toast.makeText(context, "You must watch the full ad to continue!", Toast.LENGTH_SHORT).show();
                    if (resultListener != null) resultListener.onRewardSkipped();
                }
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                super.onAdFailedToShowFullScreenContent(adError);
                isShowingRewardAd = false;
                MailER_AppOpenManager.setIsShowingAd(false);
                isLoading = false;
                Log.d("[ADS_LOG]", "🔴 Reward Video Failed to Show: " + adError.getMessage());
                MailER_AnalyticsManager.getInstance().trackAdShowFailed(context, MailER_AnalyticsManager.FORMAT_REWARDED, finalRewardAdId, "reward_video", screenName, adError);
                if (alertDialog != null && alertDialog.isShowing()) {
                    try { alertDialog.dismiss(); } catch (Exception ignored) {}
                }
                if (resultListener != null) resultListener.onRewardEarned();
            }

            @Override
            public void onAdShowedFullScreenContent() {
                super.onAdShowedFullScreenContent();
                isShowingRewardAd = true;
                MailER_AppOpenManager.setIsShowingAd(true);
                Log.d("[ADS_LOG]", "📺 Reward Video Displayed on Screen!");
                MailER_AnalyticsManager.getInstance().trackAdShown(context, MailER_AnalyticsManager.FORMAT_REWARDED, finalRewardAdId, "reward_video", screenName);
            }

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                MailER_AnalyticsManager.getInstance().trackAdImpression(context, MailER_AnalyticsManager.FORMAT_REWARDED, finalRewardAdId, "reward_video", screenName);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                MailER_AdClickProtectionManager.recordAdClick(context, MailER_AnalyticsManager.FORMAT_REWARDED);
                MailER_AnalyticsManager.getInstance().trackAdClicked(context, MailER_AnalyticsManager.FORMAT_REWARDED, finalRewardAdId, "reward_video", screenName);
                MailER_AppOpenManager.notifyAdClicked();
            }
        });
        ad.show(context, rewardItem -> {
            isEarned[0] = true;
            MailER_AnalyticsManager.getInstance().trackAdRewardEarned(context, finalRewardAdId, "reward_video", screenName, rewardItem != null ? rewardItem.getType() : "access", rewardItem != null ? rewardItem.getAmount() : 1);
        });
    }

    public static void showRewardVideoAd(final Activity context, String customAdId, OnRewardVideoResultListener resultListener) {
        if (isLoading) {
            Log.d("[ADS_LOG]", "Reward Video is already loading, ignoring duplicate tap.");
            return;
        }
        if (preferenceClass == null) {
            preferenceClass = new MailER_PreferenceClass(context);
        }
        if (MailER_AdClickProtectionManager.isFormatBlocked(context, MailER_AnalyticsManager.FORMAT_REWARDED)) {
            // No ad may be requested or shown: never hold the user, same as when no ad is available.
            Log.d("[ADS_LOG]", "🛡️ Reward Video skipped: ad click protection is active.");
            if (resultListener != null) resultListener.onRewardEarned();
            return;
        }
        AD_google_Rw = resolveAdUnit(preferenceClass, customAdId);
        if (!MailER_ConsentGate.canRequestAds(context)) {
            // No ad may be requested before consent: grant access (same as the existing load-timeout path).
            if (resultListener != null) resultListener.onRewardEarned();
            return;
        }

        if (AD_google_Rw == null || AD_google_Rw.isEmpty()) {
            if (resultListener != null) resultListener.onRewardEarned();
            return;
        }

        RewardedAd lateAd = takeLateRewardAd(AD_google_Rw);
        if (lateAd != null && !context.isFinishing() && !context.isDestroyed()) {
            Log.d("[ADS_LOG]", "⚡ Using the reward video that loaded late last time (no new request).");
            presentRewardAd(context, lateAd, AD_google_Rw, MailER_AnalyticsManager.getNormalizedScreenName(context), resultListener);
            return;
        }
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(context);
        LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View dialogView = inflater.inflate(R.layout.spawner_lottie_anim_dialog, null);
        dialogBuilder.setView(dialogView);
        alertDialog = dialogBuilder.create();
        alertDialog.setCancelable(false);
        alertDialog.setCanceledOnTouchOutside(false);
        if (!((Activity) context).isFinishing()) {
            try {
                alertDialog.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
                alertDialog.show();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        isLoading = true;
        final boolean[] isTimedOut = new boolean[]{false};
        final boolean[] isCompleted = new boolean[]{false};

        int timeoutSeconds = getRewardAdTimeoutSeconds(context);
        long timeoutMs = timeoutSeconds * 1000L;
        Log.d("[ADS_LOG]", "🎁 Requesting Reward Video ON DEMAND (Timeout: " + timeoutSeconds + "s)...");

        final String screenName = (context != null) ? MailER_AnalyticsManager.getNormalizedScreenName(context) : "reward_screen";
        final String finalRewardAdId = AD_google_Rw;
        final long loadStartTime = System.currentTimeMillis();

        MailER_AnalyticsManager.getInstance().trackAdShowAttempt(context, MailER_AnalyticsManager.FORMAT_REWARDED, finalRewardAdId, "reward_video", screenName, false);
        final boolean joinPreload = finalRewardAdId.equals(sPreloadUnit);
        if (!joinPreload) {
            MailER_AnalyticsManager.getInstance().trackAdRequest(context, MailER_AnalyticsManager.FORMAT_REWARDED, finalRewardAdId, "reward_video", screenName);
        }

        final android.os.Handler timeoutHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable timeoutRunnable = () -> {
            if (!isCompleted[0]) {
                isTimedOut[0] = true;
                isCompleted[0] = true;
                isLoading = false;
                Log.d("[ADS_LOG]", "⏰ Reward Video TIMEOUT (" + timeoutSeconds + "s) reached! Dismissing dialog & granting access.");
                if (alertDialog != null && alertDialog.isShowing()) {
                    try {
                        alertDialog.dismiss();
                    } catch (Exception ignored) {}
                }
                if (resultListener != null) {
                    resultListener.onRewardEarned();
                }
            }
        };
        timeoutHandler.postDelayed(timeoutRunnable, timeoutMs);

        RewardedAdLoadCallback loadCallback = new RewardedAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull RewardedAd ad) {
                timeoutHandler.removeCallbacks(timeoutRunnable);
                if (isTimedOut[0]) {
                    // Not shown now (would interrupt the user), but kept for their next reward request.
                    sLateRewardAd = ad;
                    sLateRewardAdUnit = finalRewardAdId;
                    sLateRewardAdTime = System.currentTimeMillis();
                    Log.d("[ADS_LOG]", "Reward Video loaded after timeout; cached for the next reward request.");
                    return;
                }
                isCompleted[0] = true;
                isLoading = false;
                long durationMs = System.currentTimeMillis() - loadStartTime;
                Log.d("[ADS_LOG]", "🟢 Reward Video Ad Loaded Successfully!");
                MailER_AnalyticsManager.getInstance().trackAdLoaded(context, MailER_AnalyticsManager.FORMAT_REWARDED, finalRewardAdId, "reward_video", screenName, durationMs, false);

                if (alertDialog != null && alertDialog.isShowing()) {
                    try {
                        alertDialog.dismiss();
                    } catch (Exception ignored) {}
                }
                presentWhenVisible(context, ad, finalRewardAdId, screenName, resultListener);
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                long durationMs = System.currentTimeMillis() - loadStartTime;
                MailER_AnalyticsManager.getInstance().trackAdLoadFailed(context, MailER_AnalyticsManager.FORMAT_REWARDED, finalRewardAdId, "reward_video", screenName, loadAdError, durationMs);
                timeoutHandler.removeCallbacks(timeoutRunnable);
                if (isTimedOut[0]) return;
                isCompleted[0] = true;
                isLoading = false;
                Log.d("[ADS_LOG]", "🔴 Reward Video Failed to Load: " + loadAdError.getMessage() + ". Executing Fallback (Free Access).");
                if (alertDialog != null && alertDialog.isShowing()) {
                    try {
                        alertDialog.dismiss();
                    } catch (Exception ignored) {}
                }
                // FAIL OPEN: Grant reward if ad fails to load
                if (resultListener != null) resultListener.onRewardEarned();
            }
        };
        if (joinPreload) {
            sPreloadWaiter = loadCallback;
        } else {
            RewardedAd.load(context, finalRewardAdId, new AdRequest.Builder().build(), loadCallback);
        }
    }

    public static void fbInterstitial(Context context, MailER_InterstitialAdManager.OnRewardAdLoadInterface onAdLoadInterface) {
        interstitialFB = new com.facebook.ads.InterstitialAd(context, preferenceClass.getAdsId("fbInterstitalAdunitID"));
        InterstitialAdListener interstitialAdListener = new InterstitialAdListener() {
            @Override
            public void onInterstitialDisplayed(Ad ad) {}

            @Override
            public void onInterstitialDismissed(Ad ad) {
                if (alertDialog != null && alertDialog.isShowing()) {
                    alertDialog.dismiss();
                }
                onAdLoadInterface.onAdClose();
            }

            @Override
            public void onError(Ad ad, com.facebook.ads.AdError adError) {
                if (alertDialog != null && alertDialog.isShowing()) {
                    alertDialog.dismiss();
                }
                onAdLoadInterface.onAdClose();
            }

            @Override
            public void onAdLoaded(Ad ad) {
                if (alertDialog != null && alertDialog.isShowing()) {
                    alertDialog.dismiss();
                }
                interstitialFB.show();
            }

            @Override
            public void onAdClicked(Ad ad) {
                MailER_AppOpenManager.notifyAdClicked();
            }

            @Override
            public void onLoggingImpression(Ad ad) {}
        };
        com.facebook.ads.InterstitialAd interstitialAd = interstitialFB;
        interstitialAd.loadAd(interstitialAd.buildLoadAdConfig().withAdListener(interstitialAdListener).build());
    }
}

package com.festival.flyer.postermaker.adManager;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

/**
 * Single place that decides whether the app may request ads, based on Google UMP consent.
 *
 * Every ad load path (App Open, Interstitial, Native, Banner, Rewarded) checks {@link #canRequestAds(Context)}
 * before making a request, so no ad request is sent for an EEA/UK user before they have answered the
 * consent form. Outside regions that need consent, UMP reports NOT_REQUIRED and ads load as before.
 *
 * The consent form itself is still shown by the existing Home screen flow as well; calling
 * {@link #gatherConsent(Activity, Runnable)} from the Splash just moves the first check to app start.
 */
public final class MailER_ConsentGate {

    private static final String TAG = "[ADS_LOG]";
    private static volatile boolean sGatherStarted = false;

    private MailER_ConsentGate() {}

    /** True when UMP allows ad requests (consent obtained, or not required for this user). */
    public static boolean canRequestAds(Context context) {
        if (context == null) return false;
        try {
            ConsentInformation info = UserMessagingPlatform.getConsentInformation(context.getApplicationContext());
            boolean allowed = info.canRequestAds();
            if (!allowed) {
                Log.d(TAG, "🛑 Ad request blocked: consent not available yet (status=" + info.getConsentStatus() + ").");
            }
            return allowed;
        } catch (Exception e) {
            // UMP unavailable on this device: keep the previous behaviour rather than disabling ads.
            return true;
        }
    }

    /**
     * Refreshes consent information and shows the consent form if this user needs one.
     * {@code onFinished} runs once, on the main thread, whether consent succeeded, failed or was not needed.
     */
    public static void gatherConsent(Activity activity, Runnable onFinished) {
        if (activity == null || activity.isFinishing()) {
            if (onFinished != null) onFinished.run();
            return;
        }
        sGatherStarted = true;
        final boolean[] done = {false};
        final Runnable finishOnce = () -> {
            if (done[0]) return;
            done[0] = true;
            initializeAdsIfAllowed(activity);
            if (onFinished != null) onFinished.run();
        };
        try {
            ConsentInformation info = UserMessagingPlatform.getConsentInformation(activity);
            ConsentRequestParameters params = new ConsentRequestParameters.Builder().build();
            info.requestConsentInfoUpdate(activity, params,
                    () -> {
                        if (activity.isFinishing() || activity.isDestroyed()) {
                            finishOnce.run();
                            return;
                        }
                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity, formError -> {
                            if (formError != null) {
                                Log.w(TAG, "Consent form error: " + formError.getMessage());
                            }
                            finishOnce.run();
                        });
                    },
                    requestError -> {
                        Log.w(TAG, "Consent info update failed: " + requestError.getMessage());
                        finishOnce.run();
                    });
        } catch (Exception e) {
            Log.w(TAG, "Consent gathering failed: " + e.getMessage());
            finishOnce.run();
        }
    }

    private static volatile boolean sAdsInitialized = false;

    /** Initializes the Mobile Ads SDK once, and only when UMP allows ad requests. Safe to call many times. */
    public static void initializeAdsIfAllowed(Context context) {
        if (sAdsInitialized || context == null) return;
        boolean allowed;
        try {
            allowed = UserMessagingPlatform.getConsentInformation(context.getApplicationContext()).canRequestAds();
        } catch (Exception e) {
            allowed = true; // UMP unavailable: keep the previous behaviour
        }
        if (!allowed) return;
        sAdsInitialized = true;
        com.google.android.gms.ads.MobileAds.initialize(context.getApplicationContext(),
                status -> Log.d(TAG, "Mobile Ads SDK initialized after consent check"));
    }

    public static boolean hasGatherStarted() {
        return sGatherStarted;
    }
}

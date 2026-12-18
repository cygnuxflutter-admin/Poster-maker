package com.festival.flyer.postermaker.utils;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdValue;
import com.google.android.gms.ads.LoadAdError;
import com.google.firebase.analytics.FirebaseAnalytics;

import java.util.Locale;

/**
 * Enterprise-grade Firebase Analytics Manager for Poster Maker.
 * Tracks screen views, user actions, ad lifecycles, and real-time ad revenue (ILRD).
 * Safe, asynchronous, non-blocking, and crash-proof.
 */
public class MailER_AnalyticsManager {

    private static final String TAG = "[ANALYTICS]";

    // Singleton instance
    private static volatile MailER_AnalyticsManager sInstance;

    // Ad Formats
    public static final String FORMAT_BANNER = "banner";
    public static final String FORMAT_NATIVE = "native";
    public static final String FORMAT_INTERSTITIAL = "interstitial";
    public static final String FORMAT_REWARDED = "rewarded";
    public static final String FORMAT_APP_OPEN = "app_open";

    // Ad Event Names
    public static final String EVENT_AD_REQUEST = "ad_request";
    public static final String EVENT_AD_LOADED = "ad_loaded";
    public static final String EVENT_AD_LOAD_FAILED = "ad_load_failed";
    public static final String EVENT_AD_SHOW_ATTEMPT = "ad_show_attempt";
    public static final String EVENT_AD_SHOW_FAILED = "ad_show_failed";
    public static final String EVENT_AD_IMPRESSION = "ad_impression";
    public static final String EVENT_AD_CLICKED = "ad_clicked";
    public static final String EVENT_AD_DISMISSED = "ad_dismissed";
    public static final String EVENT_AD_REWARD_EARNED = "ad_reward_earned";
    public static final String EVENT_AD_CACHE_HIT = "ad_cache_hit";
    public static final String EVENT_AD_CACHE_MISS = "ad_cache_miss";

    // User Journey Event Names
    public static final String EVENT_CATEGORY_SELECTED = "category_selected";
    public static final String EVENT_POSTER_SELECTED = "poster_selected";
    public static final String EVENT_EDITOR_OPENED = "editor_opened";
    public static final String EVENT_POSTER_EDIT_COMPLETED = "poster_edit_completed";
    public static final String EVENT_DOWNLOAD_CLICKED = "download_clicked";
    public static final String EVENT_POSTER_DOWNLOADED = "poster_downloaded";
    public static final String EVENT_POSTER_SHARED = "poster_shared";
    public static final String EVENT_EDITOR_TOOL_USED = "editor_tool_used";
    public static final String EVENT_SCREEN_BACK = "screen_back";
    public static final String EVENT_APP_EXIT = "app_exit";
    public static final String EVENT_SEARCH_QUERY = "search_query";
    public static final String EVENT_BOTTOM_NAV_CLICKED = "bottom_nav_clicked";
    public static final String EVENT_TEMPLATE_PREVIEW = "template_preview";
    public static final String EVENT_WATERMARK_REMOVE_CLICKED = "watermark_remove_clicked";
    public static final String EVENT_REWARD_POPUP_SHOWN = "reward_popup_shown";
    public static final String EVENT_REWARD_POPUP_ACCEPTED = "reward_popup_accepted";
    public static final String EVENT_REWARD_POPUP_DISMISSED = "reward_popup_dismissed";
    public static final String EVENT_BUSINESS_PROFILE_SAVED = "business_profile_saved";
    public static final String EVENT_ONBOARDING_COMPLETED = "onboarding_completed";
    public static final String EVENT_BUTTON_CLICK = "button_click";

    // Common Parameters
    public static final String PARAM_AD_FORMAT = "ad_format";
    public static final String PARAM_AD_UNIT_ID = "ad_unit_id";
    public static final String PARAM_AD_PLACEMENT = "ad_placement";
    public static final String PARAM_SCREEN_NAME = "screen_name";
    public static final String PARAM_LOAD_DURATION_MS = "load_duration_ms";
    public static final String PARAM_ERROR_CODE = "error_code";
    public static final String PARAM_ERROR_MESSAGE = "error_message";
    public static final String PARAM_RETRY_COUNT = "retry_count";
    public static final String PARAM_IS_CACHED = "is_cached";

    // Deduplication tracking for screen views
    private String mLastTrackedScreenName = null;

    private MailER_AnalyticsManager() {}

    public static MailER_AnalyticsManager getInstance() {
        if (sInstance == null) {
            synchronized (MailER_AnalyticsManager.class) {
                if (sInstance == null) {
                    sInstance = new MailER_AnalyticsManager();
                }
            }
        }
        return sInstance;
    }

    private FirebaseAnalytics getAnalytics(@Nullable Context context) {
        if (context == null) return null;
        try {
            return FirebaseAnalytics.getInstance(context.getApplicationContext());
        } catch (Exception e) {
            Log.e(TAG, "Error getting FirebaseAnalytics instance: " + e.getMessage());
            return null;
        }
    }

    // ==========================================
    // 1. SCREEN VIEW TRACKING
    // ==========================================

    /**
     * Tracks a screen view with automatic deduplication.
     */
    public void trackScreenView(@Nullable Activity activity, @Nullable String screenName, @Nullable String screenClass) {
        if (activity == null || screenName == null || screenName.trim().isEmpty()) return;
        try {
            if (screenName.equals(mLastTrackedScreenName)) {
                return; // Prevent duplicate logging on quick resumes
            }
            mLastTrackedScreenName = screenName;

            FirebaseAnalytics fa = getAnalytics(activity);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName);
            bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass != null ? screenClass : activity.getClass().getSimpleName());

            fa.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);
            Log.d(TAG, "📱 ScreenView: [" + screenName + "] (" + screenClass + ")");
        } catch (Exception e) {
            Log.e(TAG, "trackScreenView error: " + e.getMessage());
        }
    }

    /**
     * Map Activity class name to clean, standardized screen names.
     */
    public static String getNormalizedScreenName(@NonNull Activity activity) {
        String simpleName = activity.getClass().getSimpleName();
        switch (simpleName) {
            case "MailER_SplashScreen":
                return "splash_screen";
            case "MailER_OnboardingActivity":
                return "onboarding";
            case "MailER_PosterMainActivity":
                return "home_screen";
            case "MailER_AllCategoriesActivity":
                return "all_categories";
            case "MailER_AllBackgroundsActivity":
                return "all_backgrounds";
            case "MailER_SearchActivity":
                return "search_screen";
            case "MailER_AllBgCategoriesActivity":
                return "all_bg_categories";
            case "MailER_AllAutoCategoriesActivity":
                return "all_auto_categories";
            case "MailER_LikedBackgroundsActivity":
                return "liked_backgrounds";
            case "MailER_LikedAutoPostersActivity":
                return "liked_auto_posters";
            case "MailER_LikedTemplatesActivity":
                return "liked_templates";
            case "MailER_PrivacyPolicyActivity":
                return "privacy_policy";
            case "MailER_MyCreationActivity":
                return "my_creation";
            case "MailER_SettingsActivity":
                return "settings";
            case "MailER_MyDesignActivity":
                return "my_design";
            case "MailER_PhotoCropActivity":
                return "photo_crop";
            case "MailER_ShareActivity":
                return "share_screen";
            case "MailER_PosterEditActivity":
                return "poster_editor";
            case "MailER_AutoPosterEditActivity":
                return "auto_poster_editor";
            case "MailER_CreateActivity":
                return "create_screen";
            case "MailER_TemplateSelectionActivity":
                return "template_selection";
            case "MailER_TemplatePreviewActivity":
                return "template_preview";
            case "MailER_BackgroundSelectionActivity":
                return "background_selection";
            case "MailER_BackgroundPreviewActivity":
                return "background_preview";
            case "MailER_NotificationActivity":
                return "notification_screen";
            case "MailER_AppLoadingActivity":
                return "app_loading";
            case "MailER_MakeItYoursCategoryActivity":
                return "make_it_yours_category";
            case "MailER_MakeItYoursPosterActivity":
                return "make_it_yours_poster";
            case "MailER_MakeItYoursEditorActivity":
                return "make_it_yours_editor";
            case "MailER_CustomCategoryActivity":
                return "custom_category";
            case "MailER_BusinessProfileActivity":
                return "business_profile";
            case "MailER_AutoPersonalizationActivity":
                return "auto_personalization";
            default:
                return sanitizeKey(simpleName.replace("MailER_", ""));
        }
    }

    // ==========================================
    // 2. AD LIFECYCLE EVENT TRACKING
    // ==========================================

    /**
     * Track when an ad request is initiated.
     */
    public void trackAdRequest(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_FORMAT, format);
            bundle.putString(PARAM_AD_UNIT_ID, sanitizeAdUnit(adUnitId));
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(EVENT_AD_REQUEST, bundle);
            Log.d(TAG, "📡 AdRequest: format=" + format + ", placement=" + placement + ", screen=" + screenName);
        } catch (Exception e) {
            Log.e(TAG, "trackAdRequest error: " + e.getMessage());
        }
    }

    /**
     * Track when an ad loads successfully.
     */
    public void trackAdLoaded(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName, long durationMs, boolean isCached) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_FORMAT, format);
            bundle.putString(PARAM_AD_UNIT_ID, sanitizeAdUnit(adUnitId));
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);
            if (durationMs > 0) bundle.putLong(PARAM_LOAD_DURATION_MS, durationMs);
            bundle.putBoolean(PARAM_IS_CACHED, isCached);

            fa.logEvent(EVENT_AD_LOADED, bundle);
            Log.d(TAG, "🟢 AdLoaded: format=" + format + ", placement=" + placement + ", duration=" + durationMs + "ms");
        } catch (Exception e) {
            Log.e(TAG, "trackAdLoaded error: " + e.getMessage());
        }
    }

    /**
     * Track when an ad fails to load.
     */
    public void trackAdLoadFailed(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName, @Nullable LoadAdError error, long durationMs) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_FORMAT, format);
            bundle.putString(PARAM_AD_UNIT_ID, sanitizeAdUnit(adUnitId));
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);
            if (error != null) {
                bundle.putInt(PARAM_ERROR_CODE, error.getCode());
                bundle.putString(PARAM_ERROR_MESSAGE, sanitizeErrorMessage(error.getMessage()));
            }
            if (durationMs > 0) bundle.putLong(PARAM_LOAD_DURATION_MS, durationMs);

            fa.logEvent(EVENT_AD_LOAD_FAILED, bundle);
            Log.d(TAG, "🔴 AdLoadFailed: format=" + format + ", placement=" + placement + ", error=" + (error != null ? error.getMessage() : "null"));
        } catch (Exception e) {
            Log.e(TAG, "trackAdLoadFailed error: " + e.getMessage());
        }
    }

    /**
     * Track when the app attempts to display an ad.
     */
    public void trackAdShowAttempt(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName, boolean isCached) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_FORMAT, format);
            bundle.putString(PARAM_AD_UNIT_ID, sanitizeAdUnit(adUnitId));
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);
            bundle.putBoolean(PARAM_IS_CACHED, isCached);

            fa.logEvent(EVENT_AD_SHOW_ATTEMPT, bundle);
            Log.d(TAG, "🎯 AdShowAttempt: format=" + format + ", placement=" + placement + ", screen=" + screenName);
        } catch (Exception e) {
            Log.e(TAG, "trackAdShowAttempt error: " + e.getMessage());
        }
    }

    /**
     * Track when an ad is successfully shown full screen.
     */
    public void trackAdShown(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_FORMAT, format);
            bundle.putString(PARAM_AD_UNIT_ID, sanitizeAdUnit(adUnitId));
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent("ad_shown", bundle);
            Log.d(TAG, "✨ AdShown: format=" + format + ", placement=" + placement + ", screen=" + screenName);
        } catch (Exception e) {
            Log.e(TAG, "trackAdShown error: " + e.getMessage());
        }
    }

    /**
     * Track when full-screen ad fails to display.
     */
    public void trackAdShowFailed(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName, @Nullable AdError error) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_FORMAT, format);
            bundle.putString(PARAM_AD_UNIT_ID, sanitizeAdUnit(adUnitId));
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);
            if (error != null) {
                bundle.putInt(PARAM_ERROR_CODE, error.getCode());
                bundle.putString(PARAM_ERROR_MESSAGE, sanitizeErrorMessage(error.getMessage()));
            }

            fa.logEvent(EVENT_AD_SHOW_FAILED, bundle);
            Log.d(TAG, "❌ AdShowFailed: format=" + format + ", placement=" + placement + ", error=" + (error != null ? error.getMessage() : "null"));
        } catch (Exception e) {
            Log.e(TAG, "trackAdShowFailed error: " + e.getMessage());
        }
    }

    /**
     * Track actual impression confirmed by the SDK callback.
     * Diagnostic telemetry is recorded locally. The authoritative FirebaseAnalytics.Event.AD_IMPRESSION
     * with revenue value and currency is logged by trackAdRevenue() via OnPaidEventListener
     * to prevent duplicate empty impression events in GA4.
     */
    public void trackAdImpression(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName) {
        try {
            Log.d(TAG, "👁️ AdImpression Confirmed: format=" + format + ", placement=" + placement + ", screen=" + screenName);
        } catch (Exception e) {
            Log.e(TAG, "trackAdImpression error: " + e.getMessage());
        }
    }

    /**
     * Track ad click reported by SDK.
     */
    public void trackAdClicked(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_FORMAT, format);
            bundle.putString(PARAM_AD_UNIT_ID, sanitizeAdUnit(adUnitId));
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(EVENT_AD_CLICKED, bundle);
            Log.d(TAG, "👆 AdClicked: format=" + format + ", placement=" + placement + ", screen=" + screenName);
        } catch (Exception e) {
            Log.e(TAG, "trackAdClicked error: " + e.getMessage());
        }
    }

    /** Too many ad clicks: ads are now blocked for this format, or for all formats (scope "global"). */
    public void trackAdClickProtection(@Nullable Context context, @NonNull String scope, @NonNull String format, int clicksHour, int clicksDay, double blockDurationHours, @NonNull String userType) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString("scope", scope);
            bundle.putString(PARAM_AD_FORMAT, format);
            bundle.putInt("clicks_hour", clicksHour);
            bundle.putInt("clicks_day", clicksDay);
            bundle.putDouble("block_duration_hours", blockDurationHours);
            bundle.putString("user_type", userType);

            fa.logEvent("ad_click_protection_triggered", bundle);
        } catch (Exception e) {
            Log.e(TAG, "trackAdClickProtection error: " + e.getMessage());
        }
    }

    /**
     * Track full-screen ad dismissed/closed by user.
     */
    public void trackAdDismissed(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_FORMAT, format);
            bundle.putString(PARAM_AD_UNIT_ID, sanitizeAdUnit(adUnitId));
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(EVENT_AD_DISMISSED, bundle);
            Log.d(TAG, "🚪 AdDismissed: format=" + format + ", placement=" + placement);
        } catch (Exception e) {
            Log.e(TAG, "trackAdDismissed error: " + e.getMessage());
        }
    }

    /**
     * Track reward earned confirmed by Rewarded Ad SDK callback.
     */
    public void trackAdRewardEarned(@Nullable Context context, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName, @Nullable String rewardType, int amount) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_FORMAT, FORMAT_REWARDED);
            bundle.putString(PARAM_AD_UNIT_ID, sanitizeAdUnit(adUnitId));
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);
            bundle.putString("reward_type", rewardType != null ? rewardType : "access");
            bundle.putInt("reward_amount", amount > 0 ? amount : 1);

            fa.logEvent(EVENT_AD_REWARD_EARNED, bundle);
            Log.d(TAG, "🎁 AdRewardEarned: placement=" + placement + ", amount=" + amount);
        } catch (Exception e) {
            Log.e(TAG, "trackAdRewardEarned error: " + e.getMessage());
        }
    }

    /**
     * Track ad cache hit / reuse.
     */
    public void trackAdCacheHit(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_FORMAT, format);
            bundle.putString(PARAM_AD_UNIT_ID, sanitizeAdUnit(adUnitId));
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(EVENT_AD_CACHE_HIT, bundle);
            Log.d(TAG, "♻️ AdCacheHit: format=" + format + ", placement=" + placement);
        } catch (Exception e) {
            Log.e(TAG, "trackAdCacheHit error: " + e.getMessage());
        }
    }

    /**
     * Track ad cache miss (had to request fresh ad).
     */
    public void trackAdCacheMiss(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_FORMAT, format);
            bundle.putString(PARAM_AD_UNIT_ID, sanitizeAdUnit(adUnitId));
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(EVENT_AD_CACHE_MISS, bundle);
            Log.d(TAG, "💨 AdCacheMiss: format=" + format + ", placement=" + placement);
        } catch (Exception e) {
            Log.e(TAG, "trackAdCacheMiss error: " + e.getMessage());
        }
    }

    // ==========================================
    // 3. AD REVENUE (ILRD / PAID EVENT) TRACKING
    // ==========================================

    /** The app logs ad_impression with value from OnPaidEventListener (existing behaviour, the default). */
    public static final String REVENUE_MODE_MANUAL = "manual";
    /** The AdMob SDK reports impressions and revenue to Firebase (AdMob linked to Firebase); the app logs none. */
    public static final String REVENUE_MODE_ADMOB_SDK = "admob_sdk";

    /**
     * Who sends ad_impression / revenue to Firebase, from the active (Paid or Organic) Remote Config JSON:
     * {"ad_revenue_tracking": {"mode": "manual" | "admob_sdk"}} or {"ad_revenue_tracking_mode": "..."}.
     * Missing or unknown values keep "manual", so older configs behave exactly as before.
     */
    public static String revenueTrackingMode(@Nullable org.json.JSONObject root) {
        if (root == null) return REVENUE_MODE_MANUAL;
        String mode = null;
        org.json.JSONObject obj = root.optJSONObject("ad_revenue_tracking");
        if (obj != null) mode = obj.optString("mode", null);
        if (mode == null) mode = root.optString("ad_revenue_tracking_mode", null);
        if (mode == null) return REVENUE_MODE_MANUAL;
        String m = mode.trim().toLowerCase(Locale.US).replace('-', '_').replace(' ', '_');
        if (m.equals("admob_sdk") || m.equals("admob") || m.equals("sdk") || m.equals("automatic") || m.equals("auto")) {
            return REVENUE_MODE_ADMOB_SDK;
        }
        return REVENUE_MODE_MANUAL;
    }

    /** Read on every paid event, so a Remote Config or Paid/Organic change applies to the next impression. */
    public static String getRevenueTrackingMode(@Nullable Context context) {
        if (context == null) return REVENUE_MODE_MANUAL;
        try {
            return revenueTrackingMode(MailER_PreferenceClass.getMasterConfigRoot(
                    com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance(), context.getApplicationContext()));
        } catch (Exception e) {
            return REVENUE_MODE_MANUAL;
        }
    }

    /**
     * Track Google Mobile Ads SDK OnPaidEventListener data directly into Firebase Analytics.
     * Uses standard Firebase ad revenue conventions.
     */
    public void trackAdRevenue(@Nullable Context context, @NonNull String format, @Nullable String adUnitId, @NonNull String placement, @Nullable String screenName, @NonNull AdValue adValue) {
        try {
            double valueStandard = adValue.getValueMicros() / 1000000.0;
            String currency = adValue.getCurrencyCode();

            // "admob_sdk": the Google Mobile Ads SDK already sends ad_impression (with revenue) to Firebase through
            // the AdMob <-> Firebase link, so the app must not send its own copy (that would count every impression twice).
            if (REVENUE_MODE_ADMOB_SDK.equals(getRevenueTrackingMode(context))) {
                Log.d(TAG, String.format(Locale.US, "💰 AdRevenue (ILRD): format=%s, placement=%s, value=%.6f %s (mode=admob_sdk: reported by the AdMob SDK, not sent by the app)",
                        format, placement, valueStandard, currency));
                return;
            }

            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle params = new Bundle();
            params.putString(FirebaseAnalytics.Param.AD_PLATFORM, "AdMob");
            params.putString(FirebaseAnalytics.Param.AD_SOURCE, "AdMob");
            params.putString(FirebaseAnalytics.Param.AD_FORMAT, format);
            params.putString(FirebaseAnalytics.Param.AD_UNIT_NAME, sanitizeAdUnit(adUnitId));
            params.putString(FirebaseAnalytics.Param.CURRENCY, currency != null ? currency : "USD");
            params.putDouble(FirebaseAnalytics.Param.VALUE, valueStandard);

            // Custom metadata
            params.putLong("value_micros", adValue.getValueMicros());
            params.putInt("precision_type", adValue.getPrecisionType());
            params.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) params.putString(PARAM_SCREEN_NAME, screenName);

            // Standard ad_impression event with value enables automatic Firebase LTV & Ad Revenue reporting
            fa.logEvent(FirebaseAnalytics.Event.AD_IMPRESSION, params);
            Log.d(TAG, String.format(Locale.US, "💰 AdRevenue (ILRD): format=%s, placement=%s, value=%.6f %s",
                    format, placement, valueStandard, currency));
            Log.e("REVENUE_TRACKER", "=================================================");
            Log.e("REVENUE_TRACKER", "💰💰💰 [AD REVENUE RECEIVED AND LOGGED TO FIREBASE] 💰💰💰");
            Log.e("REVENUE_TRACKER", ">>> AD FORMAT    : " + format.toUpperCase());
            Log.e("REVENUE_TRACKER", ">>> SCREEN NAME  : " + (screenName != null ? screenName : "N/A"));
            Log.e("REVENUE_TRACKER", ">>> REVENUE VALUE: $" + String.format(Locale.US, "%.6f", valueStandard) + " " + currency);
            Log.e("REVENUE_TRACKER", ">>> VALUE MICROS : " + adValue.getValueMicros());
            Log.e("REVENUE_TRACKER", ">>> AD UNIT ID   : " + adUnitId);
            Log.e("REVENUE_TRACKER", ">>> STATUS       : SUCCESSFULLY SENT TO FIREBASE (ad_impression)");
            Log.e("REVENUE_TRACKER", "=================================================");
        } catch (Exception e) {
            Log.e(TAG, "trackAdRevenue error: " + e.getMessage());
        }
    }

    // ==========================================
    // 4. USER ACTION TRACKING
    // ==========================================

    public void trackCategorySelected(@Nullable Context context, @Nullable String categoryIdStr, @Nullable String categoryName, @Nullable String screenName) {
        int catId = 0;
        try {
            if (categoryIdStr != null && !categoryIdStr.isEmpty()) catId = Integer.parseInt(categoryIdStr);
        } catch (Exception ignored) {}
        trackCategorySelected(context, catId, categoryName, screenName);
    }

    public void trackCategorySelected(@Nullable Context context, int categoryId, @Nullable String categoryName, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putInt("category_id", categoryId);
            if (categoryName != null) bundle.putString("category_name", categoryName);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(EVENT_CATEGORY_SELECTED, bundle);
            Log.d(TAG, "📂 CategorySelected: id=" + categoryId + ", name=" + categoryName);
        } catch (Exception e) {
            Log.e(TAG, "trackCategorySelected error: " + e.getMessage());
        }
    }

    public void trackPosterSelected(@Nullable Context context, int posterId, int categoryId, boolean isLocked, @Nullable String screenName) {
        trackPosterSelected(context, posterId, categoryId, null, isLocked, screenName);
    }

    public void trackPosterSelected(@Nullable Context context, int posterId, int categoryId, @Nullable String posterName, boolean isLocked, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putInt("poster_id", posterId);
            bundle.putInt("category_id", categoryId);
            bundle.putBoolean("is_locked", isLocked);
            String resolvedName = (posterName != null && !posterName.trim().isEmpty())
                    ? posterName.trim()
                    : "poster_" + (categoryId > 0 ? categoryId + "_" : "") + posterId;
            bundle.putString("poster_name", resolvedName);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(EVENT_POSTER_SELECTED, bundle);
            Log.d(TAG, "🖼️ PosterSelected: id=" + posterId + ", cat=" + categoryId + ", name=" + resolvedName + ", locked=" + isLocked);
        } catch (Exception e) {
            Log.e(TAG, "trackPosterSelected error: " + e.getMessage());
        }
    }

    public void trackEditorOpened(@Nullable Context context, int templateId, @Nullable String templateType, @Nullable String sourceScreen) {
        trackEditorOpened(context, templateId, templateType, null, sourceScreen);
    }

    public void trackEditorOpened(@Nullable Context context, int templateId, @Nullable String templateType, @Nullable String posterName, @Nullable String sourceScreen) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putInt("template_id", templateId);
            if (templateType != null) bundle.putString("template_type", templateType);
            String resolvedName = (posterName != null && !posterName.trim().isEmpty())
                    ? posterName.trim()
                    : "template_" + templateId;
            bundle.putString("poster_name", resolvedName);
            if (sourceScreen != null) bundle.putString("source_screen", sourceScreen);

            fa.logEvent(EVENT_EDITOR_OPENED, bundle);
            Log.d(TAG, "✏️ EditorOpened: id=" + templateId + ", name=" + resolvedName + ", type=" + templateType);
        } catch (Exception e) {
            Log.e(TAG, "trackEditorOpened error: " + e.getMessage());
        }
    }

    public void trackPosterEditCompleted(@Nullable Context context, int templateId, boolean hasWatermark) {
        trackPosterEditCompleted(context, templateId, null, hasWatermark);
    }

    public void trackPosterEditCompleted(@Nullable Context context, int templateId, @Nullable String posterName, boolean hasWatermark) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putInt("template_id", templateId);
            String resolvedName = (posterName != null && !posterName.trim().isEmpty())
                    ? posterName.trim()
                    : "template_" + templateId;
            bundle.putString("poster_name", resolvedName);
            bundle.putBoolean("has_watermark", hasWatermark);

            fa.logEvent(EVENT_POSTER_EDIT_COMPLETED, bundle);
            Log.d(TAG, "✅ PosterEditCompleted: id=" + templateId + ", name=" + resolvedName + ", watermark=" + hasWatermark);
        } catch (Exception e) {
            Log.e(TAG, "trackPosterEditCompleted error: " + e.getMessage());
        }
    }

    public void trackDownloadClicked(@Nullable Context context, int templateId, @Nullable String screenName) {
        trackDownloadClicked(context, templateId, null, screenName);
    }

    public void trackDownloadClicked(@Nullable Context context, int templateId, @Nullable String posterName, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putInt("template_id", templateId);
            String resolvedName = (posterName != null && !posterName.trim().isEmpty())
                    ? posterName.trim()
                    : "template_" + templateId;
            bundle.putString("poster_name", resolvedName);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(EVENT_DOWNLOAD_CLICKED, bundle);
            Log.d(TAG, "📥 DownloadClicked: id=" + templateId + ", name=" + resolvedName + ", screen=" + screenName);
        } catch (Exception e) {
            Log.e(TAG, "trackDownloadClicked error: " + e.getMessage());
        }
    }

    public void trackPosterDownloaded(@Nullable Context context, int templateId, boolean isSuccess) {
        trackPosterDownloaded(context, templateId, null, isSuccess);
    }

    public void trackPosterDownloaded(@Nullable Context context, int templateId, @Nullable String posterName, boolean isSuccess) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putInt("template_id", templateId);
            String resolvedName = (posterName != null && !posterName.trim().isEmpty())
                    ? posterName.trim()
                    : "template_" + templateId;
            bundle.putString("poster_name", resolvedName);
            bundle.putBoolean("is_success", isSuccess);

            fa.logEvent(EVENT_POSTER_DOWNLOADED, bundle);
            Log.d(TAG, "🎉 PosterDownloaded: id=" + templateId + ", name=" + resolvedName + ", success=" + isSuccess);
        } catch (Exception e) {
            Log.e(TAG, "trackPosterDownloaded error: " + e.getMessage());
        }
    }

    public void trackPosterShare(@Nullable Context context, int templateId, @Nullable String posterName, @NonNull String platform, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            if (templateId > 0) bundle.putInt("template_id", templateId);
            String resolvedName = (posterName != null && !posterName.trim().isEmpty())
                    ? posterName.trim()
                    : (templateId > 0 ? "template_" + templateId : "poster_export");
            bundle.putString("poster_name", resolvedName);
            bundle.putString("share_platform", platform);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(EVENT_POSTER_SHARED, bundle);
            Log.d(TAG, "📤 PosterShared: platform=" + platform + ", name=" + resolvedName + ", screen=" + screenName);
        } catch (Exception e) {
            Log.e(TAG, "trackPosterShare error: " + e.getMessage());
        }
    }

    public void trackEditorToolUsed(@Nullable Context context, @NonNull String toolName, int templateId) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString("tool_name", toolName);
            if (templateId > 0) bundle.putInt("template_id", templateId);
            bundle.putString(PARAM_SCREEN_NAME, "poster_editor");

            fa.logEvent(EVENT_EDITOR_TOOL_USED, bundle);
            Log.d(TAG, "🛠️ EditorToolUsed: tool=" + toolName + ", template=" + templateId);
        } catch (Exception e) {
            Log.e(TAG, "trackEditorToolUsed error: " + e.getMessage());
        }
    }

    public void trackScreenBack(@Nullable Context context, @NonNull String fromScreen, @Nullable String toScreen) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString("from_screen", fromScreen);
            if (toScreen != null) bundle.putString("to_screen", toScreen);

            fa.logEvent(EVENT_SCREEN_BACK, bundle);
            Log.d(TAG, "🔙 ScreenBack: from=" + fromScreen + ", to=" + toScreen);
        } catch (Exception e) {
            Log.e(TAG, "trackScreenBack error: " + e.getMessage());
        }
    }

    public void trackAppExit(@Nullable Context context, @NonNull String exitScreen, boolean confirmed) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString("exit_screen", exitScreen);
            bundle.putBoolean("confirmed", confirmed);

            fa.logEvent(EVENT_APP_EXIT, bundle);
            Log.d(TAG, "🚪 AppExit: screen=" + exitScreen + ", confirmed=" + confirmed);
        } catch (Exception e) {
            Log.e(TAG, "trackAppExit error: " + e.getMessage());
        }
    }

    public void trackSearchQuery(@Nullable Context context, @NonNull String query, int resultCount, @Nullable String filterType) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString("search_term", query);
            bundle.putInt("result_count", resultCount);
            if (filterType != null) bundle.putString("filter_type", filterType);

            fa.logEvent(EVENT_SEARCH_QUERY, bundle);
            Log.d(TAG, "🔍 SearchQuery: query=" + query + ", results=" + resultCount + ", filter=" + filterType);
        } catch (Exception e) {
            Log.e(TAG, "trackSearchQuery error: " + e.getMessage());
        }
    }

    public void trackBottomNavClick(@Nullable Context context, @NonNull String tabName, @Nullable String currentScreen) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString("tab_name", tabName);
            if (currentScreen != null) bundle.putString(PARAM_SCREEN_NAME, currentScreen);

            fa.logEvent(EVENT_BOTTOM_NAV_CLICKED, bundle);
            Log.d(TAG, "🧭 BottomNavClicked: tab=" + tabName + ", currentScreen=" + currentScreen);
        } catch (Exception e) {
            Log.e(TAG, "trackBottomNavClick error: " + e.getMessage());
        }
    }

    public void trackTemplatePreview(@Nullable Context context, int postId, int catId, @Nullable String catName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putInt("poster_id", postId);
            bundle.putInt("category_id", catId);
            if (catName != null) bundle.putString("category_name", catName);
            String posterName = (catName != null ? catName + "_" : "") + postId;
            bundle.putString("poster_name", posterName);
            bundle.putString(PARAM_SCREEN_NAME, "template_preview");

            fa.logEvent(EVENT_TEMPLATE_PREVIEW, bundle);
            Log.d(TAG, "👁️ TemplatePreview: id=" + postId + ", cat=" + catName);
        } catch (Exception e) {
            Log.e(TAG, "trackTemplatePreview error: " + e.getMessage());
        }
    }

    public void trackWatermarkRemoveClicked(@Nullable Context context, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(EVENT_WATERMARK_REMOVE_CLICKED, bundle);
            Log.d(TAG, "💧 WatermarkRemoveClicked: screen=" + screenName);
        } catch (Exception e) {
            Log.e(TAG, "trackWatermarkRemoveClicked error: " + e.getMessage());
        }
    }

    public void trackRewardPopup(@Nullable Context context, @NonNull String action, @NonNull String placement, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            String eventName;
            if ("accepted".equalsIgnoreCase(action)) {
                eventName = EVENT_REWARD_POPUP_ACCEPTED;
            } else if ("dismissed".equalsIgnoreCase(action)) {
                eventName = EVENT_REWARD_POPUP_DISMISSED;
            } else {
                eventName = EVENT_REWARD_POPUP_SHOWN;
            }

            Bundle bundle = new Bundle();
            bundle.putString(PARAM_AD_PLACEMENT, placement);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(eventName, bundle);
            Log.d(TAG, "💬 RewardPopup (" + action + "): placement=" + placement);
        } catch (Exception e) {
            Log.e(TAG, "trackRewardPopup error: " + e.getMessage());
        }
    }

    public void trackBusinessProfileSaved(@Nullable Context context, boolean hasLogo, boolean hasPhone, boolean isSuccess) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            // Notice: Strictly avoid PII (no names, phone numbers, or addresses)
            Bundle bundle = new Bundle();
            bundle.putBoolean("has_logo", hasLogo);
            bundle.putBoolean("has_phone", hasPhone);
            bundle.putBoolean("is_success", isSuccess);

            fa.logEvent(EVENT_BUSINESS_PROFILE_SAVED, bundle);
            Log.d(TAG, "🏢 BusinessProfileSaved: hasLogo=" + hasLogo + ", success=" + isSuccess);
        } catch (Exception e) {
            Log.e(TAG, "trackBusinessProfileSaved error: " + e.getMessage());
        }
    }

    public void trackButtonClick(@Nullable Context context, @NonNull String buttonName, @Nullable String screenName) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            Bundle bundle = new Bundle();
            bundle.putString("button_name", buttonName);
            if (screenName != null) bundle.putString(PARAM_SCREEN_NAME, screenName);

            fa.logEvent(EVENT_BUTTON_CLICK, bundle);
            Log.d(TAG, "🔘 ButtonClick: " + buttonName + " (" + screenName + ")");
        } catch (Exception e) {
            Log.e(TAG, "trackButtonClick error: " + e.getMessage());
        }
    }

    public void trackGenericEvent(@Nullable Context context, @NonNull String eventName, @Nullable Bundle params) {
        try {
            FirebaseAnalytics fa = getAnalytics(context);
            if (fa == null) return;

            fa.logEvent(eventName, params != null ? params : new Bundle());
            Log.d(TAG, "⚡ GenericEvent: " + eventName);
        } catch (Exception e) {
            Log.e(TAG, "trackGenericEvent error: " + e.getMessage());
        }
    }

    // ==========================================
    // HELPER SANITIZERS
    // ==========================================

    private static String sanitizeAdUnit(@Nullable String adUnit) {
        if (adUnit == null || adUnit.trim().isEmpty()) return "unknown";
        return adUnit.trim();
    }

    private static String sanitizeErrorMessage(@Nullable String message) {
        if (message == null || message.trim().isEmpty()) return "Unknown Error";
        String clean = message.trim();
        if (clean.length() > 100) {
            return clean.substring(0, 97) + "...";
        }
        return clean;
    }

    private static String sanitizeKey(@NonNull String key) {
        return key.replaceAll("[^a-zA-Z0-9_]", "_").toLowerCase(Locale.ROOT);
    }
}

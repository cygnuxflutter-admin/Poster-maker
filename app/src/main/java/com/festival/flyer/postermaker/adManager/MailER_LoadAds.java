package com.festival.flyer.postermaker.adManager;

import android.app.Activity;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;

import androidx.annotation.NonNull;

import com.facebook.ads.Ad;
import com.facebook.ads.AdError;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.festival.flyer.postermaker.BuildConfig;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;
import com.festival.flyer.postermaker.utils.MailER_AnalyticsManager;
import com.google.ads.mediation.admob.AdMobAdapter;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;

import java.util.UUID;

public class MailER_LoadAds {

    public static ShimmerFrameLayout shimmerFrameLayout;

    public static void destroyExistingBannerView(android.view.ViewGroup container) {
        if (container == null) return;
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child instanceof AdView) {
                try {
                    ((AdView) child).destroy();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static boolean isClickBlocked(Activity activity) {
        return MailER_AdClickProtectionManager.isFormatBlocked(activity, MailER_AnalyticsManager.FORMAT_BANNER);
    }

    /** Takes a banner off the screen and closes its slot (ad click protection). */
    public static void removeBanner(AdView banner) {
        android.view.ViewParent parent = banner.getParent();
        banner.destroy();
        if (parent instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) parent).removeView(banner);
            hideParentBannerContainer((View) parent);
        }
    }

    public static boolean hasLoadedAdView(android.view.ViewGroup container) {
        if (container == null) return false;
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child instanceof AdView) {
                return true;
            }
        }
        return false;
    }

    public static void hideParentBannerContainer(View view) {
        if (view == null) return;
        try {
            view.setVisibility(View.GONE);
            android.view.ViewParent parent = view.getParent();
            while (parent instanceof View) {
                View pv = (View) parent;
                int id = pv.getId();
                if (id == R.id.btm || id == R.id.rl_banner_ad || id == R.id.rl_collapsible
                        || id == R.id.ad_container_wrapper || id == R.id.ad_layout_container
                        || id == R.id.rl_native_ad || id == R.id.ad_layout || id == R.id.rlMain) {
                    pv.setVisibility(View.GONE);
                }
                if (pv instanceof androidx.cardview.widget.CardView) {
                    if (pv.findViewById(R.id.button1) == null
                            && pv.findViewById(R.id.button2) == null
                            && pv.findViewById(R.id.btn_dialog_watch) == null) {
                        pv.setVisibility(View.GONE);
                        android.view.ViewGroup.LayoutParams lp = pv.getLayoutParams();
                        if (lp != null) {
                            lp.width = 0;
                            lp.height = 0;
                            pv.setLayoutParams(lp);
                        }
                    }
                }
                if (id == android.R.id.content) {
                    break;
                }
                parent = pv.getParent();
            }
        } catch (Exception ignored) {}
    }

    public static void showParentBannerContainer(View view) {
        if (view == null) return;
        try {
            android.view.ViewParent parent = view.getParent();
            while (parent instanceof View) {
                View pv = (View) parent;
                int id = pv.getId();
                if (id == R.id.btm || id == R.id.rl_banner_ad || id == R.id.rl_collapsible
                        || id == R.id.ad_container_wrapper || id == R.id.ad_layout_container
                        || id == R.id.rl_native_ad || id == R.id.ad_layout || id == R.id.rlMain) {
                    pv.setVisibility(View.VISIBLE);
                }
                if (pv instanceof androidx.cardview.widget.CardView) {
                    if (pv.findViewById(R.id.button1) == null
                            && pv.findViewById(R.id.button2) == null
                            && pv.findViewById(R.id.btn_dialog_watch) == null) {
                        pv.setVisibility(View.VISIBLE);
                        android.view.ViewGroup.LayoutParams lp = pv.getLayoutParams();
                        if (lp != null && (lp.width <= 0 || lp.height <= 0)) {
                            lp.width = android.view.ViewGroup.LayoutParams.MATCH_PARENT;
                            lp.height = android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
                            pv.setLayoutParams(lp);
                        }
                    }
                }
                if (id == android.R.id.content) {
                    break;
                }
                parent = pv.getParent();
            }
        } catch (Exception ignored) {}
    }

    public static void loadCollapsibleBanner(Activity activity, FrameLayout mainLayout,RelativeLayout relativeLayout, ShimmerFrameLayout shimmer_view_container) {
        loadCollapsibleBanner(activity, mainLayout, relativeLayout, shimmer_view_container, null);
    }

    public static void loadCollapsibleBanner(Activity activity, FrameLayout mainLayout, RelativeLayout relativeLayout, ShimmerFrameLayout shimmer_view_container, String customAdUnitId) {
        if (new MailER_PreferenceClass(activity).getAdsStatus("bannerAdStatus") == 0 || !MailER_ConsentGate.canRequestAds(activity) || isClickBlocked(activity)) {
            destroyExistingBannerView(mainLayout);
            if (mainLayout != null) mainLayout.removeAllViews();
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(android.view.View.GONE);
            }
            if (mainLayout != null) {
                mainLayout.setVisibility(View.GONE);
            }
            if (relativeLayout != null) {
                relativeLayout.setVisibility(View.GONE);
            }
            hideParentBannerContainer(mainLayout);
            return;
        }
        String CollapsiblebannerID = (customAdUnitId != null && !customAdUnitId.trim().isEmpty())
                ? customAdUnitId.trim()
                : new MailER_PreferenceClass(activity).getAdsId("CollapsibleBannerID");
        if (CollapsiblebannerID == null || CollapsiblebannerID.trim().isEmpty()) {
            CollapsiblebannerID = new MailER_PreferenceClass(activity).getAdsId("BannerAdunitID");
        }

        CollapsiblebannerID = MailER_PreferenceClass.getSafeAdUnitId(CollapsiblebannerID, "collapsible");

        if (CollapsiblebannerID == null || CollapsiblebannerID.trim().isEmpty()) {
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(android.view.View.GONE);
            }
            if (mainLayout != null) {
                mainLayout.setVisibility(View.GONE);
            }
            if (relativeLayout != null) {
                relativeLayout.setVisibility(View.GONE);
            }
            hideParentBannerContainer(mainLayout);
            return;
        }

        final String screenName = MailER_AnalyticsManager.getNormalizedScreenName(activity);

        // Skip reload IMMEDIATELY if banner already loaded in this container (prevents flicker)
        if (hasLoadedAdView(mainLayout)) {
            Log.d("[ADS_LOG]", "♻️ Collapsible Banner already loaded in container. Skipping reload.");
            MailER_AnalyticsManager.getInstance().trackAdCacheHit(activity, MailER_AnalyticsManager.FORMAT_BANNER, CollapsiblebannerID, "collapsible_banner", screenName);
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(View.GONE);
            }
            if (mainLayout != null) mainLayout.setVisibility(View.VISIBLE);
            if (relativeLayout != null) relativeLayout.setVisibility(View.VISIBLE);
            showParentBannerContainer(mainLayout);
            return;
        }

        shimmerFrameLayout = shimmer_view_container;
        boolean showShimmerOnFail = MailER_PreferenceClass.isBannerShimmerOnFail(activity);
        if (showShimmerOnFail) {
            if (shimmer_view_container != null) {
                shimmer_view_container.setVisibility(View.VISIBLE);
                shimmer_view_container.startShimmer();
            }
            if (mainLayout != null) {
                mainLayout.setVisibility(View.GONE);
            }
            if (relativeLayout != null) {
                relativeLayout.setVisibility(View.VISIBLE);
            }
            showParentBannerContainer(shimmer_view_container != null ? shimmer_view_container : mainLayout);
        } else {
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(View.GONE);
            }
            if (mainLayout != null) {
                mainLayout.setVisibility(View.GONE);
            }
            if (relativeLayout != null) {
                relativeLayout.setVisibility(View.GONE);
            }
            hideParentBannerContainer(mainLayout);
        }
        destroyExistingBannerView(mainLayout);
        mainLayout.removeAllViews();
        String bannerAdunitID = CollapsiblebannerID ;
        if (bannerAdunitID != null && !bannerAdunitID.trim().isEmpty()) {
            AdView adView = new AdView(activity);
            AdSize adSize = getAdSize(activity,mainLayout);
            adView.setAdSize(adSize);
            adView.setAdUnitId(bannerAdunitID);
            Bundle extras = new Bundle();
            extras.putString("collapsible", "bottom");
            extras.putString("collapsible_request_id", UUID.randomUUID().toString());
            AdRequest adRequest = new AdRequest.Builder().addNetworkExtrasBundle(AdMobAdapter.class, extras).build();

            final long loadStartTime = System.currentTimeMillis();
            final String finalBannerId = bannerAdunitID;
            MailER_AnalyticsManager.getInstance().trackAdRequest(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "collapsible_banner", screenName);

            // Real-time Ad Revenue Tracking (ILRD)
            adView.setOnPaidEventListener(adValue -> {
                MailER_AnalyticsManager.getInstance().trackAdRevenue(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "collapsible_banner", screenName, adValue);
            });

            // Step 1: Add view to container FIRST
            mainLayout.addView(adView);
            final boolean[] loadedOnce = {false};

            // Step 2: Set listener BEFORE loading ad
            adView.setAdListener(new AdListener() {
                @Override
                public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                    super.onAdFailedToLoad(loadAdError);
                    long durationMs = System.currentTimeMillis() - loadStartTime;
                    MailER_AnalyticsManager.getInstance().trackAdLoadFailed(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "collapsible_banner", screenName, loadAdError, durationMs);
                    Log.d("[ADS_LOG]", "🔴 Collapsible Banner Ad Failed to Load: " + loadAdError.getMessage());
                    Log.d("AdTracker", "Collapsible Banner (AdMob) Failed to Load! Error: " + loadAdError.getMessage());

                    if (loadedOnce[0]) {
                        // Auto-refresh failed: AdMob keeps showing the previous banner, so leave it on screen.
                        Log.d("[ADS_LOG]", "Banner refresh failed; the current banner stays on screen.");
                        return;
                    }
                    // Clean up failed AdView so hasLoadedAdView doesn't falsely report loaded
                    destroyExistingBannerView(mainLayout);
                    if (mainLayout != null) {
                        mainLayout.removeAllViews();
                    }

                    boolean showShimmer = MailER_PreferenceClass.isBannerShimmerOnFail(activity);
                    if (showShimmer) {
                        if (shimmer_view_container != null) {
                            shimmer_view_container.startShimmer();
                            shimmer_view_container.setVisibility(View.VISIBLE);
                        }
                        if (mainLayout != null) {
                            mainLayout.setVisibility(View.GONE);
                        }
                        if (relativeLayout != null) {
                            relativeLayout.setVisibility(View.VISIBLE);
                        }
                        showParentBannerContainer(shimmer_view_container != null ? shimmer_view_container : mainLayout);
                    } else {
                        if (shimmer_view_container != null) {
                            shimmer_view_container.stopShimmer();
                            shimmer_view_container.setVisibility(View.GONE);
                            shimmer_view_container.hideShimmer();
                        }
                        if (mainLayout != null) {
                            mainLayout.setVisibility(View.GONE);
                        }
                        if (relativeLayout != null) {
                            relativeLayout.setVisibility(View.GONE);
                        }
                        hideParentBannerContainer(mainLayout);
                    }
                }
                @Override
                public void onAdLoaded() {
                    loadedOnce[0] = true;
                    long durationMs = System.currentTimeMillis() - loadStartTime;
                    MailER_AnalyticsManager.getInstance().trackAdLoaded(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "collapsible_banner", screenName, durationMs, false);
                    Log.d("[ADS_LOG]", "🟢 Collapsible Banner Ad Loaded & Displayed Successfully!");
                    Log.d("AdTracker", "AdMob Collapsible Banner Ad Loaded Successfully!");
                    super.onAdLoaded();
                    if (shimmer_view_container != null) {
                        shimmer_view_container.stopShimmer();
                        shimmer_view_container.setVisibility(View.GONE);
                        shimmer_view_container.hideShimmer();
                    }
                    if (mainLayout != null) {
                        mainLayout.setVisibility(View.VISIBLE);
                    }
                    if (relativeLayout != null) {
                        relativeLayout.setVisibility(View.VISIBLE);
                    }
                    showParentBannerContainer(mainLayout);
                }
                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    MailER_AnalyticsManager.getInstance().trackAdImpression(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "collapsible_banner", screenName);
                    Log.d("[ADS_LOG]", "🟢 SUCCESS: Collapsible Banner Ad IMPRESSION Logged!");
                }
                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    MailER_AdClickProtectionManager.recordAdClick(activity, MailER_AnalyticsManager.FORMAT_BANNER);
                    MailER_AnalyticsManager.getInstance().trackAdClicked(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "collapsible_banner", screenName);
                    MailER_AppOpenManager.notifyAdClicked();
                }
                @Override
                public void onAdOpened() {
                    super.onAdOpened();
                    MailER_AppOpenManager.notifyAdClicked();
                }
            });

            // Step 3: Load ad LAST (after view added + listener set)
            try {
                Log.d("AdTracker", "Requesting Collapsible Banner (AdMob) with ID: " + bannerAdunitID);
                adView.loadAd(adRequest);
            } catch (Exception e) {
                Log.e("TAG", "loadCollapsibleBanner: Catch"+ e.getMessage() );
            }
        } else {
            boolean showShimmer = MailER_PreferenceClass.isBannerShimmerOnFail(activity);
            if (showShimmer) {
                if (shimmer_view_container != null) {
                    shimmer_view_container.startShimmer();
                    shimmer_view_container.setVisibility(View.VISIBLE);
                }
                if (mainLayout != null) {
                    mainLayout.setVisibility(View.GONE);
                }
                if (relativeLayout != null) {
                    relativeLayout.setVisibility(View.VISIBLE);
                }
                showParentBannerContainer(shimmer_view_container != null ? shimmer_view_container : mainLayout);
            } else {
                if (shimmer_view_container != null) {
                    shimmer_view_container.stopShimmer();
                    shimmer_view_container.setVisibility(View.GONE);
                }
                if (mainLayout != null) {
                    mainLayout.setVisibility(View.GONE);
                }
                if (relativeLayout != null) {
                    relativeLayout.setVisibility(View.GONE);
                }
                hideParentBannerContainer(mainLayout);
            }
        }

    }

    private static AdSize getAdSize(Activity activity, View mainLayout) {
        if (activity == null) {
            return AdSize.BANNER;
        }
        float density = activity.getResources().getDisplayMetrics().density;
        if (density <= 0) density = 1.0f;

        float adWidthPixels = 0;
        if (mainLayout != null && mainLayout.getWidth() > 0) {
            adWidthPixels = mainLayout.getWidth();
        }

        if (adWidthPixels <= 0) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                try {
                    android.view.WindowMetrics windowMetrics = activity.getWindowManager().getCurrentWindowMetrics();
                    android.graphics.Insets insets = windowMetrics.getWindowInsets()
                            .getInsetsIgnoringVisibility(android.view.WindowInsets.Type.systemBars());
                    adWidthPixels = windowMetrics.getBounds().width() - insets.left - insets.right;
                } catch (Exception e) {
                    DisplayMetrics outMetrics = new DisplayMetrics();
                    activity.getWindowManager().getDefaultDisplay().getMetrics(outMetrics);
                    adWidthPixels = outMetrics.widthPixels;
                }
            } else {
                DisplayMetrics outMetrics = new DisplayMetrics();
                activity.getWindowManager().getDefaultDisplay().getMetrics(outMetrics);
                adWidthPixels = outMetrics.widthPixels;
            }

            if (mainLayout != null) {
                int padding = mainLayout.getPaddingLeft() + mainLayout.getPaddingRight();
                adWidthPixels -= padding;
            }
        }

        int adWidth = (int) (adWidthPixels / density);
        if (adWidth <= 0) {
            adWidth = (int) (activity.getResources().getDisplayMetrics().widthPixels / density);
        }
        if (adWidth <= 0) {
            adWidth = 320;
        }
        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, adWidth);
    }

    public static void loadAdmobBannerAd(Activity activity, RelativeLayout mainLayout, ShimmerFrameLayout shimmer_view_container) {
        loadAdmobBannerAd(activity, mainLayout, shimmer_view_container, null);
    }

    public static void loadAdmobBannerAd(Activity activity, RelativeLayout mainLayout, ShimmerFrameLayout shimmer_view_container, String customAdUnitId) {
        loadAdmobBannerAd(activity, mainLayout, shimmer_view_container, customAdUnitId, null);
    }

    /** @param listener optional; told once whether a banner is showing or not (later banner refreshes are not reported). */
    public static void loadAdmobBannerAd(Activity activity, RelativeLayout mainLayout, ShimmerFrameLayout shimmer_view_container, String customAdUnitId, MailER_NativeAdUtil.OnAdLoadListener listener) {
        final java.util.concurrent.atomic.AtomicBoolean reported = new java.util.concurrent.atomic.AtomicBoolean(false);
        if (new MailER_PreferenceClass(activity).getAdsStatus("bannerAdStatus") == 0 || !MailER_ConsentGate.canRequestAds(activity) || isClickBlocked(activity)) {
            destroyExistingBannerView(mainLayout);
            if (mainLayout != null) mainLayout.removeAllViews();
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(android.view.View.GONE);
            }
            if (mainLayout != null) {
                mainLayout.setVisibility(View.GONE);
            }
            hideParentBannerContainer(mainLayout);
            report(listener, reported, false);
            return;
        }
        final String screenName = MailER_AnalyticsManager.getNormalizedScreenName(activity);
        String resolvedBannerId = (customAdUnitId != null && !customAdUnitId.trim().isEmpty())
                ? customAdUnitId.trim()
                : new MailER_PreferenceClass(activity).getAdsId("BannerAdunitID");
        resolvedBannerId = MailER_PreferenceClass.getSafeAdUnitId(resolvedBannerId, "banner");
        final String bannerAdunitID = resolvedBannerId;

        if (bannerAdunitID == null || bannerAdunitID.trim().isEmpty()) {
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(android.view.View.GONE);
            }
            if (mainLayout != null) {
                mainLayout.setVisibility(View.GONE);
            }
            hideParentBannerContainer(mainLayout);
            report(listener, reported, false);
            return;
        }

        // Skip reload IMMEDIATELY if banner already loaded in this container (prevents flicker)
        if (hasLoadedAdView(mainLayout)) {
            Log.d("[ADS_LOG]", "♻️ Banner Ad already loaded in container. Skipping reload.");
            MailER_AnalyticsManager.getInstance().trackAdCacheHit(activity, MailER_AnalyticsManager.FORMAT_BANNER, bannerAdunitID, "standard_banner", screenName);
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(View.GONE);
            }
            if (mainLayout != null) {
                mainLayout.setVisibility(View.VISIBLE);
            }
            showParentBannerContainer(mainLayout);
            report(listener, reported, true);
            return;
        }

        shimmerFrameLayout = shimmer_view_container;

        boolean showShimmerOnFail = MailER_PreferenceClass.isBannerShimmerOnFail(activity);
        if (showShimmerOnFail) {
            if (shimmer_view_container != null) {
                shimmer_view_container.setVisibility(View.VISIBLE);
                shimmer_view_container.startShimmer();
            }
            if (mainLayout != null) {
                mainLayout.setVisibility(View.GONE);
            }
            showParentBannerContainer(shimmer_view_container != null ? shimmer_view_container : mainLayout);
        } else {
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(View.GONE);
            }
            if (mainLayout != null) {
                mainLayout.setVisibility(View.GONE);
            }
            hideParentBannerContainer(mainLayout);
        }
        destroyExistingBannerView(mainLayout);
        mainLayout.removeAllViews();
        if (bannerAdunitID != null && !bannerAdunitID.trim().isEmpty()) {
            AdView adView = new AdView(activity);
            AdSize adSize = getAdSize(activity, mainLayout);
            adView.setAdSize(adSize);
            adView.setAdUnitId(bannerAdunitID);

            AdRequest adRequest = new AdRequest.Builder().build();

            final long loadStartTime = System.currentTimeMillis();
            final String finalBannerId = bannerAdunitID;
            MailER_AnalyticsManager.getInstance().trackAdRequest(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "standard_banner", screenName);

            // Real-time Ad Revenue Tracking (ILRD)
            adView.setOnPaidEventListener(adValue -> {
                MailER_AnalyticsManager.getInstance().trackAdRevenue(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "standard_banner", screenName, adValue);
            });

            // Step 1: Add view FIRST
            RelativeLayout.LayoutParams bannerParameters =
                    new RelativeLayout.LayoutParams(
                            RelativeLayout.LayoutParams.WRAP_CONTENT,
                            RelativeLayout.LayoutParams.WRAP_CONTENT);
            bannerParameters.addRule(RelativeLayout.CENTER_HORIZONTAL);
            mainLayout.addView(adView, bannerParameters);
            final boolean[] loadedOnce = {false};

            // Step 2: Set listener BEFORE load
            adView.setAdListener(new AdListener() {
                @Override
                public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                    super.onAdFailedToLoad(loadAdError);
                    long durationMs = System.currentTimeMillis() - loadStartTime;
                    MailER_AnalyticsManager.getInstance().trackAdLoadFailed(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "standard_banner", screenName, loadAdError, durationMs);
                    Log.d("[ADS_LOG]", "🔴 Banner Ad (AdMob) Failed to Load: " + loadAdError.getMessage());

                    if (loadedOnce[0]) {
                        // Auto-refresh failed: AdMob keeps showing the previous banner, so leave it on screen.
                        Log.d("[ADS_LOG]", "Banner refresh failed; the current banner stays on screen.");
                        return;
                    }
                    // Clean up failed AdView so hasLoadedAdView doesn't falsely report loaded
                    destroyExistingBannerView(mainLayout);
                    if (mainLayout != null) {
                        mainLayout.removeAllViews();
                    }

                    boolean showShimmer = MailER_PreferenceClass.isBannerShimmerOnFail(activity);
                    if (showShimmer) {
                        if (shimmer_view_container != null) {
                            shimmer_view_container.setVisibility(View.VISIBLE);
                            shimmer_view_container.startShimmer();
                        }
                        if (mainLayout != null) {
                            mainLayout.setVisibility(View.GONE);
                        }
                        showParentBannerContainer(shimmer_view_container != null ? shimmer_view_container : mainLayout);
                    } else {
                        if (shimmer_view_container != null) {
                            shimmer_view_container.stopShimmer();
                            shimmer_view_container.setVisibility(View.GONE);
                            shimmer_view_container.hideShimmer();
                        }
                        if (mainLayout != null) {
                            mainLayout.setVisibility(View.GONE);
                        }
                        hideParentBannerContainer(mainLayout);
                    }
                    report(listener, reported, false);
                }
                @Override
                public void onAdLoaded() {
                    loadedOnce[0] = true;
                    long durationMs = System.currentTimeMillis() - loadStartTime;
                    MailER_AnalyticsManager.getInstance().trackAdLoaded(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "standard_banner", screenName, durationMs, false);
                    Log.d("[ADS_LOG]", "🟢 AdMob Banner Ad Loaded & Displayed Successfully!");
                    super.onAdLoaded();
                    // Ad loaded — now show the container cleanly
                    if (shimmer_view_container!= null) {
                        shimmer_view_container.stopShimmer();
                        shimmer_view_container.setVisibility(View.GONE);
                        shimmer_view_container.hideShimmer();
                    }
                    if (mainLayout != null) {
                        mainLayout.setVisibility(View.VISIBLE);
                    }
                    showParentBannerContainer(mainLayout);
                    report(listener, reported, true);
                }
                @Override
                public void onAdImpression() {
                    super.onAdImpression();
                    MailER_AnalyticsManager.getInstance().trackAdImpression(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "standard_banner", screenName);
                    Log.d("[ADS_LOG]", "🟢 SUCCESS: Banner Ad IMPRESSION Logged!");
                }
                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    MailER_AdClickProtectionManager.recordAdClick(activity, MailER_AnalyticsManager.FORMAT_BANNER);
                    MailER_AnalyticsManager.getInstance().trackAdClicked(activity, MailER_AnalyticsManager.FORMAT_BANNER, finalBannerId, "standard_banner", screenName);
                    MailER_AppOpenManager.notifyAdClicked();
                }
                @Override
                public void onAdOpened() {
                    super.onAdOpened();
                    MailER_AppOpenManager.notifyAdClicked();
                }
            });

            // Step 3: Load ad LAST
            try {
                Log.d("AdTracker", "Requesting Banner Ad (AdMob) with ID: " + bannerAdunitID);
                adView.loadAd(adRequest);
            } catch (Exception e) {
                report(listener, reported, false);
            }
        } else {
            boolean showShimmer = MailER_PreferenceClass.isBannerShimmerOnFail(activity);
            if (showShimmer) {
                if (shimmer_view_container != null) {
                    shimmer_view_container.setVisibility(View.VISIBLE);
                    shimmer_view_container.startShimmer();
                }
                if (mainLayout != null) {
                    mainLayout.setVisibility(View.GONE);
                }
                showParentBannerContainer(shimmer_view_container != null ? shimmer_view_container : mainLayout);
            } else {
                if (shimmer_view_container != null) {
                    shimmer_view_container.stopShimmer();
                    shimmer_view_container.setVisibility(View.GONE);
                }
                if (mainLayout != null) {
                    mainLayout.setVisibility(View.GONE);
                }
                hideParentBannerContainer(mainLayout);
            }
        }
    }

    private static void report(MailER_NativeAdUtil.OnAdLoadListener listener, java.util.concurrent.atomic.AtomicBoolean reported, boolean loaded) {
        if (listener == null || !reported.compareAndSet(false, true)) return;
        if (loaded) listener.onAdLoaded();
        else listener.onAdFailed();
    }

    private static void loadADXBannerAd(Activity activity, RelativeLayout mainLayout) {
        if (isClickBlocked(activity)) return;
        destroyExistingBannerView(mainLayout);
        mainLayout.removeAllViews();
        String AdxBannerAdunitID = new MailER_PreferenceClass(activity).getAdsId("AdxBannerAdunitID");
        AdxBannerAdunitID = MailER_PreferenceClass.getSafeAdUnitId(AdxBannerAdunitID, "banner");
        if (AdxBannerAdunitID != null && !AdxBannerAdunitID.trim().isEmpty()) {
            AdView adView = new AdView(activity);
            AdSize adSize = getAdSize(activity);
            adView.setAdSize(adSize);
            adView.setAdUnitId(AdxBannerAdunitID);

            AdRequest adRequest = new AdRequest.Builder().build();
            Log.d("AdTracker", "Requesting Banner Ad (AdX) with ID: " + AdxBannerAdunitID);
            adView.loadAd(adRequest);

            adView.setAdListener(new AdListener() {
                @Override
                public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                    super.onAdFailedToLoad(loadAdError);
                    Log.d("AdTracker", "Banner Ad (AdX) Failed to Load! Error: " + loadAdError.getMessage());
                    // loadFBBannerAd(activity, mainLayout);
                }
                @Override
                public void onAdLoaded() {
                    Log.d("AdTracker", "AdX Banner Ad Loaded Successfully!");
                    super.onAdLoaded();
                    if (shimmerFrameLayout!= null) {
                        shimmerFrameLayout.stopShimmer();
                        shimmerFrameLayout.setVisibility(View.GONE);
                        shimmerFrameLayout.hideShimmer();
                    }
                }
                @Override
                public void onAdClicked() {
                    super.onAdClicked();
                    MailER_AdClickProtectionManager.recordAdClick(activity, MailER_AnalyticsManager.FORMAT_BANNER);
                    MailER_AppOpenManager.notifyAdClicked();
                }
                @Override
                public void onAdOpened() {
                    super.onAdOpened();
                    MailER_AppOpenManager.notifyAdClicked();
                }
            });

            RelativeLayout.LayoutParams bannerParameters =
                    new RelativeLayout.LayoutParams(
                            RelativeLayout.LayoutParams.WRAP_CONTENT,
                            RelativeLayout.LayoutParams.WRAP_CONTENT);
            bannerParameters.addRule(RelativeLayout.CENTER_HORIZONTAL);
            mainLayout.addView(adView, bannerParameters);
        }
    }

    private static void loadFBBannerAd(Activity activity, RelativeLayout mainLayout) {
        mainLayout.removeAllViews();
        String fbBannerAdunitID = new MailER_PreferenceClass(activity).getAdsId("fbBannerAdunitID");
        Log.d("AdTracker", "Requesting Banner Ad (Facebook) with ID: " + fbBannerAdunitID);
        com.facebook.ads.AdView fbBannerView = new com.facebook.ads.AdView(activity, fbBannerAdunitID, com.facebook.ads.AdSize.BANNER_HEIGHT_50);
        mainLayout.addView(fbBannerView);

        mainLayout.setGravity(Gravity.BOTTOM);

        com.facebook.ads.AdListener adListener = new com.facebook.ads.AdListener() {
            @Override
            public void onError(Ad ad, AdError adError) {
                Log.d("AdTracker", "Banner Ad (Facebook) Failed to Load! Error: " + adError.getErrorMessage());
                if (shimmerFrameLayout != null) {
                    shimmerFrameLayout.stopShimmer();
                    shimmerFrameLayout.setVisibility(View.GONE);
                }
                mainLayout.setVisibility(View.GONE);
            }

            @Override
            public void onAdLoaded(Ad ad) {
                Log.d("AdTracker", "Facebook Banner Ad Loaded Successfully!");
                if (shimmerFrameLayout!= null) {
                    shimmerFrameLayout.stopShimmer();
                    shimmerFrameLayout.setVisibility(View.GONE);
                    shimmerFrameLayout.hideShimmer();
                }
            }

            @Override
            public void onAdClicked(Ad ad) {
                MailER_AppOpenManager.notifyAdClicked();
            }

            @Override
            public void onLoggingImpression(Ad ad) {
            }
        };

        fbBannerView.loadAd(fbBannerView.buildLoadAdConfig().withAdListener(adListener).build());

    }

    private static AdSize getAdSize(Activity activity) {
        return getAdSize(activity, null);
    }

}

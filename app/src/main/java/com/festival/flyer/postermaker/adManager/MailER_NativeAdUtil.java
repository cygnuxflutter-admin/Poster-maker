package com.festival.flyer.postermaker.adManager;

import android.app.Activity;
import java.util.HashMap;
import java.util.HashSet;
import android.content.Context;
import android.graphics.Color;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.facebook.ads.Ad;
import com.facebook.ads.AdError;
import com.facebook.ads.NativeAdListener;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.festival.flyer.postermaker.BuildConfig;
import com.festival.flyer.postermaker.MyApplication;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;
import com.festival.flyer.postermaker.utils.MailER_AnalyticsManager;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.VideoOptions;
import com.google.android.gms.ads.nativead.MediaView;
import com.google.android.gms.ads.nativead.NativeAd;
import com.google.android.gms.ads.nativead.NativeAdOptions;
import com.google.android.gms.ads.nativead.NativeAdView;

public class MailER_NativeAdUtil {
    private boolean isDialogAd = false;

    private final Context context;
    private final MailER_PreferenceClass preferenceClass;
    private final int width;
    private final int height;
    /** Not used any more (always null); kept so older callers still compile. */
    public static ShimmerFrameLayout shimmerFrameLayout;
    public ShimmerFrameLayout mInstanceShimmer;
    private NativeAd nativeAd;
    private NativeAdView adView;
    private boolean isLoadingAdMob = false;
    private final HashMap<Integer, NativeAd> nativeAdCache = new HashMap<>();
    private final HashMap<Integer, NativeAdView> nativeAdViewCache = new HashMap<>();
    private final HashSet<Integer> loadingPositions = new HashSet<>();
    private final HashSet<Integer> failedPositions = new HashSet<>();

    // Global throttling & pacing for grid native ads (to eliminate AdMob Rate Limits / Error 1 and spam)
    private static volatile long sLastRateLimitErrorTime = 0L;
    private static volatile long sLastGridRequestTime = 0L;
    private static volatile boolean sIsGridAdLoading = false;
    private static volatile long sLastNoFillErrorTime = 0L;

    // Recovery buffer for a NativeAd that finished loading right after a screen closed/switched (zero wasted impressions)
    private static NativeAd sUnusedNativeAd = null;
    private static String sUnusedNativeAdId = "";
    private static long sUnusedNativeAdTime = 0L;

    private static synchronized void parkUnusedNativeAd(NativeAd ad, String adUnitId) {
        if (ad == null) return;
        if (sUnusedNativeAd != null && sUnusedNativeAd != ad) {
            try { sUnusedNativeAd.destroy(); } catch (Exception ignored) {}
        }
        sUnusedNativeAd = ad;
        sUnusedNativeAdId = (adUnitId != null) ? adUnitId : "";
        sUnusedNativeAdTime = System.currentTimeMillis();
        Log.d("[ADS_LOG]", "♻️ Parked unused NativeAd for next visible screen (protects Show Rate).");
    }

    /** True when an ad arrived while its screen was not visible and is waiting to be shown. */
    public static synchronized boolean hasUnusedNativeAd() {
        return sUnusedNativeAd != null;
    }

    private static synchronized NativeAd consumeUnusedNativeAd(String adUnitId) {
        if (sUnusedNativeAd == null) return null;
        long ageMs = System.currentTimeMillis() - sUnusedNativeAdTime;
        if (ageMs > 30 * 60 * 1000L) {
            try { sUnusedNativeAd.destroy(); } catch (Exception ignored) {}
            sUnusedNativeAd = null;
            sUnusedNativeAdId = "";
            return null;
        }
        String target = (adUnitId != null) ? adUnitId : "";
        if (!target.equals(sUnusedNativeAdId)) {
            return null;
        }
        NativeAd ad = sUnusedNativeAd;
        sUnusedNativeAd = null;
        sUnusedNativeAdId = "";
        sUnusedNativeAdTime = 0L;
        Log.d("[ADS_LOG]", "⚡ Reusing unused NativeAd from recovery buffer (0ms load, +1 Impression)!");
        return ad;
    }

    private boolean isContextAlive() {
        if (context == null) return false;
        if (context instanceof Activity) {
            Activity act = (Activity) context;
            return !act.isFinishing() && !act.isDestroyed();
        }
        return true;
    }

    /**
     * True while the screen that asked for the ad still exists. A screen that is only in the background (Gallery,
     * Share, another app) still gets its ad: the native impression is counted once the user sees it, and the
     * slot no longer stays a shimmer because the parked ad was never handed back to it.
     */
    private boolean isTargetScreenVisible() {
        return isContextAlive();
    }

    private final java.util.HashMap<Integer, Integer> gridRetries = new java.util.HashMap<>();
    private static final int MAX_GRID_RETRIES = 3;

    /** A grid slot that was skipped only because another grid ad was loading gets a few later tries while still on screen. */
    private void scheduleGridRetry(final RelativeLayout container, final int position, final String customAdUnitId, final OnAdLoadListener listener) {
        if (failedPositions.contains(position) || loadingPositions.contains(position)) return;
        Integer done = gridRetries.get(position);
        int tries = done == null ? 0 : done;
        if (tries >= MAX_GRID_RETRIES) return;
        gridRetries.put(position, tries + 1);
        container.postDelayed(() -> {
            Object tag = container.getTag(R.id.native_banner_ad_container);
            if (!isContextAlive() || !container.isAttachedToWindow() || tag == null || !tag.equals(position)
                    || hasLoadedNativeAdView(container)) return;
            fillAdmobNativeAd(container, position, customAdUnitId, listener);
        }, 2000L * (tries + 1));
    }

    private boolean isGridRequestAllowed(int position) {
        if (position == -1) return true;
        if (failedPositions.contains(position) || loadingPositions.contains(position)) return false;
        long now = System.currentTimeMillis();
        if (sIsGridAdLoading && (now - sLastGridRequestTime > 10000)) {
            sIsGridAdLoading = false;
        }
        if (now - sLastRateLimitErrorTime < 8000) return false;
        if (now - sLastNoFillErrorTime < 3000) return false;
        if (sIsGridAdLoading) return false;
        if (now - sLastGridRequestTime < 1500) return false;
        return true;
    }

    private boolean isClickBlocked() {
        return MailER_AdClickProtectionManager.isFormatBlocked(context, MailER_AnalyticsManager.FORMAT_NATIVE);
    }

    public boolean canAttemptGridLoad(int position) {
        return !isClickBlocked() && (hasCachedAd(position) || isGridRequestAllowed(position));
    }

    public boolean hasCachedAd(int position) {
        return nativeAdCache.containsKey(position) && nativeAdViewCache.containsKey(position) && !isClickBlocked();
    }

    public boolean isPositionFailed(int position) {
        return failedPositions.contains(position);
    }
    public MailER_NativeAdUtil(Context context, int width, int height) {
        this.context = context;
        this.width = width;
        this.height = height;
        this.preferenceClass = new MailER_PreferenceClass(context);
    }

    public static boolean hasLoadedNativeAdView(ViewGroup container) {
        if (container == null) return false;
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child instanceof NativeAdView) {
                return true;
            }
        }
        return false;
    }

    /** A dialog's ad is destroyed when the dialog closes; the dialog asks for a new one each time it is shown. */
    private static void destroyWhenDialogCloses(final ViewGroup container) {
        if (container == null || container.getTag(R.id.shimmer_view_container) != null) return;
        container.setTag(R.id.shimmer_view_container, Boolean.TRUE);
        container.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(@NonNull View v) {}
            @Override public void onViewDetachedFromWindow(@NonNull View v) {
                destroyNativeAd(container);
            }
        });
    }

    public static void destroyNativeAd(ViewGroup container) {
        if (container == null) return;
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child instanceof NativeAdView) {
                try {
                    ((NativeAdView) child).destroy();
                } catch (Exception ignored) {}
            }
        }
        container.removeAllViews();
    }

    /** Forget positions that failed under a previous list (e.g. before a sub-category filter change). Loaded ads stay cached. */
    public void resetFailedPositions() {
        failedPositions.clear();
    }

    private boolean isDestroyed = false;

    public void destroy() {
        isDestroyed = true;
        for (NativeAd ad : nativeAdCache.values()) {
            if (ad != null) {
                try {
                    ad.destroy();
                } catch (Exception ignored) {}
            }
        }
        nativeAdCache.clear();
        nativeAdViewCache.clear();
        loadingPositions.clear();
        failedPositions.clear();
        sIsGridAdLoading = false;
    }

    public static void hideParentAdCard(View v) {
        if (v == null) return;
        try {
            v.setVisibility(View.GONE);
            android.view.ViewParent parent = v.getParent();
            while (parent instanceof View) {
                View pv = (View) parent;
                int pid = pv.getId();
                if (pid == com.festival.flyer.postermaker.R.id.ad_layout_container
                        || pid == com.festival.flyer.postermaker.R.id.rl_native_ad
                        || pid == com.festival.flyer.postermaker.R.id.rl_banner_ad
                        || pid == com.festival.flyer.postermaker.R.id.ad_container_wrapper
                        || pid == com.festival.flyer.postermaker.R.id.btm
                        || pid == com.festival.flyer.postermaker.R.id.rl_collapsible
                        || pid == com.festival.flyer.postermaker.R.id.ad_layout
                        || pid == com.festival.flyer.postermaker.R.id.rlMain) {
                    pv.setVisibility(View.GONE);
                }
                if (pv instanceof androidx.cardview.widget.CardView) {
                    // Do NOT collapse if it's a dialog container containing buttons/title/actions
                    if (pv.findViewById(com.festival.flyer.postermaker.R.id.button1) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.button2) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.btn_yes) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.btn_no) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.btn_ok) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.title) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.txt_title) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.description) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.tv_description) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.tv_heater) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.img_camera) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.img_gallery) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.popLay) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.topLayout) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.header) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.btn_dialog_watch) != null) {
                        break;
                    }
                    pv.setVisibility(View.GONE);
                    ViewGroup.LayoutParams lp = pv.getLayoutParams();
                    if (lp != null) {
                        lp.width = 0;
                        lp.height = 0;
                        pv.setLayoutParams(lp);
                    }
                    break;
                }
                if (pid == android.R.id.content) {
                    break;
                }
                parent = pv.getParent();
            }
        } catch (Exception ignored) {}
    }

    public static void showParentAdCard(View v, int fallbackHeight) {
        if (v == null) return;
        try {
            v.setVisibility(View.VISIBLE);
            android.view.ViewParent parent = v.getParent();
            while (parent instanceof View) {
                View pv = (View) parent;
                int pid = pv.getId();
                if (pid == com.festival.flyer.postermaker.R.id.ad_layout_container
                        || pid == com.festival.flyer.postermaker.R.id.rl_native_ad
                        || pid == com.festival.flyer.postermaker.R.id.rl_banner_ad
                        || pid == com.festival.flyer.postermaker.R.id.ad_container_wrapper
                        || pid == com.festival.flyer.postermaker.R.id.btm
                        || pid == com.festival.flyer.postermaker.R.id.rl_collapsible
                        || pid == com.festival.flyer.postermaker.R.id.ad_layout
                        || pid == com.festival.flyer.postermaker.R.id.rlMain) {
                    pv.setVisibility(View.VISIBLE);
                }
                if (pv instanceof androidx.cardview.widget.CardView) {
                    if (pv.findViewById(com.festival.flyer.postermaker.R.id.button1) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.button2) != null
                            || pv.findViewById(com.festival.flyer.postermaker.R.id.btn_dialog_watch) != null) {
                        break;
                    }
                    ViewGroup.LayoutParams lp = pv.getLayoutParams();
                    if (lp != null && (lp.width <= 0 || lp.height <= 0)) {
                        lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                        lp.height = fallbackHeight > 0 ? fallbackHeight : ViewGroup.LayoutParams.WRAP_CONTENT;
                        pv.setLayoutParams(lp);
                    }
                    break;
                }
                if (pid == android.R.id.content) {
                    break;
                }
                parent = pv.getParent();
            }
        } catch (Exception ignored) {}
    }

    public interface OnAdLoadListener {
        void onAdLoaded();
        void onAdFailed();
    }

    public MailER_NativeAdUtil(Context context) {
        this.context = context;
        this.width = -1;
        this.height = -1;
        this.preferenceClass = new MailER_PreferenceClass(context);
    }

    public static void loadDialogNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container) {
        loadDialogNativeAd(nativeAdContainer, context, shimmer_view_container, null, null);
    }

    public static void loadDialogNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container, String customAdUnitId) {
        loadDialogNativeAd(nativeAdContainer, context, shimmer_view_container, customAdUnitId, null);
    }

    public static void loadDialogNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container, String customAdUnitId, OnAdLoadListener listener) {
        if (shimmer_view_container != null) {
            shimmer_view_container.setVisibility(View.VISIBLE);
            shimmer_view_container.startShimmer();
        }
        // per-request shimmer only (mInstanceShimmer); a shared static one let one screen hide another screen's shimmer
        if (nativeAdContainer != null) {
            nativeAdContainer.setVisibility(View.VISIBLE);
        }
        destroyWhenDialogCloses(nativeAdContainer);
        MailER_NativeAdUtil nativeAdUtil = new MailER_NativeAdUtil(context);
        nativeAdUtil.isDialogAd = true;
        nativeAdUtil.mInstanceShimmer = shimmer_view_container;
        nativeAdUtil.fillAdmobNativeAd(nativeAdContainer, -1, customAdUnitId, listener);
    }

    public static void loadNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container) {
        loadNativeAd(nativeAdContainer, context, shimmer_view_container, null);
    }

    public static void loadNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container, String customAdUnitId) {
        loadNativeAd(nativeAdContainer, context, shimmer_view_container, customAdUnitId, null);
    }

    public static void loadNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container, String customAdUnitId, OnAdLoadListener listener) {
        if (hasLoadedNativeAdView(nativeAdContainer)) {
            Log.d("[ADS_LOG]", "♻️ Native Ad already loaded in container. Skipping duplicate load.");
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(View.GONE);
            }
            if (nativeAdContainer != null) {
                nativeAdContainer.setVisibility(View.VISIBLE);
            }
            showParentAdCard(nativeAdContainer, 0);
            if (listener != null) listener.onAdLoaded();
            return;
        }
        if (shimmer_view_container != null) {
            shimmer_view_container.setVisibility(View.VISIBLE);
            shimmer_view_container.startShimmer();
        }
        // per-request shimmer only (mInstanceShimmer); a shared static one let one screen hide another screen's shimmer
        if (nativeAdContainer != null) {
            nativeAdContainer.setVisibility(View.VISIBLE);
        }
        MailER_NativeAdUtil nativeAdUtil = new MailER_NativeAdUtil(context);
        nativeAdUtil.mInstanceShimmer = shimmer_view_container;
        nativeAdUtil.fillAdmobNativeAd(nativeAdContainer, -1, customAdUnitId, listener);
    }

    public static void loadCompactNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container) {
        loadCompactNativeAd(nativeAdContainer, context, shimmer_view_container, null, null);
    }

    public static void loadCompactNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container, String customAdUnitId) {
        loadCompactNativeAd(nativeAdContainer, context, shimmer_view_container, customAdUnitId, null);
    }

    public static void loadCompactNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container, String customAdUnitId, OnAdLoadListener listener) {
        if (hasLoadedNativeAdView(nativeAdContainer)) {
            Log.d("[ADS_LOG]", "♻️ Compact Native Ad already loaded in container. Skipping duplicate load.");
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(View.GONE);
            }
            if (nativeAdContainer != null) {
                nativeAdContainer.setVisibility(View.VISIBLE);
            }
            showParentAdCard(nativeAdContainer, 0);
            if (listener != null) listener.onAdLoaded();
            return;
        }
        if (shimmer_view_container != null) {
            shimmer_view_container.setVisibility(View.VISIBLE);
            shimmer_view_container.startShimmer();
        }
        // per-request shimmer only (mInstanceShimmer); a shared static one let one screen hide another screen's shimmer
        if (nativeAdContainer != null) {
            nativeAdContainer.setVisibility(View.VISIBLE);
        }
        MailER_NativeAdUtil nativeAdUtil = new MailER_NativeAdUtil(context);
        nativeAdUtil.isDialogAd = (shimmer_view_container != null);
        nativeAdUtil.mInstanceShimmer = shimmer_view_container;
        nativeAdUtil.fillAdmobCompactNativeAd(nativeAdContainer, customAdUnitId, listener);
    }

    public static void loadMediumNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container) {
        loadMediumNativeAd(nativeAdContainer, context, shimmer_view_container, null, null);
    }

    public static void loadMediumNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container, String customAdUnitId) {
        loadMediumNativeAd(nativeAdContainer, context, shimmer_view_container, customAdUnitId, null);
    }

    public static void loadMediumNativeAd(RelativeLayout nativeAdContainer, Activity context, ShimmerFrameLayout shimmer_view_container, String customAdUnitId, OnAdLoadListener listener) {
        if (hasLoadedNativeAdView(nativeAdContainer)) {
            Log.d("[ADS_LOG]", "♻️ Medium Native Ad already loaded in container. Skipping duplicate load.");
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(View.GONE);
            }
            if (nativeAdContainer != null) {
                nativeAdContainer.setVisibility(View.VISIBLE);
            }
            showParentAdCard(nativeAdContainer, 0);
            if (listener != null) listener.onAdLoaded();
            return;
        }
        if (shimmer_view_container != null) {
            shimmer_view_container.setVisibility(View.VISIBLE);
            shimmer_view_container.startShimmer();
        }
        // per-request shimmer only (mInstanceShimmer); a shared static one let one screen hide another screen's shimmer
        if (nativeAdContainer != null) {
            nativeAdContainer.setVisibility(View.VISIBLE);
        }
        MailER_NativeAdUtil nativeAdUtil = new MailER_NativeAdUtil(context);
        nativeAdUtil.isDialogAd = (shimmer_view_container != null);
        nativeAdUtil.mInstanceShimmer = shimmer_view_container;
        nativeAdUtil.fillAdmobMediumNativeAd(nativeAdContainer, customAdUnitId, listener);
    }

    public void fillAdmobCompactNativeAd(final RelativeLayout nativeAdContainer) {
        fillAdmobCompactNativeAd(nativeAdContainer, null, null);
    }

    public void fillAdmobCompactNativeAd(final RelativeLayout nativeAdContainer, String customAdUnitId) {
        fillAdmobCompactNativeAd(nativeAdContainer, customAdUnitId, null);
    }

    public void fillAdmobCompactNativeAd(final RelativeLayout nativeAdContainer, String customAdUnitId, final OnAdLoadListener listener) {
        if (nativeAdContainer == null || !isContextAlive()) {
            if (listener != null) listener.onAdFailed();
            return;
        }
        if (!MailER_ConsentGate.canRequestAds(context) || isClickBlocked()) {
            collapseWithoutRequest(nativeAdContainer, listener);
            return;
        }

        final String screenName = (context instanceof Activity) ? MailER_AnalyticsManager.getNormalizedScreenName((Activity) context) : "compact_native_screen";
        String nativeId = (customAdUnitId != null && !customAdUnitId.trim().isEmpty()) ? customAdUnitId.trim() : preferenceClass.getAdsId("NativeUnitID");
        nativeId = MailER_PreferenceClass.getSafeAdUnitId(nativeId, "native");
        final String finalNativeId = nativeId;

        if (finalNativeId == null || finalNativeId.trim().isEmpty()) {
            boolean showShimmerOnFail = isDialogAd
                    ? MailER_PreferenceClass.isDialogShimmerOnFail(context)
                    : MailER_PreferenceClass.isNativeShimmerOnFail(context);
            if (showShimmerOnFail) {
                if (mInstanceShimmer != null) {
                    mInstanceShimmer.startShimmer();
                    mInstanceShimmer.setVisibility(View.VISIBLE);
                } else if (shimmerFrameLayout != null) {
                    shimmerFrameLayout.startShimmer();
                    shimmerFrameLayout.setVisibility(View.VISIBLE);
                }
                if (nativeAdContainer != null) {
                    nativeAdContainer.setVisibility(View.VISIBLE);
                }
                showParentAdCard(nativeAdContainer, 0);
            } else {
                if (mInstanceShimmer != null) {
                    mInstanceShimmer.stopShimmer();
                    mInstanceShimmer.setVisibility(View.GONE);
                    mInstanceShimmer.hideShimmer();
                }
                if (shimmerFrameLayout != null) {
                    shimmerFrameLayout.stopShimmer();
                    shimmerFrameLayout.setVisibility(View.GONE);
                    shimmerFrameLayout.hideShimmer();
                }
                if (nativeAdContainer != null) {
                    nativeAdContainer.setVisibility(View.GONE);
                }
                hideParentAdCard(nativeAdContainer);
            }
            if (listener != null) listener.onAdFailed();
            return;
        }

        NativeAd recoveredAd = consumeUnusedNativeAd(finalNativeId);
        if (recoveredAd != null) {
            if (mInstanceShimmer != null) {
                mInstanceShimmer.stopShimmer();
                mInstanceShimmer.setVisibility(View.GONE);
                mInstanceShimmer.hideShimmer();
            }
            if (shimmerFrameLayout != null) {
                shimmerFrameLayout.stopShimmer();
                shimmerFrameLayout.setVisibility(View.GONE);
                shimmerFrameLayout.hideShimmer();
            }
            NativeAdView adView = (NativeAdView) LayoutInflater.from(context).inflate(R.layout.spawner_compact_native_ad_layout, null);
            populateUnifiedCompactNativeAdView(recoveredAd, adView);
            nativeAdContainer.removeAllViews();
            nativeAdContainer.addView(adView);
            nativeAdContainer.setBackgroundColor(Color.TRANSPARENT);
            nativeAdContainer.setVisibility(View.VISIBLE);
            showParentAdCard(nativeAdContainer, 0);
            MailER_AnalyticsManager.getInstance().trackAdCacheHit(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "compact_native", screenName);
            if (listener != null) listener.onAdLoaded();
            return;
        }

        final long loadStartTime = System.currentTimeMillis();
        MailER_AnalyticsManager.getInstance().trackAdRequest(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "compact_native", screenName);

        Log.d("AdTracker", "Requesting Compact Native Ad (AdMob) with ID: " + nativeId);
        AdLoader.Builder builder = new AdLoader.Builder(context, nativeId);

        builder.forNativeAd(nativeAd -> {
            long durationMs = System.currentTimeMillis() - loadStartTime;
            MailER_AnalyticsManager.getInstance().trackAdLoaded(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "compact_native", screenName, durationMs, false);
            nativeAd.setOnPaidEventListener(adValue -> {
                MailER_AnalyticsManager.getInstance().trackAdRevenue(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "compact_native", screenName, adValue);
            });
            if (!isTargetScreenVisible() || !nativeAdContainer.isAttachedToWindow()) {
                parkUnusedNativeAd(nativeAd, finalNativeId);
                return;
            }
            if (mInstanceShimmer != null) {
                mInstanceShimmer.stopShimmer();
                mInstanceShimmer.setVisibility(View.GONE);
                mInstanceShimmer.hideShimmer();
            }
            if (shimmerFrameLayout != null) {
                shimmerFrameLayout.stopShimmer();
                shimmerFrameLayout.setVisibility(View.GONE);
                shimmerFrameLayout.hideShimmer();
            }
            NativeAdView adView = (NativeAdView) LayoutInflater.from(context).inflate(R.layout.spawner_compact_native_ad_layout, null);
            populateUnifiedCompactNativeAdView(nativeAd, adView);
            nativeAdContainer.removeAllViews();
            nativeAdContainer.addView(adView);
            nativeAdContainer.setBackgroundColor(Color.TRANSPARENT);
            nativeAdContainer.setVisibility(View.VISIBLE);
            showParentAdCard(nativeAdContainer, 0);
            if (listener != null) listener.onAdLoaded();
        });

        VideoOptions videoOptions = new VideoOptions.Builder().setStartMuted(true).build();
        NativeAdOptions adOptions = new NativeAdOptions.Builder().setVideoOptions(videoOptions).build();
        builder.withNativeAdOptions(adOptions);

        AdLoader adLoader = builder.withAdListener(new AdListener() {
            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                long durationMs = System.currentTimeMillis() - loadStartTime;
                MailER_AnalyticsManager.getInstance().trackAdLoadFailed(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "compact_native", screenName, loadAdError, durationMs);
                Log.d("AdTracker", "Compact Native Ad Failed to Load: " + loadAdError.getMessage());
                boolean showShimmerOnFail = isDialogAd
                        ? MailER_PreferenceClass.isDialogShimmerOnFail(context)
                        : MailER_PreferenceClass.isNativeShimmerOnFail(context);
                if (showShimmerOnFail) {
                    if (mInstanceShimmer != null) {
                        mInstanceShimmer.startShimmer();
                        mInstanceShimmer.setVisibility(View.VISIBLE);
                    } else if (shimmerFrameLayout != null) {
                        shimmerFrameLayout.startShimmer();
                        shimmerFrameLayout.setVisibility(View.VISIBLE);
                    }
                    if (nativeAdContainer != null) {
                        nativeAdContainer.setVisibility(View.VISIBLE);
                    }
                    showParentAdCard(nativeAdContainer, 0);
                } else {
                    if (mInstanceShimmer != null) {
                        mInstanceShimmer.stopShimmer();
                        mInstanceShimmer.setVisibility(View.GONE);
                        mInstanceShimmer.hideShimmer();
                    }
                    if (shimmerFrameLayout != null) {
                        shimmerFrameLayout.stopShimmer();
                        shimmerFrameLayout.setVisibility(View.GONE);
                        shimmerFrameLayout.hideShimmer();
                    }
                    if (nativeAdContainer != null) {
                        nativeAdContainer.setVisibility(View.GONE);
                    }
                    hideParentAdCard(nativeAdContainer);
                }
                if (listener != null) listener.onAdFailed();
            }

            @Override
            public void onAdLoaded() {
                if (mInstanceShimmer != null) {
                    mInstanceShimmer.stopShimmer();
                    mInstanceShimmer.setVisibility(View.GONE);
                    mInstanceShimmer.hideShimmer();
                }
                if (shimmerFrameLayout != null) {
                    shimmerFrameLayout.stopShimmer();
                    shimmerFrameLayout.setVisibility(View.GONE);
                    shimmerFrameLayout.hideShimmer();
                }
                super.onAdLoaded();
            }

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                MailER_AnalyticsManager.getInstance().trackAdImpression(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "compact_native", screenName);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                MailER_AdClickProtectionManager.recordAdClick(context, MailER_AnalyticsManager.FORMAT_NATIVE);
                MailER_AnalyticsManager.getInstance().trackAdClicked(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "compact_native", screenName);
                MailER_AppOpenManager.notifyAdClicked();
            }

            @Override
            public void onAdOpened() {
                super.onAdOpened();
                // Click is already counted in onAdClicked(); counting it here too doubled ad_clicked in Firebase.
                MailER_AppOpenManager.notifyAdClicked();
            }
        }).build();

        try {
            adLoader.loadAd(new AdRequest.Builder().build());
        } catch (Exception e) {
            Log.e("AdTracker", "AdX Native loadAd exception: " + e.getMessage());
        }
    }

    public void populateUnifiedCompactNativeAdView(NativeAd unifiedNativeAd, NativeAdView unifiedNativeAdView) {
        if (mInstanceShimmer != null) {
            mInstanceShimmer.stopShimmer();
            mInstanceShimmer.setVisibility(View.GONE);
            mInstanceShimmer.hideShimmer();
        }
        if (shimmerFrameLayout != null) {
            shimmerFrameLayout.stopShimmer();
            shimmerFrameLayout.setVisibility(View.GONE);
            shimmerFrameLayout.hideShimmer();
        }

        MediaView mediaView = unifiedNativeAdView.findViewById(R.id.ad_media);
        ImageView appIconView = unifiedNativeAdView.findViewById(R.id.ad_app_icon);

        if (unifiedNativeAd.getIcon() != null && appIconView != null) {
            appIconView.setImageDrawable(unifiedNativeAd.getIcon().getDrawable());
            appIconView.setVisibility(View.VISIBLE);
            unifiedNativeAdView.setIconView(appIconView);
            if (mediaView != null) {
                mediaView.setVisibility(View.GONE);
            }
        } else if (unifiedNativeAd.getImages() != null && !unifiedNativeAd.getImages().isEmpty() && appIconView != null) {
            appIconView.setImageDrawable(unifiedNativeAd.getImages().get(0).getDrawable());
            appIconView.setVisibility(View.VISIBLE);
            unifiedNativeAdView.setImageView(appIconView);
            if (mediaView != null) {
                mediaView.setVisibility(View.GONE);
            }
        } else if (mediaView != null) {
            mediaView.setVisibility(View.GONE);
        }

        TextView headlineView = unifiedNativeAdView.findViewById(R.id.ad_headline);
        if (headlineView != null) {
            headlineView.setText(unifiedNativeAd.getHeadline());
            unifiedNativeAdView.setHeadlineView(headlineView);
        }

        TextView bodyView = unifiedNativeAdView.findViewById(R.id.ad_body);
        if (bodyView != null) {
            if (unifiedNativeAd.getBody() != null && !unifiedNativeAd.getBody().isEmpty()) {
                bodyView.setText(unifiedNativeAd.getBody());
                bodyView.setVisibility(View.VISIBLE);
            } else {
                bodyView.setVisibility(View.GONE);
            }
            unifiedNativeAdView.setBodyView(bodyView);
        }

        Button callToActionView = unifiedNativeAdView.findViewById(R.id.ad_call_to_action);
        if (callToActionView != null) {
            if (unifiedNativeAd.getCallToAction() != null && !unifiedNativeAd.getCallToAction().isEmpty()) {
                callToActionView.setText(unifiedNativeAd.getCallToAction());
            }
            unifiedNativeAdView.setCallToActionView(callToActionView);
        }

        unifiedNativeAdView.setNativeAd(unifiedNativeAd);
    }

    public void fillAdmobMediumNativeAd(final RelativeLayout nativeAdContainer) {
        fillAdmobMediumNativeAd(nativeAdContainer, null, null);
    }

    public void fillAdmobMediumNativeAd(final RelativeLayout nativeAdContainer, String customAdUnitId) {
        fillAdmobMediumNativeAd(nativeAdContainer, customAdUnitId, null);
    }

    public void fillAdmobMediumNativeAd(final RelativeLayout nativeAdContainer, String customAdUnitId, final OnAdLoadListener listener) {
        if (nativeAdContainer == null || !isContextAlive()) {
            if (listener != null) listener.onAdFailed();
            return;
        }
        if (!MailER_ConsentGate.canRequestAds(context) || isClickBlocked()) {
            collapseWithoutRequest(nativeAdContainer, listener);
            return;
        }

        final String screenName = (context instanceof Activity) ? MailER_AnalyticsManager.getNormalizedScreenName((Activity) context) : "medium_native_screen";
        String nativeId = (customAdUnitId != null && !customAdUnitId.trim().isEmpty())
                ? customAdUnitId.trim()
                : preferenceClass.getAdsId("NativeUnitID");
        nativeId = MailER_PreferenceClass.getSafeAdUnitId(nativeId, "native");
        final String finalNativeId = nativeId;

        if (finalNativeId == null || finalNativeId.trim().isEmpty()) {
            boolean showShimmerOnFail = isDialogAd
                    ? MailER_PreferenceClass.isDialogShimmerOnFail(context)
                    : MailER_PreferenceClass.isNativeShimmerOnFail(context);
            if (showShimmerOnFail) {
                if (mInstanceShimmer != null) {
                    mInstanceShimmer.startShimmer();
                    mInstanceShimmer.setVisibility(View.VISIBLE);
                } else if (shimmerFrameLayout != null) {
                    shimmerFrameLayout.startShimmer();
                    shimmerFrameLayout.setVisibility(View.VISIBLE);
                }
                if (nativeAdContainer != null) {
                    nativeAdContainer.setVisibility(View.VISIBLE);
                }
                showParentAdCard(nativeAdContainer, 0);
            } else {
                if (mInstanceShimmer != null) {
                    mInstanceShimmer.stopShimmer();
                    mInstanceShimmer.setVisibility(View.GONE);
                    mInstanceShimmer.hideShimmer();
                }
                if (shimmerFrameLayout != null) {
                    shimmerFrameLayout.stopShimmer();
                    shimmerFrameLayout.setVisibility(View.GONE);
                    shimmerFrameLayout.hideShimmer();
                }
                if (nativeAdContainer != null) {
                    nativeAdContainer.setVisibility(View.GONE);
                }
                hideParentAdCard(nativeAdContainer);
            }
            if (listener != null) listener.onAdFailed();
            return;
        }

        NativeAd recoveredAd = consumeUnusedNativeAd(finalNativeId);
        if (recoveredAd != null) {
            if (mInstanceShimmer != null) {
                mInstanceShimmer.stopShimmer();
                mInstanceShimmer.setVisibility(View.GONE);
                mInstanceShimmer.hideShimmer();
            }
            if (shimmerFrameLayout != null) {
                shimmerFrameLayout.stopShimmer();
                shimmerFrameLayout.setVisibility(View.GONE);
                shimmerFrameLayout.hideShimmer();
            }
            NativeAdView adView = (NativeAdView) LayoutInflater.from(context).inflate(R.layout.spawner_medium_native_ad_layout, null);
            populateUnifiedMediumNativeAdView(recoveredAd, adView);
            nativeAdContainer.removeAllViews();
            nativeAdContainer.addView(adView);
            nativeAdContainer.setBackgroundColor(Color.TRANSPARENT);
            nativeAdContainer.setVisibility(View.VISIBLE);
            showParentAdCard(nativeAdContainer, 0);
            MailER_AnalyticsManager.getInstance().trackAdCacheHit(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "medium_native", screenName);
            if (listener != null) listener.onAdLoaded();
            return;
        }

        final long loadStartTime = System.currentTimeMillis();
        MailER_AnalyticsManager.getInstance().trackAdRequest(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "medium_native", screenName);

        Log.d("AdTracker", "Requesting Medium Native Ad (AdMob) with ID: " + nativeId);
        AdLoader.Builder builder = new AdLoader.Builder(context, nativeId);

        builder.forNativeAd(nativeAd -> {
            long durationMs = System.currentTimeMillis() - loadStartTime;
            MailER_AnalyticsManager.getInstance().trackAdLoaded(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "medium_native", screenName, durationMs, false);
            nativeAd.setOnPaidEventListener(adValue -> {
                MailER_AnalyticsManager.getInstance().trackAdRevenue(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "medium_native", screenName, adValue);
            });
            if (!isTargetScreenVisible() || !nativeAdContainer.isAttachedToWindow()) {
                parkUnusedNativeAd(nativeAd, finalNativeId);
                return;
            }
            if (mInstanceShimmer != null) {
                mInstanceShimmer.stopShimmer();
                mInstanceShimmer.setVisibility(View.GONE);
                mInstanceShimmer.hideShimmer();
            }
            if (shimmerFrameLayout != null) {
                shimmerFrameLayout.stopShimmer();
                shimmerFrameLayout.setVisibility(View.GONE);
                shimmerFrameLayout.hideShimmer();
            }
            NativeAdView adView = (NativeAdView) LayoutInflater.from(context).inflate(R.layout.spawner_medium_native_ad_layout, null);
            populateUnifiedMediumNativeAdView(nativeAd, adView);
            nativeAdContainer.removeAllViews();
            nativeAdContainer.addView(adView);
            nativeAdContainer.setBackgroundColor(Color.TRANSPARENT);
            nativeAdContainer.setVisibility(View.VISIBLE);
            showParentAdCard(nativeAdContainer, 0);
            if (listener != null) listener.onAdLoaded();
        });

        VideoOptions videoOptions = new VideoOptions.Builder().setStartMuted(true).build();
        NativeAdOptions adOptions = new NativeAdOptions.Builder().setVideoOptions(videoOptions).build();
        builder.withNativeAdOptions(adOptions);

        AdLoader adLoader = builder.withAdListener(new AdListener() {
            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                long durationMs = System.currentTimeMillis() - loadStartTime;
                MailER_AnalyticsManager.getInstance().trackAdLoadFailed(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "medium_native", screenName, loadAdError, durationMs);
                Log.d("AdTracker", "Medium Native Ad Failed to Load: " + loadAdError.getMessage());
                boolean showShimmerOnFail = MailER_PreferenceClass.isNativeShimmerOnFail(context);
                if (showShimmerOnFail) {
                    if (mInstanceShimmer != null) {
                        mInstanceShimmer.startShimmer();
                        mInstanceShimmer.setVisibility(View.VISIBLE);
                    } else if (shimmerFrameLayout != null) {
                        shimmerFrameLayout.startShimmer();
                        shimmerFrameLayout.setVisibility(View.VISIBLE);
                    }
                    if (nativeAdContainer != null) {
                        nativeAdContainer.setVisibility(View.VISIBLE);
                    }
                    showParentAdCard(nativeAdContainer, 0);
                } else {
                    if (mInstanceShimmer != null) {
                        mInstanceShimmer.stopShimmer();
                        mInstanceShimmer.setVisibility(View.GONE);
                        mInstanceShimmer.hideShimmer();
                    }
                    if (shimmerFrameLayout != null) {
                        shimmerFrameLayout.stopShimmer();
                        shimmerFrameLayout.setVisibility(View.GONE);
                        shimmerFrameLayout.hideShimmer();
                    }
                    if (nativeAdContainer != null) {
                        nativeAdContainer.setVisibility(View.GONE);
                    }
                    hideParentAdCard(nativeAdContainer);
                }
                if (listener != null) listener.onAdFailed();
            }

            @Override
            public void onAdLoaded() {
                if (mInstanceShimmer != null) {
                    mInstanceShimmer.stopShimmer();
                    mInstanceShimmer.setVisibility(View.GONE);
                    mInstanceShimmer.hideShimmer();
                }
                if (shimmerFrameLayout != null) {
                    shimmerFrameLayout.stopShimmer();
                    shimmerFrameLayout.setVisibility(View.GONE);
                    shimmerFrameLayout.hideShimmer();
                }
                super.onAdLoaded();
            }

            @Override
            public void onAdImpression() {
                super.onAdImpression();
                MailER_AnalyticsManager.getInstance().trackAdImpression(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "medium_native", screenName);
            }

            @Override
            public void onAdClicked() {
                super.onAdClicked();
                MailER_AdClickProtectionManager.recordAdClick(context, MailER_AnalyticsManager.FORMAT_NATIVE);
                MailER_AnalyticsManager.getInstance().trackAdClicked(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, "medium_native", screenName);
                MailER_AppOpenManager.notifyAdClicked();
            }

            @Override
            public void onAdOpened() {
                super.onAdOpened();
                // Click is already counted in onAdClicked(); counting it here too doubled ad_clicked in Firebase.
                MailER_AppOpenManager.notifyAdClicked();
            }
        }).build();

        try {
            adLoader.loadAd(new AdRequest.Builder().build());
        } catch (Exception e) {
            Log.e("AdTracker", "AdX Native loadAd exception: " + e.getMessage());
        }
    }

    public void populateUnifiedMediumNativeAdView(NativeAd unifiedNativeAd, NativeAdView unifiedNativeAdView) {
        if (mInstanceShimmer != null) {
            mInstanceShimmer.stopShimmer();
            mInstanceShimmer.setVisibility(View.GONE);
            mInstanceShimmer.hideShimmer();
        }
        if (shimmerFrameLayout != null) {
            shimmerFrameLayout.stopShimmer();
            shimmerFrameLayout.setVisibility(View.GONE);
            shimmerFrameLayout.hideShimmer();
        }

        MediaView mediaView = unifiedNativeAdView.findViewById(R.id.ad_media);
        if (mediaView != null) {
            unifiedNativeAdView.setMediaView(mediaView);
            mediaView.setVisibility(View.VISIBLE);
        }

        ImageView appIconView = unifiedNativeAdView.findViewById(R.id.ad_app_icon);
        if (appIconView != null) {
            if (unifiedNativeAd.getIcon() != null) {
                appIconView.setImageDrawable(unifiedNativeAd.getIcon().getDrawable());
                appIconView.setVisibility(View.VISIBLE);
                unifiedNativeAdView.setIconView(appIconView);
            } else {
                appIconView.setVisibility(View.GONE);
            }
        }

        TextView headlineView = unifiedNativeAdView.findViewById(R.id.ad_headline);
        if (headlineView != null) {
            headlineView.setText(unifiedNativeAd.getHeadline());
            unifiedNativeAdView.setHeadlineView(headlineView);
        }

        TextView bodyView = unifiedNativeAdView.findViewById(R.id.ad_body);
        if (bodyView != null) {
            if (unifiedNativeAd.getBody() != null && !unifiedNativeAd.getBody().isEmpty()) {
                bodyView.setText(unifiedNativeAd.getBody());
                bodyView.setVisibility(View.VISIBLE);
            } else {
                bodyView.setVisibility(View.GONE);
            }
            unifiedNativeAdView.setBodyView(bodyView);
        }

        Button callToActionView = unifiedNativeAdView.findViewById(R.id.ad_call_to_action);
        if (callToActionView != null) {
            if (unifiedNativeAd.getCallToAction() != null && !unifiedNativeAd.getCallToAction().isEmpty()) {
                callToActionView.setText(unifiedNativeAd.getCallToAction());
            }
            unifiedNativeAdView.setCallToActionView(callToActionView);
        }

        unifiedNativeAdView.setNativeAd(unifiedNativeAd);
    }

    public void fillAdmobNativeAd(final RelativeLayout nativeAdContainer, final int position) {
        fillAdmobNativeAd(nativeAdContainer, position, null, null);
    }

    public void fillAdmobNativeAd(final RelativeLayout nativeAdContainer, final int position, String customAdUnitId) {
        fillAdmobNativeAd(nativeAdContainer, position, customAdUnitId, null);
    }

    /** Hides the slot (no shimmer left spinning) when no request may be made, e.g. before UMP consent. */
    private void collapseWithoutRequest(RelativeLayout nativeAdContainer, OnAdLoadListener listener) {
        if (mInstanceShimmer != null) {
            mInstanceShimmer.stopShimmer();
            mInstanceShimmer.setVisibility(View.GONE);
        }
        if (shimmerFrameLayout != null) {
            shimmerFrameLayout.stopShimmer();
            shimmerFrameLayout.setVisibility(View.GONE);
        }
        if (nativeAdContainer != null) nativeAdContainer.setVisibility(View.GONE);
        hideParentAdCard(nativeAdContainer);
        if (listener != null) listener.onAdFailed();
    }

    private void handleGridFailSilently(RelativeLayout nativeAdContainer, OnAdLoadListener listener) {
        boolean showShimmerOnFail = isDialogAd
                ? MailER_PreferenceClass.isDialogShimmerOnFail(context)
                : MailER_PreferenceClass.isNativeShimmerOnFail(context);
        if (!showShimmerOnFail) {
            if (nativeAdContainer != null) nativeAdContainer.setVisibility(View.GONE);
            hideParentAdCard(nativeAdContainer);
            if (listener != null) listener.onAdFailed();
        }
    }

    public void fillAdmobNativeAd(final RelativeLayout nativeAdContainer, final int position, String customAdUnitId, final OnAdLoadListener listener) {
        if (nativeAdContainer == null || !isContextAlive()) {
            if (listener != null) listener.onAdFailed();
            return;
        }

        final String screenName = (context instanceof Activity) ? MailER_AnalyticsManager.getNormalizedScreenName((Activity) context) : "native_screen";
        final String placement = (position == -1) ? "dialog_native" : "grid_native";

        if (isClickBlocked()) { // before the cache: a cached ad must not be shown either
            collapseWithoutRequest(nativeAdContainer, listener);
            return;
        }

        if (position != -1) {
            nativeAdContainer.setTag(R.id.native_banner_ad_container, position);
        }

        if (nativeAdCache.containsKey(position) && nativeAdViewCache.containsKey(position)) {
            NativeAdView cachedView = nativeAdViewCache.get(position);
            nativeAdContainer.removeAllViews();
            if (cachedView.getParent() != null) {
                ((android.view.ViewGroup) cachedView.getParent()).removeView(cachedView);
            }
            nativeAdContainer.addView(cachedView);
            nativeAdContainer.setBackgroundColor(position != -1 ? Color.TRANSPARENT : Color.parseColor("#151515"));
            nativeAdContainer.setVisibility(View.VISIBLE);
            MailER_AnalyticsManager.getInstance().trackAdCacheHit(context, MailER_AnalyticsManager.FORMAT_NATIVE, preferenceClass.getAdsId("NativeUnitID"), placement, screenName);
            if (listener != null) listener.onAdLoaded();
            return;
        }

        if (position != -1 && failedPositions.contains(position)) {
            boolean showShimmerOnFail = isDialogAd
                    ? MailER_PreferenceClass.isDialogShimmerOnFail(context)
                    : MailER_PreferenceClass.isNativeShimmerOnFail(context);
            if (!showShimmerOnFail) {
                if (nativeAdContainer != null) nativeAdContainer.setVisibility(View.GONE);
                if (listener != null) listener.onAdFailed();
                return;
            }
        }

        if (loadingPositions.contains(position)) return;

        if (!MailER_ConsentGate.canRequestAds(context)) {
            collapseWithoutRequest(nativeAdContainer, listener);
            return;
        }

        // --- GRID NATIVE SMART ON-DEMAND PACING & THROTTLING ---
        if (position != -1) {
            if (!isGridRequestAllowed(position)) {
                Log.d("AdTracker", "Grid ad request paced/throttled. Skipping position " + position);
                handleGridFailSilently(nativeAdContainer, listener);
                scheduleGridRetry(nativeAdContainer, position, customAdUnitId, listener);
                return;
            }
            sIsGridAdLoading = true;
            sLastGridRequestTime = System.currentTimeMillis();
        }

        loadingPositions.add(position);

        String nativeId = (customAdUnitId != null && !customAdUnitId.trim().isEmpty())
                ? customAdUnitId.trim()
                : preferenceClass.getAdsId("NativeUnitID");
        nativeId = MailER_PreferenceClass.getSafeAdUnitId(nativeId, "native");
        final String finalNativeId = nativeId;

        if (finalNativeId == null || finalNativeId.trim().isEmpty()) {
            loadingPositions.remove(position);
            if (position != -1) {
                sIsGridAdLoading = false;
            }
            boolean showShimmerOnFail = isDialogAd
                    ? MailER_PreferenceClass.isDialogShimmerOnFail(context)
                    : MailER_PreferenceClass.isNativeShimmerOnFail(context);
            if (showShimmerOnFail) {
                if (mInstanceShimmer != null) {
                    mInstanceShimmer.startShimmer();
                    mInstanceShimmer.setVisibility(View.VISIBLE);
                } else if (shimmerFrameLayout != null) {
                    shimmerFrameLayout.startShimmer();
                    shimmerFrameLayout.setVisibility(View.VISIBLE);
                }
                if (nativeAdContainer != null) {
                    nativeAdContainer.setVisibility(View.VISIBLE);
                }
                showParentAdCard(nativeAdContainer, 0);
            } else {
                if (mInstanceShimmer != null) {
                    mInstanceShimmer.stopShimmer();
                    mInstanceShimmer.setVisibility(View.GONE);
                    mInstanceShimmer.hideShimmer();
                }
                if (shimmerFrameLayout != null) {
                    shimmerFrameLayout.stopShimmer();
                    shimmerFrameLayout.setVisibility(View.GONE);
                    shimmerFrameLayout.hideShimmer();
                }
                if (nativeAdContainer != null) {
                    nativeAdContainer.setVisibility(View.GONE);
                }
                hideParentAdCard(nativeAdContainer);
            }
            if (listener != null) listener.onAdFailed();
            return;
        }

        if (position == -1) {
            NativeAd recoveredAd = consumeUnusedNativeAd(finalNativeId);
            if (recoveredAd != null) {
                loadingPositions.remove(position);
                NativeAdView adView = (NativeAdView) LayoutInflater.from(context).inflate(R.layout.spawner_native_ad_layout, null);
                populateUnifiedNativeAdView(recoveredAd, adView);
                nativeAdContainer.removeAllViews();
                nativeAdContainer.addView(adView);
                nativeAdContainer.setBackgroundColor(Color.parseColor("#151515"));
                nativeAdContainer.setVisibility(View.VISIBLE);
                showParentAdCard(nativeAdContainer, height);
                if (shimmerFrameLayout != null) {
                    shimmerFrameLayout.stopShimmer();
                    shimmerFrameLayout.setVisibility(View.GONE);
                }
                if (mInstanceShimmer != null) {
                    mInstanceShimmer.stopShimmer();
                    mInstanceShimmer.setVisibility(View.GONE);
                }
                MailER_AnalyticsManager.getInstance().trackAdCacheHit(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, placement, screenName);
                if (listener != null) listener.onAdLoaded();
                return;
            }
        }

        final long loadStartTime = System.currentTimeMillis();
        MailER_AnalyticsManager.getInstance().trackAdRequest(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, placement, screenName);

        Log.d("AdTracker", "Requesting Native Ad (AdMob) with ID: " + nativeId);
        AdLoader.Builder builder = new AdLoader.Builder(context, nativeId);

        builder.forNativeAd(nativeAd -> {
            long durationMs = System.currentTimeMillis() - loadStartTime;
            MailER_AnalyticsManager.getInstance().trackAdLoaded(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, placement, screenName, durationMs, false);
            nativeAd.setOnPaidEventListener(adValue -> {
                MailER_AnalyticsManager.getInstance().trackAdRevenue(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, placement, screenName, adValue);
            });
            loadingPositions.remove(position);
            if (position != -1) {
                failedPositions.remove(position);
                sIsGridAdLoading = false;
            }

            if (position == -1 && (!isTargetScreenVisible() || !nativeAdContainer.isAttachedToWindow())) {
                parkUnusedNativeAd(nativeAd, finalNativeId);
                return;
            }
            if (!isContextAlive() || (position != -1 && isDestroyed)) {
                // Screen/grid already gone: release the ad instead of caching it into a dead adapter.
                nativeAd.destroy();
                return;
            }

            if (nativeAdCache.containsKey(position)) {
                nativeAdCache.get(position).destroy();
            }
            nativeAdCache.put(position, nativeAd);
            NativeAdView adView = (NativeAdView) LayoutInflater.from(context).inflate(R.layout.spawner_native_ad_layout, null);
            // Populate before caching: the cache-hit path attaches the cached view as-is, so a view cached
            // unpopulated (holder recycled before the ad arrived) used to show up as an empty ad box.
            populateUnifiedNativeAdView(nativeAd, adView);
            nativeAdViewCache.put(position, adView);

            // For RecyclerView grid cells, only attach if ViewHolder hasn't been recycled to a different position
            if (position != -1 && !Integer.valueOf(position).equals(nativeAdContainer.getTag(R.id.native_banner_ad_container))) {
                Log.d("AdTracker", "Grid NativeAd loaded for position " + position + " while ViewHolder recycled; cached for scroll-back.");
                return;
            }

            nativeAdContainer.removeAllViews();
            nativeAdContainer.addView(adView);
            nativeAdContainer.setBackgroundColor(position != -1 ? Color.TRANSPARENT : Color.parseColor("#151515"));
            nativeAdContainer.setVisibility(View.VISIBLE);
            showParentAdCard(nativeAdContainer, height);
            if (shimmerFrameLayout != null) {
                shimmerFrameLayout.stopShimmer();
                shimmerFrameLayout.setVisibility(View.GONE);
            }
            if (mInstanceShimmer != null) {
                mInstanceShimmer.stopShimmer();
                mInstanceShimmer.setVisibility(View.GONE);
            }
            if (listener != null) listener.onAdLoaded();
        });

        VideoOptions videoOptions = new VideoOptions.Builder().setStartMuted(true).build();
        NativeAdOptions adOptions = new NativeAdOptions.Builder().setVideoOptions(videoOptions).build();
        builder.withNativeAdOptions(adOptions);

        AdLoader adLoader = builder.withAdListener(new AdListener() {
            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                long durationMs = System.currentTimeMillis() - loadStartTime;
                MailER_AnalyticsManager.getInstance().trackAdLoadFailed(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, placement, screenName, loadAdError, durationMs);
                loadingPositions.remove(position);
                if (position != -1) {
                    failedPositions.add(position);
                    sIsGridAdLoading = false;
                    if (loadAdError.getCode() == AdRequest.ERROR_CODE_INVALID_REQUEST 
                            || (loadAdError.getMessage() != null && loadAdError.getMessage().contains("Too many recently failed requests"))) {
                        sLastRateLimitErrorTime = System.currentTimeMillis();
                        Log.w("AdTracker", "AdMob Rate-Limit (ERR:1) detected! Activating 8s cooldown.");
                    } else if (loadAdError.getCode() == AdRequest.ERROR_CODE_NO_FILL) {
                        sLastNoFillErrorTime = System.currentTimeMillis();
                    }
                }
                isLoadingAdMob = false;
                Log.d("[ADS_LOG]", "🔴 Native Ad (AdMob) Failed to Load: " + loadAdError.getMessage());
                Log.d("AdTracker", "Native Ad (AdMob) Failed to Load! Error: " + loadAdError.getMessage());
                boolean showShimmerOnFail = isDialogAd ? MailER_PreferenceClass.isDialogShimmerOnFail(context) : MailER_PreferenceClass.isNativeShimmerOnFail(context);
                if (showShimmerOnFail) {
                    if (shimmerFrameLayout != null) {
                        shimmerFrameLayout.startShimmer();
                        shimmerFrameLayout.setVisibility(View.VISIBLE);
                    }
                    if (mInstanceShimmer != null) {
                        mInstanceShimmer.startShimmer();
                        mInstanceShimmer.setVisibility(View.VISIBLE);
                    }
                    if (nativeAdContainer != null) {
                        nativeAdContainer.setVisibility(View.VISIBLE);
                    }
                    showParentAdCard(nativeAdContainer, height);
                } else {
                    if (shimmerFrameLayout != null) {
                        shimmerFrameLayout.stopShimmer();
                        shimmerFrameLayout.setVisibility(View.GONE);
                        shimmerFrameLayout.hideShimmer();
                    }
                    if (mInstanceShimmer != null) {
                        mInstanceShimmer.stopShimmer();
                        mInstanceShimmer.setVisibility(View.GONE);
                        mInstanceShimmer.hideShimmer();
                    }
                    if (nativeAdContainer != null) {
                        nativeAdContainer.setVisibility(View.GONE);
                    }
                    hideParentAdCard(nativeAdContainer);
                }
                if (listener != null) {
                    listener.onAdFailed();
                }
            }
            @Override
            public void onAdLoaded() {
                if (shimmerFrameLayout != null) {
                    shimmerFrameLayout.stopShimmer();
                    shimmerFrameLayout.setVisibility(View.GONE);
                }
                if (mInstanceShimmer != null) {
                    mInstanceShimmer.stopShimmer();
                    mInstanceShimmer.setVisibility(View.GONE);
                }
                Log.d("[ADS_LOG]", "🟢 AdMob Native Ad Loaded & Displayed Successfully!");
                Log.d("AdTracker", "AdMob Native Ad Loaded Successfully!");
                Log.e("AdMob_Error", "AdMob Native Ad Loaded Successfully!");
                super.onAdLoaded();
            }
            @Override
            public void onAdImpression() {
                super.onAdImpression();
                MailER_AnalyticsManager.getInstance().trackAdImpression(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, placement, screenName);
                Log.d("[ADS_LOG]", "🟢 SUCCESS: Native Ad (AdMob) IMPRESSION Logged!");
            }
            @Override
            public void onAdClicked() {
                super.onAdClicked();
                MailER_AdClickProtectionManager.recordAdClick(context, MailER_AnalyticsManager.FORMAT_NATIVE);
                MailER_AnalyticsManager.getInstance().trackAdClicked(context, MailER_AnalyticsManager.FORMAT_NATIVE, finalNativeId, placement, screenName);
                MailER_AppOpenManager.notifyAdClicked();
            }
            @Override
            public void onAdOpened() {
                super.onAdOpened();
                // Click is already counted in onAdClicked(); counting it here too doubled ad_clicked in Firebase.
                MailER_AppOpenManager.notifyAdClicked();
            }
        }).build();

        try {
            adLoader.loadAd(new AdRequest.Builder().build());
        } catch (Exception e) {
            if (position != -1) {
                sIsGridAdLoading = false;
            }
            loadingPositions.remove(position);
            Log.e("AdTracker", "Native loadAd exception: " + e.getMessage());
            handleGridFailSilently(nativeAdContainer, listener);
        }

    }

    public void fillAdXNativeAd(final RelativeLayout nativeAdContainer) {
        if (isClickBlocked()) {
            collapseWithoutRequest(nativeAdContainer, null);
            return;
        }

        String adxNativeId = preferenceClass.getAdsId("AdxNativeUnitID");
        adxNativeId = MailER_PreferenceClass.getSafeAdUnitId(adxNativeId, "native");
        Log.d("AdTracker", "Requesting Native Ad (AdX) with ID: " + adxNativeId);
        AdLoader.Builder builder = new AdLoader.Builder(context, adxNativeId);

        builder.forNativeAd(nativeAd -> {
            if (this.nativeAd != null) {
                this.nativeAd.destroy();
            }
            this.nativeAd = nativeAd;
            adView = (NativeAdView) LayoutInflater.from(context).inflate(R.layout.spawner_native_ad_layout, null);
            populateUnifiedNativeAdView(nativeAd, adView);
            nativeAdContainer.removeAllViews();
            nativeAdContainer.addView(adView);
            nativeAdContainer.setBackgroundColor(Color.parseColor("#151515"));
        });

        VideoOptions videoOptions = new VideoOptions.Builder()
                .setStartMuted(true)
                .build();

        NativeAdOptions adOptions = new NativeAdOptions.Builder()
                .setVideoOptions(videoOptions)
                .build();

        builder.withNativeAdOptions(adOptions);

        AdLoader adLoader = builder.withAdListener(new AdListener() {
            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                Log.d("[ADS_LOG]", "🔴 Native Ad (AdX) Failed to Load: " + loadAdError.getMessage());
                Log.d("AdTracker", "Native Ad (AdX) Failed to Load! Error: " + loadAdError.getMessage());
                Log.e("AdMob_Error", "AdX Native Ad failed to load. Error: " + loadAdError.getMessage() + " | Code: " + loadAdError.getCode());
                // fbNativeAd(nativeAdContainer);
            }
            @Override
            public void onAdLoaded() {
                Log.d("[ADS_LOG]", "🟢 AdX Native Ad Loaded & Displayed Successfully!");
                Log.d("AdTracker", "AdX Native Ad Loaded Successfully!");
                Log.e("AdMob_Error", "AdX Native Ad Loaded Successfully!");
                super.onAdLoaded();
            }
            @Override
            public void onAdImpression() {
                super.onAdImpression();
                Log.d("[ADS_LOG]", "🟢 SUCCESS: Native Ad (AdX) IMPRESSION Logged!");
            }
            @Override
            public void onAdClicked() {
                super.onAdClicked();
                MailER_AdClickProtectionManager.recordAdClick(context, MailER_AnalyticsManager.FORMAT_NATIVE);
                MailER_AppOpenManager.notifyAdClicked();
            }
            @Override
            public void onAdOpened() {
                super.onAdOpened();
                MailER_AppOpenManager.notifyAdClicked();
            }
        }).build();

        try {
            adLoader.loadAd(new AdRequest.Builder().build());
        } catch (Exception e) {
            Log.e("AdTracker", "AdX Native loadAd exception: " + e.getMessage());
        }

    }

    private void fbNativeAd(final RelativeLayout nativeAdContainer) {
        String fbNativeId = preferenceClass.getAdsId("fbNativeUnitID");
        Log.d("AdTracker", "Requesting Native Ad (Facebook) with ID: " + fbNativeId);
        com.facebook.ads.NativeAd nativeAd = new com.facebook.ads.NativeAd(context, fbNativeId);

        Log.e("TAG", "fb fetch native ad");
        NativeAdListener nativeAdListener = new NativeAdListener() {
            @Override
            public void onMediaDownloaded(Ad ad) {
                // Native ad finished downloading all assets
            }

            @Override
            public void onError(Ad ad, AdError adError) {
                // Native ad failed to load
                Log.d("AdTracker", "Native Ad (Facebook) Failed to Load! Error: " + adError.getErrorMessage());
                // User request: If ad fails to load (e.g. no internet, no fill), KEEP showing the shimmer!
                if (shimmerFrameLayout!= null){
                    shimmerFrameLayout.startShimmer();
                    shimmerFrameLayout.setVisibility(View.VISIBLE);
                }
                nativeAdContainer.setVisibility(View.VISIBLE);
                if (nativeAdContainer.getParent() instanceof android.view.ViewGroup) {
                    ((android.view.ViewGroup) nativeAdContainer.getParent()).setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onAdLoaded(Ad ad) {
                Log.d("AdTracker", "Facebook Native Ad Loaded Successfully!");
                if (nativeAd != ad) {
                    return;
                }
                if (shimmerFrameLayout!= null){
                    shimmerFrameLayout.stopShimmer();
                    shimmerFrameLayout.setVisibility(View.GONE);
                    shimmerFrameLayout.hideShimmer();
                }
                nativeAdContainer.removeAllViews();
                View adView = com.facebook.ads.NativeAdView.render(context, nativeAd);
                nativeAdContainer.addView(adView);
                nativeAdContainer.setBackgroundColor(Color.parseColor("#151515"));

                // Native ad is loaded and ready to be displayed
            }

            @Override
            public void onAdClicked(Ad ad) {
                MailER_AppOpenManager.notifyAdClicked();
            }

            @Override
            public void onLoggingImpression(Ad ad) {
                // Native ad impression
            }
        };

        nativeAd.loadAd(nativeAd.buildLoadAdConfig().withAdListener(nativeAdListener).build());

    }

    public void populateUnifiedNativeAdView(NativeAd unifiedNativeAd, NativeAdView unifiedNativeAdView) {

        RelativeLayout relativeLayout = unifiedNativeAdView.findViewById(R.id.parentLyt);
        if (shimmerFrameLayout!= null){
            shimmerFrameLayout.stopShimmer();
            shimmerFrameLayout.setVisibility(View.GONE);
            shimmerFrameLayout.hideShimmer();
        }
        /*if (width != -1 && height != -1) {
            relativeLayout.getLayoutParams().width = width;
            relativeLayout.getLayoutParams().height = 300;
            relativeLayout.invalidate();
        }*/

        MediaView mediaView = unifiedNativeAdView.findViewById(R.id.ad_media);
        unifiedNativeAdView.setMediaView(mediaView);

        unifiedNativeAdView.setHeadlineView(unifiedNativeAdView.findViewById(R.id.ad_headline));
        unifiedNativeAdView.setBodyView(unifiedNativeAdView.findViewById(R.id.ad_body));
        unifiedNativeAdView.setCallToActionView(unifiedNativeAdView.findViewById(R.id.ad_call_to_action));

        ImageView imageView = unifiedNativeAdView.findViewById(R.id.unified_image_view);

        populateNativeAdView(unifiedNativeAd, unifiedNativeAdView, mediaView, imageView);
    }

    private void populateNativeAdView(NativeAd unifiedNativeAd, NativeAdView unifiedNativeAdView, MediaView mediaView, ImageView imageView) {
        int i = 0;
       /* MediaContent mediaContent = unifiedNativeAd.getMediaContent();
        if (mediaContent != null) {
            boolean hasVideo = mediaContent.getVideoController().hasVideoContent();
            if (hasVideo) {

                unifiedNativeAdView.setMediaView(mediaView);
                imageView.setVisibility(View.GONE);
            } else {
                unifiedNativeAdView.setImageView(imageView);
                mediaView.setVisibility(View.GONE);
                List<NativeAd.Image> images = unifiedNativeAd.getImages();
                if (images.size() > 0) {
                    while (true) {
                        if (i >= images.size()) {
                            break;
                        }
                        NativeAd.Image image = images.get(i);
                        if (image != null) {
                            Drawable drawable = image.getDrawable();
                            imageView.setImageDrawable(drawable);
                            break;
                        }
                        i++;
                    }
                }
            }
        } else {
            unifiedNativeAdView.setImageView(imageView);
            mediaView.setVisibility(View.GONE);
            List<NativeAd.Image> images = unifiedNativeAd.getImages();
            if (images.size() > 0) {
                while (true) {
                    if (i >= images.size()) {
                        break;
                    }
                    NativeAd.Image image = images.get(i);
                    if (image != null) {
                        Drawable drawable = image.getDrawable();
                        imageView.setImageDrawable(drawable);
                        break;
                    }
                    i++;
                }
            }
        }*/

        TextView headlineView = (TextView) unifiedNativeAdView.getHeadlineView();
        if (headlineView != null) {
            headlineView.setText(unifiedNativeAd.getHeadline());
        }

        View bodyView = unifiedNativeAdView.getBodyView();
        if (unifiedNativeAd.getBody() == null) {
            if (bodyView != null) {
                bodyView.setVisibility(View.INVISIBLE);
            }
        } else {
            if (bodyView != null) {
                bodyView.setVisibility(View.VISIBLE);
                ((TextView) bodyView).setText(unifiedNativeAd.getBody());
            }
        }

        Button callToActionView = (Button) unifiedNativeAdView.getCallToActionView();
        if (callToActionView != null) {
            callToActionView.setText(unifiedNativeAd.getCallToAction());
        }

        unifiedNativeAdView.setNativeAd(unifiedNativeAd);
    }
}

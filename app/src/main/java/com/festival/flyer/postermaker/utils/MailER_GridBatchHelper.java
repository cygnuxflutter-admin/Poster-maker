package com.festival.flyer.postermaker.utils;

import android.content.Context;

import com.google.firebase.remoteconfig.FirebaseRemoteConfig;

import org.json.JSONObject;

import java.util.List;

/**
 * Shared pagination & batch-loader helper for Template, Background, and Custom Category grids.
 *
 * When enabled via Firebase Remote Config, grids render up to the Native Ad + N trailing items
 * (default 2 = 1 row) followed by a bottom loader for `delayMs` (default 1500ms) before revealing
 * the next batch. This prevents users from scrolling past Native Ad slots before they finish loading
 * and eliminates off-screen ad requests, boosting Native Show Rate.
 *
 * When disabled in Remote Config (`enabled = false` or `delay_ms <= 0`), all items and Native Ad
 * slots are populated immediately just like before.
 */
public class MailER_GridBatchHelper {

    public static final boolean DEFAULT_ENABLED = true;
    public static final int DEFAULT_DELAY_MS = 1500;
    public static final int DEFAULT_AFTER_AD_ITEMS = 2;

    public static class GridLoaderConfig {
        public final boolean enabled;
        public final int delayMs;
        public final int afterAdItems;

        public GridLoaderConfig(boolean enabled, int delayMs, int afterAdItems) {
            this.enabled = enabled;
            this.delayMs = delayMs;
            this.afterAdItems = afterAdItems;
        }
    }

    public static class BatchState {
        public int sourceIndex = 0;
        public boolean firstAdInserted = false;
        public int itemsSinceLastAd = 0;
        public boolean hasPendingLoader = false;
    }

    /**
     * Resolves Grid Loader config from Firebase Remote Config (Master JSON section -> Master JSON
     * `grid_loader` -> standalone keys -> SharedPreferences -> safe defaults).
     *
     * @param sectionKey e.g. "templates", "backgrounds", or "custom_category"
     */
    public static GridLoaderConfig getConfig(Context context, String sectionKey) {
        boolean enabled = DEFAULT_ENABLED;
        int delayMs = DEFAULT_DELAY_MS;
        int afterAdItems = DEFAULT_AFTER_AD_ITEMS;

        if (context != null) {
            MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
            enabled = pref.getBoolean("grid_loader_enabled", enabled);
            delayMs = pref.getInt("grid_loader_delay_ms", delayMs);
            afterAdItems = pref.getInt("grid_loader_after_ad_items", afterAdItems);

            if (sectionKey != null && !sectionKey.isEmpty()) {
                if (pref.contains(sectionKey + "_grid_loader_enabled")) {
                    enabled = pref.getBoolean(sectionKey + "_grid_loader_enabled", enabled);
                }
                int secDelay = pref.getInt(sectionKey + "_grid_loader_delay_ms", -1);
                if (secDelay >= 0) delayMs = secDelay;
                int secAfter = pref.getInt(sectionKey + "_grid_loader_after_ad_items", -1);
                if (secAfter >= 0) afterAdItems = secAfter;
            }
        }

        try {
            FirebaseRemoteConfig rc = FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = (context != null)
                        ? MailER_PreferenceClass.getMasterConfigJson(rc, context)
                        : MailER_PreferenceClass.getMasterConfigJson(rc);
                if (masterJson != null && !masterJson.trim().isEmpty()) {
                    JSONObject root = new JSONObject(masterJson);

                    // 1. Global grid_loader block in Master JSON
                    JSONObject globalLoader = root.optJSONObject("grid_loader");
                    if (globalLoader != null) {
                        enabled = globalLoader.optBoolean("enabled", enabled);
                        delayMs = readDelayMs(globalLoader, delayMs);
                        afterAdItems = readAfterAdItems(globalLoader, afterAdItems);
                    }

                    // 2. Section-level override (templates / backgrounds / custom_category)
                    if (sectionKey != null && root.has(sectionKey)) {
                        JSONObject secObj = root.optJSONObject(sectionKey);
                        if (secObj != null) {
                            JSONObject secLoader = secObj.optJSONObject("grid_loader");
                            if (secLoader == null) secLoader = secObj.optJSONObject("batch_loader");
                            if (secLoader != null) {
                                enabled = secLoader.optBoolean("enabled", enabled);
                                delayMs = readDelayMs(secLoader, delayMs);
                                afterAdItems = readAfterAdItems(secLoader, afterAdItems);
                            }

                            JSONObject nObj = secObj.optJSONObject("native_ad");
                            if (nObj != null) {
                                if (nObj.has("loader_enabled")) {
                                    enabled = nObj.optBoolean("loader_enabled", enabled);
                                }
                                if (nObj.has("batch_loader_enabled")) {
                                    enabled = nObj.optBoolean("batch_loader_enabled", enabled);
                                }
                                delayMs = readDelayMs(nObj, delayMs);
                                afterAdItems = readAfterAdItems(nObj, afterAdItems);
                            }
                        }
                    }
                } else {
                    if (rc.getValue("grid_loader_enabled").getSource() == FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        enabled = rc.getBoolean("grid_loader_enabled");
                    }
                    if (rc.getValue("grid_loader_delay_ms").getSource() == FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        delayMs = (int) rc.getLong("grid_loader_delay_ms");
                    }
                    if (rc.getValue("grid_loader_after_ad_items").getSource() == FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        afterAdItems = (int) rc.getLong("grid_loader_after_ad_items");
                    }
                }
            }
        } catch (Exception ignored) {}

        if (delayMs <= 0) {
            enabled = false;
        }
        afterAdItems = Math.max(0, afterAdItems);
        return new GridLoaderConfig(enabled, Math.max(0, delayMs), afterAdItems);
    }

    private static int readDelayMs(JSONObject obj, int fallback) {
        if (obj.has("loader_delay_ms")) {
            return obj.optInt("loader_delay_ms", fallback);
        }
        if (obj.has("batch_loader_delay_ms")) {
            return obj.optInt("batch_loader_delay_ms", fallback);
        }
        if (obj.has("delay_ms")) {
            return obj.optInt("delay_ms", fallback);
        }
        if (obj.has("loader_delay_seconds")) {
            return (int) (obj.optDouble("loader_delay_seconds", fallback / 1000.0) * 1000.0);
        }
        if (obj.has("delay_seconds")) {
            return (int) (obj.optDouble("delay_seconds", fallback / 1000.0) * 1000.0);
        }
        return fallback;
    }

    private static int readAfterAdItems(JSONObject obj, int fallback) {
        if (obj.has("after_ad_items")) {
            return obj.optInt("after_ad_items", fallback);
        }
        if (obj.has("loader_after_ad_items")) {
            return obj.optInt("loader_after_ad_items", fallback);
        }
        return fallback;
    }

    /**
     * Populates either the full list (when loader is disabled or native ads are disabled) or the next
     * batch up to `afterAdItems` trailing items after the next Native Ad slot, appending `loaderMarker`
     * if more source items remain.
     */
    public static <T> void appendNextBatch(
            List<T> source,
            List<T> target,
            BatchState state,
            boolean isNativeEnabled,
            int firstAdCount,
            int repeatAdCount,
            GridLoaderConfig loaderConfig,
            T adMarker,
            T loaderMarker
    ) {
        if (source == null || target == null || state == null) return;

        boolean useBatching = (loaderConfig != null && loaderConfig.enabled && loaderConfig.delayMs > 0 && isNativeEnabled && firstAdCount > 0 && repeatAdCount > 0);
        int afterAdLimit = (loaderConfig != null) ? loaderConfig.afterAdItems : DEFAULT_AFTER_AD_ITEMS;

        boolean adAddedInThisBatch = false;
        int itemsAfterAdInBatch = 0;

        while (state.sourceIndex < source.size()) {
            T item = source.get(state.sourceIndex);

            if (isNativeEnabled && state.sourceIndex != 0 && firstAdCount > 0 && repeatAdCount > 0 && (!useBatching || !adAddedInThisBatch)) {
                if (!state.firstAdInserted) {
                    if (state.itemsSinceLastAd >= firstAdCount) {
                        target.add(adMarker);
                        state.firstAdInserted = true;
                        state.itemsSinceLastAd = 0;
                        adAddedInThisBatch = true;
                        if (useBatching && afterAdLimit == 0) {
                            break;
                        }
                    }
                } else {
                    if (state.itemsSinceLastAd >= repeatAdCount) {
                        target.add(adMarker);
                        state.itemsSinceLastAd = 0;
                        adAddedInThisBatch = true;
                        if (useBatching && afterAdLimit == 0) {
                            break;
                        }
                    }
                }
            }

            target.add(item);
            state.itemsSinceLastAd++;
            state.sourceIndex++;

            if (useBatching && adAddedInThisBatch) {
                itemsAfterAdInBatch++;
                if (itemsAfterAdInBatch >= afterAdLimit) {
                    break;
                }
            }
        }

        state.hasPendingLoader = useBatching && (state.sourceIndex < source.size());
        if (state.hasPendingLoader && loaderMarker != null) {
            target.add(loaderMarker);
        }
    }
}

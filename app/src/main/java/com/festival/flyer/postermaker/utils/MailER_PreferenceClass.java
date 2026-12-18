package com.festival.flyer.postermaker.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import java.util.HashMap;
import java.util.Map;

public class MailER_PreferenceClass {

    private final String IS_FIRST_TIME_LAUNCH = "IsFirstTimeLaunch";
    private final SharedPreferences prefs;

    // Fallback Ad IDs â€” used ONLY when Firebase has never loaded successfully
    private static final Map<String, String> FALLBACK_AD_IDS = new HashMap<>();
    static {
        FALLBACK_AD_IDS.put("AppOpenID", "ca-app-pub-5706123402805812/2933969658");
        FALLBACK_AD_IDS.put("ForegroundAppOpenID", "ca-app-pub-5706123402805812/2933969658");
        FALLBACK_AD_IDS.put("BannerAdunitID", "ca-app-pub-5706123402805812/4821766396");
        FALLBACK_AD_IDS.put("HomeBannerAdunitID", "ca-app-pub-5706123402805812/4821766396");
        FALLBACK_AD_IDS.put("CollapsibleBannerID", "ca-app-pub-5706123402805812/2657127464");
        FALLBACK_AD_IDS.put("interstitalAdunitID", "ca-app-pub-5706123402805812/1594372797");
        FALLBACK_AD_IDS.put("InterstitalAdunitID", "ca-app-pub-5706123402805812/1594372797");
        FALLBACK_AD_IDS.put("interstitial_ad_id", "ca-app-pub-5706123402805812/1594372797");
        FALLBACK_AD_IDS.put("OnboardingInterAdID", "ca-app-pub-5706123402805812/1594372797");
        FALLBACK_AD_IDS.put("NativeUnitID", "ca-app-pub-5706123402805812/8186296336");
        FALLBACK_AD_IDS.put("RewardVideoUnitID", "ca-app-pub-5706123402805812/6490071289");
        FALLBACK_AD_IDS.put("google_Rw_ID", "ca-app-pub-5706123402805812/6490071289");
        FALLBACK_AD_IDS.put("editor_reward_ad_id", "ca-app-pub-5706123402805812/6490071289");
        FALLBACK_AD_IDS.put("editor_download_ad_id", "ca-app-pub-5706123402805812/6490071289");
        FALLBACK_AD_IDS.put("editor_undo_redo_ad_id", "ca-app-pub-5706123402805812/6490071289");
        FALLBACK_AD_IDS.put("templates_reward_ad_id", "ca-app-pub-5706123402805812/6490071289");
        FALLBACK_AD_IDS.put("background_reward_ad_id", "ca-app-pub-5706123402805812/6490071289");
        FALLBACK_AD_IDS.put("premium_reward_ad_id", "ca-app-pub-5706123402805812/6490071289");
        FALLBACK_AD_IDS.put("branding_reward_ad_id", "ca-app-pub-5706123402805812/6490071289");
    }

    public static String resolveUserSpecificJson(String rawJson, String acquisitionType) {
        if (rawJson == null || rawJson.trim().isEmpty()) return "";
        // "unknown" users are organic everywhere else, so they also get the inline "organic" overrides.
        if (acquisitionType == null || acquisitionType.trim().isEmpty() || "unknown".equalsIgnoreCase(acquisitionType)) acquisitionType = "organic";
        try {
            org.json.JSONObject root = new org.json.JSONObject(rawJson);
            String targetKey = acquisitionType.toLowerCase().trim();
            if (root.has(targetKey)) {
                org.json.JSONObject sub = root.optJSONObject(targetKey);
                if (sub != null) {
                    java.util.Iterator<String> keys = sub.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();
                        root.put(key, sub.get(key));
                    }
                    return root.toString();
                }
            }
        } catch (Exception ignored) {}
        return rawJson;
    }

    private static String sLastLoggedConfigJson = "";

    // Memo for getMasterConfigJson(): the same raw JSON + segment is resolved thousands of times per session
    // (every ad decision and every poster bind). Re-resolve only when the raw config or the segment changes.
    private static String sMemoRaw = null;
    private static String sMemoType = null;
    private static String sMemoResult = "";
    private static String sParsedRootSource = null;
    private static org.json.JSONObject sParsedRoot = null;

    private static synchronized String memoResolveUserSpecificJson(String raw, String acquisitionType) {
        if (raw != null && raw.equals(sMemoRaw) && acquisitionType != null && acquisitionType.equals(sMemoType)) {
            return sMemoResult;
        }
        String result = resolveUserSpecificJson(raw, acquisitionType);
        sMemoRaw = raw;
        sMemoType = acquisitionType;
        sMemoResult = result != null ? result : "";
        return sMemoResult;
    }

    /**
     * Parsed master config for READ-ONLY lookups on hot paths (parsed once per config change, not per call).
     * Never modify the returned object. Returns null when there is no usable config.
     */
    public static synchronized org.json.JSONObject getMasterConfigRoot(com.google.firebase.remoteconfig.FirebaseRemoteConfig rc, Context context) {
        String json = getMasterConfigJson(rc, context);
        if (json == null || json.trim().isEmpty()) return null;
        if (json.equals(sParsedRootSource) && sParsedRoot != null) return sParsedRoot;
        try {
            sParsedRoot = new org.json.JSONObject(json);
            sParsedRootSource = json;
            return sParsedRoot;
        } catch (Exception e) {
            return null; // invalid JSON: callers fall back to their defaults, they never crash
        }
    }

    public static void logLargeJson(String tag, String message) {
        if (message == null) return;
        int maxLogSize = 3000;
        for (int i = 0; i <= message.length() / maxLogSize; i++) {
            int start = i * maxLogSize;
            int end = Math.min((i + 1) * maxLogSize, message.length());
            if (start < end) {
                android.util.Log.e(tag, message.substring(start, end));
            }
        }
    }

    public static String getMasterConfigJson(com.google.firebase.remoteconfig.FirebaseRemoteConfig rc) {
        return getMasterConfigJson(rc, null);
    }

    /**
     * Same value as rc.getString(key), but a key that does not exist in Firebase (e.g. "postermaker_organic" when
     * organic users intentionally use "postermaker") returns "" WITHOUT Firebase logging a warning. getString()
     * logged "No value of type 'String' exists" on every config read (~1,500 times in 25 minutes of use).
     */
    private static String segmentConfigString(com.google.firebase.remoteconfig.FirebaseRemoteConfig rc, String key) {
        // getKeysByPrefix() does not log; getString()/getValue() log a warning for every missing key.
        if (!rc.getKeysByPrefix(key).contains(key)) return "";
        return rc.getString(key);
    }

    public static String getMasterConfigJson(com.google.firebase.remoteconfig.FirebaseRemoteConfig rc, Context context) {
        if (rc == null) return "";
        try {
            if (context == null) {
                context = com.festival.flyer.postermaker.MyApplication.context;
            }
            String acquisitionType = "unknown";
            if (context != null) {
                MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
                acquisitionType = pref.getAcquisitionType();
            }

            String selectedSource = "";
            String directConfig = "";
            if ("paid".equalsIgnoreCase(acquisitionType)) {
                String pPaid = segmentConfigString(rc, "postermaker_paid");
                if (pPaid != null && !pPaid.trim().isEmpty() && !pPaid.equals("{}")) {
                    directConfig = pPaid;
                    selectedSource = "postermaker_paid";
                } else {
                    String aPaid = segmentConfigString(rc, "app_ad_config_paid");
                    if (aPaid != null && !aPaid.trim().isEmpty() && !aPaid.equals("{}")) {
                        directConfig = aPaid;
                        selectedSource = "app_ad_config_paid";
                    }
                }
            } else if ("organic".equalsIgnoreCase(acquisitionType) || "unknown".equalsIgnoreCase(acquisitionType)) {
                String pOrg = segmentConfigString(rc, "postermaker_organic");
                if (pOrg != null && !pOrg.trim().isEmpty() && !pOrg.equals("{}")) {
                    directConfig = pOrg;
                    selectedSource = "postermaker_organic";
                } else {
                    String aOrg = segmentConfigString(rc, "app_ad_config_organic");
                    if (aOrg != null && !aOrg.trim().isEmpty() && !aOrg.equals("{}")) {
                        directConfig = aOrg;
                        selectedSource = "app_ad_config_organic";
                    }
                }
            }

            String finalJson = "";
            if (directConfig != null && !directConfig.trim().isEmpty() && !directConfig.equals("{}")) {
                finalJson = memoResolveUserSpecificJson(directConfig, acquisitionType);
            } else {
                String config = "";
                if (rc.getValue("postermaker").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    config = rc.getString("postermaker");
                    selectedSource = "postermaker (Remote Firebase)";
                } else if (rc.getValue("app_ad_config").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    config = rc.getString("app_ad_config");
                    selectedSource = "app_ad_config (Remote Firebase)";
                } else {
                    String pm = rc.getString("postermaker");
                    if (pm != null && !pm.trim().isEmpty() && !pm.equals("{}")) {
                        config = pm;
                        selectedSource = "postermaker (Default/Local)";
                    } else {
                        config = rc.getString("app_ad_config");
                        selectedSource = "app_ad_config (Default/Local)";
                    }
                }
                finalJson = memoResolveUserSpecificJson(config, acquisitionType);
            }

            if (finalJson != null && !finalJson.trim().isEmpty() && !finalJson.equals(sLastLoggedConfigJson)) {
                sLastLoggedConfigJson = finalJson;
                android.util.Log.e("USER_TYPE_DEBUG", "=================================================");
                android.util.Log.e("USER_TYPE_DEBUG", ">>> [REMOTE CONFIG LOADED]");
                android.util.Log.e("USER_TYPE_DEBUG", ">>> USER TYPE     : " + acquisitionType.toUpperCase());
                android.util.Log.e("USER_TYPE_DEBUG", ">>> CONFIG SOURCE : " + selectedSource);
                android.util.Log.e("USER_TYPE_DEBUG", ">>> PAYLOAD LENGTH: " + finalJson.length());
                android.util.Log.e("USER_TYPE_DEBUG", ">>> FULL JSON PAYLOAD:");
                logLargeJson("USER_TYPE_DEBUG", finalJson);
                android.util.Log.e("USER_TYPE_DEBUG", "=================================================");
            }

            return finalJson;
        } catch (Exception e) {
            return "";
        }
    }

    public static boolean isBannerShimmerOnFail(Context context) {
        if (context == null) return true;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = getMasterConfigJson(rc);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("banner_show_shimmer_on_fail")) {
                        return root.optBoolean("banner_show_shimmer_on_fail", true);
                    }
                    if (root.has("banner_shimmer_on_fail")) {
                        return root.optBoolean("banner_shimmer_on_fail", true);
                    }
                    if (root.has("show_banner_shimmer_on_fail")) {
                        return root.optBoolean("show_banner_shimmer_on_fail", true);
                    }
                    if (root.has("banner_shimmer_load")) {
                        return root.optBoolean("banner_shimmer_load", true);
                    }
                    if (root.has("banner_show_shimmer")) {
                        return root.optBoolean("banner_show_shimmer", true);
                    }
                    if (root.has("banner_shimmer")) {
                        return root.optBoolean("banner_shimmer", true);
                    }
                    if (root.has("shimmer_load")) {
                        return root.optBoolean("shimmer_load", true);
                    }
                    if (root.has("show_shimmer")) {
                        return root.optBoolean("show_shimmer", true);
                    }
                    org.json.JSONObject bObj = root.optJSONObject("banner");
                    if (bObj == null) bObj = root.optJSONObject("banner_ad");
                    if (bObj != null) {
                        if (bObj.has("show_shimmer_on_fail")) {
                            return bObj.optBoolean("show_shimmer_on_fail", true);
                        }
                        if (bObj.has("shimmer_on_fail")) {
                            return bObj.optBoolean("shimmer_on_fail", true);
                        }
                        if (bObj.has("keep_loader_on_fail")) {
                            return bObj.optBoolean("keep_loader_on_fail", true);
                        }
                        if (bObj.has("shimmer_load")) {
                            return bObj.optBoolean("shimmer_load", true);
                        }
                        if (bObj.has("show_shimmer")) {
                            return bObj.optBoolean("show_shimmer", true);
                        }
                        if (bObj.has("shimmer")) {
                            return bObj.optBoolean("shimmer", true);
                        }
                    }
                }
                if (rc.getKeysByPrefix("").contains("banner_show_shimmer_on_fail")) {
                    return rc.getBoolean("banner_show_shimmer_on_fail");
                }
                if (rc.getKeysByPrefix("").contains("banner_shimmer_on_fail")) {
                    return rc.getBoolean("banner_shimmer_on_fail");
                }
                if (rc.getKeysByPrefix("").contains("banner_shimmer_load")) {
                    return rc.getBoolean("banner_shimmer_load");
                }
                if (rc.getKeysByPrefix("").contains("banner_show_shimmer")) {
                    return rc.getBoolean("banner_show_shimmer");
                }
                if (rc.getKeysByPrefix("").contains("banner_shimmer")) {
                    return rc.getBoolean("banner_shimmer");
                }
                if (rc.getKeysByPrefix("").contains("shimmer_load")) {
                    return rc.getBoolean("shimmer_load");
                }
                if (rc.getKeysByPrefix("").contains("show_shimmer")) {
                    return rc.getBoolean("show_shimmer");
                }
            }
        } catch (Exception ignored) {}
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        if (pref.prefs.contains("banner_show_shimmer_on_fail")) {
            return pref.getBoolean("banner_show_shimmer_on_fail", true);
        }
        if (pref.prefs.contains("banner_shimmer_load")) {
            return pref.getBoolean("banner_shimmer_load", true);
        }
        if (pref.prefs.contains("banner_show_shimmer")) {
            return pref.getBoolean("banner_show_shimmer", true);
        }
        if (pref.prefs.contains("banner_shimmer")) {
            return pref.getBoolean("banner_shimmer", true);
        }
        if (pref.prefs.contains("shimmer_load")) {
            return pref.getBoolean("shimmer_load", true);
        }
        return pref.getBoolean("banner_show_shimmer_on_fail", true);
    }

    public static boolean isProOpenPopupEnabled(Context context, boolean isTemplate) {
        if (context == null) return true;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                if (rc.getValue("pro_open_popup_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean("pro_open_popup_enabled");
                }
                if (rc.getValue("pro_preview_popup_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean("pro_preview_popup_enabled");
                }
                if (rc.getValue("preview_lock_dialog_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean("preview_lock_dialog_enabled");
                }
                if (rc.getValue("premium_preview_ad_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean("premium_preview_ad_enabled");
                }

                String specificKey = isTemplate ? "templates_open_popup_enabled" : "background_open_popup_enabled";
                if (rc.getValue(specificKey).getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean(specificKey);
                }

                org.json.JSONObject root = getMasterConfigRoot(rc, context);
                if (root != null) {
                    if (root.has("pro_open_popup_enabled")) {
                        return root.optBoolean("pro_open_popup_enabled", true);
                    }
                    if (root.has("pro_preview_popup_enabled")) {
                        return root.optBoolean("pro_preview_popup_enabled", true);
                    }
                    if (root.has("preview_lock_dialog_enabled")) {
                        return root.optBoolean("preview_lock_dialog_enabled", true);
                    }
                    if (root.has("premium_preview_ad_enabled")) {
                        return root.optBoolean("premium_preview_ad_enabled", true);
                    }
                    org.json.JSONObject pc = root.optJSONObject("premium_config");
                    if (isTemplate) {
                        org.json.JSONObject tObj = root.optJSONObject("templates_premium");
                        if (tObj == null && pc != null) tObj = pc.optJSONObject("templates");
                        if (tObj == null) tObj = root.optJSONObject("templates");
                        if (tObj != null) {
                            if (tObj.has("open_popup_enabled")) return tObj.optBoolean("open_popup_enabled", true);
                            if (tObj.has("preview_popup_enabled")) return tObj.optBoolean("preview_popup_enabled", true);
                        }
                    } else {
                        org.json.JSONObject bObj = root.optJSONObject("background_premium");
                        if (bObj == null && pc != null) bObj = pc.optJSONObject("background");
                        if (bObj == null && pc != null) bObj = pc.optJSONObject("backgrounds");
                        if (bObj == null) bObj = root.optJSONObject("background");
                        if (bObj == null) bObj = root.optJSONObject("backgrounds");
                        if (bObj != null) {
                            if (bObj.has("open_popup_enabled")) return bObj.optBoolean("open_popup_enabled", true);
                            if (bObj.has("preview_popup_enabled")) return bObj.optBoolean("preview_popup_enabled", true);
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        if (pref.prefs.contains("pro_open_popup_enabled")) {
            return pref.getBoolean("pro_open_popup_enabled", true);
        }
        if (pref.prefs.contains("pro_preview_popup_enabled")) {
            return pref.getBoolean("pro_preview_popup_enabled", true);
        }
        if (pref.prefs.contains("preview_lock_dialog_enabled")) {
            return pref.getBoolean("preview_lock_dialog_enabled", true);
        }
        if (pref.prefs.contains("premium_preview_ad_enabled")) {
            return pref.getBoolean("premium_preview_ad_enabled", true);
        }
        return pref.getBoolean(isTemplate ? "templates_open_popup_enabled" : "background_open_popup_enabled", true);
    }

    public static boolean isProPreviewPopupEnabled(Context context, boolean isTemplate) {
        return isProOpenPopupEnabled(context, isTemplate);
    }

    public static boolean isProEditPopupEnabled(Context context, boolean isTemplate) {
        if (context == null) return true;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                if (rc.getValue("pro_edit_popup_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean("pro_edit_popup_enabled");
                }
                String specificKey = isTemplate ? "templates_premium_ad_enabled" : "background_premium_ad_enabled";
                if (rc.getValue(specificKey).getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean(specificKey);
                }
                if (rc.getValue("premium_ad_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean("premium_ad_enabled");
                }

                String masterJson = getMasterConfigJson(rc, context);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("pro_edit_popup_enabled")) {
                        return root.optBoolean("pro_edit_popup_enabled", true);
                    }
                    org.json.JSONObject pc = root.optJSONObject("premium_config");
                    if (isTemplate) {
                        org.json.JSONObject tObj = root.optJSONObject("templates_premium");
                        if (tObj == null && pc != null) tObj = pc.optJSONObject("templates");
                        if (tObj == null) tObj = root.optJSONObject("templates");
                        if (tObj != null) {
                            if (tObj.has("edit_popup_enabled")) return tObj.optBoolean("edit_popup_enabled", true);
                            if (tObj.has("ad_enabled")) return tObj.optBoolean("ad_enabled", true);
                        }
                    } else {
                        org.json.JSONObject bObj = root.optJSONObject("background_premium");
                        if (bObj == null && pc != null) bObj = pc.optJSONObject("background");
                        if (bObj == null && pc != null) bObj = pc.optJSONObject("backgrounds");
                        if (bObj == null) bObj = root.optJSONObject("background");
                        if (bObj == null) bObj = root.optJSONObject("backgrounds");
                        if (bObj != null) {
                            if (bObj.has("edit_popup_enabled")) return bObj.optBoolean("edit_popup_enabled", true);
                            if (bObj.has("ad_enabled")) return bObj.optBoolean("ad_enabled", true);
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        if (pref.prefs.contains("pro_edit_popup_enabled")) {
            return pref.getBoolean("pro_edit_popup_enabled", true);
        }
        return pref.getBoolean(isTemplate ? "templates_premium_ad_enabled" : "background_premium_ad_enabled", true);
    }

        public static boolean isRatingDialogEnabled(Context context) {
        if (context == null) return true;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                if (rc.getValue("rating_dialog_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean("rating_dialog_enabled");
                }
                if (rc.getValue("show_rating_dialog").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean("show_rating_dialog");
                }
                if (rc.getValue("rating_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    return rc.getBoolean("rating_enabled");
                }

                String masterJson = getMasterConfigJson(rc, context);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("rating_dialog_enabled")) {
                        return root.optBoolean("rating_dialog_enabled", true);
                    }
                    if (root.has("show_rating_dialog")) {
                        return root.optBoolean("show_rating_dialog", true);
                    }
                    if (root.has("rating_enabled")) {
                        return root.optBoolean("rating_enabled", true);
                    }
                }
            }
        } catch (Exception e) {
            android.util.Log.e("RatingConfig", "Error reading rating switch: " + e.getMessage());
        }

        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        return pref.getBoolean("rating_dialog_enabled", true);
    }

    public static boolean isNativeShimmerOnFail(Context context) {
        if (context == null) return true;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = getMasterConfigJson(rc);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("native_show_shimmer_on_fail")) {
                        return root.optBoolean("native_show_shimmer_on_fail", true);
                    }
                    if (root.has("native_shimmer_on_fail")) {
                        return root.optBoolean("native_shimmer_on_fail", true);
                    }
                    if (root.has("show_native_shimmer_on_fail")) {
                        return root.optBoolean("show_native_shimmer_on_fail", true);
                    }
                    if (root.has("native_shimmer_load")) {
                        return root.optBoolean("native_shimmer_load", true);
                    }
                    if (root.has("native_show_shimmer")) {
                        return root.optBoolean("native_show_shimmer", true);
                    }
                    if (root.has("native_shimmer")) {
                        return root.optBoolean("native_shimmer", true);
                    }
                    org.json.JSONObject nObj = root.optJSONObject("native");
                    if (nObj == null) nObj = root.optJSONObject("native_ad");
                    if (nObj != null) {
                        if (nObj.has("show_shimmer_on_fail")) {
                            return nObj.optBoolean("show_shimmer_on_fail", true);
                        }
                        if (nObj.has("shimmer_on_fail")) {
                            return nObj.optBoolean("shimmer_on_fail", true);
                        }
                        if (nObj.has("keep_loader_on_fail")) {
                            return nObj.optBoolean("keep_loader_on_fail", true);
                        }
                        if (nObj.has("shimmer_load")) {
                            return nObj.optBoolean("shimmer_load", true);
                        }
                        if (nObj.has("show_shimmer")) {
                            return nObj.optBoolean("show_shimmer", true);
                        }
                        if (nObj.has("shimmer")) {
                            return nObj.optBoolean("shimmer", true);
                        }
                    }
                }
                if (rc.getKeysByPrefix("").contains("native_show_shimmer_on_fail")) {
                    return rc.getBoolean("native_show_shimmer_on_fail");
                }
                if (rc.getKeysByPrefix("").contains("native_shimmer_on_fail")) {
                    return rc.getBoolean("native_shimmer_on_fail");
                }
                if (rc.getKeysByPrefix("").contains("native_shimmer_load")) {
                    return rc.getBoolean("native_shimmer_load");
                }
                if (rc.getKeysByPrefix("").contains("native_show_shimmer")) {
                    return rc.getBoolean("native_show_shimmer");
                }
                if (rc.getKeysByPrefix("").contains("native_shimmer")) {
                    return rc.getBoolean("native_shimmer");
                }
            }
        } catch (Exception ignored) {}
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        if (pref.prefs.contains("native_show_shimmer_on_fail")) {
            return pref.getBoolean("native_show_shimmer_on_fail", true);
        }
        if (pref.prefs.contains("native_shimmer_load")) {
            return pref.getBoolean("native_shimmer_load", true);
        }
        if (pref.prefs.contains("native_show_shimmer")) {
            return pref.getBoolean("native_show_shimmer", true);
        }
        if (pref.prefs.contains("native_shimmer")) {
            return pref.getBoolean("native_shimmer", true);
        }
        return pref.getBoolean("native_show_shimmer_on_fail", true);
    }

    public static boolean isAdBlockerDetectionEnabled(Context context) {
        return com.festival.flyer.postermaker.utils.MailER_AdBlockerDetector.isDetectionEnabled(context);
    }

    public static boolean isDialogShimmerOnFail(Context context) {
        if (context == null) return false;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = getMasterConfigJson(rc);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("dialog_show_shimmer_on_fail")) {
                        return root.optBoolean("dialog_show_shimmer_on_fail", false);
                    }
                    if (root.has("dialog_native_show_shimmer_on_fail")) {
                        return root.optBoolean("dialog_native_show_shimmer_on_fail", false);
                    }
                    if (root.has("dialog_shimmer_on_fail")) {
                        return root.optBoolean("dialog_shimmer_on_fail", false);
                    }
                    if (root.has("popup_show_shimmer_on_fail")) {
                        return root.optBoolean("popup_show_shimmer_on_fail", false);
                    }
                }
                if (rc.getKeysByPrefix("").contains("dialog_show_shimmer_on_fail")) {
                    return rc.getBoolean("dialog_show_shimmer_on_fail");
                }
                if (rc.getKeysByPrefix("").contains("dialog_native_show_shimmer_on_fail")) {
                    return rc.getBoolean("dialog_native_show_shimmer_on_fail");
                }
            }
        } catch (Exception ignored) {}
        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        if (pref.prefs.contains("dialog_show_shimmer_on_fail")) {
            return pref.getBoolean("dialog_show_shimmer_on_fail", false);
        }
        if (pref.prefs.contains("dialog_native_show_shimmer_on_fail")) {
            return pref.getBoolean("dialog_native_show_shimmer_on_fail", false);
        }
        return false;
    }

    public static String getSafeAdUnitId(String requestedId, String type) {
        if (com.festival.flyer.postermaker.BuildConfig.DEBUG) {
            if (type != null) {
                String t = type.toLowerCase();
                if (t.contains("appopen")) return "ca-app-pub-3940256099942544/9257395921";
                if (t.contains("inter")) return "ca-app-pub-3940256099942544/1033173712";
                if (t.contains("reward") || t.contains("video") || t.contains("_rw_") || t.contains("rw_id")) return "ca-app-pub-3940256099942544/5224354917";
                if (t.contains("native")) return "ca-app-pub-3940256099942544/2247696110";
                if (t.contains("banner") || t.contains("collapsible")) return "ca-app-pub-3940256099942544/6300978111";
            }
            return "ca-app-pub-3940256099942544/1033173712";
        }
        return (requestedId != null) ? requestedId.trim() : "";
    }

    public MailER_PreferenceClass(Context context) {
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
    }

    public boolean isFirstTimeLaunch() {
        return prefs.getBoolean(IS_FIRST_TIME_LAUNCH, true);
    }

    public void setFirstTimeLaunch(boolean isFirstTime) {
        prefs.edit().putBoolean(IS_FIRST_TIME_LAUNCH, isFirstTime).apply();
    }

    public void setRateSubmited(String type, Boolean value) {
        prefs.edit().putBoolean(type, value).apply();
    }

    public Boolean getRateSubmited(String type) {
        if (prefs != null) {
            return prefs.getBoolean(type, false);
        }
        return false;
    }

    public boolean contains(String key) {
        if (prefs != null) {
            return prefs.contains(key);
        }
        return false;
    }

    public void setBoolean(String key, boolean value) {
        if (prefs != null) {
            prefs.edit().putBoolean(key, value).apply();
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        if (prefs != null) {
            return prefs.getBoolean(key, defaultValue);
        }
        return defaultValue;
    }

    public void setDataType(String type, String value) {
        prefs.edit().putString(type, value).apply();
    }

    public String getDataType(String type) {
        return prefs.getString(type, "");
    }

    public String getDataType(String type, String defaultValue) {
        return prefs.getString(type, defaultValue);
    }

    public void setAdsId(String type, String value) {
        prefs.edit().putString(type, value).apply();
    }

    /**
     * Mark that Firebase ad data has been loaded at least once.
     * After this, fallback IDs will never be used â€” Firebase is in full control.
     */
    public void setFirebaseAdsLoaded() {
        prefs.edit().putBoolean("firebase_ads_loaded", true).apply();
    }

    public boolean isFirebaseAdsLoaded() {
        return prefs.getBoolean("firebase_ads_loaded", false);
    }

    /**
     * Get Ad ID with smart fallback:
     * - If Firebase has loaded â†’ return Firebase value (even if empty = ad disabled)
     * - If Firebase has NEVER loaded â†’ return fallback ID (so ads still work on first launch / no internet)
     */
    public String getAdsId(String type) {
        if (type == null) return "";
        // Force Test Ads in Debug Mode
        if (com.festival.flyer.postermaker.BuildConfig.DEBUG) {
            String t = type.toLowerCase();
            if (t.contains("appopen")) return "ca-app-pub-3940256099942544/9257395921";
            if (t.contains("inter")) return "ca-app-pub-3940256099942544/1033173712";
            if (t.contains("reward") || t.contains("video") || t.contains("_rw_") || t.contains("rw_id")) return "ca-app-pub-3940256099942544/5224354917";
            if (t.contains("native")) return "ca-app-pub-3940256099942544/2247696110";
            if (t.contains("banner") || t.contains("collapsible")) return "ca-app-pub-3940256099942544/6300978111";
            return "ca-app-pub-3940256099942544/1033173712";
        }

        if (prefs != null) {
            String firebaseId = prefs.getString(type, "");
            if (firebaseId != null && !firebaseId.trim().isEmpty()) {
                return firebaseId.trim();
            }
            // If Firebase ID is empty or missing, ALWAYS fall back to verified AdMob ID!
            String fallback = FALLBACK_AD_IDS.get(type);
            if (fallback != null && !fallback.trim().isEmpty()) {
                android.util.Log.d("[ADS_LOG]", "⚡ Using FALLBACK Ad ID for: " + type + " -> " + fallback);
                return fallback.trim();
            }
            // General format matching if specific key variant not in map
            String lower = type.toLowerCase();
            if (lower.contains("appopen")) {
                String fb = FALLBACK_AD_IDS.get("AppOpenID");
                if (fb != null) return fb;
            }
            if (lower.contains("inter")) {
                String fb = FALLBACK_AD_IDS.get("InterstitalAdunitID");
                if (fb != null) return fb;
            }
            if (lower.contains("reward") || lower.contains("video") || lower.contains("rw_")) {
                String fb = FALLBACK_AD_IDS.get("RewardVideoUnitID");
                if (fb != null) return fb;
            }
            if (lower.contains("native")) {
                String fb = FALLBACK_AD_IDS.get("NativeUnitID");
                if (fb != null) return fb;
            }
            if (lower.contains("banner")) {
                String fb = FALLBACK_AD_IDS.get("BannerAdunitID");
                if (fb != null) return fb;
            }
            return "";
        }
        return "";
    }

    public void setAdsStatus(String type, int value) {
        prefs.edit().putInt(type, value).apply();
    }

    public int getAdsStatus(String type) {
        return prefs.getInt(type, 1);
    }

    public void setInt(String type, int value) {
        prefs.edit().putInt(type, value).apply();
    }

    public int getInt(String type) {
        return prefs.getInt(type, 0);
    }

    public int getInt(String type, int def) {
        return prefs.getInt(type, def);
    }

    public void setLong(String type, long value) {
        if (prefs != null) {
            prefs.edit().putLong(type, value).apply();
        }
    }

    public long getLong(String type, long def) {
        if (prefs != null) {
            return prefs.getLong(type, def);
        }
        return def;
    }

    public void setFirstDate(String firstDate) {
        prefs.edit().putString("firstDate", firstDate).apply();
    }

    public String getFirstDate() {
        return prefs.getString("firstDate", null);
    }

    public void setDecryptionType(int type) {
        prefs.edit().putInt("decryptionType", type).apply();
    }

    public int getDecryptionType() {
        return prefs.getInt("decryptionType", 0);
    }

    public void setAcquisitionType(String type) {
        if (prefs != null) {
            prefs.edit().putString("acquisition_type", type)
                    .putString("user_type", type).apply();
        }
    }

    public String getAcquisitionType() {
        if (prefs != null) {
            String at = prefs.getString("acquisition_type", "");
            if (!at.isEmpty()) return at;
            return prefs.getString("user_type", "unknown");
        }
        return "unknown";
    }

    public void setAttributionResolved(boolean resolved) {
        if (prefs != null) {
            prefs.edit().putBoolean("is_attribution_resolved", resolved).apply();
        }
    }

    public boolean isAttributionResolved() {
        if (prefs != null) {
            return prefs.getBoolean("is_attribution_resolved", false);
        }
        return false;
    }

    public void setAttributionRawReferrer(String referrer) {
        if (prefs != null) {
            prefs.edit().putString("attribution_raw_referrer", referrer).apply();
        }
    }

    public String getAttributionRawReferrer() {
        if (prefs != null) {
            return prefs.getString("attribution_raw_referrer", "");
        }
        return "";
    }

    public static final long UNLOCK_DURATION_MS = 24 * 60 * 60 * 1000L; // Default 24 Hours duration

    public static long getUnlockDurationMs(Context context, boolean isTemplate) {
        if (context == null) return UNLOCK_DURATION_MS;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String specMinKey = isTemplate ? "templates_unlocked_duration_minutes" : "background_unlocked_duration_minutes";
                if (rc.getValue(specMinKey).getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    double mins = rc.getDouble(specMinKey);
                    if (mins < 0) return -1;
                    return (long) (mins * 60 * 1000L);
                }
                if (rc.getValue("unlocked_duration_minutes").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    double mins = rc.getDouble("unlocked_duration_minutes");
                    if (mins < 0) return -1;
                    return (long) (mins * 60 * 1000L);
                }

                String specificKey = isTemplate ? "templates_unlocked_duration_hours" : "background_unlocked_duration_hours";
                if (rc.getValue(specificKey).getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    double hours = rc.getDouble(specificKey);
                    if (hours < 0) return -1;
                    return (long) (hours * 60 * 60 * 1000L);
                }
                if (rc.getValue("unlocked_duration_hours").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    double hours = rc.getDouble("unlocked_duration_hours");
                    if (hours < 0) return -1;
                    return (long) (hours * 60 * 60 * 1000L);
                }

                org.json.JSONObject root = getMasterConfigRoot(rc, context);
                if (root != null) {
                    org.json.JSONObject pObj = root.optJSONObject("premium_config");
                    org.json.JSONObject obj = null;
                    if (pObj != null) {
                        obj = pObj.optJSONObject(isTemplate ? "templates" : "background");
                        if (obj == null && !isTemplate) obj = pObj.optJSONObject("backgrounds");
                    }
                    if (obj == null) obj = root.optJSONObject(isTemplate ? "templates_premium" : "background_premium");
                    if (obj == null) obj = root.optJSONObject(isTemplate ? "templates" : "background");
                    if (obj == null && !isTemplate) obj = root.optJSONObject("backgrounds");

                    if (obj != null && obj.has("unlocked_duration_minutes")) {
                        double mins = obj.optDouble("unlocked_duration_minutes", -999);
                        if (mins < 0) return -1;
                        return (long) (mins * 60 * 1000L);
                    }
                    if (pObj != null && pObj.has("unlocked_duration_minutes")) {
                        double mins = pObj.optDouble("unlocked_duration_minutes", -999);
                        if (mins < 0) return -1;
                        return (long) (mins * 60 * 1000L);
                    }
                    if (root.has("unlocked_duration_minutes")) {
                        double mins = root.optDouble("unlocked_duration_minutes", -999);
                        if (mins < 0) return -1;
                        return (long) (mins * 60 * 1000L);
                    }

                    if (obj != null && obj.has("unlocked_duration_hours")) {
                        double hours = obj.optDouble("unlocked_duration_hours", 24);
                        if (hours < 0) return -1;
                        return (long) (hours * 60 * 60 * 1000L);
                    }
                    if (pObj != null && pObj.has("unlocked_duration_hours")) {
                        double hours = pObj.optDouble("unlocked_duration_hours", 24);
                        if (hours < 0) return -1;
                        return (long) (hours * 60 * 60 * 1000L);
                    }
                    if (root.has("unlocked_duration_hours")) {
                        double hours = root.optDouble("unlocked_duration_hours", 24);
                        if (hours < 0) return -1;
                        return (long) (hours * 60 * 60 * 1000L);
                    }
                }
            }
        } catch (Exception ignored) {}

        MailER_PreferenceClass pref = new MailER_PreferenceClass(context);
        int minsPref = pref.getInt(isTemplate ? "templates_unlocked_duration_minutes" : "background_unlocked_duration_minutes",
                      pref.getInt("unlocked_duration_minutes", -999));
        if (minsPref != -999) {
            if (minsPref < 0) return -1;
            return minsPref * 60 * 1000L;
        }

        long hours = pref.getInt(isTemplate ? "templates_unlocked_duration_hours" : "background_unlocked_duration_hours",
                     pref.getInt("unlocked_duration_hours", 24));
        if (hours < 0) return -1;
        return hours * 60 * 60 * 1000L;
    }

    public static void addUnlockedPoster(Context context, int postId) {
        if (context == null || postId == 0) return;
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
            long now = System.currentTimeMillis();
            sp.edit().putLong("poster_unlock_time_" + postId, now).apply();
        } catch (Exception ignored) {}
    }

    public static boolean isPosterUnlocked(Context context, int postId) {
        if (context == null || postId == 0) return false;
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
            long unlockTime = sp.getLong("poster_unlock_time_" + postId, 0);
            if (unlockTime > 0) {
                long durationMs = getUnlockDurationMs(context, true);
                if (durationMs < 0) return true; // Permanent unlock (-1)
                if (System.currentTimeMillis() - unlockTime < durationMs) {
                    return true;
                } else {
                    sp.edit().remove("poster_unlock_time_" + postId).apply();
                }
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void addUnlockedEditPoster(Context context, int postId) {
        if (context == null || postId == 0) return;
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
            long now = System.currentTimeMillis();
            sp.edit().putLong("poster_edit_unlock_time_" + postId, now).apply();
        } catch (Exception ignored) {}
    }

    public static boolean isPosterEditUnlocked(Context context, int postId) {
        if (context == null || postId == 0) return false;
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
            long unlockTime = sp.getLong("poster_edit_unlock_time_" + postId, 0);
            if (unlockTime > 0) {
                long durationMs = getUnlockDurationMs(context, true);
                if (durationMs < 0) return true; // Permanent unlock (-1)
                if (System.currentTimeMillis() - unlockTime < durationMs) {
                    return true;
                } else {
                    sp.edit().remove("poster_edit_unlock_time_" + postId).apply();
                }
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void addUnlockedBackground(Context context, String path) {
        if (context == null || path == null || path.trim().isEmpty()) return;
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
            long now = System.currentTimeMillis();
            sp.edit().putLong("bg_unlock_time_" + path.trim(), now).apply();
        } catch (Exception ignored) {}
    }

    public static boolean isBackgroundUnlocked(Context context, String path) {
        if (context == null || path == null || path.trim().isEmpty()) return false;
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
            long unlockTime = sp.getLong("bg_unlock_time_" + path.trim(), 0);
            if (unlockTime > 0) {
                long durationMs = getUnlockDurationMs(context, false);
                if (durationMs < 0) return true; // Permanent unlock (-1)
                if (System.currentTimeMillis() - unlockTime < durationMs) {
                    return true;
                } else {
                    sp.edit().remove("bg_unlock_time_" + path.trim()).apply();
                }
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void addUnlockedEditBackground(Context context, String path) {
        if (context == null || path == null || path.trim().isEmpty()) return;
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
            long now = System.currentTimeMillis();
            sp.edit().putLong("bg_edit_unlock_time_" + path.trim(), now).apply();
        } catch (Exception ignored) {}
    }

    public static boolean isBackgroundEditUnlocked(Context context, String path) {
        if (context == null || path == null || path.trim().isEmpty()) return false;
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
            long unlockTime = sp.getLong("bg_edit_unlock_time_" + path.trim(), 0);
            if (unlockTime > 0) {
                long durationMs = getUnlockDurationMs(context, false);
                if (durationMs < 0) return true; // Permanent unlock (-1)
                if (System.currentTimeMillis() - unlockTime < durationMs) {
                    return true;
                } else {
                    sp.edit().remove("bg_edit_unlock_time_" + path.trim()).apply();
                }
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }
}

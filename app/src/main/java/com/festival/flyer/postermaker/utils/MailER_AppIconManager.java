package com.festival.flyer.postermaker.utils;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.util.Log;

import org.json.JSONObject;

import java.util.Locale;

/**
 * Dynamically switches the launcher icon via AndroidManifest activity-aliases
 * driven by Firebase Remote Config (`festival_theme.app_icon` or `app_icon`).
 * Switches safely only when the app moves to background to avoid interrupting the user.
 */
public class MailER_AppIconManager {

    private static final String TAG = "AppIconManager";
    private static final String PREF_NAME = "app_icon_prefs";
    private static final String KEY_TARGET_ICON = "target_icon";
    private static final String KEY_ACTIVE_ICON = "active_icon";
    private static final String KEY_CACHED_MASTER_JSON = "cached_master_json";
    private static final String KEY_CACHED_SCHEDULE_JSON = "cached_schedule_json";

    public static final String ICON_DEFAULT = "default";
    public static final String ICON_CHRISTMAS = "christmas";
    public static final String ICON_NEW_YEAR = "new_year";
    public static final String ICON_VALENTINE = "valentine";

    public static void syncFromMasterJson(Context context, String masterJson) {
        if (context == null || masterJson == null || masterJson.trim().isEmpty()) return;
        try {
            Context appCtx = context.getApplicationContext();
            SharedPreferences sp = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String trimmed = masterJson.trim();
            if (!"{}".equals(trimmed)) {
                sp.edit().putString(KEY_CACHED_MASTER_JSON, trimmed).apply();
            } else {
                String cached = sp.getString(KEY_CACHED_MASTER_JSON, "");
                if (!cached.isEmpty()) {
                    trimmed = cached;
                }
            }

            JSONObject root = new JSONObject(trimmed);
            // If standalone Remote Config `festival_schedule` was fetched, cache it for offline 12h job checks;
            // otherwise inject cached standalone schedule into root if root lacks one.
            try {
                com.google.firebase.remoteconfig.FirebaseRemoteConfig frc =
                        com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
                boolean hasSchedKey = frc.getKeysByPrefix("festival_schedule").contains("festival_schedule");
                String rcSched = hasSchedKey ? frc.getString("festival_schedule") : "";
                if (rcSched != null && !rcSched.trim().isEmpty()) {
                    sp.edit().putString(KEY_CACHED_SCHEDULE_JSON, rcSched.trim()).apply();
                } else if (frc.getInfo().getFetchTimeMillis() > 0) {
                    // Config was fetched and has no festival_schedule: it was removed on purpose. Forget the old
                    // copy so an outdated schedule cannot keep switching the launcher icon.
                    sp.edit().remove(KEY_CACHED_SCHEDULE_JSON).apply();
                } else if (!root.has("festival_schedule")) {
                    String cachedSched = sp.getString(KEY_CACHED_SCHEDULE_JSON, "");
                    if (!cachedSched.isEmpty()) {
                        root.put("festival_schedule", new JSONObject(cachedSched));
                    }
                }
            } catch (Exception ignored) {
                if (!root.has("festival_schedule")) {
                    String cachedSched = sp.getString(KEY_CACHED_SCHEDULE_JSON, "");
                    if (!cachedSched.isEmpty()) {
                        root.put("festival_schedule", new JSONObject(cachedSched));
                    }
                }
            }

            String rawIcon = "";

            JSONObject scheduled = MailER_FestivalThemeHelper.resolveScheduledFestival(root);
            if (scheduled != null) {
                if (!scheduled.optBoolean("enabled", false)) {
                    rawIcon = ICON_DEFAULT;
                } else if (scheduled.has("app_icon")) {
                    rawIcon = scheduled.optString("app_icon", "");
                } else {
                    String resolvedKey = scheduled.optString("resolved_key", ICON_DEFAULT);
                    rawIcon = ICON_VALENTINE.equals(resolvedKey) ? ICON_DEFAULT : resolvedKey;
                }
            } else if (root.has("festival_theme")) {
                JSONObject ft = root.optJSONObject("festival_theme");
                if (ft != null) {
                    boolean ftEnabled = ft.optBoolean("enabled", true);
                    if (!ftEnabled) {
                        rawIcon = ICON_DEFAULT;
                    } else if (ft.has("app_icon")) {
                        rawIcon = ft.optString("app_icon", "");
                    }
                }
            }
            if (scheduled == null && rawIcon.trim().isEmpty() && root.has("app_icon")) {
                rawIcon = root.optString("app_icon", "");
            }

            String normalized = normalizeIconKey(rawIcon);
            context.getApplicationContext()
                    .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_TARGET_ICON, normalized)
                    .apply();
            Log.d(TAG, "Synced target app icon from Remote Config: " + normalized);
        } catch (Exception ignored) {}
    }

    public static void applyPendingIconOnBackground(Context context) {
        if (context == null) return;
        Context appCtx = context.getApplicationContext();
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc =
                    com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, appCtx);
            String effectiveJson = (masterJson != null && !masterJson.trim().isEmpty()) ? masterJson : "{}";
            syncFromMasterJson(appCtx, effectiveJson);
            MailER_FestivalThemeHelper.syncFromMasterJson(appCtx, effectiveJson);
        } catch (Exception ignored) {}
        SharedPreferences sp = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String target = sp.getString(KEY_TARGET_ICON, ICON_DEFAULT);
        String active = sp.getString(KEY_ACTIVE_ICON, "");

        if (target.equals(active)) {
            return;
        }

        String targetAlias = aliasClassForKey(target);
        String[] allAliases = new String[]{
                aliasClassForKey(ICON_DEFAULT),
                aliasClassForKey(ICON_CHRISTMAS),
                aliasClassForKey(ICON_NEW_YEAR)
        };

        PackageManager pm = appCtx.getPackageManager();
        String pkg = appCtx.getPackageName();
        try {
            // Enable target alias first so launcher icon is never missing
            pm.setComponentEnabledSetting(
                    new ComponentName(pkg, targetAlias),
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
            );
            for (String alias : allAliases) {
                if (!alias.equals(targetAlias)) {
                    pm.setComponentEnabledSetting(
                            new ComponentName(pkg, alias),
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                    );
                }
            }
            sp.edit().putString(KEY_ACTIVE_ICON, target).apply();
            Log.d(TAG, "Switched launcher icon to: " + target + " (" + targetAlias + ")");
        } catch (Exception e) {
            Log.e(TAG, "Failed to switch launcher icon: " + e.getMessage());
        }
    }

    private static String normalizeIconKey(String raw) {
        if (raw == null) return ICON_DEFAULT;
        String k = raw.trim().toLowerCase(Locale.US);
        if (k.contains("christmas") || k.contains("xmas")) return ICON_CHRISTMAS;
        if (k.contains("new_year") || k.contains("newyear")) return ICON_NEW_YEAR;
        return ICON_DEFAULT;
    }

    private static String aliasClassForKey(String key) {
        if (ICON_CHRISTMAS.equals(key)) return "com.festival.flyer.postermaker.LauncherChristmas";
        if (ICON_NEW_YEAR.equals(key)) return "com.festival.flyer.postermaker.LauncherNewYear";
        if (ICON_VALENTINE.equals(key)) return "com.festival.flyer.postermaker.LauncherValentine";
        return "com.festival.flyer.postermaker.LauncherDefault";
    }
}

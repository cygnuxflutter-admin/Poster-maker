package com.festival.flyer.postermaker.adManager;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.util.Log;

import com.festival.flyer.postermaker.MyApplication;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Full-screen ad pacing: gap between App Open and Interstitial, App Open background time and caps, load back-off.
 * Every value is read from the ACTIVE Paid/Organic master JSON on use, so a segment change applies at once.
 */
public final class MailER_AdPacing {

    static final long HOUR_MS = 3_600_000L;
    static final long DAY_MS = 24 * HOUR_MS;
    static final long BACKOFF_MAX_MS = 600_000L;
    private static final int DEFAULT_FULL_SCREEN_GAP_SECONDS = 60;

    private static final String PREFS = "ad_rules";
    private static final String KEY_APP_OPEN_SHOWS = "app_open_shows";
    private static final String[] APP_OPEN_SECTIONS =
            {"foreground_app_open", "background_app_open", "app_resume_ad", "app_open_resume", "app_resume"};
    private static final String[] INTERSTITIAL_SECTIONS = {"interstitial_ad", "interstitial"};
    private static final String[] ROOT_KEYS = {"ad_click_protection", "full_screen_min_gap_seconds",
            "min_background_seconds", "app_open_hourly_limit", "app_open_daily_limit", "back_press_interstitial"};

    // elapsedRealtime (not affected by clock changes) of the last show/close in this process; 0 = none yet.
    private static volatile long lastAppOpenAt = 0L;
    private static volatile long lastInterstitialAt = 0L;

    private static String cachedRulesSource = null;
    private static JSONObject cachedRules = null;

    private MailER_AdPacing() {}

    // ---------------------------------------------------------------- active config

    /** Master JSON of the user's current segment, or the rules Splash last cached for that same segment. */
    static synchronized JSONObject activeConfig(Context context) {
        try {
            JSONObject root = MailER_PreferenceClass.getMasterConfigRoot(FirebaseRemoteConfig.getInstance(), context);
            if (root != null) return root;
        } catch (Exception ignored) {}
        try {
            String json = prefs(context).getString(cacheKey(context), "");
            if (json.isEmpty()) return null;
            if (!json.equals(cachedRulesSource)) {
                cachedRules = new JSONObject(json);
                cachedRulesSource = json;
            }
            return cachedRules;
        } catch (Exception e) {
            return null;
        }
    }

    /** Called by Splash after parsing the master JSON. Stored per segment, so Paid and Organic rules never mix. */
    public static void cacheRules(Context context, JSONObject root) {
        if (context == null || root == null) return;
        try {
            JSONObject rules = new JSONObject();
            for (String[] keys : new String[][]{ROOT_KEYS, APP_OPEN_SECTIONS, INTERSTITIAL_SECTIONS}) {
                for (String key : keys) {
                    if (root.has(key)) rules.put(key, root.get(key));
                }
            }
            prefs(context).edit().putString(cacheKey(context), rules.toString()).apply();
        } catch (Exception e) {
            Log.w("[ADS_LOG]", "Ad rules not cached: " + e.getMessage());
        }
    }

    /** "paid" or "organic" ("unknown" users are treated as organic everywhere in the app). */
    static String userType(Context context) {
        return "paid".equalsIgnoreCase(new MailER_PreferenceClass(context).getAcquisitionType()) ? "paid" : "organic";
    }

    private static String cacheKey(Context context) {
        return "rules_" + userType(context);
    }

    static SharedPreferences prefs(Context context) {
        Context c = context != null ? context : MyApplication.context;
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---------------------------------------------------------------- config values (pure)

    private static JSONObject section(JSONObject root, String[] names) {
        if (root == null) return null;
        for (String n : names) {
            JSONObject o = root.optJSONObject(n);
            if (o != null) return o;
        }
        return null;
    }

    /** First object that has the key wins; negative values count as 0 (off / unlimited). */
    private static int intFrom(String key, int def, JSONObject... places) {
        for (JSONObject o : places) {
            if (o != null && o.has(key)) return Math.max(0, o.optInt(key, def));
        }
        return def;
    }

    static int gapSeconds(JSONObject root, boolean forAppOpen) {
        JSONObject appOpen = section(root, APP_OPEN_SECTIONS);
        JSONObject inter = section(root, INTERSTITIAL_SECTIONS);
        return intFrom("full_screen_min_gap_seconds", DEFAULT_FULL_SCREEN_GAP_SECONDS,
                forAppOpen ? appOpen : inter, root, forAppOpen ? inter : appOpen);
    }

    static int minBackgroundSeconds(JSONObject root) {
        return intFrom("min_background_seconds", 0, section(root, APP_OPEN_SECTIONS), root);
    }

    static int appOpenHourlyLimit(JSONObject root) {
        return intFrom("app_open_hourly_limit", 0, section(root, APP_OPEN_SECTIONS), root);
    }

    static int appOpenDailyLimit(JSONObject root) {
        return intFrom("app_open_daily_limit", 0, section(root, APP_OPEN_SECTIONS), root);
    }

    static boolean backPressInterstitial(JSONObject root) {
        JSONObject inter = section(root, INTERSTITIAL_SECTIONS);
        if (inter != null && inter.has("back_press_interstitial")) return inter.optBoolean("back_press_interstitial", false);
        return root != null && root.optBoolean("back_press_interstitial", false);
    }

    // ---------------------------------------------------------------- calculations (pure)

    /** Milliseconds still to wait; 0 when the gap is off, nothing was shown yet, or it has passed. */
    static long remainingMs(long now, long lastAt, long seconds) {
        if (seconds <= 0 || lastAt <= 0) return 0;
        return Math.max(0, lastAt + seconds * 1000L - now);
    }

    /** base, 2x, 4x, 8x ... limited to 10 minutes. 0 when there was no failure. */
    static long backoffMs(long baseMs, int consecutiveFailures) {
        if (consecutiveFailures <= 0) return 0;
        return Math.min(BACKOFF_MAX_MS, baseMs << Math.min(consecutiveFailures - 1, 10));
    }

    static boolean limitReached(int count, int limit) {
        return limit > 0 && count >= limit;
    }

    /** Parses "t1,t2,..." and keeps only the last 24 hours (bad entries and future times are dropped). */
    static List<Long> recentTimes(String stored, long now) {
        List<Long> times = new ArrayList<>();
        if (stored == null || stored.isEmpty()) return times;
        for (String s : stored.split(",")) {
            try {
                long t = Long.parseLong(s.trim());
                if (t <= now && now - t < DAY_MS) times.add(t);
            } catch (NumberFormatException ignored) {}
        }
        return times;
    }

    static String joinTimes(List<Long> times) {
        StringBuilder sb = new StringBuilder();
        for (Long t : times) {
            if (sb.length() > 0) sb.append(',');
            sb.append(t);
        }
        return sb.toString();
    }

    static int countWithin(List<Long> times, long now, long windowMs) {
        int n = 0;
        for (Long t : times) {
            if (now - t < windowMs) n++;
        }
        return n;
    }

    /** Rolling 1-hour and rolling 24-hour limits; 0 = unlimited. */
    static boolean capReached(List<Long> shows, long now, int hourly, int daily) {
        return limitReached(countWithin(shows, now, HOUR_MS), hourly) || limitReached(countWithin(shows, now, DAY_MS), daily);
    }

    /** Full-screen gap before a Foreground App Open, measured from the last Interstitial. A gap of 0 turns it off. */
    static long appOpenGapSeconds(int gapSeconds, long appOpenCooldownSeconds) {
        return gapSeconds <= 0 ? 0 : Math.max(gapSeconds, appOpenCooldownSeconds);
    }

    // ---------------------------------------------------------------- used by the ad managers

    static void markAppOpen() {
        lastAppOpenAt = SystemClock.elapsedRealtime();
    }

    static void markInterstitial() {
        lastInterstitialAt = SystemClock.elapsedRealtime();
    }

    /** Wait still needed before an Interstitial because an App Open ad was just on screen. */
    static long interstitialGapRemainingMs(Context context) {
        return remainingMs(SystemClock.elapsedRealtime(), lastAppOpenAt, gapSeconds(activeConfig(context), false));
    }

    /** Wait still needed before a Foreground App Open because an Interstitial was just on screen. */
    static long appOpenGapRemainingMs(Context context, long appOpenCooldownSeconds) {
        return remainingMs(SystemClock.elapsedRealtime(), lastInterstitialAt,
                appOpenGapSeconds(gapSeconds(activeConfig(context), true), appOpenCooldownSeconds));
    }

    static boolean isAppOpenCapReached(Context context) {
        JSONObject root = activeConfig(context);
        long now = System.currentTimeMillis();
        return capReached(recentTimes(prefs(context).getString(KEY_APP_OPEN_SHOWS, ""), now), now,
                appOpenHourlyLimit(root), appOpenDailyLimit(root));
    }

    static void recordForegroundAppOpenShown(Context context) {
        long now = System.currentTimeMillis();
        List<Long> shows = recentTimes(prefs(context).getString(KEY_APP_OPEN_SHOWS, ""), now);
        shows.add(now);
        prefs(context).edit().putString(KEY_APP_OPEN_SHOWS, joinTimes(shows)).apply();
    }
}

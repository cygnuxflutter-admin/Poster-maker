package com.festival.flyer.postermaker.adManager;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.festival.flyer.postermaker.MyApplication;
import com.festival.flyer.postermaker.utils.MailER_AnalyticsManager;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Stops ads for a user who clicks them too often (invalid-traffic protection).
 * Click history is per device; limits always come from the user's active Paid/Organic Remote Config
 * ("ad_click_protection"). Without that object, or with enabled=false, nothing is ever blocked.
 */
public final class MailER_AdClickProtectionManager {

    private static final String TAG = "[ADS_LOG]";
    private static final String GLOBAL = "global";

    private static JSONObject policySource = null;
    private static Policy policy = new Policy();

    private MailER_AdClickProtectionManager() {}

    /** Call only from a real AdMob onAdClicked(). */
    public static synchronized void recordAdClick(Context context, String format) {
        Context c = context != null ? context.getApplicationContext() : MyApplication.context;
        if (c == null) return;
        try {
            Policy p = activePolicy(c);
            Trigger t = new Tracker(store(c)).record(format, System.currentTimeMillis(), p);
            if (t == null) return;
            Log.w(TAG, "🛡️ Ad click protection: " + t.scope + " block (" + format + "), clicks hour=" + t.clicksHour + " day=" + t.clicksDay);
            MailER_AnalyticsManager.getInstance().trackAdClickProtection(c, t.scope, format, t.clicksHour, t.clicksDay,
                    p.blockMs / (double) MailER_AdPacing.HOUR_MS, MailER_AdPacing.userType(c));
        } catch (Exception e) {
            Log.e(TAG, "recordAdClick error: " + e.getMessage());
        }
    }

    /** True while this format must be neither requested nor shown. */
    public static synchronized boolean isFormatBlocked(Context context, String format) {
        Context c = context != null ? context.getApplicationContext() : MyApplication.context;
        if (c == null) return false;
        try {
            Policy p = activePolicy(c);
            return p.enabled && new Tracker(store(c)).isBlocked(format, System.currentTimeMillis(), p);
        } catch (Exception e) {
            Log.e(TAG, "isFormatBlocked error: " + e.getMessage());
            return false;
        }
    }

    private static Policy activePolicy(Context context) {
        JSONObject root = MailER_AdPacing.activeConfig(context);
        if (root != policySource) { // new config or new Paid/Organic segment
            policy = Policy.from(root);
            policySource = root;
        }
        return policy;
    }

    private static Store store(Context context) {
        final SharedPreferences sp = MailER_AdPacing.prefs(context);
        return new Store() {
            @Override
            public String get(String key) {
                return sp.getString(key, "");
            }

            @Override
            public void put(String key, String value) {
                sp.edit().putString(key, value).apply();
            }
        };
    }

    // ---------------------------------------------------------------- pure logic (unit tested)

    interface Store {
        String get(String key);
        void put(String key, String value);
    }

    static final class Limits {
        final boolean enabled;
        final int perHour;
        final int perDay;

        Limits(boolean enabled, int perHour, int perDay) {
            this.enabled = enabled;
            this.perHour = perHour;
            this.perDay = perDay;
        }

        boolean reached(int hour, int day) {
            return enabled && (MailER_AdPacing.limitReached(hour, perHour) || MailER_AdPacing.limitReached(day, perDay));
        }
    }

    static final class Policy {
        private static final Limits NONE = new Limits(false, 0, 0);
        boolean enabled = false;
        boolean blockAll = false;
        long blockMs = MailER_AdPacing.DAY_MS;
        Limits global = NONE;
        final Map<String, Limits> formats = new HashMap<>();

        Limits limitsFor(String format) {
            Limits l = formats.get(format);
            return l != null ? l : NONE;
        }

        /** Missing or 0 limits mean "unlimited". */
        static Policy from(JSONObject root) {
            Policy p = new Policy();
            JSONObject o = root != null ? root.optJSONObject("ad_click_protection") : null;
            if (o == null) return p;
            p.enabled = o.optBoolean("enabled", false);
            p.blockAll = o.optBoolean("block_all_ads_on_any_limit", false);
            double hours = o.optDouble("block_duration_hours", 24);
            if (hours > 0) p.blockMs = (long) (hours * MailER_AdPacing.HOUR_MS);
            p.global = new Limits(true, o.optInt("global_max_clicks_per_hour", 0), o.optInt("global_max_clicks_per_day", 0));
            JSONObject f = o.optJSONObject("formats");
            if (f != null) {
                Iterator<String> names = f.keys();
                while (names.hasNext()) {
                    String name = names.next();
                    JSONObject l = f.optJSONObject(name);
                    if (l != null) {
                        p.formats.put(name, new Limits(l.optBoolean("enabled", true),
                                l.optInt("max_clicks_per_hour", 0), l.optInt("max_clicks_per_day", 0)));
                    }
                }
            }
            return p;
        }
    }

    static final class Trigger {
        final String scope;
        final int clicksHour;
        final int clicksDay;

        Trigger(String scope, int clicksHour, int clicksDay) {
            this.scope = scope;
            this.clicksHour = clicksHour;
            this.clicksDay = clicksDay;
        }
    }

    /**
     * Click times and blocks, kept per scope (each format + "global").
     * A block stores the counts that caused it, so it only holds while the ACTIVE segment's limits agree: an
     * Organic limit can never keep a user blocked after they turn out to be Paid, and vice versa.
     */
    static final class Tracker {
        private final Store store;

        Tracker(Store store) {
            this.store = store;
        }

        boolean isBlocked(String format, long now, Policy p) {
            if (!p.enabled) return false;
            if (scopeBlocked(GLOBAL, p.global, now, p) || scopeBlocked(format, p.limitsFor(format), now, p)) return true;
            if (p.blockAll) {
                for (Map.Entry<String, Limits> e : p.formats.entrySet()) {
                    if (scopeBlocked(e.getKey(), e.getValue(), now, p)) return true;
                }
            }
            return false;
        }

        /** Returns a Trigger only for the click that starts a block. */
        Trigger record(String format, long now, Policy p) {
            boolean globalBefore = p.enabled && scopeBlocked(GLOBAL, p.global, now, p);
            boolean formatBefore = p.enabled && scopeBlocked(format, p.limitsFor(format), now, p);
            addClick(format, now);
            addClick(GLOBAL, now);
            if (!p.enabled) return null;
            boolean globalAfter = scopeBlocked(GLOBAL, p.global, now, p);
            boolean formatAfter = scopeBlocked(format, p.limitsFor(format), now, p);
            if (globalAfter && !globalBefore) return trigger("global", GLOBAL, now);
            if (formatAfter && !formatBefore) return trigger(p.blockAll ? "global" : "format", format, now);
            return null;
        }

        private Trigger trigger(String label, String scope, long now) {
            List<Long> clicks = clicks(scope, now);
            return new Trigger(label, MailER_AdPacing.countWithin(clicks, now, MailER_AdPacing.HOUR_MS), clicks.size());
        }

        private boolean scopeBlocked(String scope, Limits limits, long now, Policy p) {
            long[] block = readBlock(scope);
            if (block != null) {
                if (block[0] > now) { // the device clock was moved back
                    block[0] = now;
                    writeBlock(scope, block);
                }
                if (now - block[0] >= p.blockMs) {
                    release(scope, block[0], now);
                } else if (limits.reached((int) block[1], (int) block[2])) {
                    return true;
                }
            }
            List<Long> clicks = clicks(scope, now);
            int hour = MailER_AdPacing.countWithin(clicks, now, MailER_AdPacing.HOUR_MS);
            if (!limits.reached(hour, clicks.size())) return false;
            long at = clicks.get(clicks.size() - 1);
            if (now - at >= p.blockMs) {
                release(scope, at, now);
                return false;
            }
            writeBlock(scope, new long[]{at, hour, clicks.size()});
            return true;
        }

        /** Block served: forget the clicks that caused it, otherwise they would block again at once. */
        private void release(String scope, long blockedAt, long now) {
            List<Long> clicks = clicks(scope, now);
            clicks.removeIf(t -> t <= blockedAt);
            store.put("clicks_" + scope, MailER_AdPacing.joinTimes(clicks));
            store.put("block_" + scope, "");
        }

        private List<Long> clicks(String scope, long now) {
            return MailER_AdPacing.recentTimes(store.get("clicks_" + scope), now);
        }

        private void addClick(String scope, long now) {
            List<Long> clicks = clicks(scope, now);
            clicks.add(now);
            store.put("clicks_" + scope, MailER_AdPacing.joinTimes(clicks));
        }

        private long[] readBlock(String scope) {
            String s = store.get("block_" + scope);
            if (s == null || s.isEmpty()) return null;
            try {
                String[] v = s.split(",");
                return new long[]{Long.parseLong(v[0]), Long.parseLong(v[1]), Long.parseLong(v[2])};
            } catch (RuntimeException e) {
                return null;
            }
        }

        private void writeBlock(String scope, long[] b) {
            store.put("block_" + scope, b[0] + "," + b[1] + "," + b[2]);
        }
    }
}

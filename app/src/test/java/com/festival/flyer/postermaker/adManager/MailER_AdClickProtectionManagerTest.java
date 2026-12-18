package com.festival.flyer.postermaker.adManager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.festival.flyer.postermaker.adManager.MailER_AdClickProtectionManager.Policy;
import com.festival.flyer.postermaker.adManager.MailER_AdClickProtectionManager.Store;
import com.festival.flyer.postermaker.adManager.MailER_AdClickProtectionManager.Tracker;
import com.festival.flyer.postermaker.adManager.MailER_AdClickProtectionManager.Trigger;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class MailER_AdClickProtectionManagerTest {

    private static final long MIN = 60_000L;
    private static final long HOUR = 60 * MIN;
    private static final long T0 = 1_800_000_000_000L;
    private static final String[] ALL = {"app_open", "interstitial", "native", "banner", "rewarded"};

    private Tracker tracker;

    @Before
    public void setUp() {
        final Map<String, String> map = new HashMap<>();
        tracker = new Tracker(new Store() {
            @Override
            public String get(String key) {
                return map.containsKey(key) ? map.get(key) : "";
            }

            @Override
            public void put(String key, String value) {
                map.put(key, value);
            }
        });
    }

    private static String protection(boolean enabled, boolean blockAll, double hours, int globalHour, int globalDay) {
        return "\"ad_click_protection\":{\"enabled\":" + enabled + ",\"block_duration_hours\":" + hours
                + ",\"block_all_ads_on_any_limit\":" + blockAll
                + ",\"global_max_clicks_per_hour\":" + globalHour + ",\"global_max_clicks_per_day\":" + globalDay
                + ",\"formats\":{"
                + "\"app_open\":{\"enabled\":true,\"max_clicks_per_hour\":1,\"max_clicks_per_day\":2},"
                + "\"interstitial\":{\"enabled\":true,\"max_clicks_per_hour\":2,\"max_clicks_per_day\":3},"
                + "\"native\":{\"enabled\":true,\"max_clicks_per_hour\":2,\"max_clicks_per_day\":4},"
                + "\"banner\":{\"enabled\":true,\"max_clicks_per_hour\":2,\"max_clicks_per_day\":4},"
                + "\"rewarded\":{\"enabled\":false,\"max_clicks_per_hour\":3,\"max_clicks_per_day\":5}}}";
    }

    private static Policy policy(String body) throws Exception {
        return Policy.from(new JSONObject("{" + body + "}"));
    }

    @Test
    public void missingOrDisabledConfigNeverBlocks() throws Exception {
        for (Policy p : new Policy[]{Policy.from(null), policy(""), policy(protection(false, true, 24, 1, 1))}) {
            for (int i = 0; i < 10; i++) assertNull(tracker.record("banner", T0 + i, p));
            for (String f : ALL) assertFalse(tracker.isBlocked(f, T0 + 20, p));
        }
    }

    @Test
    public void hourlyLimitIsRollingAndBlocksOnlyThatFormat() throws Exception {
        Policy p = policy(protection(true, false, 24, 0, 0));
        assertNull(tracker.record("interstitial", T0, p));
        assertNull("61 min later the first click is outside the hour", tracker.record("interstitial", T0 + 61 * MIN, p));
        assertFalse(tracker.isBlocked("interstitial", T0 + 61 * MIN, p));

        Trigger t = tracker.record("app_open", T0 + 62 * MIN, p);
        assertNotNull(t);
        assertEquals("format", t.scope);
        assertEquals(1, t.clicksHour);
        assertEquals(1, t.clicksDay);
        assertTrue(tracker.isBlocked("app_open", T0 + 62 * MIN, p));
        for (String f : new String[]{"interstitial", "native", "banner", "rewarded"}) {
            assertFalse(f, tracker.isBlocked(f, T0 + 62 * MIN, p));
        }
    }

    @Test
    public void dailyLimitIsRolling24Hours() throws Exception {
        Policy p = policy(protection(true, false, 24, 0, 0));
        assertNull(tracker.record("interstitial", T0, p));
        assertNull(tracker.record("interstitial", T0 + 2 * HOUR, p));
        assertNull("first click is older than 24h", tracker.record("interstitial", T0 + 24 * HOUR, p));
        Trigger t = tracker.record("interstitial", T0 + 25 * HOUR + 30 * MIN, p);
        assertNotNull("3 clicks within 24h", t);
        assertEquals(1, t.clicksHour);
        assertEquals(3, t.clicksDay);
    }

    @Test
    public void globalLimitBlocksAllFormatsAndReportsOnce() throws Exception {
        Policy p = policy(protection(true, false, 24, 3, 5));
        assertNull(tracker.record("banner", T0, p));
        assertNull(tracker.record("native", T0 + MIN, p));
        Trigger t = tracker.record("rewarded", T0 + 2 * MIN, p);
        assertNotNull(t);
        assertEquals("global", t.scope);
        assertEquals(3, t.clicksHour);
        for (String f : ALL) assertTrue(f, tracker.isBlocked(f, T0 + 3 * MIN, p));
        assertNull("already blocked: no second event", tracker.record("rewarded", T0 + 4 * MIN, p));
    }

    @Test
    public void blockAllOnAnyLimit() throws Exception {
        Policy p = policy(protection(true, true, 24, 0, 0));
        Trigger t = tracker.record("app_open", T0, p);
        assertNotNull(t);
        assertEquals("global", t.scope);
        for (String f : ALL) assertTrue(f, tracker.isBlocked(f, T0 + MIN, p));
        assertFalse(tracker.isBlocked("banner", T0 + 24 * HOUR, p));
    }

    @Test
    public void blockEndsAfterDurationAndDoesNotRestartFromOldClicks() throws Exception {
        Policy p = policy(protection(true, false, 2, 0, 0));
        tracker.record("app_open", T0, p);
        tracker.record("interstitial", T0, p);
        tracker.record("interstitial", T0 + MIN, p);
        assertTrue(tracker.isBlocked("app_open", T0 + 2 * HOUR - 1, p));
        assertFalse(tracker.isBlocked("app_open", T0 + 2 * HOUR, p));
        assertTrue(tracker.isBlocked("interstitial", T0 + 2 * HOUR, p));
        assertFalse(tracker.isBlocked("interstitial", T0 + 2 * HOUR + MIN, p));
        assertFalse(tracker.isBlocked("interstitial", T0 + 3 * HOUR, p));
        assertNull("old clicks are forgotten", tracker.record("interstitial", T0 + 3 * HOUR, p));
        assertNotNull(tracker.record("interstitial", T0 + 3 * HOUR + MIN, p));
    }

    @Test
    public void movingTheClockBackDoesNotExtendTheBlock() throws Exception {
        Policy p = policy(protection(true, false, 2, 0, 0));
        tracker.record("app_open", T0, p);
        long past = T0 - 100 * HOUR;
        assertTrue(tracker.isBlocked("app_open", past, p));
        assertFalse(tracker.isBlocked("app_open", past + 2 * HOUR, p));
    }

    @Test
    public void disablingInRemoteConfigUnblocksImmediately() throws Exception {
        tracker.record("app_open", T0, policy(protection(true, false, 24, 0, 0)));
        assertFalse(tracker.isBlocked("app_open", T0 + MIN, policy(protection(false, false, 24, 0, 0))));
    }

    @Test
    public void separatePaidAndOrganicConfigsApplyTheirOwnLimits() throws Exception {
        Policy organic = policy(protection(true, false, 24, 2, 0));
        Policy paid = policy(protection(true, false, 24, 4, 0));
        tracker.record("banner", T0, organic);
        assertNotNull(tracker.record("native", T0 + MIN, organic));
        assertTrue(tracker.isBlocked("interstitial", T0 + 2 * MIN, organic));

        assertFalse("organic block must not follow a user who is now paid", tracker.isBlocked("interstitial", T0 + 2 * MIN, paid));
        assertNull(tracker.record("native", T0 + 3 * MIN, policy(protection(true, false, 24, 4, 0).replace("\"native\":{\"enabled\":true", "\"native\":{\"enabled\":false"))));
        Trigger t = tracker.record("interstitial", T0 + 4 * MIN, paid);
        assertNotNull("click history stays on the device: 4th click overall", t);
        assertEquals("global", t.scope);
        assertEquals(4, t.clicksHour);
    }

    @Test
    public void inlinePaidAndOrganicOverrides() throws Exception {
        String raw = "{" + protection(false, false, 24, 0, 0)
                + ",\"paid\":{" + protection(true, false, 12, 9, 9) + "}"
                + ",\"organic\":{" + protection(true, true, 48, 3, 5) + "}}";
        Policy paid = Policy.from(new JSONObject(MailER_PreferenceClass.resolveUserSpecificJson(raw, "paid")));
        Policy organic = Policy.from(new JSONObject(MailER_PreferenceClass.resolveUserSpecificJson(raw, "organic")));
        Policy unknown = Policy.from(new JSONObject(MailER_PreferenceClass.resolveUserSpecificJson(raw, "unknown")));
        assertTrue(paid.enabled);
        assertFalse(paid.blockAll);
        assertEquals(9, paid.global.perHour);
        assertEquals(12 * HOUR, paid.blockMs);
        for (Policy p : new Policy[]{organic, unknown}) {
            assertTrue(p.enabled);
            assertTrue(p.blockAll);
            assertEquals(3, p.global.perHour);
            assertEquals(48 * HOUR, p.blockMs);
        }
    }
}

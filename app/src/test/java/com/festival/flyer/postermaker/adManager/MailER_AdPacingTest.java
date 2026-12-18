package com.festival.flyer.postermaker.adManager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import org.json.JSONObject;
import org.junit.Test;

import java.util.List;

public class MailER_AdPacingTest {

    private static final long T0 = 1_800_000_000_000L;
    private static final long HOUR = 3_600_000L;

    @Test
    public void defaultsForOldJson() throws Exception {
        for (JSONObject root : new JSONObject[]{null, new JSONObject("{}")}) {
            assertEquals(60, MailER_AdPacing.gapSeconds(root, true));
            assertEquals(60, MailER_AdPacing.gapSeconds(root, false));
            assertEquals(0, MailER_AdPacing.minBackgroundSeconds(root));
            assertEquals(0, MailER_AdPacing.appOpenHourlyLimit(root));
            assertEquals(0, MailER_AdPacing.appOpenDailyLimit(root));
            assertFalse(MailER_AdPacing.backPressInterstitial(root));
        }
    }

    @Test
    public void ownSectionWinsOverRoot() throws Exception {
        JSONObject root = new JSONObject("{\"full_screen_min_gap_seconds\":45,\"min_background_seconds\":10,"
                + "\"back_press_interstitial\":true,"
                + "\"foreground_app_open\":{\"full_screen_min_gap_seconds\":90,\"min_background_seconds\":30,"
                + "\"app_open_hourly_limit\":2,\"app_open_daily_limit\":6},"
                + "\"interstitial\":{\"back_press_interstitial\":false}}");
        assertEquals(90, MailER_AdPacing.gapSeconds(root, true));
        assertEquals(45, MailER_AdPacing.gapSeconds(root, false));
        assertEquals(30, MailER_AdPacing.minBackgroundSeconds(root));
        assertEquals(2, MailER_AdPacing.appOpenHourlyLimit(root));
        assertEquals(6, MailER_AdPacing.appOpenDailyLimit(root));
        assertFalse(MailER_AdPacing.backPressInterstitial(root));
    }

    @Test
    public void paidAndOrganicHaveTheirOwnRules() throws Exception {
        String raw = "{\"full_screen_min_gap_seconds\":60,"
                + "\"paid\":{\"full_screen_min_gap_seconds\":30,\"back_press_interstitial\":true},"
                + "\"organic\":{\"full_screen_min_gap_seconds\":120,\"app_open_hourly_limit\":1}}";
        JSONObject paid = new JSONObject(MailER_PreferenceClass.resolveUserSpecificJson(raw, "paid"));
        JSONObject organic = new JSONObject(MailER_PreferenceClass.resolveUserSpecificJson(raw, "organic"));
        assertEquals(30, MailER_AdPacing.gapSeconds(paid, true));
        assertTrue(MailER_AdPacing.backPressInterstitial(paid));
        assertEquals(0, MailER_AdPacing.appOpenHourlyLimit(paid));
        assertEquals(120, MailER_AdPacing.gapSeconds(organic, true));
        assertFalse(MailER_AdPacing.backPressInterstitial(organic));
        assertEquals(1, MailER_AdPacing.appOpenHourlyLimit(organic));
    }

    @Test
    public void fullScreenGap() {
        assertEquals("nothing shown yet", 0, MailER_AdPacing.remainingMs(5_000, 0, 60));
        assertEquals("gap off", 0, MailER_AdPacing.remainingMs(5_000, 4_000, 0));
        assertEquals(59_000, MailER_AdPacing.remainingMs(5_000, 4_000, 60));
        assertEquals(1, MailER_AdPacing.remainingMs(63_999, 4_000, 60));
        assertEquals(0, MailER_AdPacing.remainingMs(64_000, 4_000, 60));
        assertEquals("the longer of gap and App Open cooldown", 90, MailER_AdPacing.appOpenGapSeconds(60, 90));
        assertEquals(60, MailER_AdPacing.appOpenGapSeconds(60, 2));
        assertEquals("0 switches the gap off", 0, MailER_AdPacing.appOpenGapSeconds(0, 90));
    }

    @Test
    public void appOpenHourlyAndDailyCaps() {
        List<Long> shows = MailER_AdPacing.recentTimes((T0 - 25 * HOUR) + "," + (T0 - 5 * HOUR) + "," + (T0 - 10_000) + ",bad," + (T0 + 1), T0);
        assertEquals("old, invalid and future entries are dropped", 2, shows.size());
        assertFalse("0 = unlimited", MailER_AdPacing.capReached(shows, T0, 0, 0));
        assertTrue(MailER_AdPacing.capReached(shows, T0, 1, 0));
        assertFalse(MailER_AdPacing.capReached(shows, T0, 2, 3));
        assertTrue(MailER_AdPacing.capReached(shows, T0, 0, 2));
        assertFalse("one hour later the hourly cap is free again", MailER_AdPacing.capReached(shows, T0 + HOUR, 1, 0));
        assertEquals(shows, MailER_AdPacing.recentTimes(MailER_AdPacing.joinTimes(shows), T0));
    }

    @Test
    public void exponentialBackoff() {
        long[] expected = {0, 25_000, 50_000, 100_000, 200_000, 400_000, 600_000, 600_000};
        for (int i = 0; i < expected.length; i++) {
            assertEquals("failures=" + i, expected[i], MailER_AdPacing.backoffMs(25_000, i));
        }
        assertEquals("no overflow", 600_000, MailER_AdPacing.backoffMs(25_000, 1_000_000));
    }
}

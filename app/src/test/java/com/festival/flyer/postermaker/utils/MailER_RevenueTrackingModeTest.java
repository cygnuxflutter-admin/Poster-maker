package com.festival.flyer.postermaker.utils;

import static org.junit.Assert.assertEquals;

import org.json.JSONObject;
import org.junit.Test;

public class MailER_RevenueTrackingModeTest {

    private static String mode(String json) throws Exception {
        return MailER_AnalyticsManager.revenueTrackingMode(json == null ? null : new JSONObject(json));
    }

    @Test
    public void oldConfigsKeepManualTracking() throws Exception {
        assertEquals("manual", mode(null));
        assertEquals("manual", mode("{}"));
        assertEquals("manual", mode("{\"ad_revenue_tracking\":{\"mode\":\"something_else\"}}"));
        assertEquals("manual", mode("{\"ad_revenue_tracking\":{\"mode\":\"manual\"}}"));
    }

    @Test
    public void admobSdkMode() throws Exception {
        assertEquals("admob_sdk", mode("{\"ad_revenue_tracking\":{\"mode\":\"admob_sdk\"}}"));
        assertEquals("admob_sdk", mode("{\"ad_revenue_tracking\":{\"mode\":\" AdMob-SDK \"}}"));
        assertEquals("admob_sdk", mode("{\"ad_revenue_tracking_mode\":\"admob\"}"));
        assertEquals("object wins over the flat key", "manual",
                mode("{\"ad_revenue_tracking\":{\"mode\":\"manual\"},\"ad_revenue_tracking_mode\":\"admob_sdk\"}"));
    }

    @Test
    public void paidAndOrganicChooseTheirOwnMode() throws Exception {
        String raw = "{\"ad_revenue_tracking\":{\"mode\":\"manual\"},"
                + "\"paid\":{\"ad_revenue_tracking\":{\"mode\":\"admob_sdk\"}}}";
        assertEquals("admob_sdk", mode(MailER_PreferenceClass.resolveUserSpecificJson(raw, "paid")));
        assertEquals("manual", mode(MailER_PreferenceClass.resolveUserSpecificJson(raw, "organic")));
        assertEquals("manual", mode(MailER_PreferenceClass.resolveUserSpecificJson(raw, "unknown")));
    }
}

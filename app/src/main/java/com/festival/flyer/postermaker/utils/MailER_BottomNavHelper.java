package com.festival.flyer.postermaker.utils;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import com.festival.flyer.postermaker.MyApplication;
import androidx.core.content.ContextCompat;

import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.activities.MailER_CreateActivity;
import com.festival.flyer.postermaker.activities.MailER_MyCreationActivity;
import com.festival.flyer.postermaker.activities.MailER_PosterMainActivity;
import com.festival.flyer.postermaker.activities.MailER_SettingsActivity;
import com.festival.flyer.postermaker.activities.MailER_TemplateSelectionActivity;

public class MailER_BottomNavHelper {

    public static void setupBottomNav(Activity activity, int activeTabId) {
        View tabHome = activity.findViewById(R.id.tab_home);
        View tabExplore = activity.findViewById(R.id.tab_explore);
        View tabCreate = activity.findViewById(R.id.tab_create);
        View tabCreations = activity.findViewById(R.id.tab_creations);
        View tabSettings = activity.findViewById(R.id.tab_settings);

        if (tabHome == null) return;

        // Reset all to inactive
        setTabState(activity, R.id.ic_tab_home, R.id.txt_tab_home, false);
        setTabState(activity, R.id.ic_tab_explore, R.id.txt_tab_explore, false);
        setTabState(activity, R.id.ic_tab_creations, R.id.txt_tab_creations, false);
        setTabState(activity, R.id.ic_tab_settings, R.id.txt_tab_settings, false);

        TextView txtCreate = activity.findViewById(R.id.txt_tab_create);
        if (txtCreate != null) {
            txtCreate.setTextColor(ContextCompat.getColor(activity, activeTabId == R.id.tab_create ? R.color.bottom_nav_active : R.color.bottom_nav_inactive));
        }

        // Set active
        if (activeTabId == R.id.tab_home) {
            setTabState(activity, R.id.ic_tab_home, R.id.txt_tab_home, true);
        } else if (activeTabId == R.id.tab_explore) {
            setTabState(activity, R.id.ic_tab_explore, R.id.txt_tab_explore, true);
        } else if (activeTabId == R.id.tab_creations) {
            setTabState(activity, R.id.ic_tab_creations, R.id.txt_tab_creations, true);
        } else if (activeTabId == R.id.tab_settings) {
            setTabState(activity, R.id.ic_tab_settings, R.id.txt_tab_settings, true);
        }

        // Set listeners
        String currentScreen = MailER_AnalyticsManager.getNormalizedScreenName(activity);

        tabHome.setOnClickListener(v -> {
            MailER_AnalyticsManager.getInstance().trackBottomNavClick(activity, "tab_home", currentScreen);
            if (activeTabId == R.id.tab_home) return; // already here: no ad, no click count
            MyApplication.showInterstitialAd(activity, () -> {
                if (activeTabId != R.id.tab_home) {
                    Intent intent = new Intent(activity, MailER_PosterMainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    activity.startActivity(intent);
                    activity.finish();
                }
            });
        });

        tabExplore.setOnClickListener(v -> {
            MailER_AnalyticsManager.getInstance().trackBottomNavClick(activity, "tab_explore", currentScreen);
            if (activeTabId == R.id.tab_explore) return; // already here: no ad, no click count
            MyApplication.showInterstitialAd(activity, () -> {
                if (activeTabId != R.id.tab_explore) {
                    com.festival.flyer.postermaker.controller.MailER_TemplateSelectionController.currentSelectedCategoryIndex = 0;
                    Intent intent = new Intent(activity, MailER_TemplateSelectionActivity.class);
                    // Bring an open copy of this tab to the front instead of stacking a new one (and its ads) each time
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    activity.startActivity(intent);
                }
            });
        });

        tabCreate.setOnClickListener(v -> {
            MailER_AnalyticsManager.getInstance().trackBottomNavClick(activity, "tab_create", currentScreen);
            if (activeTabId == R.id.tab_create) return; // already here: no ad, no click count
            MyApplication.showInterstitialAd(activity, () -> {
                if (activeTabId != R.id.tab_create) {
                    Intent intent = new Intent(activity, MailER_CreateActivity.class);
                    // Bring an open copy of this tab to the front instead of stacking a new one (and its ads) each time
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    activity.startActivity(intent);
                }
            });
        });

        tabCreations.setOnClickListener(v -> {
            MailER_AnalyticsManager.getInstance().trackBottomNavClick(activity, "tab_backgrounds", currentScreen);
            if (activeTabId == R.id.tab_creations) return; // already here: no ad, no click count
            MyApplication.showInterstitialAd(activity, () -> {
                if (activeTabId != R.id.tab_creations) {
                    Intent intent = new Intent(activity, com.festival.flyer.postermaker.activities.MailER_BackgroundSelectionActivity.class);
                    // Bring an open copy of this tab to the front instead of stacking a new one (and its ads) each time
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    activity.startActivity(intent);
                }
            });
        });

        tabSettings.setOnClickListener(v -> {
            MailER_AnalyticsManager.getInstance().trackBottomNavClick(activity, "tab_settings", currentScreen);
            if (activeTabId == R.id.tab_settings) return; // already here: no ad, no click count
            MyApplication.showInterstitialAd(activity, () -> {
                if (activeTabId != R.id.tab_settings) {
                    Intent intent = new Intent(activity, MailER_SettingsActivity.class);
                    // Bring an open copy of this tab to the front instead of stacking a new one (and its ads) each time
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    activity.startActivity(intent);
                }
            });
        });
    }

    private static void setTabState(Activity activity, int iconId, int textId, boolean isActive) {
        ImageView icon = activity.findViewById(iconId);
        TextView text = activity.findViewById(textId);
        
        if (icon == null || text == null) return;

        int color = ContextCompat.getColor(activity, isActive ? R.color.bottom_nav_active : R.color.bottom_nav_inactive);
        
        icon.setColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN);
        text.setTextColor(color);
        // Note: setting font family programmatically is omitted for simplicity, colors are enough
    }
}

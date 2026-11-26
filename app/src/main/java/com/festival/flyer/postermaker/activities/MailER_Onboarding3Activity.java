package com.festival.flyer.postermaker.activities;

/**
 * Onboarding Screen 3 (Viral Social Sharing Showcase)
 * Separate Activity instance with its own lifecycle, separate Native Ad loading,
 * and final Interstitial ad trigger before entering the main app.
 */
public class MailER_Onboarding3Activity extends MailER_OnboardingActivity {

    @Override
    protected int getInitialStep() {
        return 2;
    }
}

package com.festival.flyer.postermaker.activities;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import com.festival.flyer.postermaker.utils.MailER_BottomNavHelper;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;

import com.festival.flyer.postermaker.MyApplication;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.utils.MailER_ShareUtils;

public class MailER_SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        setContentView(R.layout.spawner_activity_settings);
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                com.festival.flyer.postermaker.MyApplication.showBackPressInterstitialAd(MailER_SettingsActivity.this, () -> finish());
            }
        });

        MailER_BottomNavHelper.setupBottomNav(this, R.id.tab_settings);


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            getWindow().setStatusBarColor(getResources().getColor(R.color.home_bg));
        }

        setupSettingsOptions();

        TextView tvAppVersion = findViewById(R.id.tv_app_version);
        if (tvAppVersion != null) {
            tvAppVersion.setText("Version " + com.festival.flyer.postermaker.BuildConfig.VERSION_NAME);
        }

        findViewById(R.id.btn_back).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void setupSettingsOptions() {
        findViewById(R.id.ll_liked_backgrounds).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackButtonClick(this, "liked_backgrounds", "settings");
            com.festival.flyer.postermaker.MyApplication.showInterstitialAd(this, () -> {
                startActivity(new Intent(this, MailER_LikedBackgroundsActivity.class));
            });
        });

        
        /*
        findViewById(R.id.ll_liked_auto_posters).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackButtonClick(this, "liked_auto_posters", "settings");
            android.widget.Toast.makeText(this, "Coming Soon! This feature will be available soon.", android.widget.Toast.LENGTH_SHORT).show();
        });
        */

        findViewById(R.id.ll_liked_templates).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackButtonClick(this, "liked_templates", "settings");
            com.festival.flyer.postermaker.MyApplication.showInterstitialAd(this, () -> {
                startActivity(new Intent(this, MailER_LikedTemplatesActivity.class));
            });
        });

        findViewById(R.id.ll_share_app).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackButtonClick(this, "share_app", "settings");
            MailER_ShareUtils.onShare(this);
        });

        findViewById(R.id.ll_rate_app).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackButtonClick(this, "rate_app", "settings");
            if (com.festival.flyer.postermaker.utils.MailER_PreferenceClass.isRatingDialogEnabled(this)) {
                com.festival.flyer.postermaker.utils.MailER_RatingManager.showSmartRatingDialog(this, new com.festival.flyer.postermaker.utils.MailER_PreferenceClass(this));
            } else {
                com.festival.flyer.postermaker.utils.MailER_RatingManager.openPlayStoreDirectly(this);
            }
        });

        findViewById(R.id.ll_instagram).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackButtonClick(this, "instagram_follow", "settings");
            MailER_ShareUtils.onInstagram(this);
        });

        findViewById(R.id.ll_privacy_policy).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackButtonClick(this, "privacy_policy", "settings");
            startActivity(new Intent(this, MailER_PrivacyPolicyActivity.class));
        });

        

        findViewById(R.id.ll_help).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackButtonClick(this, "support_help", "settings");
            // Placeholder for Help
            com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();
            Intent emailIntent = new Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", "cygnuxmobile@gmail.com", null));
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Support - Poster Maker App");
            startActivity(Intent.createChooser(emailIntent, "Send email..."));
        });


    }

    private void nextActivity(Class<? extends Activity> activity) {
        MyApplication.showInterstitialAd(this, () -> {
            Intent intent = new Intent(this, activity);
            if (activity == MailER_BackgroundSelectionActivity.class) {
                intent.putExtra("mode", "bg");
            }
            startActivity(intent);
            overridePendingTransition(0, 0);
        });
    }
}

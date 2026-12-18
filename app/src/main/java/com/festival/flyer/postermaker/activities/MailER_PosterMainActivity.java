package com.festival.flyer.postermaker.activities;



import static com.festival.flyer.postermaker.adManager.MailER_LoadAds.loadAdmobBannerAd;

import static com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil.loadNativeAd;
import com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil;



import android.Manifest;

import android.app.Activity;

import android.content.ActivityNotFoundException;

import android.content.Intent;

import android.graphics.Rect;

import android.os.Build;

import com.festival.flyer.postermaker.utils.MailER_BottomNavHelper;

import android.os.Bundle;

import android.provider.Settings;

import android.util.DisplayMetrics;

import android.util.Log;

import android.view.Display;

import android.view.MenuItem;

import android.view.View;

import android.view.WindowManager;

import android.view.WindowMetrics;

import android.widget.FrameLayout;

import android.widget.RelativeLayout;



import androidx.annotation.NonNull;

import androidx.annotation.RequiresApi;

import androidx.appcompat.app.ActionBar;

import androidx.appcompat.app.ActionBarDrawerToggle;

import androidx.appcompat.app.AppCompatActivity;

import androidx.core.app.ActivityCompat;

import androidx.core.content.ContextCompat;

import androidx.drawerlayout.widget.DrawerLayout;



import com.facebook.shimmer.ShimmerFrameLayout;

import com.festival.flyer.postermaker.MyApplication;

import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.utils.MailER_AnalyticsManager;

import com.festival.flyer.postermaker.adManager.MailER_LoadAds;

import com.festival.flyer.postermaker.utils.MailER_MaterialDialogUtils;

import com.festival.flyer.postermaker.utils.MailER_NetworkUtils;

import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import com.festival.flyer.postermaker.utils.MailER_ShareUtils;

import com.google.ads.mediation.admob.AdMobAdapter;

import com.google.android.gms.ads.AdRequest;

import com.google.android.gms.ads.AdSize;

import com.google.android.gms.ads.AdView;

import com.google.android.material.navigation.NavigationView;

import com.google.android.ump.ConsentForm;

import com.google.android.ump.ConsentInformation;

import com.google.android.ump.ConsentRequestParameters;

import com.google.android.ump.UserMessagingPlatform;

import com.onesignal.OneSignal;

import com.onesignal.debug.LogLevel;

import com.onesignal.Continue;

import androidx.core.view.WindowCompat;

import androidx.activity.OnBackPressedCallback;



import java.util.UUID;

import android.animation.ArgbEvaluator;

import android.animation.ValueAnimator;

import android.graphics.Color;

import android.graphics.drawable.GradientDrawable;

import android.view.MotionEvent;

import androidx.viewpager2.widget.CompositePageTransformer;

import androidx.viewpager2.widget.MarginPageTransformer;

import androidx.viewpager2.widget.ViewPager2;

import android.os.Handler;

import android.os.Looper;

import android.widget.LinearLayout;

import android.widget.ImageView;

import android.widget.TextView;

import android.view.ViewGroup;

import androidx.core.content.ContextCompat;

import com.festival.flyer.postermaker.model.MailER_HeroBannerModel;

import com.festival.flyer.postermaker.adapter.MailER_DynamicHeroAdapter;

import java.util.ArrayList;

import java.util.List;

import androidx.recyclerview.widget.RecyclerView;

import androidx.recyclerview.widget.LinearLayoutManager;

import com.android.volley.Request;

import com.android.volley.toolbox.StringRequest;

import com.android.volley.toolbox.Volley;

import org.json.JSONArray;

import org.json.JSONException;

import org.json.JSONObject;

import java.util.HashMap;

import java.util.Map;

import com.festival.flyer.postermaker.model.MailER_TrendingFestivalModel;

import com.festival.flyer.postermaker.adapter.MailER_TrendingFestivalAdapter;



import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import android.widget.HorizontalScrollView;

public class MailER_PosterMainActivity extends AppCompatActivity {





    private ViewPager2 heroViewPager;
    private ViewPager2.OnPageChangeCallback heroPageChangeCallback;
    private SwipeRefreshLayout swipeRefreshLayout;

    private LinearLayout heroIndicatorLayout;

    private int previousIndicatorIndex = 0;

    private MailER_DynamicHeroAdapter dynamicHeroAdapter;

    private Handler sliderHandler = new Handler(Looper.getMainLooper());

    private Runnable sliderRunnable;

    

    private Handler trendingHandler = new Handler(Looper.getMainLooper());

    private Runnable trendingRunnable;



    private android.widget.TextSwitcher tsSearchHints;

    private final Handler searchHintHandler = new Handler(Looper.getMainLooper());

    private int currentSearchHintIndex = 0;

    private String[] searchHints = new String[]{

            "Festival Posters 🎉",

            "Birthday Wishes 🎂",

            "Business Flyers 💼",

            "Mega Sale & Offers 🛍️",

            "Anniversary Greetings 💍",

            "Creative Backgrounds 🎨",

            "Holiday Celebrations ✨",

            "Trending Templates ✨"

    };



    private void updateFestivalSearchHints() {
        com.festival.flyer.postermaker.utils.MailER_FestivalThemeHelper.FestivalTheme theme =
                com.festival.flyer.postermaker.utils.MailER_FestivalThemeHelper.getActiveTheme(this);
        if (theme.enabled && theme.isSnowTheme()) {
            searchHints[0] = "Christmas Posters 🎄";
            searchHints[6] = "Christmas Sale & Gifts 🎁";
        } else if (theme.enabled && theme.isNewYearTheme()) {
            searchHints[0] = "New Year Posters 🎉";
            searchHints[6] = "2027 Party & Flyers 🥂";
        } else if (theme.enabled && theme.isValentineTheme()) {
            searchHints[0] = "Valentine Posters 💖";
            searchHints[6] = "Romantic Wishes & Cards 🌹";
        } else {
            searchHints[0] = "Festival Posters 🎉";
            searchHints[6] = "Holiday Celebrations ✨";
        }
    }

    private final Runnable searchHintRunnable = new Runnable() {

        @Override

        public void run() {

            if (tsSearchHints != null) {

                currentSearchHintIndex = (currentSearchHintIndex + 1) % searchHints.length;

                tsSearchHints.setText(searchHints[currentSearchHintIndex]);

                searchHintHandler.postDelayed(this, 2800);

            }

        }

    };



    @RequiresApi(api = Build.VERSION_CODES.Q)



    public NavigationView navigationView;



    //    private CarouselView carouselView;

    private MailER_PreferenceClass preferenceClass;

    private int activityIndex = 0;





    final private int REQUEST_CAMERA_AND_STORAGE_PERMISSION = 100;



    private ConsentInformation consentInformation;





    @RequiresApi(api = Build.VERSION_CODES.Q)

    @Override

    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        

        setContentView(R.layout.spawner_activity_mainposter);

        // Subscribe to General Push Topic (Reaches all users via 1 FCM HTTP v1 broadcast)
        com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("all_users")
                .addOnCompleteListener(topicTask -> {
                    if (topicTask.isSuccessful()) {
                        android.util.Log.d("FCM_TOPIC", "Subscribed to 'all_users' topic successfully");
                    }
                });

        // Direct FCM Token Logging & Server Registration
        com.google.firebase.messaging.FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                String fcmToken = task.getResult();
                if (com.festival.flyer.postermaker.BuildConfig.DEBUG) android.util.Log.d("FCM_TOKEN", "Direct FCM Token: " + fcmToken);
                registerFCMTokenWithBackend(fcmToken);
            }
        });

        // Handle push notification launch click (only once: not again when Home is recreated)
        if (savedInstanceState == null) handleNotificationIntent(getIntent());





        MailER_BottomNavHelper.setupBottomNav(this, R.id.tab_home);

        // Smart Rating: Trigger on Home Screen when user visits for 3rd or 4th time (Never on 1st/2nd)
        com.festival.flyer.postermaker.utils.MailER_RatingManager.checkAndShowHomeRatingDialog(this);



        findViewById(R.id.btn_notification).setOnClickListener(v -> {

            com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logButtonClick(MailER_PosterMainActivity.this, "Home_Notification", "HomeScreen");

            nextActivity(MailER_NotificationActivity.class);

        });

        updateNotificationBadge();

        setupAnimatedSearchBar();



        // Set light status bar

        getWindow().setStatusBarColor(getResources().getColor(R.color.home_bg));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        }



        // OneSignal Token Logging

        if (OneSignal.getUser().getPushSubscription() != null) {

            String pushToken = OneSignal.getUser().getPushSubscription().getToken();

            String subscriptionId = OneSignal.getUser().getPushSubscription().getId();

            if (com.festival.flyer.postermaker.BuildConfig.DEBUG) android.util.Log.d("FCM_TOKEN", "OneSignal Push Token: " + pushToken);

            android.util.Log.d("FCM_TOKEN", "OneSignal Subscription ID: " + subscriptionId);

        }



        // Direct FCM Token Logging

        com.google.firebase.messaging.FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {

            if (task.isSuccessful() && task.getResult() != null) {

                String fcmToken = task.getResult();

                if (com.festival.flyer.postermaker.BuildConfig.DEBUG) android.util.Log.e("FCM_TOKEN", "🔥🔥🔥 FIREBASE FCM TOKEN: " + fcmToken);

                if (com.festival.flyer.postermaker.BuildConfig.DEBUG) android.util.Log.e("FCM_TOKEN", "TOKEN_ONLY: " + fcmToken);

            } else {

                android.util.Log.e("FCM_TOKEN", "Token Error: ", task.getException());

            }

        });



        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {

            @Override

            public void handleOnBackPressed() {

                com.festival.flyer.postermaker.utils.MailER_PreferenceClass preferenceClass = new com.festival.flyer.postermaker.utils.MailER_PreferenceClass(MailER_PosterMainActivity.this);

                boolean showExitDialog = preferenceClass.getBoolean("app_exit_dialog_enabled", true);

                try {

                    com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();

                    if (rc != null) {

                        String masterJson = com.festival.flyer.postermaker.utils.MailER_PreferenceClass.getMasterConfigJson(rc);

                        if (masterJson != null && !masterJson.isEmpty()) {

                            org.json.JSONObject root = new org.json.JSONObject(masterJson);

                            if (root.has("app_exit_dialog")) {

                                showExitDialog = root.getJSONObject("app_exit_dialog").optBoolean("enabled", showExitDialog);

                            }

                        } else if (rc.getValue("app_exit_dialog_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {

                            showExitDialog = rc.getBoolean("app_exit_dialog_enabled");

                        }

                    }

                } catch (Exception ignored) {}



                if (!showExitDialog) {

                    com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackAppExit(MailER_PosterMainActivity.this, "home_screen", true);

                    MailER_PosterMainActivity.this.finish();

                    System.exit(0);

                    return;

                }

                com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackGenericEvent(MailER_PosterMainActivity.this, "app_exit_dialog_shown", null);

                MailER_MaterialDialogUtils.getInstance().exitAlertDialog(MailER_PosterMainActivity.this, "Exit Alert", "Do you really want to exit?", materialDialog -> {

                    com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackAppExit(MailER_PosterMainActivity.this, "home_screen", true);

                    materialDialog.dismiss();

                    MailER_PosterMainActivity.this.finish();

                    System.exit(0);

                });

            }

        });



//        ConsentDebugSettings debugSettings = new ConsentDebugSettings.Builder(this)

//                .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)

//                .addTestDeviceHashedId("B3EEABB8EE11C2BE770B684D95219ECB")

//                .build();



        // Create a ConsentRequestParameters object.

        ConsentRequestParameters params = new ConsentRequestParameters

                .Builder()

                /*.setConsentDebugSettings(debugSettings)*/

                .build();



        consentInformation = UserMessagingPlatform.getConsentInformation(this);

        consentInformation.requestConsentInfoUpdate(

                this,

                params,

                (ConsentInformation.OnConsentInfoUpdateSuccessListener) () -> {

                    new Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {

                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(

                                this,

                                (ConsentForm.OnConsentFormDismissedListener) loadAndShowError -> {

                                    if (loadAndShowError != null) {

                                        Log.w("TAG52451", String.format("%s: %s",

                                                loadAndShowError.getErrorCode(),

                                                loadAndShowError.getMessage()));

                                    }

                                }

                        );

                    }, 500); // Add a 500ms delay to prevent window attachment conflict with AppOpenAd

                },

                (ConsentInformation.OnConsentInfoUpdateFailureListener) requestConsentError -> {

                    // Consent gathering failed.

                    Log.w("TAG54697", String.format("%s: %s",

                            requestConsentError.getErrorCode(),

                            requestConsentError.getMessage()));

                });





        ActionBar actionBar = this.getSupportActionBar();

        if (actionBar != null) {

            actionBar.setDisplayHomeAsUpEnabled(true);

        }



        preferenceClass = new MailER_PreferenceClass(this);



        findByID();

        com.festival.flyer.postermaker.utils.MailER_AppCacheManager.prefetchHomeData(this);

        MailER_BottomNavHelper.setupBottomNav(this, R.id.tab_home);



        swipeRefreshLayout = findViewById(R.id.swipe_refresh_layout);

        if (swipeRefreshLayout != null) {

            swipeRefreshLayout.setColorSchemeColors(ContextCompat.getColor(this, R.color.accent_purple));

            swipeRefreshLayout.setOnRefreshListener(() -> {

                if (MailER_NetworkUtils.isNetworkAvailable(this)) {

                    fetchHeroBanners();

                    fetchTrendingFestivals();

                    fetchHomeCategories();

        com.festival.flyer.postermaker.utils.MailER_FestivalThemeHelper.applyToHome(this);

                } else {

                    MyApplication.getInstance().showNoInternetDialog(this);

                }

                swipeRefreshLayout.setRefreshing(false);

            });

        }



        fetchHeroBanners();

        fetchTrendingFestivals();

        fetchHomeCategories();

        com.festival.flyer.postermaker.utils.MailER_FestivalThemeHelper.applyToHome(this);



        findViewById(R.id.lay_poster).setOnClickListener(v -> animateCardTap(v, () -> {

            com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logButtonClick(MailER_PosterMainActivity.this, "Home_CreatePoster", "HomeScreen");

            activityIndex = 1;

            if (!checkPermission()) {

                try {

                    requestPermission();

                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(MailER_PosterMainActivity.this);

                } catch (ActivityNotFoundException e) {

                    Intent intent = new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);

                    startActivity(intent);

                }

            } else {

                nextActivity(MailER_BackgroundSelectionActivity.class);

            }

        }));



        findViewById(R.id.lay_template).setOnClickListener(v -> animateCardTap(v, () -> {

            com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logButtonClick(MailER_PosterMainActivity.this, "Home_ReadyTemplates", "HomeScreen");

            activityIndex = 2;

            if (!checkPermission()) {

                try {

                    requestPermission();

                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(MailER_PosterMainActivity.this);

                } catch (ActivityNotFoundException e) {

                    Intent intent = new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);

                    startActivity(intent);

                }

            } else {

                com.festival.flyer.postermaker.controller.MailER_TemplateSelectionController.currentSelectedCategoryIndex = 0;

                nextActivity(MailER_TemplateSelectionActivity.class);

            }

        }));



        findViewById(R.id.lay_design).setOnClickListener(v -> animateCardTap(v, () -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logButtonClick(MailER_PosterMainActivity.this, "Home_RateUs", "HomeScreen");
            
            // Previous Branding Toast (Commented out as requested):
            // android.widget.Toast.makeText(MailER_PosterMainActivity.this, "Coming Soon! This feature will be available soon.", android.widget.Toast.LENGTH_SHORT).show();

            // Open Interactive 5-Star Smart Rating & Review Dialog
            com.festival.flyer.postermaker.utils.MailER_RatingManager.showSmartRatingDialog(MailER_PosterMainActivity.this, preferenceClass);
        }));



        findViewById(R.id.lay_creation).setOnClickListener(v -> animateCardTap(v, () -> {

            com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logButtonClick(MailER_PosterMainActivity.this, "Home_MyCreation", "HomeScreen");

            activityIndex = 4;

            if (!checkPermission()) {

                try {

                    requestPermission();

                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(MailER_PosterMainActivity.this);

                } catch (ActivityNotFoundException e) {

                    Intent intent = new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);

                    startActivity(intent);

                }

            } else {

                nextActivity(MailER_MyCreationActivity.class);

            }

        }));



        findViewById(R.id.btn_view_all).setOnClickListener(v -> animateCardTap(v, () -> {

            findViewById(R.id.lay_template).performClick();

        }));



        // Bottom Nav: Explore tab -> same as lay_template (Readymade Poster)

        findViewById(R.id.tab_explore).setOnClickListener(v -> {

            activityIndex = 2;

            if (!checkPermission()) {

                try {

                    requestPermission();

                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(MailER_PosterMainActivity.this);

                } catch (ActivityNotFoundException e) {

                    Intent intent = new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);

                    startActivity(intent);

                }

            } else {

                com.festival.flyer.postermaker.controller.MailER_TemplateSelectionController.currentSelectedCategoryIndex = 0;

                nextActivity(MailER_TemplateSelectionActivity.class);

            }

        });



        // Bottom Nav: Create FAB (+) -> open new Create screen

        findViewById(R.id.tab_create).setOnClickListener(v -> {

            activityIndex = 1;

            if (!checkPermission()) {

                try {

                    requestPermission();

                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(MailER_PosterMainActivity.this);

                } catch (ActivityNotFoundException e) {

                    Intent intent = new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);

                    startActivity(intent);

                }

            } else {

                nextActivity(MailER_CreateActivity.class);

            }

        });



        // Bottom Nav: Background tab -> open Background Selection

        findViewById(R.id.tab_creations).setOnClickListener(v -> {

            activityIndex = 1;

            if (!checkPermission()) {

                try {

                    requestPermission();

                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(MailER_PosterMainActivity.this);

                } catch (ActivityNotFoundException e) {

                    Intent intent = new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);

                    startActivity(intent);

                }

            } else {

                nextActivity(MailER_BackgroundSelectionActivity.class);

            }

        });



        // Bottom Nav: Settings tab

        findViewById(R.id.tab_settings).setOnClickListener(v -> {

            nextActivity(MailER_SettingsActivity.class);

        });



        setupCategoryChips();

        setupTrendingAnimations();

    }



    private void setupTrendingAnimations() {

        com.airbnb.lottie.LottieAnimationView lottieFlame = findViewById(R.id.lottie_trending_flame);

        if (lottieFlame != null) {

            lottieFlame.playAnimation();

        }



        View ivArrow = findViewById(R.id.iv_view_all_arrow);

        if (ivArrow != null) {

            android.view.animation.TranslateAnimation arrowBounce = new android.view.animation.TranslateAnimation(

                    0, 8, 0, 0);

            arrowBounce.setDuration(650);

            arrowBounce.setRepeatMode(android.view.animation.Animation.REVERSE);

            arrowBounce.setRepeatCount(android.view.animation.Animation.INFINITE);

            arrowBounce.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());

            ivArrow.startAnimation(arrowBounce);

        }

    }



    private void animateCardTap(View card, Runnable onEnd) {

        if (card == null) {

            if (onEnd != null) onEnd.run();

            return;

        }

        card.animate().scaleX(0.94f).scaleY(0.94f).setDuration(80).withEndAction(() -> {

            card.animate().scaleX(1.0f).scaleY(1.0f).setDuration(110).withEndAction(() -> {

                if (onEnd != null) onEnd.run();

            }).start();

        }).start();

    }



    private boolean isCategoryTransitioning = false;



    private void setupCategoryChips() {

        View chipFestival = findViewById(R.id.chip_festival);

        View chipWedding = findViewById(R.id.chip_wedding);

        View chipSale = findViewById(R.id.chip_sale);

        View chipBusiness = findViewById(R.id.chip_business);

        View chipBirthday = findViewById(R.id.chip_birthday);

        View chipEvents = findViewById(R.id.chip_events);

        View chipMore = findViewById(R.id.chip_more);



        setChipClickListener(chipFestival, "Festival");

        setChipClickListener(chipWedding, "Wedding");

        setChipClickListener(chipSale, "Sale");

        setChipClickListener(chipBusiness, "Business");

        setChipClickListener(chipBirthday, "Birthday");

        if (chipEvents != null) {

            setChipClickListener(chipEvents, "Event");

        }



        if (chipMore != null) {

            chipMore.setOnClickListener(v -> {

                animateChipTap(chipMore, () -> {

                    Intent intent = new Intent(MailER_PosterMainActivity.this, MailER_TemplateSelectionActivity.class);

                    intent.putExtra("open_all_categories", true);

                    MyApplication.showInterstitialAd(MailER_PosterMainActivity.this, () -> startActivity(intent));

                });

            });

        }

    }



    private void setChipClickListener(View chip, String category) {

        if (chip == null) return;

        chip.setOnClickListener(v -> {

            animateChipTap(chip, () -> openCategory(category));

        });

    }



    private void animateChipTap(View chip, Runnable onAnimationEnd) {

        if (chip == null) {

            if (onAnimationEnd != null) onAnimationEnd.run();

            return;

        }

        if (isCategoryTransitioning) return;

        isCategoryTransitioning = true;



        View iconView = (chip instanceof ViewGroup) ? ((ViewGroup) chip).getChildAt(0) : null;



        // 1. Spring Bounce on the chip

        chip.animate()

            .scaleX(0.88f)

            .scaleY(0.88f)

            .setDuration(100)

            .setInterpolator(new android.view.animation.AccelerateInterpolator())

            .withEndAction(() -> {

                chip.animate()

                    .scaleX(1.0f)

                    .scaleY(1.0f)

                    .setDuration(160)

                    .setInterpolator(new android.view.animation.OvershootInterpolator(2.6f))

                    .withEndAction(() -> {

                        isCategoryTransitioning = false;

                        if (onAnimationEnd != null) {

                            onAnimationEnd.run();

                        }

                    })

                    .start();

            })

            .start();



        // 2. Icon Pop & Micro-Wiggle

        if (iconView != null) {

            iconView.animate()

                .scaleX(1.20f)

                .scaleY(1.20f)

                .rotation(-7f)

                .setDuration(100)

                .withEndAction(() -> {

                    iconView.animate()

                        .scaleX(1.0f)

                        .scaleY(1.0f)

                        .rotation(0f)

                        .setDuration(160)

                        .setInterpolator(new android.view.animation.OvershootInterpolator(2.0f))

                        .start();

                })

                .start();

        }

    }



    private void openCategory(String category) {

        if (!checkPermission()) {

            try {

                requestPermission();

                MailER_MaterialDialogUtils.getInstance().PermissionDialog(MailER_PosterMainActivity.this);

            } catch (ActivityNotFoundException e) {

                Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);

                startActivity(intent);

            }

        } else {

            MyApplication.showInterstitialAd(this, () -> {

                Intent intent = new Intent(this, MailER_TemplateSelectionActivity.class);

                intent.putExtra("selected_category", category);

                startActivity(intent);

            });

        }

    }

    private void fetchHomeCategories() {
        String cachedCategories = com.festival.flyer.postermaker.utils.MailER_AppCacheManager.getHomeCategories(this);
        if (cachedCategories != null && !cachedCategories.trim().isEmpty()) {
            parseAndDisplayHomeCategories(cachedCategories);
        }

        String url = "https://cygnux.in/postermaker/api/v1/poster/home_categories";
        StringRequest request = new StringRequest(Request.Method.POST, url, response -> {
            if (parseAndDisplayHomeCategories(response)) {
                com.festival.flyer.postermaker.utils.MailER_AppCacheManager.saveHomeCategories(this, response);
            }
        }, error -> Log.e("HOME_CAT_API", "Error: " + error.getMessage())) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("device", "1");
                params.put("app_id", "1");
                String key = preferenceClass != null ? preferenceClass.getDataType("field_0") : "";
                params.put("key", key != null ? key : "");
                return params;
            }
        };

        com.festival.flyer.postermaker.utils.MailER_VolleyQueue.get(this).add(request);
    }

    private boolean parseAndDisplayHomeCategories(String response) {
        if (response == null || response.trim().isEmpty() || isFinishing() || isDestroyed()) {
            return false;
        }
        try {
            JSONObject jsonObject = new JSONObject(response);
            int status = jsonObject.optInt("status", -1);
            String error = jsonObject.optString("error", "");
            if (status != 1 && !"1".equals(error)) {
                return false;
            }
            JSONArray dataArray = jsonObject.optJSONArray("data");
            if (dataArray == null || dataArray.length() == 0) {
                return false;
            }

            List<com.festival.flyer.postermaker.model.MailER_HomeCategoryModel> list = new ArrayList<>();
            java.util.HashSet<Integer> seenIds = new java.util.HashSet<>();
            for (int i = 0; i < dataArray.length(); i++) {
                JSONObject obj = dataArray.optJSONObject(i);
                if (obj == null) continue;
                int isActive = obj.optInt("is_active", 1);
                if (isActive != 1) continue;
                int itemId = obj.optInt("id", 0);
                if (itemId > 0 && !seenIds.add(itemId)) continue; // same subcategory sent twice by the API
                list.add(new com.festival.flyer.postermaker.model.MailER_HomeCategoryModel(
                        obj.optInt("id", 0),
                        obj.optString("name", ""),
                        obj.optString("icon_url", ""),
                        obj.optString("bg_color", ""),
                        obj.optString("border_color", ""),
                        obj.optString("action_type", ""),
                        obj.optString("cat_id", ""),
                        obj.optString("cat_name", ""),
                        obj.optString("action_url", ""),
                        obj.optInt("sort_order", i + 1),
                        isActive
                ));
            }

            if (list.isEmpty()) {
                return false;
            }

            java.util.Collections.sort(list, (a, b) -> Integer.compare(a.getSortOrder(), b.getSortOrder()));

            boolean hasMoreTile = false;
            for (com.festival.flyer.postermaker.model.MailER_HomeCategoryModel m : list) {
                String mName = m.getName().trim().toLowerCase(java.util.Locale.US);
                String mAction = m.getActionType().trim().toLowerCase(java.util.Locale.US);
                if ("more".equals(mName) || "more".equals(mAction)
                        || "all_categories".equals(mAction) || "all_templates".equals(mAction)) {
                    hasMoreTile = true;
                    break;
                }
            }
            if (!hasMoreTile) {
                list.add(new com.festival.flyer.postermaker.model.MailER_HomeCategoryModel(
                        0, "More", "", "#F3F4F6", "#E5E7EB", "all_templates", "", "", "", Integer.MAX_VALUE, 1
                ));
            }

            LinearLayout container = findViewById(R.id.ll_categories_container);
            if (container == null) {
                return false;
            }

            container.removeAllViews();
            android.view.LayoutInflater inflater = android.view.LayoutInflater.from(this);
            float density = getResources().getDisplayMetrics().density;

            for (com.festival.flyer.postermaker.model.MailER_HomeCategoryModel item : list) {
                View chipView = inflater.inflate(R.layout.spawner_item_home_category_chip, container, false);
                FrameLayout iconBox = chipView.findViewById(R.id.fl_home_cat_icon_box);
                ImageView ivIcon = chipView.findViewById(R.id.iv_home_cat_icon);
                TextView tvName = chipView.findViewById(R.id.tv_home_cat_name);

                if (tvName != null) {
                    tvName.setText(item.getName());
                }

                if (iconBox != null) {
                    android.graphics.drawable.GradientDrawable bgDrawable = new android.graphics.drawable.GradientDrawable();
                    bgDrawable.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
                    bgDrawable.setCornerRadius(12f * density);
                    int fillColor = android.graphics.Color.parseColor("#FFFBEB");
                    int strokeColor = android.graphics.Color.parseColor("#FDE68A");
                    try {
                        if (!item.getBgColor().trim().isEmpty()) {
                            fillColor = android.graphics.Color.parseColor(item.getBgColor().trim());
                        }
                    } catch (Exception ignored) {}
                    try {
                        if (!item.getBorderColor().trim().isEmpty()) {
                            strokeColor = android.graphics.Color.parseColor(item.getBorderColor().trim());
                        }
                    } catch (Exception ignored) {}
                    bgDrawable.setColor(fillColor);
                    bgDrawable.setStroke(Math.max(1, (int) (1f * density)), strokeColor);
                    iconBox.setBackground(bgDrawable);
                }

                if (ivIcon != null) {
                    int fallbackRes = resolveFallbackCategoryIcon(item);
                    String iconUrl = item.getIconUrl().trim();
                    if (!iconUrl.isEmpty()) {
                        com.bumptech.glide.Glide.with(this)
                                .load(iconUrl)
                                .placeholder(fallbackRes)
                                .error(fallbackRes)
                                .into(ivIcon);
                    } else {
                        ivIcon.setImageResource(fallbackRes);
                    }
                    ivIcon.setContentDescription(item.getName());
                }

                chipView.setOnClickListener(v -> animateChipTap(chipView, () -> handleHomeCategoryClick(item)));
                container.addView(chipView);
            }
            return true;
        } catch (Exception e) {
            Log.e("HOME_CAT_API", "Parse error: " + e.getMessage());
            return false;
        }
    }

    private int resolveFallbackCategoryIcon(com.festival.flyer.postermaker.model.MailER_HomeCategoryModel item) {
        String lowerName = (item.getName() + " " + item.getActionType()).toLowerCase(java.util.Locale.US);
        if (lowerName.contains("wedding")) return R.drawable.spawner_ic_cat_wedding;
        if (lowerName.contains("sale") || lowerName.contains("offer")) return R.drawable.spawner_ic_cat_sale;
        if (lowerName.contains("business")) return R.drawable.spawner_ic_cat_business;
        if (lowerName.contains("birthday")) return R.drawable.spawner_ic_cat_birthday;
        if (lowerName.contains("event")) return R.drawable.spawner_ic_cat_events;
        if (lowerName.contains("more") || lowerName.contains("all_categories") || lowerName.contains("all_templates")) return R.drawable.spawner_ic_cat_more;
        return R.drawable.spawner_ic_cat_festival;
    }

    private long lastHomeCategoryClickAt = 0L;

    private void handleHomeCategoryClick(com.festival.flyer.postermaker.model.MailER_HomeCategoryModel item) {
        // One navigation per second: a quick second tap used to open the category screen twice.
        long nowMs = android.os.SystemClock.elapsedRealtime();
        if (nowMs - lastHomeCategoryClickAt < 1000L) return;
        lastHomeCategoryClickAt = nowMs;
        String actionType = item.getActionType().trim().toLowerCase(java.util.Locale.US);
        // A "More" tile that points at no category opens All Categories (it used to open the first category).
        boolean isMoreTile = "more".equalsIgnoreCase(item.getName().trim())
                && item.getCatId().trim().isEmpty() && item.getCatName().trim().isEmpty()
                && !"url".equals(actionType);
        if ("all_categories".equals(actionType) || "all_templates".equals(actionType) || "more".equals(actionType) || isMoreTile) {
            Intent intent = new Intent(MailER_PosterMainActivity.this, MailER_TemplateSelectionActivity.class);
            intent.putExtra("open_all_categories", true);
            MyApplication.showInterstitialAd(MailER_PosterMainActivity.this, () -> startActivity(intent));
            return;
        }
        if ("url".equals(actionType) && !item.getActionUrl().trim().isEmpty()) {
            try {
                com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(item.getActionUrl().trim()));
                startActivity(browserIntent);
            } catch (Exception ignored) {}
            return;
        }
        if ("background_category".equals(actionType) || "backgrounds".equals(actionType)) {
            MyApplication.showInterstitialAd(this, () -> {
                Intent intent = new Intent(this, MailER_BackgroundSelectionActivity.class);
                startActivity(intent);
            });
            return;
        }
        if ("create".equals(actionType)) {
            MyApplication.showInterstitialAd(this, () -> {
                Intent intent = new Intent(this, MailER_CreateActivity.class);
                startActivity(intent);
            });
            return;
        }

        if (!checkPermission()) {
            try {
                requestPermission();
                MailER_MaterialDialogUtils.getInstance().PermissionDialog(MailER_PosterMainActivity.this);
            } catch (ActivityNotFoundException e) {
                Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);
                startActivity(intent);
            }
            return;
        }

        String targetName = !item.getCatName().trim().isEmpty() ? item.getCatName().trim() : item.getName().trim();
        String targetCatId = item.getCatId().trim();
        MailER_AnalyticsManager.getInstance().trackCategorySelected(this, targetCatId, targetName, "home_screen");
        MyApplication.showInterstitialAd(this, () -> {
            Intent intent = new Intent(this, MailER_TemplateSelectionActivity.class);
            intent.putExtra("selected_category", targetName);
            if (!targetCatId.isEmpty()) {
                intent.putExtra("cat_id", targetCatId);
            }
            startActivity(intent);
        });
    }





    private FrameLayout bannerContainer;

    ShimmerFrameLayout shimmerFrameLayout;





    @Override

    public boolean onOptionsItemSelected(@NonNull MenuItem item) {

        return super.onOptionsItemSelected(item);

    }



    private void findByID() {
        // Home ads are loaded in onResume(), which always follows onCreate(); loading here too sent a second
        // request for the same slot before the first one had arrived.
    }



    private void loadHomeAds() {

        RelativeLayout native_banner_ad_container = findViewById(R.id.native_banner_ad_container);

        ShimmerFrameLayout shimmer_view_container = findViewById(R.id.shimmer_view_container);

        ShimmerFrameLayout shimmer_view_container_banner = findViewById(R.id.shimmer_view_container_banner);



        RelativeLayout ad_container_wrapper = findViewById(R.id.ad_container_wrapper);

        RelativeLayout rl_banner_ad = findViewById(R.id.rl_banner_ad);

        RelativeLayout rl_native_ad = findViewById(R.id.rl_native_ad);

        RelativeLayout rl_ad_banner = findViewById(R.id.rl_ad);

        RelativeLayout rl_collapsible = findViewById(R.id.rl_collapsible);

        bannerContainer = findViewById(R.id.CollapsibleContainer);

        shimmerFrameLayout = findViewById(R.id.shimmer_view_CollapsibleContainer);



        boolean hasLoadedHomeAd = MailER_LoadAds.hasLoadedAdView(rl_ad_banner)
                || MailER_LoadAds.hasLoadedAdView(bannerContainer)
                || MailER_NativeAdUtil.hasLoadedNativeAdView(native_banner_ad_container);

        if (!hasLoadedHomeAd) {
            if (ad_container_wrapper != null) ad_container_wrapper.setVisibility(View.GONE);
            if (rl_banner_ad != null) rl_banner_ad.setVisibility(View.GONE);
            if (rl_native_ad != null) rl_native_ad.setVisibility(View.GONE);
            if (rl_collapsible != null) rl_collapsible.setVisibility(View.GONE);
        }



        if (!MailER_NetworkUtils.isNetworkAvailable(this)) {

            return;

        }



        // Direct Remote Config resolution for Home Screen Ad

        boolean homeEnabled = true;

        String adType = "banner";

        String homeAdId = "";
        // Native requests must not use a banner unit, so banner_ad.ad_id and the banner fallbacks below are left out.
        String homeNativeAdId = "";



        try {

            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();

            if (rc != null) {

                String masterJson = com.festival.flyer.postermaker.utils.MailER_PreferenceClass.getMasterConfigJson(rc, this);

                if (masterJson != null && !masterJson.isEmpty()) {

                    org.json.JSONObject root = new org.json.JSONObject(masterJson);

                    if (root.has("home")) {

                        org.json.JSONObject homeObj = root.getJSONObject("home");

                        homeEnabled = homeObj.optBoolean("enabled", true);

                        adType = homeObj.optString("ad_type", "banner");

                        homeAdId = homeObj.optString("ad_id", "");
                        homeNativeAdId = homeAdId.trim();

                        if (homeObj.has("banner_ad")) {

                            org.json.JSONObject bObj = homeObj.getJSONObject("banner_ad");

                            if (bObj.has("enabled")) homeEnabled = bObj.optBoolean("enabled", homeEnabled);

                            if (bObj.has("ad_id") && !bObj.optString("ad_id").trim().isEmpty()) {

                                homeAdId = bObj.optString("ad_id").trim();

                            }

                        }

                    }

                }

                if (rc.getValue("home_ad_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {

                    homeEnabled = rc.getBoolean("home_ad_enabled");

                }

                if (rc.getValue("home_ad_type").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {

                    adType = rc.getString("home_ad_type");

                }

                if (rc.getValue("home_ad_id").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {

                    String rId = rc.getString("home_ad_id");

                    if (!rId.trim().isEmpty()) homeAdId = homeNativeAdId = rId.trim();

                }

            }

        } catch (Exception e) {

            Log.e("[ADS_LOG]", "Error reading home remote config: " + e.getMessage());

        }



        if (homeAdId.isEmpty()) {

            homeAdId = preferenceClass.getAdsId("HomeBannerAdunitID");

        }

        if (homeAdId.isEmpty()) {

            homeAdId = preferenceClass.getAdsId("BannerAdunitID");

        }



        if (!homeEnabled || "none".equalsIgnoreCase(adType) || "off".equalsIgnoreCase(adType) || "false".equalsIgnoreCase(adType)) {

            Log.d("[ADS_LOG]", "Home ad is disabled via remote config");

            if (ad_container_wrapper != null) ad_container_wrapper.setVisibility(View.GONE);

            return;

        }



        Log.d("[ADS_LOG]", "Loading Home Ad. Type: " + adType + ", ID: " + homeAdId);



        if ("collapsible".equalsIgnoreCase(adType)) {

            if (rl_collapsible != null) rl_collapsible.setVisibility(View.VISIBLE);

            if (ad_container_wrapper != null) ad_container_wrapper.setVisibility(View.VISIBLE);

            MailER_LoadAds.loadCollapsibleBanner(this, bannerContainer, findViewById(R.id.rl_ad), shimmerFrameLayout, homeAdId);

        } else if ("native".equalsIgnoreCase(adType)) {

            if (rl_native_ad != null) rl_native_ad.setVisibility(View.VISIBLE);

            if (ad_container_wrapper != null) ad_container_wrapper.setVisibility(View.VISIBLE);

            loadNativeAd(native_banner_ad_container, this, shimmer_view_container, homeNativeAdId);

        } else {

            // Default: banner

            if (rl_banner_ad != null) rl_banner_ad.setVisibility(View.VISIBLE);

            if (ad_container_wrapper != null) ad_container_wrapper.setVisibility(View.VISIBLE);

            MailER_LoadAds.loadAdmobBannerAd(this, rl_ad_banner, shimmer_view_container_banner, homeAdId);

        }

    }





    public void nextActivity(Class<? extends Activity> activity) {

        MyApplication.showInterstitialAd(this, () -> startIntent1(activity));

    }



    private void startIntent1(Class<? extends Activity> activity) {

        if (activityIndex == 1) {

            Intent intent = new Intent(MailER_PosterMainActivity.this, activity);

            intent.putExtra("mode", "bg");

            startActivity(intent);

            return;

        }

        startActivity(new Intent(MailER_PosterMainActivity.this, activity));

    }





    private void checkAccess() {



        if (Build.VERSION.SDK_INT > 21 && !checkPermission()) {

            requestPermission();

        } else {



        }

    }



    private void requestPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.CAMERA
            }, 1);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.CAMERA
            }, 1);
        }
    }

    private boolean checkPermission() {
        // Gates Home navigation (Create, Templates, Backgrounds...). Browsing and editing do not need the
        // camera, and every screen that opens the camera asks for CAMERA itself right before using it, so
        // CAMERA is no longer required here (it used to block all of Home for users who denied it).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return true;
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int read = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE);
            return read == 0;
        }
        return true;
    }



    @Override

    protected void onPause() {

        super.onPause();

        stopDraftCardAnim();

        sliderHandler.removeCallbacks(sliderRunnable);

        if (searchHintHandler != null && searchHintRunnable != null) {

            searchHintHandler.removeCallbacks(searchHintRunnable);

        }

    }



    private boolean isHomeVisible() {
        return getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED);
    }

    private android.animation.AnimatorSet draftCardAnim;

    /** Card slides in once when it appears; the arrow and thumbnail then move gently while Home is visible. */
    private void animateDraftCard(View card, boolean appearing) {
        stopDraftCardAnim();
        long delay = 0L;
        if (appearing) {
            float shift = 24f * getResources().getDisplayMetrics().density;
            card.setAlpha(0f);
            card.setTranslationY(shift);
            card.setScaleX(0.94f);
            card.setScaleY(0.94f);
            card.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
                    .setStartDelay(150L).setDuration(450L)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(1.1f)).start();
            delay = 700L;
        }
        View go = findViewById(R.id.img_draft_go);
        View thumb = findViewById(R.id.img_continue_draft);
        float nudge = 4f * getResources().getDisplayMetrics().density;
        android.animation.ObjectAnimator arrow = android.animation.ObjectAnimator.ofFloat(go, View.TRANSLATION_X, 0f, nudge);
        android.animation.ObjectAnimator thumbX = android.animation.ObjectAnimator.ofFloat(thumb, View.SCALE_X, 1f, 1.06f);
        android.animation.ObjectAnimator thumbY = android.animation.ObjectAnimator.ofFloat(thumb, View.SCALE_Y, 1f, 1.06f);
        for (android.animation.ObjectAnimator a : new android.animation.ObjectAnimator[]{arrow, thumbX, thumbY}) {
            a.setDuration(a == arrow ? 650L : 1300L);
            a.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            a.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        }
        draftCardAnim = new android.animation.AnimatorSet();
        draftCardAnim.playTogether(arrow, thumbX, thumbY);
        draftCardAnim.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        draftCardAnim.setStartDelay(delay);
        draftCardAnim.start();
    }

    private void stopDraftCardAnim() {
        if (draftCardAnim != null) {
            draftCardAnim.cancel();
            draftCardAnim = null;
        }
    }

    /** Offers the poster the user worked on last (saved or draft); closing the card hides it until there is a newer one. */
    private void showContinueDraftCard() {
        final View card = findViewById(R.id.card_continue_draft);
        if (card == null) return;
        com.festival.flyer.postermaker.utils.MailER_DesignStore.IO.execute(() -> {
            final com.festival.flyer.postermaker.components.MailER_TemplateInfo draft =
                    com.festival.flyer.postermaker.utils.MailER_DesignStore.latest(getApplicationContext());
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                final MailER_PreferenceClass pref = new MailER_PreferenceClass(this);
                if (draft == null || String.valueOf(draft.getTEMP_PATH()).equals(pref.getDataType("closed_draft_card", ""))) {
                    stopDraftCardAnim();
                    card.setVisibility(View.GONE);
                    return;
                }
                // If the preview file is missing, the design's own background still shows which poster it is
                String preview = draft.getTHUMB_URI();
                if (preview == null || !new java.io.File(preview).exists()) preview = draft.getFRAME_NAME();
                com.bumptech.glide.Glide.with(this).load(preview).into((ImageView) findViewById(R.id.img_continue_draft));
                boolean appearing = card.getVisibility() != View.VISIBLE;
                card.setVisibility(View.VISIBLE);
                if (getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                    animateDraftCard(card, appearing);
                }
                card.setOnClickListener(v -> {
                    if (MailER_NetworkUtils.isNetworkAvailable(this)) {
                        MailER_PosterEditActivity.openDesign(this, draft.getTEMPLATE_ID());
                    } else {
                        android.widget.Toast.makeText(this, "Make sure you are connected to internet!!", android.widget.Toast.LENGTH_SHORT).show();
                    }
                });
                findViewById(R.id.btn_close_draft).setOnClickListener(v -> {
                    pref.setDataType("closed_draft_card", String.valueOf(draft.getTEMP_PATH()));
                    stopDraftCardAnim();
                    card.animate().alpha(0f).scaleX(0.94f).scaleY(0.94f).setStartDelay(0L).setDuration(200L)
                            .withEndAction(() -> {
                                card.setVisibility(View.GONE);
                                card.setAlpha(1f);
                            }).start();
                });
            });
        });
    }

    @Override

    protected void onResume() {
        super.onResume();

        MailER_PreferenceClass pref = new MailER_PreferenceClass(this);
        int uAv = pref.getInt("UpdateAvailable", 0);
        int fUp = pref.getInt("ForceUpdate", 0);
        String fbVer = pref.getDataType("UpdateVersionName", "0");
        if (uAv == 1 && fUp == 1 && MailER_SplashScreen.isVersionHigher(fbVer, com.festival.flyer.postermaker.BuildConfig.VERSION_NAME)) {
            Intent intent = new Intent(this, MailER_SplashScreen.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        isCategoryTransitioning = false;

        if (sliderHandler != null && sliderRunnable != null) {

            sliderHandler.removeCallbacks(sliderRunnable);

            sliderHandler.postDelayed(sliderRunnable, 3000);

        }

        if (searchHintHandler != null && searchHintRunnable != null) {

            searchHintHandler.removeCallbacks(searchHintRunnable);

            searchHintHandler.postDelayed(searchHintRunnable, 2800);

        }

        updateNotificationBadge();
        showContinueDraftCard();

        loadHomeAds();

    }



    private void setupAnimatedSearchBar() {

        View cardSearchBar = findViewById(R.id.card_search_bar);

        tsSearchHints = findViewById(R.id.ts_search_hints);
        updateFestivalSearchHints();



        if (tsSearchHints != null) {

            tsSearchHints.setFactory(() -> {

                android.widget.TextView tv = new android.widget.TextView(MailER_PosterMainActivity.this);

                tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(com.intuit.ssp.R.dimen._12ssp));

                tv.setTextColor(android.graphics.Color.parseColor("#757575"));

                tv.setMaxLines(1);

                tv.setEllipsize(android.text.TextUtils.TruncateAt.END);

                try {

                    tv.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(MailER_PosterMainActivity.this, R.font.spawner_visbyroundcf_medium));

                } catch (Exception ignored) {}

                return tv;

            });



            tsSearchHints.setInAnimation(this, R.anim.spawner_hint_slide_in_bottom);

            tsSearchHints.setOutAnimation(this, R.anim.spawner_hint_slide_out_top);

            tsSearchHints.setCurrentText(searchHints[0]);

        }



        if (cardSearchBar != null) {

            cardSearchBar.setOnClickListener(v -> {

                com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logButtonClick(MailER_PosterMainActivity.this, "Home_SearchBar", "HomeScreen");

                Intent intent = new Intent(MailER_PosterMainActivity.this, MailER_SearchActivity.class);

                startActivity(intent);

            });

        }

    }



    private void updateNotificationBadge() {

        View badgeView = findViewById(R.id.view_notif_badge);

        if (badgeView != null) {

            boolean hasUnread = com.festival.flyer.postermaker.utils.MailER_NotificationHelper.hasUnreadNotifications(this);

            badgeView.setVisibility(hasUnread ? View.VISIBLE : View.GONE);

        }

    }



    private void fetchHeroBanners() {

        heroViewPager = findViewById(R.id.hero_viewpager);

        heroIndicatorLayout = findViewById(R.id.hero_indicator_layout);

        ShimmerFrameLayout shimmerHero = findViewById(R.id.shimmer_hero_container);



        // 1. Instant Cache Load

        String cachedHero = com.festival.flyer.postermaker.utils.MailER_AppCacheManager.getHeroBanners(this);

        boolean hasCache = false;

        if (cachedHero != null && !cachedHero.trim().isEmpty()) {

            hasCache = parseAndDisplayHeroBanners(cachedHero);

            if (hasCache) {

                if (shimmerHero != null) {

                    shimmerHero.stopShimmer();

                    shimmerHero.setVisibility(View.GONE);

                }

                if (heroViewPager != null) {

                    heroViewPager.setVisibility(View.VISIBLE);

                }

            }

        }



        if (!hasCache) {

            if (shimmerHero != null) {

                shimmerHero.startShimmer();

                shimmerHero.setVisibility(View.VISIBLE);

            }

            if (heroViewPager != null) {

                heroViewPager.setVisibility(View.GONE);

            }

        }

        

        // 2. Background Network Sync

        String url = "https://cygnux.in/postermaker/api/v1/poster/hero";

        Log.e("HERO_API", "Requesting URL: " + url);



        final boolean finalHasCache = hasCache;

        StringRequest request = new StringRequest(Request.Method.POST, url, response -> {

            Log.e("HERO_API", "Response SUCCESS: " + response);

            boolean parsed = parseAndDisplayHeroBanners(response);

            if (parsed) {

                com.festival.flyer.postermaker.utils.MailER_AppCacheManager.saveHeroBanners(this, response);

                if (shimmerHero != null) {

                    shimmerHero.stopShimmer();

                    shimmerHero.setVisibility(View.GONE);

                }

                if (heroViewPager != null) {

                    heroViewPager.setVisibility(View.VISIBLE);

                }

            }

        }, error -> {

            Log.e("HERO_API", "Response ERROR: " + error.getMessage());

            if (!finalHasCache) {

                if (shimmerHero != null) {

                    shimmerHero.stopShimmer();

                    shimmerHero.setVisibility(View.GONE);

                }

                if (heroViewPager != null) {

                    heroViewPager.setVisibility(View.VISIBLE);

                }

            }

        }) {

            @Override

            protected Map<String, String> getParams() {

                Map<String, String> params = new HashMap<>();

                params.put("device", "1");

                params.put("key", preferenceClass.getDataType("field_0"));

                return params;

            }

        };

        com.festival.flyer.postermaker.utils.MailER_VolleyQueue.get(this).add(request);

    }



    private boolean parseAndDisplayHeroBanners(String response) {

        try {

            JSONObject jsonObject = new JSONObject(response);

            if (jsonObject.getString("error").equals("1")) {

                JSONArray dataArray = jsonObject.getJSONArray("data");

                List<MailER_HeroBannerModel> list = new ArrayList<>();

                for (int i = 0; i < dataArray.length(); i++) {

                    JSONObject obj = dataArray.getJSONObject(i);

                    list.add(new MailER_HeroBannerModel(

                            obj.getString("id"),

                            obj.getString("banner_image"),

                            obj.getString("action_url")

                    ));

                }



                if (list.isEmpty()) return false;

                

                dynamicHeroAdapter = new MailER_DynamicHeroAdapter(this, list, item -> {

                    String action = item.getAction_url();

                    if (action != null && action.startsWith("category/")) {

                        String catId = action.replace("category/", "");
                        MailER_AnalyticsManager.getInstance().trackCategorySelected(this, 0, catId, "home_screen");

                        MyApplication.showInterstitialAd(this, () -> {

                            Intent intent = new Intent(this, MailER_TemplateSelectionActivity.class);

                            intent.putExtra("selected_category", catId);

                            startActivity(intent);

                        });

                    }

                });



                heroViewPager.setAdapter(dynamicHeroAdapter);



                // Pause-on-Touch and Gesture Isolation for Hero ViewPager
                View rvChild = heroViewPager.getChildAt(0);
                if (rvChild instanceof RecyclerView) {
                    ((RecyclerView) rvChild).setOverScrollMode(View.OVER_SCROLL_NEVER);
                    rvChild.setOnTouchListener((v, event) -> {
                        int action = event.getActionMasked();
                        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                            sliderHandler.removeCallbacks(sliderRunnable);
                            if (v.getParent() != null) {
                                v.getParent().requestDisallowInterceptTouchEvent(true);
                            }
                            if (swipeRefreshLayout != null) {
                                swipeRefreshLayout.setEnabled(false);
                            }
                        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                            sliderHandler.removeCallbacks(sliderRunnable);
                            sliderHandler.postDelayed(sliderRunnable, 3500);
                            if (v.getParent() != null) {
                                v.getParent().requestDisallowInterceptTouchEvent(false);
                            }
                            if (swipeRefreshLayout != null && !swipeRefreshLayout.isRefreshing()) {
                                swipeRefreshLayout.setEnabled(true);
                            }
                        }
                        return false;
                    });
                }

                setupSliderIndicators(list.size());
                setCurrentIndicator(0);
                
                sliderRunnable = new Runnable() {
                    @Override
                    public void run() {
                        if (heroViewPager.getAdapter() != null && heroViewPager.getAdapter().getItemCount() > 0) {
                            int nextItem = heroViewPager.getCurrentItem() + 1;
                            if (nextItem >= heroViewPager.getAdapter().getItemCount()) {
                                nextItem = 0;
                            }
                            heroViewPager.setCurrentItem(nextItem, true);
                        }
                    }
                };

                if (heroPageChangeCallback != null) {
                    heroViewPager.unregisterOnPageChangeCallback(heroPageChangeCallback);
                }
                heroPageChangeCallback = new ViewPager2.OnPageChangeCallback() {
                    @Override
                    public void onPageScrollStateChanged(int state) {
                        super.onPageScrollStateChanged(state);
                        if (swipeRefreshLayout != null && !swipeRefreshLayout.isRefreshing()) {
                            swipeRefreshLayout.setEnabled(state == ViewPager2.SCROLL_STATE_IDLE);
                        }
                    }

                    @Override
                    public void onPageSelected(int position) {
                        super.onPageSelected(position);
                        setCurrentIndicator(position);
                        sliderHandler.removeCallbacks(sliderRunnable);
                        if (isHomeVisible()) sliderHandler.postDelayed(sliderRunnable, 3500);
                    }
                };
                heroViewPager.registerOnPageChangeCallback(heroPageChangeCallback);

                

                sliderHandler.removeCallbacks(sliderRunnable);

                if (isHomeVisible()) sliderHandler.postDelayed(sliderRunnable, 3500); // onResume() starts it otherwise

                return true;

            }

        } catch (Exception e) {

            Log.e("HERO_API", "Parsing error: " + e.getMessage());

        }

        return false;

    }



    private void fetchTrendingFestivals() {

        RecyclerView rvTrending = findViewById(R.id.rv_trending_festivals);

        ShimmerFrameLayout shimmerTrending = findViewById(R.id.shimmer_trending_container);



        // 1. Instant Cache Load

        String cachedTrending = com.festival.flyer.postermaker.utils.MailER_AppCacheManager.getTrendingFestivals(this);

        boolean hasCache = false;

        if (cachedTrending != null && !cachedTrending.trim().isEmpty()) {

            hasCache = parseAndDisplayTrendingFestivals(cachedTrending);

            if (hasCache) {

                if (shimmerTrending != null) {

                    shimmerTrending.stopShimmer();

                    shimmerTrending.setVisibility(View.GONE);

                }

                if (rvTrending != null) {

                    rvTrending.setVisibility(View.VISIBLE);

                }

            }

        }



        if (!hasCache) {

            if (shimmerTrending != null) {

                shimmerTrending.startShimmer();

                shimmerTrending.setVisibility(View.VISIBLE);

            }

            if (rvTrending != null) {

                rvTrending.setVisibility(View.GONE);

            }

        }

        

        // 2. Background Network Sync

        String url = "https://cygnux.in/postermaker/api/v1/poster/trending";

        Log.e("TRENDING_API", "Requesting URL: " + url);



        final boolean finalHasCache = hasCache;

        StringRequest request = new StringRequest(Request.Method.POST, url, response -> {

            Log.e("TRENDING_API", "Response SUCCESS: " + response);

            boolean parsed = parseAndDisplayTrendingFestivals(response);

            if (parsed) {

                com.festival.flyer.postermaker.utils.MailER_AppCacheManager.saveTrendingFestivals(this, response);

                if (shimmerTrending != null) {

                    shimmerTrending.stopShimmer();

                    shimmerTrending.setVisibility(View.GONE);

                }

                if (rvTrending != null) {

                    rvTrending.setVisibility(View.VISIBLE);

                }

            }

        }, error -> {

            Log.e("TRENDING_API", "Response ERROR: " + error.getMessage());

            if (!finalHasCache) {

                if (shimmerTrending != null) {

                    shimmerTrending.stopShimmer();

                    shimmerTrending.setVisibility(View.GONE);

                }

                if (rvTrending != null) {

                    rvTrending.setVisibility(View.VISIBLE);

                }

            }

            error.printStackTrace();

        }) {

            @Override

            protected Map<String, String> getParams() {

                Map<String, String> params = new HashMap<>();

                params.put("device", "1");

                params.put("key", preferenceClass.getDataType("field_0"));

                Log.e("TRENDING_API", "Params sent: " + params.toString());

                return params;

            }

        };

        com.festival.flyer.postermaker.utils.MailER_VolleyQueue.get(this).add(request);

    }



    private boolean parseAndDisplayTrendingFestivals(String response) {

        try {

            JSONObject jsonObject = new JSONObject(response);

            if (jsonObject.getString("error").equals("1")) {

                JSONArray dataArray = jsonObject.getJSONArray("data");

                List<MailER_TrendingFestivalModel> list = new ArrayList<>();

                for (int i = 0; i < dataArray.length(); i++) {

                    JSONObject obj = dataArray.getJSONObject(i);

                    list.add(new MailER_TrendingFestivalModel(

                            obj.getString("cat_id"),

                            obj.getString("cat_name"),

                            obj.getString("banner_image")

                    ));

                }



                if (list.isEmpty()) return false;



                RecyclerView rvTrending = findViewById(R.id.rv_trending_festivals);

                if (rvTrending != null) {

                    rvTrending.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));

                    MailER_TrendingFestivalAdapter adapter = new MailER_TrendingFestivalAdapter(this, list, item -> {

                        MyApplication.showInterstitialAd(this, () -> {

                            MailER_AnalyticsManager.getInstance().trackCategorySelected(this, item.getCat_id(), item.getCat_name(), "home_screen");
                            Intent intent = new Intent(this, MailER_TemplateSelectionActivity.class);

                            intent.putExtra("selected_category", item.getCat_name());

                            intent.putExtra("cat_id", item.getCat_id());

                            startActivity(intent);

                        });

                    });

                    rvTrending.setAdapter(adapter);

                }

                return true;

            }

        } catch (Exception e) {

            Log.e("TRENDING_API", "Parsing error: " + e.getMessage());

        }

        return false;

    }







    private void setupSliderIndicators(int count) {

        heroIndicatorLayout.removeAllViews();

        int activeWidth = getResources().getDimensionPixelSize(com.intuit.sdp.R.dimen._18sdp);

        int inactiveWidth = getResources().getDimensionPixelSize(com.intuit.sdp.R.dimen._6sdp);

        int height = getResources().getDimensionPixelSize(com.intuit.sdp.R.dimen._5sdp);

        int margin = getResources().getDimensionPixelSize(com.intuit.sdp.R.dimen._3sdp);



        for (int i = 0; i < count; i++) {

            ImageView indicator = new ImageView(this);

            int width = (i == 0) ? activeWidth : inactiveWidth;

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width, height);

            lp.setMargins(margin, 0, margin, 0);

            indicator.setLayoutParams(lp);

            indicator.setImageDrawable(ContextCompat.getDrawable(this,

                    (i == 0) ? R.drawable.spawner_dot_selected : R.drawable.spawner_dot_unselected));

            heroIndicatorLayout.addView(indicator);

        }

        previousIndicatorIndex = 0;

    }



    private void setCurrentIndicator(int index) {

        int childCount = heroIndicatorLayout.getChildCount();

        if (index < 0 || index >= childCount) return;



        int activeWidth = getResources().getDimensionPixelSize(com.intuit.sdp.R.dimen._18sdp);

        int inactiveWidth = getResources().getDimensionPixelSize(com.intuit.sdp.R.dimen._6sdp);



        for (int i = 0; i < childCount; i++) {

            View view = heroIndicatorLayout.getChildAt(i);

            if (!(view instanceof ImageView)) continue;

            ImageView iv = (ImageView) view;



            if (i == index) {

                iv.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.spawner_dot_selected));

                animateIndicatorWidth(iv, iv.getWidth() > 0 ? iv.getWidth() : inactiveWidth, activeWidth);

            } else if (i == previousIndicatorIndex) {

                iv.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.spawner_dot_unselected));

                animateIndicatorWidth(iv, iv.getWidth() > 0 ? iv.getWidth() : activeWidth, inactiveWidth);

            } else {

                iv.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.spawner_dot_unselected));

                ViewGroup.LayoutParams lp = iv.getLayoutParams();

                if (lp.width != inactiveWidth) {

                    lp.width = inactiveWidth;

                    iv.setLayoutParams(lp);

                }

            }

        }

        previousIndicatorIndex = index;

    }



    private void animateIndicatorWidth(final View view, int fromWidth, int toWidth) {

        ValueAnimator anim = ValueAnimator.ofInt(fromWidth, toWidth);

        anim.setDuration(250);

        anim.setInterpolator(new android.view.animation.DecelerateInterpolator());

        anim.addUpdateListener(animation -> {

            ViewGroup.LayoutParams lp = view.getLayoutParams();

            lp.width = (int) animation.getAnimatedValue();

            view.setLayoutParams(lp);

        });

        anim.start();

    }



    

    @Override

    protected void onDestroy() {
        super.onDestroy();
        sliderHandler.removeCallbacksAndMessages(null);
        if (searchHintHandler != null) searchHintHandler.removeCallbacksAndMessages(null);
        if (trendingHandler != null) trendingHandler.removeCallbacksAndMessages(null);
        try {
            MailER_LoadAds.destroyExistingBannerView(findViewById(R.id.rl_ad));
            MailER_LoadAds.destroyExistingBannerView(findViewById(R.id.CollapsibleContainer));
            MailER_NativeAdUtil.destroyNativeAd(findViewById(R.id.native_banner_ad_container));
        } catch (Exception ignored) {}
    }


    private void registerFCMTokenWithBackend(String token) {
        if (token == null || token.isEmpty()) return;
        try {
            String deviceId = android.provider.Settings.Secure.getString(getContentResolver(),
                    android.provider.Settings.Secure.ANDROID_ID);
            String url = "https://cygnux.in/postermaker/API/V1/DeviceToken/register";

            com.android.volley.toolbox.StringRequest request = new com.android.volley.toolbox.StringRequest(
                    com.android.volley.Request.Method.POST, url,
                    response -> android.util.Log.d("FCM_BACKEND", "FCM token registered with backend: " + response),
                    error -> android.util.Log.e("FCM_BACKEND", "Failed to register FCM token with backend", error)
            ) {
                @Override
                protected java.util.Map<String, String> getParams() {
                    java.util.Map<String, String> params = new java.util.HashMap<>();
                    params.put("device_id", deviceId != null ? deviceId : "unknown_android_" + System.currentTimeMillis());
                    params.put("fcm_token", token);
                    params.put("app_version", com.festival.flyer.postermaker.BuildConfig.VERSION_NAME);
                    params.put("language", "en");
                    params.put("is_test_device", com.festival.flyer.postermaker.BuildConfig.DEBUG ? "1" : "0");
                    return params;
                }
            };
            com.festival.flyer.postermaker.utils.MailER_VolleyQueue.get(this).add(request);
        } catch (Exception e) {
            android.util.Log.e("FCM_BACKEND", "Error registering FCM token", e);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationIntent(intent);
    }

    private void handleNotificationIntent(Intent intent) {
        if (intent == null || !intent.getBooleanExtra("is_from_notification", false)) {
            return;
        }
        intent.removeExtra("is_from_notification"); // handled: a later recreation must not open the target again

        String campaignId = intent.getStringExtra("campaign_id");
        boolean alreadyTracked = intent.getBooleanExtra("notification_open_tracked", false);
        if (!alreadyTracked && campaignId != null && !campaignId.trim().isEmpty()) {
            com.festival.flyer.postermaker.utils.MailER_NotificationHelper.trackNotificationEvent(this, campaignId, "OPENED");
        }

        String targetScreen = intent.getStringExtra("target_screen");
        if (targetScreen != null) {
            targetScreen = targetScreen.trim().toLowerCase();
            if (targetScreen.equals("notifications") || targetScreen.equals("notification_center")) {
                nextActivity(MailER_NotificationActivity.class);
            } else if (targetScreen.equals("create")) {
                nextActivity(MailER_CreateActivity.class);
            } else if (targetScreen.equals("custom_category") || targetScreen.equals("category_detail")) {
                nextActivity(MailER_CustomCategoryActivity.class);
            } else if (targetScreen.equals("business_profile")) {
                nextActivity(com.festival.flyer.postermaker.makeityours.auto.MailER_BusinessProfileActivity.class);
            }
        }
    }
}

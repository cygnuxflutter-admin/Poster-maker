package com.festival.flyer.postermaker.activities;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import com.festival.flyer.postermaker.utils.MailER_BottomNavHelper;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.festival.flyer.postermaker.BuildConfig;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.MyApplication;
import com.festival.flyer.postermaker.adapter.MailER_ColorPelleteAdapter;
import com.festival.flyer.postermaker.threadTask.MailER_SaveBitmapTask;
import com.festival.flyer.postermaker.utils.MailER_NetworkUtils;
import com.yalantis.ucrop.UCrop;
import com.yalantis.ucrop.model.AspectRatio;

import java.io.File;
import java.util.Objects;

import yuku.ambilwarna.AmbilWarnaDialog;

public class MailER_CreateActivity extends AppCompatActivity {

    private String path;
    public File camera_file;
    public int CAMERA_INTENT = 1001;
    public int GALLERY_INTENT = 1002;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.spawner_activity_create);
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                com.festival.flyer.postermaker.MyApplication.showBackPressInterstitialAd(MailER_CreateActivity.this, () -> finish());
            }
        });

        MailER_BottomNavHelper.setupBottomNav(this, R.id.tab_create);


        findViewById(R.id.ic_back).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackScreenBack(this, "create_screen", "previous");
            getOnBackPressedDispatcher().onBackPressed();
        });

        findViewById(R.id.btn_gallery).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackButtonClick(this, "create_from_gallery", "create_screen");
            com.festival.flyer.postermaker.MyApplication.showInterstitialAd(this, this::openPhotoGallery);
        });
        findViewById(R.id.btn_camera).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackButtonClick(this, "create_from_camera", "create_screen");
            com.festival.flyer.postermaker.MyApplication.showInterstitialAd(this, this::openCamera);
        });
        findViewById(R.id.btn_colors).setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackButtonClick(this, "create_from_colors", "create_screen");
            com.festival.flyer.postermaker.MyApplication.showInterstitialAd(this, this::openColorDialog);
        });

                loadRemoteConfigAds();
    }

    private void loadRemoteConfigAds() {
        android.widget.RelativeLayout btm = findViewById(R.id.btm);
        if (btm == null) return;

        if (!com.festival.flyer.postermaker.utils.MailER_NetworkUtils.isNetworkAvailable(this)) {
            btm.setVisibility(android.view.View.GONE);
            return;
        }

        com.festival.flyer.postermaker.utils.MailER_PreferenceClass preferenceClass = new com.festival.flyer.postermaker.utils.MailER_PreferenceClass(this);
        boolean isBannerEnabled = preferenceClass.getBoolean("create_banner_ad_enabled", preferenceClass.getAdsStatus("CreateScreen_BannerAD") != 0);
        String bannerType = preferenceClass.getDataType("create_banner_ad_type", "banner");
        String customAdId = preferenceClass.getAdsId("create_banner_ad_id");

        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                if (rc.getValue("create_banner_ad_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    isBannerEnabled = rc.getBoolean("create_banner_ad_enabled");
                }
                if (rc.getValue("create_banner_ad_type").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    bannerType = rc.getString("create_banner_ad_type");
                }
                if (rc.getValue("create_banner_ad_id").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    String remoteId = rc.getString("create_banner_ad_id");
                    if (!remoteId.trim().isEmpty()) customAdId = remoteId.trim();
                }
            }
        } catch (Exception ignored) {}

        if (bannerType == null || bannerType.trim().isEmpty()) {
            bannerType = "banner";
        }

        if (!isBannerEnabled || "none".equalsIgnoreCase(bannerType) || "false".equalsIgnoreCase(bannerType)) {
            btm.setVisibility(android.view.View.GONE);
            return;
        }

        android.widget.RelativeLayout rl_collapsible = findViewById(R.id.rl_collapsible);
        android.widget.FrameLayout collapsibleContainer = findViewById(R.id.CollapsibleContainer);
        com.facebook.shimmer.ShimmerFrameLayout shimmerCollapsible = findViewById(R.id.shimmer_view_CollapsibleContainer);

        android.widget.RelativeLayout rl_banner_ad = findViewById(R.id.rl_banner_ad);
        android.widget.RelativeLayout rl_ad = findViewById(R.id.rl_ad);
        com.facebook.shimmer.ShimmerFrameLayout shimmer_view_container = findViewById(R.id.shimmer_view_container);

        if (btm != null) btm.setVisibility(android.view.View.GONE);
        if ("collapsible".equalsIgnoreCase(bannerType) && collapsibleContainer != null) {
            if (rl_banner_ad != null) rl_banner_ad.setVisibility(android.view.View.GONE);
            if (rl_collapsible != null) rl_collapsible.setVisibility(android.view.View.GONE);
            com.festival.flyer.postermaker.adManager.MailER_LoadAds.loadCollapsibleBanner(this, collapsibleContainer, rl_ad, shimmerCollapsible, customAdId);
        } else {
            if (rl_collapsible != null) rl_collapsible.setVisibility(android.view.View.GONE);
            if (rl_banner_ad != null) rl_banner_ad.setVisibility(android.view.View.GONE);
            com.festival.flyer.postermaker.adManager.MailER_LoadAds.loadAdmobBannerAd(this, rl_ad, shimmer_view_container, customAdId);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @androidx.annotation.NonNull String[] permissions,
                                           @androidx.annotation.NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                android.widget.Toast.makeText(this, "Camera permission is needed to take a photo", android.widget.Toast.LENGTH_SHORT).show();
            }
        }
    }

    public void openPhotoGallery() {
        com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();
        Intent intent = new Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, GALLERY_INTENT);
    }

    private static final int CAMERA_PERMISSION_REQUEST = 3101;

    public void openCamera() {
        // Ask for the camera when the user actually picks Camera (not upfront during onboarding).
        if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            androidx.core.app.ActivityCompat.requestPermissions(this,
                    new String[]{android.Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST);
            return;
        }
        com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();
        Intent intent = new Intent("android.media.action.IMAGE_CAPTURE");
        camera_file = new File(getCacheDir(), ".temp.jpg");
        intent.putExtra(MediaStore.EXTRA_OUTPUT,
                FileProvider.getUriForFile(this, BuildConfig.APPLICATION_ID + ".provider", camera_file));
        try {
            startActivityForResult(intent, CAMERA_INTENT);
        } catch (android.content.ActivityNotFoundException | SecurityException e) {
            android.widget.Toast.makeText(this, "Camera not available", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    public void openColorDialog() {
        Dialog dialogColor = new Dialog(this, R.style.DialogTheme);
        dialogColor.setContentView(R.layout.spawner_color_pallete_layout);
        Objects.requireNonNull(dialogColor.getWindow()).getAttributes().windowAnimations = R.style.DialogAnimation_2;
        dialogColor.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);

        ImageView tvBack = dialogColor.findViewById(R.id.tv_back);
        tvBack.setOnClickListener(v -> dialogColor.dismiss());

        ImageView tvCustom = dialogColor.findViewById(R.id.tv_custom);
        tvCustom.setOnClickListener(v -> {
            dialogColor.dismiss();
            openColorPicker();
        });

        RecyclerView rvSubList = dialogColor.findViewById(R.id.rv_sub_list);
        rvSubList.setLayoutManager(new GridLayoutManager(this, 3));

        DisplayMetrics displayMetrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
        float screenDensity = getResources().getDisplayMetrics().density;
        int screenWidth = (displayMetrics).widthPixels;
        int cellWidth = (int) (screenWidth - (42 * screenDensity)) / 3;
        int cellHeight = (700 * cellWidth) / 507;

        MailER_ColorPelleteAdapter colorListAdapter = new MailER_ColorPelleteAdapter(this, cellWidth, cellHeight, (colorCode) -> {
            Bitmap bitmap = Bitmap.createBitmap(480, 800, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(Color.parseColor(colorCode));
            new MailER_SaveBitmapTask(bitmap, new File(getCacheDir(), ".temp.jpg").getPath(), new MailER_SaveBitmapTask.OnColorBitmapListener() {
                @Override
                public void onDownloadComplete() {
                    startCrop(Uri.fromFile(new File(getCacheDir(), ".temp.jpg")));
                }
                @Override
                public void onError() { }
            }).execute();
        });

        rvSubList.setAdapter(colorListAdapter);
        dialogColor.show();
    }

    private void openColorPicker() {
        new AmbilWarnaDialog(this, Color.CYAN, new AmbilWarnaDialog.OnAmbilWarnaListener() {
            public void onOk(AmbilWarnaDialog dialog, int color) {
                Bitmap bitmap = Bitmap.createBitmap(480, 800, Bitmap.Config.ARGB_8888);
                bitmap.eraseColor(color);
                new MailER_SaveBitmapTask(bitmap, new File(getCacheDir(), ".temp.jpg").getPath(), new MailER_SaveBitmapTask.OnColorBitmapListener() {
                    @Override
                    public void onDownloadComplete() {
                        startCrop(Uri.fromFile(new File(getCacheDir(), ".temp.jpg")));
                    }
                    @Override
                    public void onError() { }
                }).execute();
            }
            public void onCancel(AmbilWarnaDialog dialog) { }
        }).show();
    }

    public void startCrop(@NonNull Uri uri) {
        String destinationFileName = "SampleCropImage.png";
        UCrop uCrop = UCrop.of(uri, Uri.fromFile(new File(getCacheDir(), destinationFileName)));
        
        UCrop.Options options = new UCrop.Options();
        options.setToolbarColor(Color.parseColor("#7B2FF7")); // Primary Purple
        options.setStatusBarColor(Color.parseColor("#5A18C9")); // Darker Purple
        options.setToolbarWidgetColor(Color.WHITE);
        options.setActiveControlsWidgetColor(Color.parseColor("#7B2FF7")); // Replaces Orange with Purple
        options.setRootViewBackgroundColor(Color.WHITE); // Cleaner background
        options.setCropFrameColor(Color.WHITE); // White crop frame
        options.setCropGridColor(Color.WHITE); // White grid
        
        options.setAspectRatioOptions(1,
                new AspectRatio("1:1", 1, 1),
                new AspectRatio("3:2", 3, 2),
                new AspectRatio("2:3", 2, 3),
                new AspectRatio("4:3", 4, 3),
                new AspectRatio("3:4", 3, 4),
                new AspectRatio("16:9", 16, 9),
                new AspectRatio("5:4", 5, 4),
                new AspectRatio("4:5", 4, 5));
        uCrop.withOptions(options).start(this);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && requestCode == CAMERA_INTENT) {
            if (camera_file == null) camera_file = new File(getCacheDir(), ".temp.jpg"); // lost after process death
            Uri selectedImage = Uri.fromFile(camera_file);
            startCrop(selectedImage);
        }
        if (resultCode == RESULT_OK && requestCode == GALLERY_INTENT && data != null) {
            Uri selectedImage = data.getData();
            assert selectedImage != null;
            startCrop(selectedImage);
        }

        if (resultCode == RESULT_OK && requestCode == UCrop.REQUEST_CROP) {
            assert data != null;
            final Uri resultUri = UCrop.getOutput(data);
            if (resultUri != null) {
                path = resultUri.toString();
                if (MailER_NetworkUtils.isNetworkAvailable(this)) {
                    MyApplication.showInterstitialAd(this, this::startIntent);
                } else {
                    Toast.makeText(this, "Make sure you are connected to internet!!", Toast.LENGTH_SHORT).show();
                }
            }
        } else if (resultCode == UCrop.RESULT_ERROR && data != null) {
            final Throwable resultUri = UCrop.getError(data);
            Toast.makeText(this, resultUri.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void startIntent() {
        Intent intent = new Intent(this, MailER_PosterEditActivity.class);
        intent.putExtra("bg_path", path);
        intent.putExtra("loadUserFrame", true);
        intent.putExtra("Temp_Type", "MY_TEMP");
        startActivity(intent);
    }
}

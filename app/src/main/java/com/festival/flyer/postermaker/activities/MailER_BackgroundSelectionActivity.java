package com.festival.flyer.postermaker.activities;







import android.Manifest;



import android.content.ActivityNotFoundException;



import android.content.Intent;



import android.net.Uri;



import android.os.Build;



import android.os.Bundle;



import android.provider.Settings;



import android.view.View;



import android.view.ViewGroup;



import android.widget.FrameLayout;



import android.widget.ImageView;



import android.widget.RelativeLayout;



import android.widget.TextView;



import android.widget.Toast;







import androidx.activity.EdgeToEdge;



import androidx.annotation.Nullable;



import androidx.appcompat.app.AppCompatActivity;



import androidx.core.app.ActivityCompat;



import androidx.core.content.ContextCompat;



import androidx.core.graphics.Insets;



import androidx.core.view.ViewCompat;



import androidx.core.view.WindowInsetsCompat;







import com.facebook.shimmer.ShimmerFrameLayout;



import com.festival.flyer.postermaker.MyApplication;



import com.festival.flyer.postermaker.R;



import com.festival.flyer.postermaker.adManager.MailER_InterstitialAdManager;



import com.festival.flyer.postermaker.adManager.MailER_LoadAds;



import com.festival.flyer.postermaker.adManager.MailER_RewardVideoManager;



import com.festival.flyer.postermaker.controller.MailER_BGSelectionController;



import com.festival.flyer.postermaker.fragment.MailER_BackgroundFragment;



import com.festival.flyer.postermaker.model.MailER_BgImage;



import com.festival.flyer.postermaker.threadTask.MailER_DlBgAsync;



import com.festival.flyer.postermaker.utils.MailER_FileUtils;



import com.festival.flyer.postermaker.utils.MailER_MaterialDialogUtils;



import com.festival.flyer.postermaker.utils.MailER_NetworkUtils;



import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;



import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;



import com.yalantis.ucrop.UCrop;







import java.io.File;



import java.util.ArrayList;







public class MailER_BackgroundSelectionActivity extends AppCompatActivity implements MailER_BackgroundFragment.GetPosterListener {







    private final ArrayList<String> strings = new ArrayList<>();



    private MailER_BGSelectionController bgSelectionController;



    private String mode, path;



    private boolean local = false;



    private boolean isRewarded = false;



    private boolean local_permission = false;



    private boolean isProModeActive = false;



    private MailER_PreferenceClass preferenceClass;



    @Override



    protected void onCreate(Bundle savedInstanceState) {



        EdgeToEdge.enable(this);



        super.onCreate(savedInstanceState);



        setContentView(R.layout.spawner_activity_background_selection);



        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {



            @Override



            public void handleOnBackPressed() {



                com.festival.flyer.postermaker.MyApplication.showBackPressInterstitialAd(MailER_BackgroundSelectionActivity.this, () -> finish());



            }



        });











        // Preload reward ad for premium background unlock











        if (getSupportActionBar() != null) {



            getSupportActionBar().hide();



        }







        com.festival.flyer.postermaker.utils.MailER_BottomNavHelper.setupBottomNav(this, R.id.tab_creations);







        View statusBarSpacer = findViewById(R.id.status_bar_spacer);



        // WindowInsets are handled by fitsSystemWindows on root now



        if (statusBarSpacer != null) {



            statusBarSpacer.setVisibility(View.GONE);



        }







        View bottomLy = findViewById(R.id.bottom_ly);



        View cameraContainer = findViewById(R.id.camera_container);







        findByID();







        preferenceClass = new MailER_PreferenceClass(this);



        ShimmerFrameLayout shimmer_view_container = this.findViewById(R.id.shimmer_view_container);



        RelativeLayout rl_ad = this.findViewById(R.id.rl_ad);



        RelativeLayout btm = this.findViewById(R.id.btm);











        int BannerAdStatus = preferenceClass.getAdsStatus("BGSelectScreen_BannerAD");



        if (btm != null) btm.setVisibility(View.GONE);



        if (MailER_NetworkUtils.isNetworkAvailable(this)) {



            if (BannerAdStatus == 1) {



                MailER_LoadAds.loadAdmobBannerAd(this, rl_ad, shimmer_view_container);



            }



        }











        findViewById(R.id.ic_back).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());







        findViewById(R.id.ic_gallery).setOnClickListener(v -> bgSelectionController.openPhotoGallery());







        findViewById(R.id.ic_camera).setOnClickListener(v ->



        {



            if (!checkPermission()) {



                try {



                    requestPermission();







//                if (Build.MANUFACTURER.equals("TECNO MOBILE LIMITED") && Build.BRAND.equals("TECNO") ||



//                        Build.BRAND.equals("samsung") || Build.BRAND.equals("OPPO") ||



//                        Build.BRAND.equals("vivo")){



                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(MailER_BackgroundSelectionActivity.this);



//                    Log.e("#brand", Build.BRAND);



//                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);



//                    Uri uri = Uri.fromParts("package", getPackageName(), null);



//                    intent.setData(uri);



//                    startActivity(intent);



//                }







                } catch (ActivityNotFoundException e) {



                    Intent intent = new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);



                    startActivity(intent);



                }



            } else {



                bgSelectionController.openCamera();



            }



        });







        findViewById(R.id.ic_color).setOnClickListener(v -> bgSelectionController.openColorDialog());







        View proToggle = findViewById(R.id.ll_pro_toggle);



        com.facebook.shimmer.ShimmerFrameLayout shimmerPro = findViewById(R.id.shimmer_pro_toggle);



        if (shimmerPro != null) {



            shimmerPro.startShimmer();



        }



        if (proToggle != null) {



            proToggle.setOnClickListener(v -> {



                v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(80).withEndAction(() -> {



                    v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(120).start();



                }).start();



                isProModeActive = !isProModeActive;



                if (isProModeActive) {



                    proToggle.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FFD700"))); // Gold color for active



                } else {



                    proToggle.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FF8C00"))); // Orange for inactive



                }



                if (bgSelectionController != null) {



                    bgSelectionController.applyProFilter(isProModeActive);



                }



            });



        }







        SwipeRefreshLayout swipeRefreshLayout = findViewById(R.id.swipe_refresh_layout);



        if (swipeRefreshLayout != null) {



            swipeRefreshLayout.setColorSchemeColors(ContextCompat.getColor(this, R.color.accent_purple));



            swipeRefreshLayout.setOnRefreshListener(() -> {



                if (MailER_NetworkUtils.isNetworkAvailable(this)) {



                    if (bgSelectionController != null) {



                        bgSelectionController.loadBgImages();



                    }



                } else {



                    MyApplication.getInstance().showNoInternetDialog(this);



                }



                swipeRefreshLayout.setRefreshing(false);



            });



        }



    }







    private void findByID() {



        MailER_PreferenceClass preferenceClass = new MailER_PreferenceClass(this);



        mode = getIntent().getStringExtra("mode");
        if (mode == null) mode = ""; // opened without a "mode" extra (e.g. from Home/Create): avoid NPE on mode.equals(...)



        String selectedCategory = getIntent().getStringExtra("selected_category");



        String selectedCatId = getIntent().getStringExtra("cat_id");



        if (selectedCatId == null && getIntent().hasExtra("cat_id")) {



            try {



                selectedCatId = String.valueOf(getIntent().getIntExtra("cat_id", 0));



            } catch (Exception ignored) {}



        }



        bgSelectionController = new MailER_BGSelectionController(this, getSupportFragmentManager(), preferenceClass, mode, selectedCategory, selectedCatId);



    }







    @Override



    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {



        super.onActivityResult(requestCode, resultCode, data);







        if (requestCode == 101 && resultCode == RESULT_OK) {



            setResult(RESULT_OK, data);



            finish();



            return;



        }







        if (resultCode == RESULT_OK && requestCode == bgSelectionController.CAMERA_INTENT) {



            if (bgSelectionController.camera_file == null) // lost after process death
                bgSelectionController.camera_file = new File(getCacheDir(), ".temp.jpg");
            Uri selectedImage = Uri.fromFile(bgSelectionController.camera_file);



            if (mode.equals("user")) {



                Intent intent = new Intent();



                intent.putExtra("local", true);



                intent.putExtra("bg_image", selectedImage.toString());



                setResult(RESULT_OK, intent);



                finish();



            } else {



                bgSelectionController.startCrop(selectedImage);



            }



        }



        if (resultCode == RESULT_OK && requestCode == bgSelectionController.GALLERY_INTENT && data != null) {



            Uri selectedImage = data.getData();



            assert selectedImage != null;



            if (mode.equals("user")) {



                Intent intent = new Intent();



                intent.putExtra("local", true);



                intent.putExtra("bg_image", selectedImage.toString());



                setResult(RESULT_OK, intent);



                finish();



            } else {



                bgSelectionController.startCrop(selectedImage);



            }



        }







        if (resultCode == RESULT_CANCELED && requestCode == UCrop.REQUEST_CROP) {



            isRewarded = false;



        }







        if (resultCode == RESULT_OK && requestCode == UCrop.REQUEST_CROP) {



            assert data != null;//file:///storage/emulated/0/SampleCropImage.png



            final Uri resultUri = UCrop.getOutput(data);



            if (resultUri != null) {



                path = resultUri.toString();



                if (MailER_NetworkUtils.isNetworkAvailable(this)) {



                    if (isRewarded) {



                        if (mode.equals("user")) {



                            setPosterIntent();



                        } else {



                            startIntent();



                        }



                        isRewarded = false;



                        return;



                    }







                    MyApplication.showInterstitialAd(this, this::startIntent);







                } else {



                    Toast.makeText(this, "Make sure you are connected to internet!!", Toast.LENGTH_SHORT).show();



                }



            } else {



                //Toast.makeText(this, "Something went wrong!!!", Toast.LENGTH_SHORT).show();



            }



        } else if (resultCode == UCrop.RESULT_ERROR && data != null) {



            final Throwable resultUri = UCrop.getError(data);



            Toast.makeText(this, resultUri.getMessage(), Toast.LENGTH_SHORT).show();



        }



    }







    @Override



    public void onResume() {



        super.onResume();



        com.facebook.shimmer.ShimmerFrameLayout shimmerPro = findViewById(R.id.shimmer_pro_toggle);



        if (shimmerPro != null && !shimmerPro.isShimmerStarted()) {



            shimmerPro.startShimmer();



        }



    }







    @Override



    public void onPause() {



        super.onPause();



        com.facebook.shimmer.ShimmerFrameLayout shimmerPro = findViewById(R.id.shimmer_pro_toggle);



        if (shimmerPro != null) {



            shimmerPro.stopShimmer();



        }



    }







    @Override



    public void onDestroy() {



        super.onDestroy();



    }







    @Override



    public void onPosterClick(String path, boolean premium, ArrayList<MailER_BgImage> bgList, int position, String catName) {



        if (!MailER_NetworkUtils.isNetworkAvailable(this)) {



            Toast.makeText(this, "Make sure you are connected to internet!!", Toast.LENGTH_SHORT).show();



            return;



        }







        boolean isAlreadyUnlocked = MailER_PreferenceClass.isBackgroundUnlocked(this, path);
        if (premium && !isAlreadyUnlocked && MailER_PreferenceClass.isProOpenPopupEnabled(this, false)) {



            MailER_MaterialDialogUtils.getInstance().rewardDialog(this, "Watch Ad to Unlock", "Watch a short ad to view and use this premium background", materialDialog -> {



                if (materialDialog != null && materialDialog.isShowing()) {



                    materialDialog.dismiss();



                }



                String pAdType = preferenceClass.getDataType("background_premium_ad_type", preferenceClass.getDataType("PremiumAdType", "reward"));



                String customRwId = preferenceClass.getAdsId("background_reward_ad_id");



                if (pAdType != null && pAdType.equalsIgnoreCase("Reward")) {



                    com.festival.flyer.postermaker.adManager.MailER_RewardVideoManager.showRewardVideoAd(MailER_BackgroundSelectionActivity.this, customRwId, new com.festival.flyer.postermaker.adManager.MailER_RewardVideoManager.OnRewardVideoResultListener() {



                        @Override



                        public void onRewardEarned() {



                            MailER_PreferenceClass.addUnlockedBackground(MailER_BackgroundSelectionActivity.this, path);
                            proceedToBgPreview(path, premium, bgList, position, catName, true);



                        }







                        @Override



                        public void onRewardSkipped() {



                            Toast.makeText(MailER_BackgroundSelectionActivity.this, "Watch complete ad to unlock this background", Toast.LENGTH_SHORT).show();



                        }



                    });



                } else {



                    MyApplication.showInterstitialAdWithOutCount(MailER_BackgroundSelectionActivity.this, () -> {



                        MailER_PreferenceClass.addUnlockedBackground(MailER_BackgroundSelectionActivity.this, path);
                        proceedToBgPreview(path, premium, bgList, position, catName, true);



                    });



                }



            }, materialDialog -> {



                if (materialDialog != null && materialDialog.isShowing()) {



                    materialDialog.dismiss();



                }



            });



            return;



        }







        com.festival.flyer.postermaker.MyApplication.showInterstitialAd(MailER_BackgroundSelectionActivity.this, () -> {
            proceedToBgPreview(path, premium, bgList, position, catName, isAlreadyUnlocked);
        });



    }







    private void proceedToBgPreview(String path, boolean premium, ArrayList<MailER_BgImage> bgList, int position, String catName, boolean isRewarded) {



        Intent intent = new Intent(this, MailER_BackgroundPreviewActivity.class);



        intent.putExtra("cat_name", catName);



        intent.putExtra("selected_position", position);



        intent.putExtra("selected_path", path);



        intent.putExtra("mode", mode);



        intent.putExtra("is_initially_unlocked", isRewarded);

        intent.putExtra("is_rewarded", false); // Edit popup inside preview is managed separately by edit key



        MailER_BackgroundPreviewActivity.tempBgList = bgList;



        intent.putExtra("bg_list", bgList);



        startActivityForResult(intent, 101);



    }







    public void onPosterClick(String path, boolean premium) {



        onPosterClick(path, premium, null, 0, "");



    }







    private void downloadTask(ArrayList<String> strings) {



        new MailER_DlBgAsync(MailER_BackgroundSelectionActivity.this, strings, new MailER_DlBgAsync.OnDownloadTemplateListener() {



            @Override



            public void onDownloadComplete() {



                bgSelectionController.dismissMaterialDialog();



                if (mode.equals("user")) {



                    local = false;



                    path = MailER_FileUtils.getFile(MailER_BackgroundSelectionActivity.this, strings.get(0));







                    if (isRewarded) {



                        setPosterIntent();



                    } else {



                        MyApplication.showInterstitialAd(MailER_BackgroundSelectionActivity.this, () -> setPosterIntent());



                    }



                } else {



                    if (isRewarded) {



                        bgSelectionController.startCrop(Uri.fromFile(new File(MailER_FileUtils.getFile(MailER_BackgroundSelectionActivity.this, strings.get(0)))));



                    } else {



                        MyApplication.showInterstitialAd(MailER_BackgroundSelectionActivity.this, () -> {



                            bgSelectionController.startCrop(Uri.fromFile(new File(MailER_FileUtils.getFile(MailER_BackgroundSelectionActivity.this, strings.get(0)))));



                        });



                    }



                }



            }







            @Override



            public void onError() {



                Toast.makeText(MailER_BackgroundSelectionActivity.this, "Something went wrong!!!", Toast.LENGTH_SHORT).show();



                bgSelectionController.dismissMaterialDialog();



            }



        }).execute();



    }







    private void startIntent() {



        Intent intent = new Intent(this, MailER_PosterEditActivity.class);



        intent.putExtra("bg_path", path);
        intent.putExtra("premium_source", isRewarded);



        intent.putExtra("loadUserFrame", true);



        intent.putExtra("Temp_Type", "MY_TEMP");



        startActivity(intent);



    }







    private void setPosterIntent() {



        Intent intent = new Intent();



        intent.putExtra("local", local);



        intent.putExtra("bg_image", MailER_FileUtils.getFile(MailER_BackgroundSelectionActivity.this, path));



        setResult(RESULT_OK, intent);



        finish();



    }











    private void requestPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(MailER_BackgroundSelectionActivity.this, new String[]{
                    Manifest.permission.CAMERA
            }, 1);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            ActivityCompat.requestPermissions(MailER_BackgroundSelectionActivity.this, new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.CAMERA
            }, 1);
        }
    }

    private boolean checkPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            int camera = ContextCompat.checkSelfPermission(MailER_BackgroundSelectionActivity.this, Manifest.permission.CAMERA);
            return camera == 0;
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int read = ContextCompat.checkSelfPermission(MailER_BackgroundSelectionActivity.this, Manifest.permission.READ_EXTERNAL_STORAGE);
            int camera = ContextCompat.checkSelfPermission(MailER_BackgroundSelectionActivity.this, Manifest.permission.CAMERA);
            return read == 0 && camera == 0;
        }
        return true;
    }







}




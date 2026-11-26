package com.festival.flyer.postermaker.activities;



import static android.content.pm.PackageManager.PERMISSION_GRANTED;



import android.Manifest;

import android.content.Intent;

import android.os.Build;

import com.festival.flyer.postermaker.utils.MailER_BottomNavHelper;

import android.os.Bundle;

import android.util.Log;

import android.os.Environment;

import android.view.View;

import android.widget.RelativeLayout;



import androidx.activity.EdgeToEdge;
import com.festival.flyer.postermaker.utils.MailER_FileUtils;

import androidx.annotation.NonNull;

import androidx.appcompat.app.AppCompatActivity;

import androidx.core.app.ActivityCompat;

import androidx.core.graphics.Insets;

import androidx.core.view.ViewCompat;

import androidx.core.view.WindowInsetsCompat;



import com.android.volley.Request;

import com.android.volley.toolbox.StringRequest;

import com.android.volley.toolbox.Volley;

import com.facebook.shimmer.ShimmerFrameLayout;

import com.festival.flyer.postermaker.MyApplication;

import com.festival.flyer.postermaker.R;

import com.festival.flyer.postermaker.adManager.MailER_InterstitialAdManager;

import com.festival.flyer.postermaker.adManager.MailER_LoadAds;

import com.festival.flyer.postermaker.adManager.MailER_RewardVideoManager;

import com.festival.flyer.postermaker.controller.MailER_TemplateSelectionController;

import com.festival.flyer.postermaker.fragment.MailER_TemplateFragment;

import com.festival.flyer.postermaker.model.MailER_PosterImage;

import com.festival.flyer.postermaker.model.MailER_StickerModel;

import com.festival.flyer.postermaker.model.MailER_TemplateModel;

import com.festival.flyer.postermaker.model.MailER_TextModel;

import com.festival.flyer.postermaker.threadTask.MailER_DlTemplateAsync;

import com.festival.flyer.postermaker.threadTask.MailER_GetPosDetail;

import com.festival.flyer.postermaker.utils.MailER_MaterialDialogUtils;

import com.festival.flyer.postermaker.utils.MailER_NetworkUtils;

import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;



import org.json.JSONArray;

import org.json.JSONObject;



import java.io.File;

import java.util.ArrayList;

import java.util.HashMap;

import java.util.Map;



public class MailER_TemplateSelectionActivity extends AppCompatActivity implements MailER_TemplateFragment.GetPosterListener {



    private final ArrayList<String> stringArrayList = new ArrayList<>();

    private MailER_TemplateSelectionController templateSelectionController;

    private ArrayList<MailER_TemplateModel> templateModels;

    private ArrayList<MailER_StickerModel> sticker_model;

    private ArrayList<MailER_TextModel> text_model;

    private int cat_id, post_id;

    private boolean local_permission = false;

    private boolean isRewarded = false;

    private boolean isProModeActive = false;

    private MailER_PreferenceClass preferenceClass;



    @Override

    protected void onCreate(Bundle savedInstanceState) {

        EdgeToEdge.enable(this);

        super.onCreate(savedInstanceState);

        setContentView(R.layout.spawner_activity_template_selection);

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {

            @Override

            public void handleOnBackPressed() {

                com.festival.flyer.postermaker.MyApplication.showInterstitialAd(MailER_TemplateSelectionActivity.this, () -> finish());

            }

        });





        // Preload reward ad for premium template unlock





        MailER_BottomNavHelper.setupBottomNav(this, R.id.tab_explore);





        if (getSupportActionBar() != null) {

            getSupportActionBar().hide();

        }



        View statusBarSpacer = findViewById(R.id.status_bar_spacer);

        if (statusBarSpacer != null) {

            statusBarSpacer.setVisibility(View.GONE); // Let fitsSystemWindows handle it

        }



        RelativeLayout btm = this.findViewById(R.id.btm);

        // WindowInsets are handled by fitsSystemWindows on root now



        findByID();



        preferenceClass = new MailER_PreferenceClass(this);

        ShimmerFrameLayout shimmer_view_container = this.findViewById(R.id.shimmer_view_container);

        RelativeLayout rl_ad = this.findViewById(R.id.rl_ad);





        int BannerAdStatus = preferenceClass.getAdsStatus("ReadymadePoste_BannerAD");

        if (btm != null) btm.setVisibility(View.GONE);

        if (MailER_NetworkUtils.isNetworkAvailable(this)) {

            if (BannerAdStatus == 1) {

                MailER_LoadAds.loadAdmobBannerAd(this, rl_ad, shimmer_view_container);

            }

        }



        findViewById(R.id.ic_back).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        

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

                if (templateSelectionController != null) {

                    templateSelectionController.applyProFilter(isProModeActive);

                }

            });

        }

        

        deleteFromExternalStorage();



        SwipeRefreshLayout swipeRefreshLayout = findViewById(R.id.swipe_refresh_layout);

        if (swipeRefreshLayout != null) {

            swipeRefreshLayout.setColorSchemeColors(androidx.core.content.ContextCompat.getColor(this, R.color.accent_purple));

            swipeRefreshLayout.setOnRefreshListener(() -> {

                if (MailER_NetworkUtils.isNetworkAvailable(this)) {

                    if (templateSelectionController != null) {

                        templateSelectionController.loadTemplates();

                    }

                } else {

                    MyApplication.getInstance().showNoInternetDialog(this);

                }

                swipeRefreshLayout.setRefreshing(false);

            });

        }



    }



    public void deleteFromExternalStorage() {

        String fullPath = "/DCIM/BM Infotech/Festival Adbanao/.poster_data/.temp/.framedata/";





        File dir = new File(Environment.getExternalStorageDirectory() + fullPath);

        if (dir.isDirectory()) {

            String[] children = dir.list();

            for (int i = 0; i < children.length; i++) {

                new File(dir, children[i]).delete();

            }

        }

    }





    private void findByID() {

        preferenceClass = new MailER_PreferenceClass(this);

        String selectedCategory = getIntent().getStringExtra("selected_category");

        String selectedCatId = getIntent().getStringExtra("cat_id");

        if (selectedCatId == null && getIntent().hasExtra("cat_id")) {

            try {

                selectedCatId = String.valueOf(getIntent().getIntExtra("cat_id", 0));

            } catch (Exception ignored) {}

        }

        templateSelectionController = new MailER_TemplateSelectionController(this, getSupportFragmentManager(), preferenceClass, selectedCategory, selectedCatId);

    }



    @Override

    public void onRequestPermissionsResult(int permsRequestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(permsRequestCode, permissions, grantResults);

        if (grantResults.length > 0 && grantResults[0] == PERMISSION_GRANTED) {

            if (local_permission) {

                loadPoster(preferenceClass.getDataType("field_0"), cat_id, post_id);

                local_permission = false;

            }

        }

    }







    @Override

    public void onPosterClick(int cat_id, int post_id, boolean premium, ArrayList<MailER_PosterImage> posterList, int position, String catName) {

        if (!MailER_NetworkUtils.isNetworkAvailable(this)) {

            MailER_MaterialDialogUtils.getInstance().errorDialog(MailER_TemplateSelectionActivity.this, "Make sure you are connected to internet!!");

            return;

        }



        boolean isAlreadyUnlocked = MailER_PreferenceClass.isPosterUnlocked(this, post_id);
        if (premium && !isAlreadyUnlocked && MailER_PreferenceClass.isProOpenPopupEnabled(this, true)) {

            MailER_MaterialDialogUtils.getInstance().rewardDialog(this, "Watch Ad to Unlock", "Watch a short ad to view and use this premium template", materialDialog -> {

                if (materialDialog != null && materialDialog.isShowing()) {

                    materialDialog.dismiss();

                }

                String pAdType = preferenceClass.getDataType("templates_premium_ad_type", preferenceClass.getDataType("PremiumAdType", "reward"));

                String customRwId = preferenceClass.getAdsId("templates_reward_ad_id");

                if (pAdType != null && pAdType.equalsIgnoreCase("Reward")) {

                    com.festival.flyer.postermaker.adManager.MailER_RewardVideoManager.showRewardVideoAd(MailER_TemplateSelectionActivity.this, customRwId, new com.festival.flyer.postermaker.adManager.MailER_RewardVideoManager.OnRewardVideoResultListener() {

                        @Override

                        public void onRewardEarned() {

                            MailER_PreferenceClass.addUnlockedPoster(MailER_TemplateSelectionActivity.this, post_id);
                            proceedToTemplatePreview(cat_id, post_id, premium, posterList, position, catName, true);

                        }



                        @Override

                        public void onRewardSkipped() {

                            android.widget.Toast.makeText(MailER_TemplateSelectionActivity.this, "Watch complete ad to unlock this template", android.widget.Toast.LENGTH_SHORT).show();

                        }

                    });

                } else {

                    MyApplication.showInterstitialAdWithOutCount(MailER_TemplateSelectionActivity.this, () -> {

                        MailER_PreferenceClass.addUnlockedPoster(MailER_TemplateSelectionActivity.this, post_id);
                        proceedToTemplatePreview(cat_id, post_id, premium, posterList, position, catName, true);

                    });

                }

            }, materialDialog -> {

                if (materialDialog != null && materialDialog.isShowing()) {

                    materialDialog.dismiss();

                }

            });

            return;

        }



        com.festival.flyer.postermaker.MyApplication.showInterstitialAd(MailER_TemplateSelectionActivity.this, () -> {
            proceedToTemplatePreview(cat_id, post_id, premium, posterList, position, catName, isAlreadyUnlocked);
        });

    }



    private void proceedToTemplatePreview(int cat_id, int post_id, boolean premium, ArrayList<MailER_PosterImage> posterList, int position, String catName, boolean isRewarded) {

        Intent intent = new Intent(this, MailER_TemplatePreviewActivity.class);

        intent.putExtra("cat_id", cat_id);

        intent.putExtra("cat_name", catName);

        intent.putExtra("selected_position", position);

        intent.putExtra("selected_post_id", post_id);

        intent.putExtra("is_initially_unlocked", isRewarded);

        intent.putExtra("is_rewarded", false); // Edit popup inside preview is managed separately by edit key

        MailER_TemplatePreviewActivity.tempPosterList = posterList;

        intent.putExtra("poster_list", posterList);

        startActivity(intent);

    }



    public void onPosterClick(int cat_id, int post_id, boolean premium) {

        onPosterClick(cat_id, post_id, premium, null, 0, "");

    }



    public void loadPoster(String key, final int cat_id, final int pos_id) {



        String requestUrl = preferenceClass.getDataType("field_51") + preferenceClass.getDataType("field_34") + preferenceClass.getDataType("field_36");

        android.util.Log.d("API_CALL_DEBUG", "REQUEST URL: " + requestUrl);

        StringRequest stringRequest = new StringRequest(Request.Method.POST, requestUrl, response -> {

            android.util.Log.d("API_CALL_DEBUG", "RESPONSE FROM: " + requestUrl + "\nDATA: " + response);

            try {

                JSONObject jsonObject = new JSONObject(response);

                int error = jsonObject.getInt(preferenceClass.getDataType("field_3"));

                if (error == 0 || error == 404) {

                    templateSelectionController.dismissMaterialDialog();

                    MailER_MaterialDialogUtils.getInstance().errorDialog2(MailER_TemplateSelectionActivity.this, getResources().getString(R.string.something_went_wrong));

                    return;

                }



                if (error == 1) {

                    JSONArray jsonArray = jsonObject.getJSONArray(preferenceClass.getDataType("field_4"));

                    if (jsonArray.length() == 0) {

                        MailER_MaterialDialogUtils.getInstance().errorDialog2(MailER_TemplateSelectionActivity.this, getResources().getString(R.string.something_went_wrong));

                    } else {

                        new MailER_GetPosDetail(preferenceClass, jsonArray, new MailER_GetPosDetail.OnGetDataListener() {

                            @Override

                            public void onGetDataComplete(ArrayList<MailER_TemplateModel> posterCos) {

                                MailER_TemplateSelectionActivity.this.templateModels = posterCos;

                                sticker_model = posterCos.get(0).getSticker_model();

                                text_model = posterCos.get(0).getText_model();

                                stringArrayList.clear();

                                stringArrayList.add(posterCos.get(0).getBack_image());



                                for (int i = 0; i < sticker_model.size(); i++) {

                                    if (!sticker_model.get(i).getSt_image().equals("")) {

                                        stringArrayList.add(preferenceClass.getDataType("field_51") + "/" + sticker_model.get(i).getSt_image());

                                    }

                                }



                                if (text_model != null) {
                                    for (int i = 0; i < text_model.size(); i++) {
                                        String fontFamily = text_model.get(i).getFont_family();
                                        if (fontFamily != null && !fontFamily.trim().isEmpty()) {
                                            if (!MailER_FileUtils.isAssetExists(fontFamily, MailER_TemplateSelectionActivity.this)) {
                                                String fontBase = preferenceClass.getDataType("field_52");
                                                if (fontBase != null && !fontBase.trim().isEmpty()) {
                                                    if (!fontBase.endsWith("/")) {
                                                        fontBase += "/";
                                                    }
                                                    stringArrayList.add(fontBase + fontFamily);
                                                }
                                            }
                                        }
                                    }
                                }



                                new MailER_DlTemplateAsync(MailER_TemplateSelectionActivity.this, stringArrayList, new MailER_DlTemplateAsync.OnDownloadTemplateListener() {

                                    @Override

                                    public void onDownloadComplete() {

                                        templateSelectionController.dismissMaterialDialog();

                                        if (MailER_NetworkUtils.isNetworkAvailable(MailER_TemplateSelectionActivity.this)) {

                                            if (isRewarded) {

                                                startIntent();

                                                isRewarded = false;

                                                return;

                                            }

                                            MyApplication.showInterstitialAd(MailER_TemplateSelectionActivity.this, MailER_TemplateSelectionActivity.this::startIntent);

                                        } else {

                                            MailER_MaterialDialogUtils.getInstance().errorDialog3(MailER_TemplateSelectionActivity.this, "Make sure you are connected to internet!!");

                                        }

                                    }



                                    @Override

                                    public void onError() {

                                        templateSelectionController.dismissMaterialDialog();

                                        MailER_MaterialDialogUtils.getInstance().errorDialog3(MailER_TemplateSelectionActivity.this, getResources().getString(R.string.something_went_wrong));

                                    }

                                }).execute();



                            }



                            @Override

                            public void onError() {

                                templateSelectionController.dismissMaterialDialog();

                                MailER_MaterialDialogUtils.getInstance().errorDialog3(MailER_TemplateSelectionActivity.this, getResources().getString(R.string.something_went_wrong));

                            }

                        }).execute();

                    }

                }



            } catch (Exception e) {

                e.printStackTrace();

            }



        }, error -> {

            Log.e("---API_DATA---", "--- ERROR ---");

            Log.e("---API_DATA---", "URL: " + requestUrl);

            Log.e("---API_DATA---", "Error: " + error.getMessage());

            templateSelectionController.dismissMaterialDialog();

            MailER_MaterialDialogUtils.getInstance().errorDialog(MailER_TemplateSelectionActivity.this, getResources().getString(R.string.something_went_wrong));

            error.printStackTrace();

        }) {

            @Override

            protected Map<String, String> getParams() {

                Map<String, String> postMap = new HashMap<>();

                postMap.put(preferenceClass.getDataType("field_47"), key);

                postMap.put(preferenceClass.getDataType("field_48"), "1");

                postMap.put(preferenceClass.getDataType("field_46"), String.valueOf(cat_id));

                postMap.put(preferenceClass.getDataType("field_10"), String.valueOf(pos_id));

                Log.e("---API_DATA---", "Params: " + postMap);

                return postMap;

            }

        };

        Volley.newRequestQueue(this).add(stringRequest);

//        templateSelectionController.dismissMaterialDialog();

    }



    private void startIntent() {

        Intent intent = new Intent(this, MailER_PosterEditActivity.class);

        intent.putParcelableArrayListExtra("template", templateModels);

        intent.putParcelableArrayListExtra("sticker", sticker_model);

        intent.putParcelableArrayListExtra("text", text_model);

        intent.putExtra("loadUserFrame", false);

        intent.putExtra("Temp_Type", "MY_TEMP");

        startActivity(intent);

        templateSelectionController.dismissMaterialDialog();

    }



    @Override

    protected void onResume() {

        super.onResume();

        com.facebook.shimmer.ShimmerFrameLayout shimmerPro = findViewById(R.id.shimmer_pro_toggle);

        if (shimmerPro != null && !shimmerPro.isShimmerStarted()) {

            shimmerPro.startShimmer();

        }

    }



    @Override

    protected void onPause() {

        super.onPause();

        com.facebook.shimmer.ShimmerFrameLayout shimmerPro = findViewById(R.id.shimmer_pro_toggle);

        if (shimmerPro != null) {

            shimmerPro.stopShimmer();

        }

    }

}
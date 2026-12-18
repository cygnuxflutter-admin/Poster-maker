package com.festival.flyer.postermaker.activities;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.festival.flyer.postermaker.MyApplication;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.adapter.MailER_BackgroundChildAdapter;
import com.festival.flyer.postermaker.model.MailER_BgImage;
import com.festival.flyer.postermaker.threadTask.MailER_DlBgAsync;
import com.festival.flyer.postermaker.utils.MailER_FileUtils;
import com.festival.flyer.postermaker.utils.MailER_LikeManager;
import com.festival.flyer.postermaker.utils.MailER_MaterialDialogUtils;
import com.festival.flyer.postermaker.utils.MailER_NetworkUtils;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import java.util.ArrayList;
import java.util.Set;

public class MailER_LikedBackgroundsActivity extends AppCompatActivity {

    private RecyclerView rvLiked;
    private TextView tvNoData;
    private MailER_BackgroundChildAdapter adapter;
    private ArrayList<MailER_BgImage> likedImages = new ArrayList<>();
    private MailER_LikeManager likeManager;
    private MailER_PreferenceClass preferenceClass;
    private com.afollestad.materialdialogs.MaterialDialog progressDialog;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.spawner_activity_liked_backgrounds);
        preferenceClass = new MailER_PreferenceClass(this);
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                com.festival.flyer.postermaker.MyApplication.showBackPressInterstitialAd(MailER_LikedBackgroundsActivity.this, () -> finish());
            }
        });


        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        findViewById(R.id.ic_back).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        rvLiked = findViewById(R.id.rv_liked);
        tvNoData = findViewById(R.id.tv_no_data);
        likeManager = new MailER_LikeManager(this);

        progressDialog = MailER_MaterialDialogUtils.getInstance().createAnimationDialog(this);
        progressDialog.setCancelable(false);

        setupRecyclerView();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadLikedBackgrounds();
    }

    private void setupRecyclerView() {
        rvLiked.setHasFixedSize(true);
        StaggeredGridLayoutManager layoutManager = new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        rvLiked.setLayoutManager(layoutManager);

        DisplayMetrics displayMetrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
        int screenWidth = displayMetrics.widthPixels;
        int pad = getResources().getDimensionPixelSize(com.intuit.sdp.R.dimen._12sdp);
        int cardMargin = getResources().getDimensionPixelSize(com.intuit.sdp.R.dimen._4sdp);
        int cellWidth = (screenWidth - (2 * pad) - (4 * cardMargin)) / 2;
        int cellHeight = (700 * cellWidth) / 507;

        adapter = new MailER_BackgroundChildAdapter(this, likedImages, cellWidth, cellHeight, (path, premium) -> {
            if (!MailER_NetworkUtils.isNetworkAvailable(this)) {
                Toast.makeText(this, "Make sure you are connected to internet!!", Toast.LENGTH_SHORT).show();
                return;
            }
            int pos = 0;
            for (int i = 0; i < likedImages.size(); i++) {
                if (likedImages.get(i) != null && path.equals(likedImages.get(i).getImage_url())) {
                    pos = i;
                    break;
                }
            }
            final int finalPos = pos;
            boolean isAlreadyUnlocked = MailER_PreferenceClass.isBackgroundUnlocked(this, path);
            if (premium && !isAlreadyUnlocked && MailER_PreferenceClass.isProOpenPopupEnabled(this, false)) {
                MailER_MaterialDialogUtils.getInstance().rewardDialog(this, "Watch Ad to Unlock", "Watch a short ad to view and use this premium background", materialDialog -> {
                    if (materialDialog != null && materialDialog.isShowing()) {
                        materialDialog.dismiss();
                    }
                    String pAdType = preferenceClass.getDataType("background_premium_ad_type", preferenceClass.getDataType("PremiumAdType", "reward"));
                    String customRwId = preferenceClass.getAdsId("background_reward_ad_id");
                    if (pAdType != null && pAdType.equalsIgnoreCase("Reward")) {
                        com.festival.flyer.postermaker.adManager.MailER_RewardVideoManager.showRewardVideoAd(MailER_LikedBackgroundsActivity.this, customRwId, new com.festival.flyer.postermaker.adManager.MailER_RewardVideoManager.OnRewardVideoResultListener() {
                            @Override
                            public void onRewardEarned() {
                                MailER_PreferenceClass.addUnlockedBackground(MailER_LikedBackgroundsActivity.this, path);
                                openLikedBgPreview(path, finalPos, true);
                            }

                            @Override
                            public void onRewardSkipped() {
                                Toast.makeText(MailER_LikedBackgroundsActivity.this, "Watch complete ad to unlock this background", Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        MyApplication.showInterstitialAdWithOutCount(MailER_LikedBackgroundsActivity.this, () -> {
                            MailER_PreferenceClass.addUnlockedBackground(MailER_LikedBackgroundsActivity.this, path);
                            openLikedBgPreview(path, finalPos, true);
                        });
                    }
                }, materialDialog -> {
                    if (materialDialog != null && materialDialog.isShowing()) {
                        materialDialog.dismiss();
                    }
                });
                return;
            }
            com.festival.flyer.postermaker.MyApplication.showInterstitialAd(MailER_LikedBackgroundsActivity.this, () -> {
                openLikedBgPreview(path, finalPos, isAlreadyUnlocked);
            });
        });
        rvLiked.setAdapter(adapter);
    }

    private void openLikedBgPreview(String path, int pos, boolean isRewarded) {
        Intent intent = new Intent(this, MailER_BackgroundPreviewActivity.class);
        intent.putExtra("cat_name", "Favorites");
        intent.putExtra("selected_position", pos);
        intent.putExtra("selected_path", path);
        intent.putExtra("is_initially_unlocked", isRewarded);
        intent.putExtra("is_rewarded", false);
        MailER_BackgroundPreviewActivity.tempBgList = likedImages;
        intent.putExtra("bg_list", likedImages);
        startActivity(intent);
    }

    private void downloadAndOpenBg(String path) {
        ArrayList<String> strings = new ArrayList<>();
        strings.add(path);
        new MailER_DlBgAsync(this, strings, new MailER_DlBgAsync.OnDownloadTemplateListener() {
            @Override
            public void onDownloadComplete() {
                String localPath = MailER_FileUtils.getFile(MailER_LikedBackgroundsActivity.this, path);
                Intent intent = new Intent(MailER_LikedBackgroundsActivity.this, MailER_PosterEditActivity.class);
                intent.putExtra("bg_path", localPath);
                intent.putExtra("loadUserFrame", true);
                intent.putExtra("Temp_Type", "MY_TEMP");
                MyApplication.showInterstitialAd(MailER_LikedBackgroundsActivity.this, () -> startActivity(intent));
            }

            @Override
            public void onError() {
                MailER_MaterialDialogUtils.getInstance().errorDialog(MailER_LikedBackgroundsActivity.this, "Something went wrong!!!");
            }
        }).execute();
    }

    private void loadLikedBackgrounds() {
        likedImages.clear();
        Set<String> urls = likeManager.getLikedUrls();
        Set<String> premiumUrls = likeManager.getPremiumUrls();
        int idCounter = 1;
        for (String url : urls) {
            boolean isPrem = premiumUrls.contains(url);
            likedImages.add(new MailER_BgImage(idCounter++, url, url, isPrem));
        }

        if (likedImages.isEmpty()) {
            tvNoData.setVisibility(View.VISIBLE);
            rvLiked.setVisibility(View.GONE);
        } else {
            tvNoData.setVisibility(View.GONE);
            rvLiked.setVisibility(View.VISIBLE);
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    @Override
    protected void onDestroy() {
        if (adapter != null) {
            adapter.destroyAds();
        }
        super.onDestroy();
    }
}

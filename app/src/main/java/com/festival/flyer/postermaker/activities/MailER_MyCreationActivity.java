package com.festival.flyer.postermaker.activities;

import com.festival.flyer.postermaker.utils.MailER_BottomNavHelper;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.facebook.shimmer.ShimmerFrameLayout;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.adapter.MailER_MyCreationAdapter;
import com.festival.flyer.postermaker.adapter.MailER_MyDesignAdapter;
import com.festival.flyer.postermaker.components.MailER_TemplateInfo;
import com.festival.flyer.postermaker.utils.MailER_DesignStore;
import com.festival.flyer.postermaker.utils.MailER_NetworkUtils;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;
import com.festival.flyer.postermaker.utils.MailER_SignatureFileUtils;

import static com.festival.flyer.postermaker.adManager.MailER_LoadAds.loadAdmobBannerAd;

public class MailER_MyCreationActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TextView txtEmptyMsg;
    private MailER_MyCreationAdapter myCreationAdapter;
    private TextView tabPosters, tabEditDesigns;
    private boolean showDesigns = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.spawner_activity_my_creation);
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                com.festival.flyer.postermaker.MyApplication.showBackPressInterstitialAd(MailER_MyCreationActivity.this, () -> finish());
            }
        });

        


        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        View statusBarSpacer = findViewById(R.id.status_bar_spacer);
        ViewCompat.setOnApplyWindowInsetsListener(statusBarSpacer, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.getLayoutParams().height = systemBars.top;
            v.requestLayout();
            return insets;
        });

        View btm = findViewById(R.id.btm);
        ViewCompat.setOnApplyWindowInsetsListener(btm, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), systemBars.bottom);
            return insets;
        });

        findByID();

        findViewById(R.id.ic_back).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        // The bottom bar was shown here but never wired, so its tabs did nothing. My Creations is not
        // one of the tabs, so none is highlighted (0).
        MailER_BottomNavHelper.setupBottomNav(this, 0);

        tabPosters = findViewById(R.id.tab_posters);
        tabEditDesigns = findViewById(R.id.tab_edit_designs);
        showDesigns = savedInstanceState != null && savedInstanceState.getBoolean("show_designs", false);
        tabPosters.setOnClickListener(v -> selectTab(false));
        tabEditDesigns.setOnClickListener(v -> selectTab(true));
        // The list itself is filled in onResume
    }

    private void findByID() {
        recyclerView = findViewById(R.id.template_rv);
        txtEmptyMsg = findViewById(R.id.txtEmptyMsg);

        View btm = findViewById(R.id.btm);
        ShimmerFrameLayout shimmer_view_container = findViewById(R.id.shimmer_view_container);
        RelativeLayout rl_ad = findViewById(R.id.rl_ad);

        MailER_PreferenceClass preferenceClass = new MailER_PreferenceClass(this);
        boolean isBannerEnabled = preferenceClass.getBoolean("my_creation_banner_ad_enabled", false);
        String customAdId = preferenceClass.getAdsId("my_creation_banner_ad_id");

        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, this);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("my_creation")) {
                        org.json.JSONObject mcObj = root.optJSONObject("my_creation");
                        if (mcObj != null) {
                            boolean mcEnabled = mcObj.optBoolean("enabled", false);
                            if (mcObj.has("banner_ad")) {
                                org.json.JSONObject bObj = mcObj.optJSONObject("banner_ad");
                                if (bObj != null) {
                                    isBannerEnabled = bObj.optBoolean("enabled", mcEnabled);
                                    String bId = bObj.optString("ad_id", "");
                                    if (!bId.trim().isEmpty()) customAdId = bId.trim();
                                }
                            } else {
                                isBannerEnabled = mcEnabled;
                            }
                        }
                    }
                }
                if (rc.getValue("my_creation_banner_ad_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    isBannerEnabled = rc.getBoolean("my_creation_banner_ad_enabled");
                }
                if (rc.getValue("my_creation_banner_ad_id").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    String remoteId = rc.getString("my_creation_banner_ad_id");
                    if (!remoteId.trim().isEmpty()) customAdId = remoteId.trim();
                }
            }
        } catch (Exception ignored) {}

        if (!isBannerEnabled || !MailER_NetworkUtils.isNetworkAvailable(this)) {
            if (btm != null) btm.setVisibility(View.GONE);
        } else {
            if (btm != null) btm.setVisibility(View.GONE);
            loadAdmobBannerAd(this, rl_ad, shimmer_view_container, customAdId);
        }
    }

    private void selectTab(boolean designs) {
        showDesigns = designs;
        setTemplateAdapter();
    }

    @Override
    protected void onSaveInstanceState(@androidx.annotation.NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("show_designs", showDesigns);
    }

    private void styleTab(TextView tab, boolean selected) {
        tab.setBackgroundResource(selected ? R.drawable.spawner_bg_tab_selected : R.drawable.spawner_bg_tab_normal);
        tab.setTextColor(selected ? android.graphics.Color.WHITE : android.graphics.Color.parseColor("#381079"));
        tab.setSelected(selected);
    }

    /** Opening a design needs the internet, as everywhere else, so the rewarded ad can be shown when the free time is over. */
    private void openDesign(int rowId) {
        if (MailER_NetworkUtils.isNetworkAvailable(this)) {
            MailER_PosterEditActivity.openDesign(this, rowId);
        } else {
            android.widget.Toast.makeText(this, "Make sure you are connected to internet!!", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void setTemplateAdapter() {
        styleTab(tabPosters, !showDesigns);
        styleTab(tabEditDesigns, showDesigns);
        txtEmptyMsg.setText(showDesigns ? R.string.no_saved_design : R.string.no_saved_poster);
        RecyclerView.LayoutManager mLayoutManager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(mLayoutManager);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));

        DisplayMetrics displayMetrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
        float screenDensity = getResources().getDisplayMetrics().density;
        int screenWidth = (displayMetrics).widthPixels;
        int cellWidth = (int) (screenWidth - (42 * screenDensity)) / 2;
        int cellHeight = (700 * cellWidth) / 507;

        java.util.ArrayList<MailER_TemplateInfo> designs = MailER_DesignStore.listAll(this);
        RecyclerView.Adapter<?> adapter;
        if (showDesigns) {
            adapter = new MailER_MyDesignAdapter(this, designs, cellWidth, cellHeight, new MailER_MyDesignAdapter.MyDesignClickListener() {
                @Override
                public void onPostClick(int rowId, int position) {
                    openDesign(rowId);
                }

                @Override
                public void onEmptyAdapter() {
                    txtEmptyMsg.setVisibility(View.VISIBLE);
                }
            });
        } else {
            // Posters whose editable design still exists get an Edit button
            java.util.HashMap<String, Integer> designOfImage = new java.util.HashMap<>();
            for (MailER_TemplateInfo row : designs) {
                if (!MailER_DesignStore.TYPE_SAVED.equals(row.getTYPE())) continue;
                for (String image : MailER_DesignStore.Meta.parse(row.getSEEK_VALUE()).images) {
                    designOfImage.put(image, row.getTEMPLATE_ID());
                }
            }
            myCreationAdapter = new MailER_MyCreationAdapter(this, new MailER_SignatureFileUtils(getApplicationContext()).getFilePaths(), cellWidth, cellHeight, () -> txtEmptyMsg.setVisibility(View.VISIBLE));
            myCreationAdapter.setEditableDesigns(designOfImage, this::openDesign);
            adapter = myCreationAdapter;
        }
        recyclerView.setAdapter(adapter);
        txtEmptyMsg.setVisibility(adapter.getItemCount() > 0 ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        setTemplateAdapter();
    }
}
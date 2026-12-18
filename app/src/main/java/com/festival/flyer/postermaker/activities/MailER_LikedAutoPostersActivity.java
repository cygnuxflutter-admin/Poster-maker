package com.festival.flyer.postermaker.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.makeityours.auto.MailER_AutoPosterAdapter;
import com.festival.flyer.postermaker.utils.MailER_AutoPosterLikeManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

public class MailER_LikedAutoPostersActivity extends AppCompatActivity {

    private RecyclerView rvLiked;
    private TextView tvNoData;
    private MailER_AutoPosterAdapter adapter;
    private MailER_AutoPosterLikeManager likeManager;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.spawner_activity_liked_auto_posters);

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                com.festival.flyer.postermaker.MyApplication.showBackPressInterstitialAd(MailER_LikedAutoPostersActivity.this, () -> finish());
            }
        });

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        findViewById(R.id.ic_back).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        rvLiked = findViewById(R.id.rv_liked);
        tvNoData = findViewById(R.id.tv_no_data);
        likeManager = new MailER_AutoPosterLikeManager(this);

        GridLayoutManager glm = new GridLayoutManager(this, 2);
        // Ad and loader rows take the full width, as in the other poster grids
        glm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int pos) {
                if (adapter != null && (adapter.isNativeAdPosition(pos) || adapter.isLoaderPosition(pos))) return 2;
                return 1;
            }
        });
        rvLiked.setLayoutManager(glm);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (adapter != null) adapter.destroyAds();
    }

    private String shownLiked = null; // liked list the current adapter shows

    @Override
    protected void onResume() {
        super.onResume();
        loadLikedTemplates();
    }

    private void loadLikedTemplates() {
        List<String> likedStrings = likeManager.getLikedTemplates();
        if (likedStrings.isEmpty()) {
            rvLiked.setVisibility(View.GONE);
            tvNoData.setVisibility(View.VISIBLE);
        } else {
            rvLiked.setVisibility(View.VISIBLE);
            tvNoData.setVisibility(View.GONE);

            String key = likedStrings.toString();
            if (adapter != null && key.equals(shownLiked)) return; // unchanged: keep the adapter and its loaded ads
            shownLiked = key;
            JSONArray array = new JSONArray();
            for (String str : likedStrings) {
                try {
                    array.put(new JSONObject(str));
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }

            if (adapter != null) adapter.destroyAds();
            adapter = new MailER_AutoPosterAdapter(this, array, array.toString());
            rvLiked.setAdapter(adapter);
        }
    }
}

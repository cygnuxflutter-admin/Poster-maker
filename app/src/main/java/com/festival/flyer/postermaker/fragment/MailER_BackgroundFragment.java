package com.festival.flyer.postermaker.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.adapter.MailER_BackgroundChildAdapter;
import com.festival.flyer.postermaker.model.MailER_BgImage;
import com.festival.flyer.postermaker.threadTask.MailER_GetBgData;
import com.festival.flyer.postermaker.utils.MailER_GridBatchHelper;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import java.util.ArrayList;
import java.util.Objects;

public class MailER_BackgroundFragment extends Fragment {

    private RecyclerView template_rv;
    private int catId;
    private String catName;
    private GetPosterListener getPosterListener;
    private ArrayList<MailER_BgImage> bgImages = new ArrayList<>();
    private ArrayList<MailER_BgImage> tempbgImages = new ArrayList<MailER_BgImage>();
    private MailER_PreferenceClass preferenceClass;
    private final Handler batchHandler = new Handler(Looper.getMainLooper());
    private Runnable batchRunnable;
    private boolean isLoadingNextBatch = false;
    private MailER_GridBatchHelper.BatchState batchState = new MailER_GridBatchHelper.BatchState();
    private MailER_GridBatchHelper.GridLoaderConfig loaderConfig;
    private MailER_BackgroundChildAdapter backgroundChildAdapter;
    public interface GetPosterListener {
        void onPosterClick(String path, boolean premium, ArrayList<MailER_BgImage> bgList, int position, String catName);
    }

    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.spawner_template_fragment, container, false);
        assert getArguments() != null;
        this.catId = getArguments().getInt("catId", 0);
        this.catName = getArguments().getString("catName", "");
        //noinspection unchecked
        preferenceClass = new MailER_PreferenceClass(getActivity());
        bgImages = (ArrayList<MailER_BgImage>) getArguments().getSerializable("posterDataLists");
        this.getPosterListener = (GetPosterListener) getActivity();
        template_rv = view.findViewById(R.id.template_rv);
        setPosterAdapter();
        return view;
    }

    public static Boolean TempisFirstShow = false;

    public void setPosterAdapter() {
        template_rv.setHasFixedSize(true);
        GridLayoutManager layoutManager = new GridLayoutManager(getActivity(), 2, LinearLayoutManager.VERTICAL, false);

        layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                if (tempbgImages != null && position < tempbgImages.size()) {
                    MailER_BgImage item = tempbgImages.get(position);
                    if (item == null || item == MailER_BackgroundChildAdapter.LOADER_ITEM) {
                        return 2; // Full Width (both columns) for Native Ad & Bottom Loader!
                    }
                }
                return 1; // 1 column for background item
            }
        });

        template_rv.setLayoutManager(layoutManager);

        DisplayMetrics displayMetrics = new DisplayMetrics();
        Objects.requireNonNull(getActivity()).getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
        int screenWidth = displayMetrics.widthPixels;
        int rvMargin = getResources().getDimensionPixelSize(com.intuit.sdp.R.dimen._6sdp);
        int cardMargin = getResources().getDimensionPixelSize(com.intuit.sdp.R.dimen._4sdp);
        int totalHorizontalMargin = (2 * rvMargin) + (4 * cardMargin);
        int cellWidth = (screenWidth - totalHorizontalMargin) / 2;
        int cellHeight = (700 * cellWidth) / 507;

        boolean isNativeEnabled = preferenceClass.getInt("backgrounds_native_enabled", 1) == 1;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, getActivity());
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("backgrounds")) {
                        org.json.JSONObject bgObj = root.optJSONObject("backgrounds");
                        if (bgObj != null && bgObj.has("native_ad")) {
                            isNativeEnabled = bgObj.getJSONObject("native_ad").optBoolean("enabled", isNativeEnabled);
                        }
                    }
                } else if (rc.getValue("backgrounds_native_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    isNativeEnabled = rc.getBoolean("backgrounds_native_enabled");
                }
            }
        } catch (Exception ignored) {}
        int firstAdCount = preferenceClass.getInt("bg_first_ad_count", preferenceClass.getInt("First_rv_count", 4));
        int repeatAdCount = preferenceClass.getInt("bg_repeat_ad_count", preferenceClass.getInt("rv_count", 6));
        final boolean finalNativeEnabled = isNativeEnabled;
        loaderConfig = MailER_GridBatchHelper.getConfig(getActivity(), "backgrounds");

        cancelPendingBatch();
        batchState = new MailER_GridBatchHelper.BatchState();
        tempbgImages.clear();
        MailER_GridBatchHelper.appendNextBatch(
                bgImages,
                tempbgImages,
                batchState,
                finalNativeEnabled,
                firstAdCount,
                repeatAdCount,
                loaderConfig,
                null,
                MailER_BackgroundChildAdapter.LOADER_ITEM
        );

        backgroundChildAdapter = new MailER_BackgroundChildAdapter(getActivity(), tempbgImages, cellWidth, cellHeight, (path, premium) -> {
            int pos = 0;
            if (bgImages != null) {
                for (int i = 0; i < bgImages.size(); i++) {
                    if (bgImages.get(i) != null && path.equals(bgImages.get(i).getImage_url())) {
                        pos = i;
                        break;
                    }
                }
            }
            getPosterListener.onPosterClick(path, premium, bgImages, pos, catName);
        });
        backgroundChildAdapter.setOnLoadMoreListener(() -> {
            if (isLoadingNextBatch || !batchState.hasPendingLoader) return;
            isLoadingNextBatch = true;
            batchRunnable = () -> {
                if (!isAdded() || getActivity() == null || getActivity().isFinishing() || getActivity().isDestroyed()) {
                    isLoadingNextBatch = false;
                    return;
                }
                int loaderIdx = tempbgImages.indexOf(MailER_BackgroundChildAdapter.LOADER_ITEM);
                if (loaderIdx >= 0) {
                    tempbgImages.remove(loaderIdx);
                    backgroundChildAdapter.notifyItemRemoved(loaderIdx);
                }
                int insertStart = tempbgImages.size();
                MailER_GridBatchHelper.appendNextBatch(
                        bgImages,
                        tempbgImages,
                        batchState,
                        finalNativeEnabled,
                        firstAdCount,
                        repeatAdCount,
                        loaderConfig,
                        null,
                        MailER_BackgroundChildAdapter.LOADER_ITEM
                );
                int addedCount = tempbgImages.size() - insertStart;
                if (addedCount > 0) {
                    backgroundChildAdapter.notifyItemRangeInserted(insertStart, addedCount);
                }
                isLoadingNextBatch = false;
            };
            batchHandler.postDelayed(batchRunnable, loaderConfig.delayMs);
        });
        template_rv.setAdapter(backgroundChildAdapter);
        template_rv.invalidate();
    }

    private void cancelPendingBatch() {
        isLoadingNextBatch = false;
        if (batchRunnable != null) {
            batchHandler.removeCallbacks(batchRunnable);
            batchRunnable = null;
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (template_rv != null && template_rv.getAdapter() != null) {
            template_rv.getAdapter().notifyDataSetChanged();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        cancelPendingBatch();
        if (backgroundChildAdapter != null) {
            backgroundChildAdapter.destroyAds();
        }
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        cancelPendingBatch();
        super.onDestroy();
    }
}

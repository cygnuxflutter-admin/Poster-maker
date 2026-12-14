package com.festival.flyer.postermaker.fragment;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.adapter.MailER_PosterGroupChildAdapter;
import com.festival.flyer.postermaker.model.MailER_PosterImage;
import com.festival.flyer.postermaker.utils.MailER_GridBatchHelper;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class MailER_TemplateFragment extends Fragment {

    private RecyclerView template_rv;
    private View subCategoryContainer;
    private LinearLayout llSubCategoryChips;
    private int catId;
    private String catName;
    private GetPosterListener getPosterListener;
    private ArrayList<MailER_PosterImage> posterThumbFulls;
    private ArrayList<MailER_PosterImage> activeFilteredPosters = new ArrayList<>();
    private ArrayList<MailER_PosterImage> tempposterThumbFulls = new ArrayList<MailER_PosterImage>();
    private String selectedSubCategoryKey = "all";
    private MailER_PreferenceClass preferenceClass;
    private final Handler batchHandler = new Handler(Looper.getMainLooper());
    private Runnable batchRunnable;
    private boolean isLoadingNextBatch = false;
    private MailER_GridBatchHelper.BatchState batchState = new MailER_GridBatchHelper.BatchState();
    private MailER_GridBatchHelper.GridLoaderConfig loaderConfig;
    private MailER_PosterGroupChildAdapter posterGroupChildAdapter;
    private boolean finalNativeEnabled = true;
    private int firstAdCount = 4;
    private int repeatAdCount = 6;
    public interface GetPosterListener {
        void onPosterClick(int cat_id, int post_id, boolean premium, ArrayList<MailER_PosterImage> posterList, int position, String catName);
    }


    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.spawner_template_fragment, container, false);
        assert getArguments() != null;
        this.catId = getArguments().getInt("catId");
        this.catName = getArguments().getString("catName", "");
        //noinspection unchecked
        preferenceClass = new MailER_PreferenceClass(getActivity());
        posterThumbFulls = (ArrayList<MailER_PosterImage>) getArguments().getSerializable("posterDataLists");
        if (posterThumbFulls == null) {
            posterThumbFulls = new ArrayList<>();
        }
        activeFilteredPosters = new ArrayList<>(posterThumbFulls);
        this.getPosterListener = (GetPosterListener) getActivity();
        subCategoryContainer = view.findViewById(R.id.ll_sub_category_container);
        llSubCategoryChips = view.findViewById(R.id.ll_sub_category_chips);
        template_rv = view.findViewById(R.id.template_rv);
        template_rv.setAdapter(null);
        setupSubCategoryChips();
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
                if (tempposterThumbFulls != null && position < tempposterThumbFulls.size()) {
                    MailER_PosterImage item = tempposterThumbFulls.get(position);
                    if (item == null || item == MailER_PosterGroupChildAdapter.LOADER_ITEM) {
                        return 2; // Full Width (both columns) for Native Ad & Bottom Loader!
                    }
                }
                return 1; // 1 column for poster item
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

        boolean isNativeEnabled = preferenceClass.getInt("templates_native_enabled", 1) == 1;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, getActivity());
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("templates")) {
                        org.json.JSONObject tObj = root.optJSONObject("templates");
                        if (tObj != null && tObj.has("native_ad")) {
                            isNativeEnabled = tObj.getJSONObject("native_ad").optBoolean("enabled", isNativeEnabled);
                        }
                    }
                } else if (rc.getValue("templates_native_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    isNativeEnabled = rc.getBoolean("templates_native_enabled");
                }
            }
        } catch (Exception ignored) {}
        firstAdCount = preferenceClass.getInt("First_rv_count", 4);
        repeatAdCount = preferenceClass.getInt("rv_count", 6);
        finalNativeEnabled = isNativeEnabled;
        loaderConfig = MailER_GridBatchHelper.getConfig(getActivity(), "templates");

        cancelPendingBatch();
        batchState = new MailER_GridBatchHelper.BatchState();
        tempposterThumbFulls.clear();
        MailER_GridBatchHelper.appendNextBatch(
                activeFilteredPosters,
                tempposterThumbFulls,
                batchState,
                finalNativeEnabled,
                firstAdCount,
                repeatAdCount,
                loaderConfig,
                null,
                MailER_PosterGroupChildAdapter.LOADER_ITEM
        );

        posterGroupChildAdapter = new MailER_PosterGroupChildAdapter(getActivity(), tempposterThumbFulls, catId, cellWidth, cellHeight, (c_id, p_id, premium) -> {
            int pos = 0;
            ArrayList<MailER_PosterImage> sourceList = activeFilteredPosters != null ? activeFilteredPosters : posterThumbFulls;
            if (sourceList != null) {
                for (int i = 0; i < sourceList.size(); i++) {
                    if (sourceList.get(i).getPost_id() == p_id) {
                        pos = i;
                        break;
                    }
                }
            }
            getPosterListener.onPosterClick(c_id, p_id, premium, sourceList, pos, catName);
        });
        posterGroupChildAdapter.setOnLoadMoreListener(() -> {
            if (isLoadingNextBatch || !batchState.hasPendingLoader) return;
            isLoadingNextBatch = true;
            batchRunnable = () -> {
                if (!isAdded() || getActivity() == null || getActivity().isFinishing() || getActivity().isDestroyed()) {
                    isLoadingNextBatch = false;
                    return;
                }
                int loaderIdx = tempposterThumbFulls.indexOf(MailER_PosterGroupChildAdapter.LOADER_ITEM);
                if (loaderIdx >= 0) {
                    tempposterThumbFulls.remove(loaderIdx);
                    posterGroupChildAdapter.notifyItemRemoved(loaderIdx);
                }
                int insertStart = tempposterThumbFulls.size();
                MailER_GridBatchHelper.appendNextBatch(
                        activeFilteredPosters,
                        tempposterThumbFulls,
                        batchState,
                        finalNativeEnabled,
                        firstAdCount,
                        repeatAdCount,
                        loaderConfig,
                        null,
                        MailER_PosterGroupChildAdapter.LOADER_ITEM
                );
                int addedCount = tempposterThumbFulls.size() - insertStart;
                if (addedCount > 0) {
                    posterGroupChildAdapter.notifyItemRangeInserted(insertStart, addedCount);
                }
                isLoadingNextBatch = false;
            };
            batchHandler.postDelayed(batchRunnable, loaderConfig.delayMs);
        });
        template_rv.setAdapter(posterGroupChildAdapter);
        template_rv.invalidate();
    }

    private void setupSubCategoryChips() {
        if (subCategoryContainer == null || llSubCategoryChips == null || getContext() == null) return;

        Map<String, String> availableSubCats = new LinkedHashMap<>();
        if (posterThumbFulls != null) {
            for (MailER_PosterImage poster : posterThumbFulls) {
                if (poster == null) continue;
                String raw = poster.getSubCategory();
                String key = normalizeSubCategoryKey(raw);
                if (!key.isEmpty() && !availableSubCats.containsKey(key)) {
                    availableSubCats.put(key, formatSubCategoryLabel(key, raw));
                }
            }
        }

        if (availableSubCats.isEmpty()) {
            subCategoryContainer.setVisibility(View.GONE);
            selectedSubCategoryKey = "all";
            activeFilteredPosters = posterThumbFulls != null ? new ArrayList<>(posterThumbFulls) : new ArrayList<>();
            return;
        }

        List<String> orderedKeys = new ArrayList<>();
        orderedKeys.add("all");
        List<String> preferredOrder = Arrays.asList("sale", "wish", "party", "invitation");
        for (String pref : preferredOrder) {
            if (availableSubCats.containsKey(pref)) {
                orderedKeys.add(pref);
            }
        }
        for (String key : availableSubCats.keySet()) {
            if (!orderedKeys.contains(key)) {
                orderedKeys.add(key);
            }
        }

        subCategoryContainer.setVisibility(View.VISIBLE);
        llSubCategoryChips.removeAllViews();

        float density = getResources().getDisplayMetrics().density;
        int padH = (int) (4f * density);
        int padTop = (int) (7f * density);
        int marginEnd = (int) (18f * density);
        int indicatorTopMargin = (int) (5f * density);
        int indicatorHeight = Math.max(2, Math.round(2.5f * density));

        for (String key : orderedKeys) {
            String label = "all".equals(key) ? "All" : availableSubCats.get(key);

            LinearLayout tabItem = new LinearLayout(getContext());
            tabItem.setOrientation(LinearLayout.VERTICAL);
            tabItem.setGravity(Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            itemLp.setMarginEnd(marginEnd);
            tabItem.setLayoutParams(itemLp);
            tabItem.setPadding(padH, padTop, padH, 0);

            TextView tvLabel = new TextView(getContext());
            tvLabel.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            tvLabel.setGravity(Gravity.CENTER);
            tvLabel.setTextSize(13f);
            tvLabel.setSingleLine(true);
            tvLabel.setText(label);

            View indicator = new View(getContext());
            LinearLayout.LayoutParams indLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    indicatorHeight
            );
            indLp.topMargin = indicatorTopMargin;
            indicator.setLayoutParams(indLp);

            tabItem.addView(tvLabel);
            tabItem.addView(indicator);
            tabItem.setTag(key);
            tabItem.setOnClickListener(v -> onSubCategoryChipSelected(key));
            llSubCategoryChips.addView(tabItem);
        }

        if (!orderedKeys.contains(selectedSubCategoryKey)) {
            selectedSubCategoryKey = "all";
        }
        refreshChipSelectionStates();
        rebuildFilteredPosterList();
    }

    private void onSubCategoryChipSelected(String key) {
        if (key == null || key.equals(selectedSubCategoryKey)) return;
        selectedSubCategoryKey = key;
        refreshChipSelectionStates();
        rebuildFilteredPosterList();
        if (posterGroupChildAdapter != null) {
            cancelPendingBatch();
            batchState = new MailER_GridBatchHelper.BatchState();
            tempposterThumbFulls.clear();
            MailER_GridBatchHelper.appendNextBatch(
                    activeFilteredPosters,
                    tempposterThumbFulls,
                    batchState,
                    finalNativeEnabled,
                    firstAdCount,
                    repeatAdCount,
                    loaderConfig,
                    null,
                    MailER_PosterGroupChildAdapter.LOADER_ITEM
            );
            posterGroupChildAdapter.resetFailedAdSlots();
            posterGroupChildAdapter.notifyDataSetChanged();
            if (template_rv != null) {
                template_rv.scrollToPosition(0);
            }
        }
    }

    private void rebuildFilteredPosterList() {
        activeFilteredPosters = new ArrayList<>();
        if (posterThumbFulls == null) return;
        if ("all".equals(selectedSubCategoryKey)) {
            activeFilteredPosters.addAll(posterThumbFulls);
            return;
        }
        for (MailER_PosterImage poster : posterThumbFulls) {
            if (poster != null && selectedSubCategoryKey.equals(normalizeSubCategoryKey(poster.getSubCategory()))) {
                activeFilteredPosters.add(poster);
            }
        }
    }

    private void refreshChipSelectionStates() {
        if (llSubCategoryChips == null || getContext() == null) return;
        float density = getResources().getDisplayMetrics().density;
        float barRadius = 2f * density;
        Typeface boldFont = ResourcesCompat.getFont(getContext(), R.font.spawner_visbyroundcf_bold);
        Typeface mediumFont = ResourcesCompat.getFont(getContext(), R.font.spawner_visbyroundcf_medium);

        for (int i = 0; i < llSubCategoryChips.getChildCount(); i++) {
            View child = llSubCategoryChips.getChildAt(i);
            if (!(child instanceof LinearLayout)) continue;
            LinearLayout tabItem = (LinearLayout) child;
            if (tabItem.getChildCount() < 2) continue;

            TextView tvLabel = (TextView) tabItem.getChildAt(0);
            View indicator = tabItem.getChildAt(1);
            boolean selected = selectedSubCategoryKey.equals(tabItem.getTag());

            if (selected) {
                tvLabel.setTextColor(Color.parseColor("#7B2FF7"));
                tvLabel.setTypeface(boldFont != null ? boldFont : Typeface.DEFAULT_BOLD);
                GradientDrawable bar = new GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{Color.parseColor("#7B2FF7"), Color.parseColor("#E040A0")}
                );
                bar.setCornerRadius(barRadius);
                indicator.setBackground(bar);
                indicator.setVisibility(View.VISIBLE);
            } else {
                tvLabel.setTextColor(Color.parseColor("#64748B"));
                tvLabel.setTypeface(mediumFont != null ? mediumFont : Typeface.DEFAULT);
                indicator.setBackground(null);
                indicator.setVisibility(View.INVISIBLE);
            }
        }
    }

    private String normalizeSubCategoryKey(String raw) {
        if (raw == null) return "";
        // Fold "_", "-" and repeated spaces so "wedding_card" and "Wedding Card" become one tab (the label
        // formatter already showed both as "Wedding Card", giving two identical-looking tabs).
        String k = raw.trim().toLowerCase(Locale.US).replace('_', ' ').replace('-', ' ').replaceAll("\\s+", " ");
        if (k.isEmpty() || "null".equals(k)) return "";
        if (k.contains("wish") || k.contains("greeting")) return "wish";
        if (k.contains("sale") || k.contains("offer") || k.contains("discount")) return "sale";
        if (k.contains("invit")) return "invitation"; // before "party", so "Event Invitation" is an invitation
        if (k.contains("party") || k.contains("event") || k.contains("night") || k.matches(".*\\bdj\\b.*")) return "party";
        return k;
    }

    private String formatSubCategoryLabel(String key, String raw) {
        if ("wish".equals(key)) return "✨ Wishes";
        if ("sale".equals(key)) return "🏷️ Sale";
        if ("party".equals(key)) return "🎉 Party";
        if ("invitation".equals(key)) return "✉️ Invitation";
        String clean = raw != null ? raw.trim() : key;
        if (clean.isEmpty()) return key;
        String[] words = clean.replace('_', ' ').split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0)));
            if (w.length() > 1) sb.append(w.substring(1).toLowerCase(Locale.US));
        }
        return sb.toString();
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
        if (posterGroupChildAdapter != null) {
            posterGroupChildAdapter.destroyAds();
        }
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        cancelPendingBatch();
        super.onDestroy();
    }
}

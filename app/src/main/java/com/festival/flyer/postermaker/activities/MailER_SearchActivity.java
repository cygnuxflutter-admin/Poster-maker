package com.festival.flyer.postermaker.activities;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.adapter.MailER_SearchCategoryAdapter;
import com.festival.flyer.postermaker.controller.MailER_BGSelectionController;
import com.festival.flyer.postermaker.controller.MailER_TemplateSelectionController;
import com.festival.flyer.postermaker.model.MailER_BgModel;
import com.festival.flyer.postermaker.model.MailER_PosterModel;
import com.festival.flyer.postermaker.model.MailER_SearchCategoryItem;
import com.festival.flyer.postermaker.utils.MailER_AppCacheManager;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MailER_SearchActivity extends AppCompatActivity {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_TEMPLATES = 1;
    private static final int FILTER_BACKGROUNDS = 2;

    private int activeFilter = FILTER_ALL; // Default: All categories

    private EditText etSearch;
    private ImageView icClearSearch;
    private TextView chipAll, chipTemplates, chipBackgrounds;
    private RecyclerView rvSearchResults;
    private LinearLayout llEmptyState;
    private TextView tvEmptyTitle, tvEmptySubtitle;

    private final List<MailER_SearchCategoryItem> allCategories = new ArrayList<>();
    private final List<MailER_SearchCategoryItem> templateCategories = new ArrayList<>();
    private final List<MailER_SearchCategoryItem> backgroundCategories = new ArrayList<>();
    private final List<MailER_SearchCategoryItem> displayedList = new ArrayList<>();

    private MailER_SearchCategoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.spawner_activity_search);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        initViews();
        loadCategoriesData();
        setupRecyclerView();
        setupFilterChips();
        setupSearchInput();

        // Back press handling with search interstitial counter
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackScreenBack(MailER_SearchActivity.this, "search_screen", "previous");
                com.festival.flyer.postermaker.MyApplication.showSearchInterstitialAd(MailER_SearchActivity.this, MailER_SearchActivity.this::finish);
            }
        });

        // Auto focus search field and show keyboard
        etSearch.requestFocus();
        etSearch.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(etSearch, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 200);
    }

    private void initViews() {
        ImageView icBack = findViewById(R.id.ic_back);
        icBack.setOnClickListener(v -> {
            com.festival.flyer.postermaker.MyApplication.showSearchInterstitialAd(MailER_SearchActivity.this, MailER_SearchActivity.this::finish);
        });

        etSearch = findViewById(R.id.et_search);
        icClearSearch = findViewById(R.id.ic_clear_search);
        chipAll = findViewById(R.id.chip_all);
        chipTemplates = findViewById(R.id.chip_templates);
        chipBackgrounds = findViewById(R.id.chip_backgrounds);
        rvSearchResults = findViewById(R.id.rv_search_results);
        llEmptyState = findViewById(R.id.ll_empty_state);
        tvEmptyTitle = findViewById(R.id.tv_empty_title);
        tvEmptySubtitle = findViewById(R.id.tv_empty_subtitle);

        icClearSearch.setOnClickListener(v -> {
            etSearch.setText("");
            icClearSearch.setVisibility(View.GONE);
        });
    }

    private void loadCategoriesData() {
        allCategories.clear();
        templateCategories.clear();
        backgroundCategories.clear();

        MailER_PreferenceClass pref = new MailER_PreferenceClass(this);

        // 1. Load Template Categories from memory or cache
        if (MailER_TemplateSelectionController.allCategoriesData != null && !MailER_TemplateSelectionController.allCategoriesData.isEmpty()) {
            for (MailER_PosterModel model : MailER_TemplateSelectionController.allCategoriesData) {
                if (model != null && model.getCat_name() != null && !"More".equalsIgnoreCase(model.getCat_name())) {
                    MailER_SearchCategoryItem item = new MailER_SearchCategoryItem(
                            String.valueOf(model.getCat_id()),
                            model.getCat_name(),
                            model.getThumb_img(),
                            MailER_SearchCategoryItem.CategoryType.TEMPLATE,
                            model.getPoster_list() != null ? model.getPoster_list().size() : 0
                    );
                    templateCategories.add(item);
                }
            }
        }

        if (templateCategories.isEmpty()) {
            String cachedTemplates = MailER_AppCacheManager.getTemplates(this);
            if (cachedTemplates != null && !cachedTemplates.trim().isEmpty()) {
                parseTemplatesJson(cachedTemplates, pref);
            }
        }

        // 2. Load Background Categories from memory or cache
        if (MailER_BGSelectionController.allCategoriesData != null && !MailER_BGSelectionController.allCategoriesData.isEmpty()) {
            for (MailER_BgModel bg : MailER_BGSelectionController.allCategoriesData) {
                if (bg != null && bg.getCategory_name() != null && !"More".equalsIgnoreCase(bg.getCategory_name())) {
                    String thumb = "";
                    if (bg.getCategory_list() != null && !bg.getCategory_list().isEmpty() && bg.getCategory_list().get(0) != null) {
                        thumb = bg.getCategory_list().get(0).getThumb_url();
                    }
                    MailER_SearchCategoryItem item = new MailER_SearchCategoryItem(
                            String.valueOf(bg.getCategory_id()),
                            bg.getCategory_name(),
                            thumb,
                            MailER_SearchCategoryItem.CategoryType.BACKGROUND,
                            bg.getCategory_list() != null ? bg.getCategory_list().size() : 0
                    );
                    backgroundCategories.add(item);
                }
            }
        }

        if (backgroundCategories.isEmpty()) {
            String cachedBg = MailER_AppCacheManager.getBackgrounds(this);
            if (cachedBg != null && !cachedBg.trim().isEmpty()) {
                parseBackgroundsJson(cachedBg, pref);
            }
        }

        // Sort alphabetically
        Collections.sort(templateCategories, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        Collections.sort(backgroundCategories, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));

        allCategories.addAll(templateCategories);
        allCategories.addAll(backgroundCategories);
        Collections.sort(allCategories, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));

        // Update chip texts (clean, no counts)
        chipAll.setText("All");
        chipTemplates.setText("🎨 Templates");
        chipBackgrounds.setText("🖼️ Backgrounds");

        // If categories are empty because user hasn't visited selection screens, fetch from network!
        if (backgroundCategories.isEmpty()) {
            fetchBackgroundsFromNetwork();
        }
        if (templateCategories.isEmpty()) {
            fetchTemplatesFromNetwork();
        }
    }

    private void parseTemplatesJson(String json, MailER_PreferenceClass pref) {
        try {
            JSONObject obj = new JSONObject(json);
            String fieldArr = pref.getDataType("field_4");
            if (fieldArr == null || fieldArr.isEmpty()) fieldArr = "poster";
            if (!obj.has(fieldArr) && obj.has("poster")) fieldArr = "poster";
            if (!obj.has(fieldArr) && obj.has("data")) fieldArr = "data";

            if (obj.has(fieldArr)) {
                JSONArray arr = obj.getJSONArray(fieldArr);
                String fieldId = pref.getDataType("field_46");
                String fieldName = pref.getDataType("field_5");
                String fieldThumb = pref.getDataType("field_6");
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject c = arr.getJSONObject(i);
                    String id = c.optString(fieldId, c.optString("cat_id", c.optString("id", String.valueOf(i))));
                    String name = c.optString(fieldName, c.optString("cat_name", c.optString("name", "")));
                    String thumb = fieldThumb != null && !fieldThumb.isEmpty() ? c.optString(fieldThumb, "") : "";
                    if (!name.isEmpty() && !"More".equalsIgnoreCase(name)) {
                        templateCategories.add(new MailER_SearchCategoryItem(
                                id, name, thumb, MailER_SearchCategoryItem.CategoryType.TEMPLATE, 0
                        ));
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    private void parseBackgroundsJson(String json, MailER_PreferenceClass pref) {
        try {
            JSONObject obj = new JSONObject(json);
            String fieldArr = pref.getDataType("field_39");
            if (fieldArr == null || fieldArr.isEmpty()) fieldArr = "background";
            if (!obj.has(fieldArr) && obj.has("background")) fieldArr = "background";
            if (!obj.has(fieldArr) && obj.has("data")) fieldArr = "data";

            if (obj.has(fieldArr)) {
                JSONArray arr = obj.getJSONArray(fieldArr);
                String fieldId = pref.getDataType("field_40");
                String fieldName = pref.getDataType("field_41");
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject c = arr.getJSONObject(i);
                    String id = c.optString(fieldId, c.optString("cat_id", c.optString("category_id", c.optString("id", String.valueOf(i)))));
                    String name = c.optString(fieldName, c.optString("cat_name", c.optString("category_name", c.optString("name", ""))));
                    if (!name.isEmpty() && !"More".equalsIgnoreCase(name)) {
                        backgroundCategories.add(new MailER_SearchCategoryItem(
                                id, name, "", MailER_SearchCategoryItem.CategoryType.BACKGROUND, 0
                        ));
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    private void fetchBackgroundsFromNetwork() {
        MailER_PreferenceClass pref = new MailER_PreferenceClass(this);
        String key = pref.getDataType("field_0");
        String baseUrl = pref.getDataType("field_51");
        String apiPath = pref.getDataType("field_34");
        String endpoint = pref.getDataType("field_38");
        if (baseUrl == null || baseUrl.isEmpty() || apiPath == null || endpoint == null || endpoint.isEmpty()) {
            return;
        }
        String requestUrl = baseUrl + apiPath + endpoint;

        StringRequest stringRequest = new StringRequest(Request.Method.POST, requestUrl, response -> {
            if (response != null && !response.trim().isEmpty()) {
                MailER_AppCacheManager.saveBackgrounds(this, response);
                backgroundCategories.clear();
                parseBackgroundsJson(response, pref);
                if (!backgroundCategories.isEmpty()) {
                    Collections.sort(backgroundCategories, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                    allCategories.clear();
                    allCategories.addAll(templateCategories);
                    allCategories.addAll(backgroundCategories);
                    Collections.sort(allCategories, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                    runOnUiThread(() -> filterCategories(etSearch != null ? etSearch.getText().toString() : ""));
                }
            }
        }, error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> postMap = new HashMap<>();
                postMap.put(pref.getDataType("field_47"), key != null ? key : "");
                postMap.put(pref.getDataType("field_48"), "1");
                return postMap;
            }
        };
        com.festival.flyer.postermaker.utils.MailER_VolleyQueue.get(this).add(stringRequest);
    }

    private void fetchTemplatesFromNetwork() {
        MailER_PreferenceClass pref = new MailER_PreferenceClass(this);
        String key = pref.getDataType("field_0");
        String baseUrl = pref.getDataType("field_51");
        String apiPath = pref.getDataType("field_34");
        String endpoint = pref.getDataType("field_35");
        if (baseUrl == null || baseUrl.isEmpty() || apiPath == null || endpoint == null || endpoint.isEmpty()) {
            return;
        }
        String requestUrl = baseUrl + apiPath + endpoint;

        StringRequest stringRequest = new StringRequest(Request.Method.POST, requestUrl, response -> {
            if (response != null && !response.trim().isEmpty()) {
                MailER_AppCacheManager.saveTemplates(this, response);
                templateCategories.clear();
                parseTemplatesJson(response, pref);
                if (!templateCategories.isEmpty()) {
                    Collections.sort(templateCategories, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                    allCategories.clear();
                    allCategories.addAll(templateCategories);
                    allCategories.addAll(backgroundCategories);
                    Collections.sort(allCategories, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                    runOnUiThread(() -> filterCategories(etSearch != null ? etSearch.getText().toString() : ""));
                }
            }
        }, error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> postMap = new HashMap<>();
                postMap.put(pref.getDataType("field_47"), key != null ? key : "");
                postMap.put(pref.getDataType("field_48"), "1");
                postMap.put(pref.getDataType("field_46"), "0");
                postMap.put(pref.getDataType("field_8"), "0");
                return postMap;
            }
        };
        com.festival.flyer.postermaker.utils.MailER_VolleyQueue.get(this).add(stringRequest);
    }

    private void setupRecyclerView() {
        rvSearchResults.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MailER_SearchCategoryAdapter(this, displayedList, this::onCategoryClicked);
        rvSearchResults.setAdapter(adapter);

        filterCategories("");
    }

    private void setupFilterChips() {
        chipAll.setOnClickListener(v -> {
            activeFilter = FILTER_ALL;
            updateChipsUI();
            filterCategories(etSearch.getText().toString());
        });

        chipTemplates.setOnClickListener(v -> {
            activeFilter = FILTER_TEMPLATES;
            updateChipsUI();
            filterCategories(etSearch.getText().toString());
        });

        chipBackgrounds.setOnClickListener(v -> {
            activeFilter = FILTER_BACKGROUNDS;
            updateChipsUI();
            filterCategories(etSearch.getText().toString());
        });

        updateChipsUI();
    }

    private void updateChipsUI() {
        // Reset all
        chipAll.setBackgroundResource(R.drawable.spawner_bg_filter_chip_unselected);
        chipAll.setTextColor(Color.parseColor("#666666"));

        chipTemplates.setBackgroundResource(R.drawable.spawner_bg_filter_chip_unselected);
        chipTemplates.setTextColor(Color.parseColor("#666666"));

        chipBackgrounds.setBackgroundResource(R.drawable.spawner_bg_filter_chip_unselected);
        chipBackgrounds.setTextColor(Color.parseColor("#666666"));

        // Highlight active
        switch (activeFilter) {
            case FILTER_ALL:
                chipAll.setBackgroundResource(R.drawable.spawner_bg_filter_chip_selected);
                chipAll.setTextColor(Color.WHITE);
                break;
            case FILTER_TEMPLATES:
                chipTemplates.setBackgroundResource(R.drawable.spawner_bg_filter_chip_selected);
                chipTemplates.setTextColor(Color.WHITE);
                break;
            case FILTER_BACKGROUNDS:
                chipBackgrounds.setBackgroundResource(R.drawable.spawner_bg_filter_chip_selected);
                chipBackgrounds.setTextColor(Color.WHITE);
                break;
        }
    }

    private void setupSearchInput() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString();
                icClearSearch.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                filterCategories(query);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void filterCategories(String query) {
        displayedList.clear();

        List<MailER_SearchCategoryItem> sourceList;
        switch (activeFilter) {
            case FILTER_TEMPLATES:
                sourceList = templateCategories;
                break;
            case FILTER_BACKGROUNDS:
                sourceList = backgroundCategories;
                break;
            case FILTER_ALL:
            default:
                sourceList = allCategories;
                break;
        }

        String trimmed = query.trim().toLowerCase();
        if (trimmed.isEmpty()) {
            displayedList.addAll(sourceList);
        } else {
            List<MailER_SearchCategoryItem> startsWithList = new ArrayList<>();
            List<MailER_SearchCategoryItem> wordStartsList = new ArrayList<>();
            List<MailER_SearchCategoryItem> containsList = new ArrayList<>();

            for (MailER_SearchCategoryItem item : sourceList) {
                String nameLower = item.getName().toLowerCase();
                if (nameLower.startsWith(trimmed)) {
                    startsWithList.add(item);
                } else {
                    boolean wordMatched = false;
                    String[] words = nameLower.split("\\s+");
                    for (String w : words) {
                        if (w.startsWith(trimmed)) {
                            wordStartsList.add(item);
                            wordMatched = true;
                            break;
                        }
                    }
                    if (!wordMatched && nameLower.contains(trimmed)) {
                        containsList.add(item);
                    }
                }
            }

            displayedList.addAll(startsWithList);
            displayedList.addAll(wordStartsList);
            displayedList.addAll(containsList);
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        if (displayedList.isEmpty()) {
            rvSearchResults.setVisibility(View.GONE);
            llEmptyState.setVisibility(View.VISIBLE);
            tvEmptyTitle.setText("No categories found");
            if (!trimmed.isEmpty()) {
                tvEmptySubtitle.setText("No results for \"" + query.trim() + "\". Try a different keyword.");
            } else {
                tvEmptySubtitle.setText("No categories available in this section.");
            }
        } else {
            rvSearchResults.setVisibility(View.VISIBLE);
            llEmptyState.setVisibility(View.GONE);
        }
    }

    private void onCategoryClicked(MailER_SearchCategoryItem item) {
        com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackCategorySelected(this, item.getId(), item.getName(), "search_screen");
        com.festival.flyer.postermaker.MyApplication.showSearchInterstitialAd(this, () -> {
            if (item.getType() == MailER_SearchCategoryItem.CategoryType.TEMPLATE) {
                Intent intent = new Intent(this, MailER_TemplateSelectionActivity.class);
                intent.putExtra("selected_category", item.getName());
                intent.putExtra("cat_id", item.getId());
                startActivity(intent);
            } else {
                Intent intent = new Intent(this, MailER_BackgroundSelectionActivity.class);
                intent.putExtra("selected_category", item.getName());
                intent.putExtra("cat_id", item.getId());
                startActivity(intent);
            }
        });
    }
}

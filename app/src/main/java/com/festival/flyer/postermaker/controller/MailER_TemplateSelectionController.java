package com.festival.flyer.postermaker.controller;



import android.app.Activity;

import android.content.Intent;

import android.util.Base64;

import android.util.Log;



import android.view.View;



import androidx.fragment.app.FragmentManager;

import androidx.viewpager.widget.ViewPager;



import com.afollestad.materialdialogs.MaterialDialog;

import com.android.volley.DefaultRetryPolicy;

import com.android.volley.Request;

import com.android.volley.toolbox.StringRequest;

import com.android.volley.toolbox.Volley;

import com.facebook.shimmer.ShimmerFrameLayout;

import com.festival.flyer.postermaker.R;

import com.festival.flyer.postermaker.activities.MailER_MainSecurity;

import com.festival.flyer.postermaker.fragment.MailER_TemplateFragment;

import com.festival.flyer.postermaker.fragment.MailER_TemplatePagerAdapter;

import com.festival.flyer.postermaker.model.MailER_PosterImage;

import com.festival.flyer.postermaker.model.MailER_PosterModel;

import com.festival.flyer.postermaker.threadTask.MailER_GetTemplateData;

import com.festival.flyer.postermaker.utils.MailER_MaterialDialogUtils;

import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import com.festival.flyer.postermaker.view.MailER_PagerSlidingTabStrip;



import org.json.JSONArray;

import org.json.JSONObject;



import java.nio.charset.StandardCharsets;

import java.util.ArrayList;

import java.util.List;

import java.util.HashMap;

import java.util.Map;

import java.util.Objects;



public class MailER_TemplateSelectionController {



    private final Activity activity;

    private final FragmentManager supportFragmentManager;

    private final MailER_PreferenceClass preferenceClass;

    private MaterialDialog materialDialog;



    private ShimmerFrameLayout shimmerSkeleton;

    private View viewPagerLay;

    private View viewPager;



    private String initialCategoryToSelect;

    private String initialCatIdToSelect;

    private int preservedSelectedCategoryIndex = -1;



    public MailER_TemplateSelectionController(Activity activity, FragmentManager supportFragmentManager, MailER_PreferenceClass preferenceClass, String initialCategoryToSelect) {

        this(activity, supportFragmentManager, preferenceClass, initialCategoryToSelect, null);

    }



    public MailER_TemplateSelectionController(Activity activity, FragmentManager supportFragmentManager, MailER_PreferenceClass preferenceClass, String initialCategoryToSelect, String initialCatIdToSelect) {

        this.activity = activity;

        this.supportFragmentManager = supportFragmentManager;

        this.preferenceClass = preferenceClass;

        this.initialCategoryToSelect = initialCategoryToSelect;

        this.initialCatIdToSelect = initialCatIdToSelect;

        currentSelectedCategoryIndex = 0;

        initSkeletonViews();

        loadTemplates();

    }



    private void initSkeletonViews() {

        if (activity != null) {

            shimmerSkeleton = activity.findViewById(R.id.shimmer_skeleton_container);

            viewPagerLay = activity.findViewById(R.id.viewPagerLay);

            viewPager = activity.findViewById(R.id.viewPager);

        }

    }



    public void showSkeleton() {

        if (shimmerSkeleton == null) {

            initSkeletonViews();

        }

        if (shimmerSkeleton != null) {

            shimmerSkeleton.setVisibility(View.VISIBLE);

            shimmerSkeleton.startShimmer();

        }

        if (viewPagerLay != null) {

            viewPagerLay.setVisibility(View.GONE);

        }

        if (viewPager != null) {

            viewPager.setVisibility(View.GONE);

        }

    }



    public void hideSkeleton() {

        if (shimmerSkeleton == null) {

            initSkeletonViews();

        }

        if (shimmerSkeleton != null) {

            shimmerSkeleton.stopShimmer();

            shimmerSkeleton.setVisibility(View.GONE);

        }

        if (viewPagerLay != null) {

            viewPagerLay.setVisibility(View.VISIBLE);

        }

        if (viewPager != null) {

            viewPager.setVisibility(View.VISIBLE);

        }

    }



    public void loadTemplates() {
        if (allCategoriesData != null && !allCategoriesData.isEmpty()) {
            hideSkeleton();
            setPagerAdapter(allCategoriesData);
            getTemplateThumb(preferenceClass.getDataType("field_0"), true);
            return;
        }

        String cachedTemplates = com.festival.flyer.postermaker.utils.MailER_AppCacheManager.getTemplates(activity);

        boolean hasCache = false;

        if (cachedTemplates != null && !cachedTemplates.trim().isEmpty()) {

            hasCache = parseAndLoadTemplateData(cachedTemplates, true);

        }



        if (!hasCache) {

            showSkeleton();

        }

        getTemplateThumb(preferenceClass.getDataType("field_0"), hasCache);

    }



    public void getTemplateThumb(final String key) {

        getTemplateThumb(key, false);

    }



    public void getTemplateThumb(final String key, final boolean hasCache) {

        String requestUrl = preferenceClass.getDataType("field_51") + preferenceClass.getDataType("field_34") + preferenceClass.getDataType("field_35");

        android.util.Log.d("API_CALL_DEBUG", "REQUEST URL (Template): " + requestUrl);

        StringRequest stringRequest = new StringRequest(Request.Method.POST, requestUrl, response -> {

            android.util.Log.d("API_CALL_DEBUG", "RESPONSE FROM (Template): " + requestUrl + "\nDATA: " + response);

            try {

                Log.d("xgdgdg", "getTemplateThumb: " + response);

                JSONObject jsonObject = new JSONObject(response);

                int error = jsonObject.getInt(preferenceClass.getDataType("field_3"));

                if (error == 0 || error == 404) {

                    if (!hasCache) {

                        dismissMaterialDialog();

                        MailER_MaterialDialogUtils.getInstance().errorDialog2(activity, activity.getResources().getString(R.string.something_went_wrong));

                    }

                    return;

                }

                if (error == 1) {

                    boolean success = parseAndLoadTemplateData(response, false);

                    if (success) {

                        com.festival.flyer.postermaker.utils.MailER_AppCacheManager.saveTemplates(activity, response);

                    }

                }

            } catch (Exception e) {

                if (!hasCache) {

                    dismissMaterialDialog();

                    try {

                        String text11 = null;

                        if (preferenceClass.getDecryptionType() == 0) {

                            byte[] octets = Base64.decode(response, Base64.URL_SAFE);

                            String text_base = new String(octets, StandardCharsets.UTF_8);

                            byte[] octets1 = Base64.decode(text_base, Base64.URL_SAFE);

                            text11 = new String(octets1, StandardCharsets.UTF_8);

                        } else if (preferenceClass.getDecryptionType() == 1) {

                            MailER_MainSecurity decrypted = MailER_MainSecurity.decrypt(preferenceClass.getDataType("main_key"), response);

                            text11 = decrypted.getData();

                        }

                        MailER_MaterialDialogUtils.getInstance().errorDialog(activity, text11);

                    } catch (Exception e1) {

                        MailER_MaterialDialogUtils.getInstance().errorDialog(activity, e.getMessage());

                    }

                }

            }

        }, error -> {

            Log.e("---API_DATA---", "--- ERROR (Template Thumb) ---");

            Log.e("---API_DATA---", "URL: " + requestUrl);

            Log.e("---API_DATA---", "Error: " + error.getMessage());

            if (!hasCache) {

                dismissMaterialDialog();

                MailER_MaterialDialogUtils.getInstance().errorDialog(activity, error.getMessage());

            } else {

                dismissMaterialDialog();

            }

        }) {

            @Override

            protected Map<String, String> getParams() {

                Map<String, String> postMap = new HashMap<>();

                postMap.put(preferenceClass.getDataType("field_47"), key);

                postMap.put(preferenceClass.getDataType("field_48"), "1");

                postMap.put(preferenceClass.getDataType("field_46"), "0");

                postMap.put(preferenceClass.getDataType("field_8"), "0");

                Log.e("---API_DATA---", "Params: " + postMap);

                return postMap;

            }

        };



        int MY_SOCKET_TIMEOUT_MS = 300000;



        stringRequest.setRetryPolicy(new DefaultRetryPolicy(

                MY_SOCKET_TIMEOUT_MS,

                DefaultRetryPolicy.DEFAULT_MAX_RETRIES,

                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));

        com.festival.flyer.postermaker.utils.MailER_VolleyQueue.get(activity).add(stringRequest);

    }



    private boolean parseAndLoadTemplateData(String response, boolean fromCache) {

        try {

            JSONObject jsonObject = new JSONObject(response);

            int error = jsonObject.getInt(preferenceClass.getDataType("field_3"));

            if (error == 1) {

                JSONArray jsonArray = jsonObject.getJSONArray(preferenceClass.getDataType("field_4"));

                if (jsonArray.length() > 0) {

                    MailER_TemplateFragment.TempisFirstShow = false;

                    new MailER_GetTemplateData(preferenceClass, jsonArray, new MailER_GetTemplateData.OnGetCatDataListener() {

                        @Override

                        public void onGetDataComplete(ArrayList<MailER_PosterModel> posterDataLists) {

                            if (fromCache) {

                                setPagerAdapter(posterDataLists);

                            } else {

                                new android.os.Handler().postDelayed(() -> setPagerAdapter(posterDataLists), 400);

                            }

                        }



                        @Override

                        public void onError() {

                            if (!fromCache) {

                                dismissMaterialDialog();

                                MailER_MaterialDialogUtils.getInstance().errorDialog(activity, activity.getResources().getString(R.string.something_went_wrong));

                            }

                        }

                    }).execute();

                    return true;

                }

            }

        } catch (Exception e) {

            e.printStackTrace();

        }

        return false;

    }



    public static ArrayList<MailER_PosterModel> allCategoriesData;



    public interface CategorySelectionListener {

        void onCategorySelected(int index);

    }

    public static CategorySelectionListener globalSelectionListener;



    public void applyProFilter(boolean isPro) {

        if (allCategoriesData == null) return;

        

        ArrayList<MailER_PosterModel> filteredCategories = new ArrayList<>();

        for (MailER_PosterModel category : allCategoriesData) {

            if ("More".equalsIgnoreCase(category.getCat_name())) continue;

            

            ArrayList<MailER_PosterImage> proPosters = new ArrayList<>();

            for (MailER_PosterImage poster : category.getPoster_list()) {

                if (!isPro || poster.getPremium()) {

                    proPosters.add(poster);

                }

            }

            // Even if empty, we can keep the category or hide it. Let's keep it so tabs don't disappear.

            MailER_PosterModel clonedCategory = new MailER_PosterModel(

                    String.valueOf(category.getCat_id()), 

                    category.getThumb_img(), 

                    category.getCat_name(), 

                    proPosters);

            filteredCategories.add(clonedCategory);

        }

        

        // No synthetic "More" page here: selectCategory() and All Categories compute indexes against
        // allCategoriesData (which has none), so an injected page shifted every category after index 3 by one.

        

        ViewPager viewPager = activity.findViewById(R.id.viewPager);

        androidx.recyclerview.widget.RecyclerView rvCategories = activity.findViewById(R.id.rv_category_tabs);

        if (viewPager != null && rvCategories != null) {

            int currentItem = viewPager.getCurrentItem();

            viewPager.setAdapter(new MailER_TemplatePagerAdapter(supportFragmentManager, filteredCategories));

            setupTabsIcons(rvCategories, viewPager, filteredCategories);

            viewPager.setCurrentItem(currentItem, false);

        }

    }



    private ViewPager.OnPageChangeListener tabsPageListener;
    public static int currentSelectedCategoryIndex = 0;



    public void selectCategory(int index) {

        currentSelectedCategoryIndex = index;

        preservedSelectedCategoryIndex = index;

        if (activity == null || activity.isFinishing()) return;

        ViewPager vp = activity.findViewById(R.id.viewPager);

        androidx.recyclerview.widget.RecyclerView rvCategories = activity.findViewById(R.id.rv_category_tabs);

        if (vp != null && allCategoriesData != null && index >= 0 && index < allCategoriesData.size()) {

            vp.setCurrentItem(index, false);

            if (rvCategories != null && rvCategories.getAdapter() instanceof com.festival.flyer.postermaker.adapter.MailER_CategoryTabAdapter) {

                com.festival.flyer.postermaker.adapter.MailER_CategoryTabAdapter tabAdapter = (com.festival.flyer.postermaker.adapter.MailER_CategoryTabAdapter) rvCategories.getAdapter();

                updateTabsData(tabAdapter, allCategoriesData, index);

                int rvSelectedIndex = (index > 2) ? 3 : index;

                rvCategories.smoothScrollToPosition(rvSelectedIndex);

            }

        }

    }



    private void setPagerAdapter(ArrayList<MailER_PosterModel> posterModel) {

        if (posterModel == null || posterModel.isEmpty()) return;

        allCategoriesData = new ArrayList<>(posterModel); // Save original for More bottom sheet



        MailER_TemplateFragment.TempisFirstShow = false;

        androidx.recyclerview.widget.RecyclerView rvCategories = activity.findViewById(R.id.rv_category_tabs);

        ViewPager viewPager = activity.findViewById(R.id.viewPager);

        viewPager.setAdapter(new MailER_TemplatePagerAdapter(supportFragmentManager, posterModel));



        int matchedIndex = -1;



        // 1. Try matching by cat_id from API (highest precision)

        if (initialCatIdToSelect != null && !initialCatIdToSelect.trim().isEmpty()) {

            for (int i = 0; i < posterModel.size(); i++) {

                if (String.valueOf(posterModel.get(i).getCat_id()).equals(initialCatIdToSelect.trim())) {

                    matchedIndex = i;

                    break;

                }

            }

        }



        // 2. Try matching by category name

        if (matchedIndex == -1 && initialCategoryToSelect != null && !initialCategoryToSelect.trim().isEmpty()) {

            String target = initialCategoryToSelect.trim().toLowerCase();



            // A. Exact match

            for (int i = 0; i < posterModel.size(); i++) {

                String catName = posterModel.get(i).getCat_name();

                if (catName != null) {

                    String cleanName = catName.trim().toLowerCase();

                    if (cleanName.equalsIgnoreCase(target) || String.valueOf(posterModel.get(i).getCat_id()).equals(target)) {

                        matchedIndex = i;

                        break;

                    }

                }

            }



            // B. Starts with match

            if (matchedIndex == -1) {

                for (int i = 0; i < posterModel.size(); i++) {

                    String catName = posterModel.get(i).getCat_name();

                    if (catName != null && catName.trim().toLowerCase().startsWith(target)) {

                        matchedIndex = i;

                        break;

                    }

                }

            }



            // C. Contains match

            if (matchedIndex == -1) {

                for (int i = 0; i < posterModel.size(); i++) {

                    String catName = posterModel.get(i).getCat_name();

                    if (catName != null && catName.trim().toLowerCase().contains(target)) {

                        matchedIndex = i;

                        break;

                    }

                }

            }

        }



        if (matchedIndex != -1) {

            currentSelectedCategoryIndex = matchedIndex;

            preservedSelectedCategoryIndex = matchedIndex;

        } else if (preservedSelectedCategoryIndex >= 0 && preservedSelectedCategoryIndex < posterModel.size()) {

            currentSelectedCategoryIndex = preservedSelectedCategoryIndex;

        } else {

            currentSelectedCategoryIndex = 0;

            preservedSelectedCategoryIndex = 0;

        }



        setupTabsIcons(rvCategories, viewPager, posterModel);



        if (currentSelectedCategoryIndex >= 0 && currentSelectedCategoryIndex < posterModel.size()) {

            selectCategory(currentSelectedCategoryIndex);

        }



        if (activity.getIntent().getBooleanExtra("open_all_categories", false)) {

            activity.getIntent().removeExtra("open_all_categories");

            globalSelectionListener = this::selectCategory;

            Intent intent = new Intent(activity, com.festival.flyer.postermaker.activities.MailER_AllCategoriesActivity.class);

            if (viewPager != null) {

                intent.putExtra("selected_index", currentSelectedCategoryIndex);

            }

            activity.startActivity(intent);

        }



        dismissMaterialDialog();

    }

    

    private void updateTabsData(com.festival.flyer.postermaker.adapter.MailER_CategoryTabAdapter adapter, ArrayList<MailER_PosterModel> allCategories, int selectedIndex) {

        if (adapter == null || allCategories == null || allCategories.isEmpty()) return;

        ArrayList<MailER_PosterModel> visibleTabs = new ArrayList<>();

        

        // Add up to first 3 categories

        for (int i = 0; i < Math.min(3, allCategories.size()); i++) {

            visibleTabs.add(allCategories.get(i));

        }

        

        // Handle hidden selected category and More tab

        if (allCategories.size() > 3) {

            if (selectedIndex > 2 && selectedIndex < allCategories.size()) {

                // User wants: 3 fixed + Selected Hidden + More (More is not removed)

                visibleTabs.add(allCategories.get(selectedIndex));

            }

            

            // Always add More tab at the end

            MailER_PosterModel moreModel = new MailER_PosterModel("0", "", "More", new ArrayList<>());

            visibleTabs.add(moreModel);

        }

        

        adapter.updateData(visibleTabs);

        

        // The selected index in the RecyclerView is either the actual index (0, 1, 2) or the 4th slot (3) if > 2

        int rvSelectedIndex = (selectedIndex > 2) ? 3 : selectedIndex;

        adapter.setSelectedPosition(rvSelectedIndex);

    }

    

    private void setupTabsIcons(androidx.recyclerview.widget.RecyclerView rvCategories, ViewPager viewPager, ArrayList<MailER_PosterModel> posterModel) {

        com.festival.flyer.postermaker.adapter.MailER_CategoryTabAdapter adapter = new com.festival.flyer.postermaker.adapter.MailER_CategoryTabAdapter(activity, new ArrayList<>(), false, null);

        

        adapter = new com.festival.flyer.postermaker.adapter.MailER_CategoryTabAdapter(activity, new ArrayList<>(), false, (position, model) -> {

            if ("More".equalsIgnoreCase(model.getCat_name())) {

                globalSelectionListener = this::selectCategory;

                android.content.Intent intent = new android.content.Intent(activity, com.festival.flyer.postermaker.activities.MailER_AllCategoriesActivity.class);

                if (viewPager != null) {

                    intent.putExtra("selected_index", currentSelectedCategoryIndex);

                }

                activity.startActivity(intent);

            } else {

                // Find the actual index of the clicked model in the original posterModel list

                int actualIndex = -1;

                for (int i = 0; i < posterModel.size(); i++) {

                    if (posterModel.get(i).getCat_id() == model.getCat_id() ||

                        (posterModel.get(i).getCat_name() != null && posterModel.get(i).getCat_name().equalsIgnoreCase(model.getCat_name()))) {

                        actualIndex = i;

                        break;

                    }

                }

                if (actualIndex != -1) {

                    selectCategory(actualIndex);

                }

            }

        });

        rvCategories.setAdapter(adapter);



        // Initial setup

        updateTabsData(adapter, posterModel, currentSelectedCategoryIndex);

        

        com.festival.flyer.postermaker.adapter.MailER_CategoryTabAdapter finalAdapter = adapter;

        // setupTabsIcons runs on every adapter refresh (cache, network, Pro toggle): replace the previous listener
        // instead of adding another one each time.
        if (tabsPageListener != null) viewPager.removeOnPageChangeListener(tabsPageListener);
        tabsPageListener = new ViewPager.OnPageChangeListener() {

            @Override

            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {}



            @Override

            public void onPageSelected(int position) {

                currentSelectedCategoryIndex = position;

                currentSelectedCategoryIndex = position;
                preservedSelectedCategoryIndex = position;
                initialCategoryToSelect = null;
                initialCatIdToSelect = null;
                updateTabsData(finalAdapter, posterModel, position);

                int rvSelectedIndex = (position > 2) ? 3 : position;

                rvCategories.smoothScrollToPosition(rvSelectedIndex);

            }



            @Override

            public void onPageScrollStateChanged(int state) {}

        };
        viewPager.addOnPageChangeListener(tabsPageListener);

    }



    public void startMaterialDialog() {

        materialDialog = MailER_MaterialDialogUtils.getInstance().createAnimationDialog(activity);

        Objects.requireNonNull(materialDialog.getWindow()).setBackgroundDrawableResource(android.R.color.transparent);

        materialDialog.setCancelable(false);

        materialDialog.show();

    }



    public void dismissMaterialDialog() {

        hideSkeleton();

        try {

            if (activity instanceof Activity) {

                if (!activity.isFinishing()) {

                    if (materialDialog != null && materialDialog.isShowing())

                        materialDialog.dismiss();

                }

            }

        } catch (Exception e) {

            e.printStackTrace();

        }

    }



}


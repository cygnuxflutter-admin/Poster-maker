package com.festival.flyer.postermaker.controller;



import static android.app.Activity.RESULT_OK;



import android.Manifest;

import android.app.Activity;

import android.app.Dialog;

import android.content.Intent;

import android.graphics.Bitmap;

import android.graphics.Color;

import android.net.Uri;

import android.os.Build;

import android.provider.MediaStore;

import android.util.DisplayMetrics;

import android.util.Log;

import android.view.View;

import android.view.WindowManager;

import android.widget.ImageView;



import androidx.annotation.NonNull;

import androidx.core.app.ActivityCompat;

import androidx.core.content.ContextCompat;

import androidx.core.content.FileProvider;

import androidx.fragment.app.FragmentManager;

import androidx.recyclerview.widget.GridLayoutManager;

import androidx.recyclerview.widget.RecyclerView;

import androidx.viewpager.widget.ViewPager;



import com.afollestad.materialdialogs.MaterialDialog;

import com.android.volley.Request;

import com.android.volley.toolbox.StringRequest;

import com.android.volley.toolbox.Volley;

import com.facebook.shimmer.ShimmerFrameLayout;

import com.festival.flyer.postermaker.BuildConfig;

import com.festival.flyer.postermaker.R;

import com.festival.flyer.postermaker.adapter.MailER_ColorPelleteAdapter;

import com.festival.flyer.postermaker.fragment.MailER_BackgroundFragment;

import com.festival.flyer.postermaker.fragment.MailER_BackgroundPagerAdapter;

import com.festival.flyer.postermaker.model.MailER_BgImage;

import com.festival.flyer.postermaker.model.MailER_BgModel;

import com.festival.flyer.postermaker.threadTask.MailER_GetBgData;

import com.festival.flyer.postermaker.threadTask.MailER_SaveBitmapTask;

import com.festival.flyer.postermaker.utils.MailER_MaterialDialogUtils;

import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import com.festival.flyer.postermaker.view.MailER_PagerSlidingTabStrip;

import com.yalantis.ucrop.UCrop;

import com.yalantis.ucrop.model.AspectRatio;



import org.json.JSONArray;

import org.json.JSONObject;



import java.io.File;

import java.util.ArrayList;

import java.util.HashMap;

import java.util.Map;

import java.util.Objects;



import yuku.ambilwarna.AmbilWarnaDialog;



public class MailER_BGSelectionController {



    public final int CAMERA_INTENT = 905;

    public final int GALLERY_INTENT = 907;

    public String mode;

    public File camera_file;

    public static ArrayList<MailER_BgModel> allCategoriesData = new ArrayList<>();
    private ViewPager.OnPageChangeListener tabsPageChangeListener;



    public interface CategorySelectionListener {

        void onCategorySelected(int index);

    }

    public static CategorySelectionListener globalSelectionListener;



    private final Activity activity;

    private final FragmentManager supportFragmentManager;

    private final MailER_PreferenceClass preferenceClass;

    private MaterialDialog materialDialog;



    private ShimmerFrameLayout shimmerSkeleton;

    private View viewPagerLay;

    private View viewPager;

    private String initialCategoryToSelect;

    private String initialCatIdToSelect;

    private int currentSelectedCategoryIndex = -1;



    public MailER_BGSelectionController(Activity activity, FragmentManager supportFragmentManager, MailER_PreferenceClass preferenceClass, String mode) {

        this(activity, supportFragmentManager, preferenceClass, mode, null, null);

    }



    public MailER_BGSelectionController(Activity activity, FragmentManager supportFragmentManager, MailER_PreferenceClass preferenceClass, String mode, String initialCategoryToSelect) {

        this(activity, supportFragmentManager, preferenceClass, mode, initialCategoryToSelect, null);

    }



    public MailER_BGSelectionController(Activity activity, FragmentManager supportFragmentManager, MailER_PreferenceClass preferenceClass, String mode, String initialCategoryToSelect, String initialCatIdToSelect) {

        this.activity = activity;

        this.supportFragmentManager = supportFragmentManager;

        this.preferenceClass = preferenceClass;

        this.mode = mode;

        this.initialCategoryToSelect = initialCategoryToSelect;

        this.initialCatIdToSelect = initialCatIdToSelect;

        this.currentSelectedCategoryIndex = -1;

        initSkeletonViews();

        loadBgImages();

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



    public void loadBgImages() {
        if (allCategoriesData != null && !allCategoriesData.isEmpty()) {
            hideSkeleton();
            setPagerAdapter(allCategoriesData);
            getBgThumb(preferenceClass.getDataType("field_0"), true);
            return;
        }

        String cachedBg = com.festival.flyer.postermaker.utils.MailER_AppCacheManager.getBackgrounds(activity);

        boolean hasCache = false;

        if (cachedBg != null && !cachedBg.trim().isEmpty()) {

            hasCache = parseAndLoadBgData(cachedBg, true);

        }



        if (!hasCache) {

            showSkeleton();

        }

        getBgThumb(preferenceClass.getDataType("field_0"), hasCache);

    }



    private void getBgThumb(String key) {

        getBgThumb(key, false);

    }



    private void getBgThumb(String key, final boolean hasCache) {

        String requestUrl = preferenceClass.getDataType("field_51") + preferenceClass.getDataType("field_34") + preferenceClass.getDataType("field_38");

        android.util.Log.d("API_CALL_DEBUG", "REQUEST URL (BG): " + requestUrl);

        StringRequest stringRequest = new StringRequest(Request.Method.POST, requestUrl, response -> {

            android.util.Log.d("API_CALL_DEBUG", "RESPONSE FROM (BG): " + requestUrl + "\nDATA: " + response);

            try {

                JSONObject jsonObject = new JSONObject(response);

                JSONArray jsonArray = jsonObject.getJSONArray(preferenceClass.getDataType("field_39"));

                if (jsonArray.length() == 0) {

                    if (!hasCache) {

                        MailER_MaterialDialogUtils.getInstance().errorDialog2(activity, activity.getResources().getString(R.string.something_went_wrong));

                    }

                } else {

                    boolean success = parseAndLoadBgData(response, false);

                    if (success) {

                        com.festival.flyer.postermaker.utils.MailER_AppCacheManager.saveBackgrounds(activity, response);

                    }

                }

            } catch (Exception e) {

                if (!hasCache) {

                    dismissMaterialDialog();

                    MailER_MaterialDialogUtils.getInstance().errorDialog(activity, activity.getResources().getString(R.string.something_went_wrong));

                }

                e.printStackTrace();

            }

        }, error -> {

            Log.e("---API_DATA---", "--- ERROR (BG Thumb) ---");

            Log.e("---API_DATA---", "URL: " + requestUrl);

            Log.e("---API_DATA---", "Error: " + error.getMessage());

            if (!hasCache) {

                dismissMaterialDialog();

                MailER_MaterialDialogUtils.getInstance().errorDialog(activity, activity.getResources().getString(R.string.something_went_wrong));

            } else {

                dismissMaterialDialog();

            }

            error.printStackTrace();

        }) {

            @Override

            protected Map<String, String> getParams() {

                Map<String, String> postMap = new HashMap<>();

                postMap.put(preferenceClass.getDataType("field_47"), key);

                postMap.put(preferenceClass.getDataType("field_48"), "1");

                Log.e("---API_DATA---", "Params: " + postMap);

                return postMap;

            }

        };

        com.festival.flyer.postermaker.utils.MailER_VolleyQueue.get(activity).add(stringRequest);

    }



    private boolean parseAndLoadBgData(String response, boolean fromCache) {

        try {

            JSONObject jsonObject = new JSONObject(response);

            JSONArray jsonArray = jsonObject.getJSONArray(preferenceClass.getDataType("field_39"));

            if (jsonArray.length() > 0) {

                new MailER_GetBgData(preferenceClass, jsonArray, new MailER_GetBgData.OnGetCatDataListener() {

                    @Override

                    public void onGetDataComplete(ArrayList<MailER_BgModel> posterDataLists) {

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

        } catch (Exception e) {

            e.printStackTrace();

        }

        return false;

    }



    public void applyProFilter(boolean isPro) {

        if (allCategoriesData == null) return;

        

        ArrayList<MailER_BgModel> filteredCategories = new ArrayList<>();

        for (MailER_BgModel category : allCategoriesData) {

            if ("More".equalsIgnoreCase(category.getCategory_name())) continue;

            

            ArrayList<MailER_BgImage> proPosters = new ArrayList<>();

            for (MailER_BgImage poster : category.getCategory_list()) {

                if (!isPro || poster.isPremium()) {

                    proPosters.add(poster);

                }

            }

            

            MailER_BgModel clonedCategory = new MailER_BgModel(

                    String.valueOf(category.getCategory_id()), 

                    category.getCategory_name(), 

                    proPosters);

            filteredCategories.add(clonedCategory);

        }

        

        // No fake "More" page here: the normal pager has none (the tab strip adds the More tab itself).
        // Injecting it shifted every later category by one, so tabs/"More" selection opened the wrong page.

        

        ViewPager viewPager = activity.findViewById(R.id.viewPager);

        androidx.recyclerview.widget.RecyclerView rvCategories = activity.findViewById(R.id.rv_category_tabs);

        if (viewPager != null && rvCategories != null) {

            int currentItem = viewPager.getCurrentItem();

            viewPager.setAdapter(new MailER_BackgroundPagerAdapter(supportFragmentManager, filteredCategories));

            setupTabsIcons(rvCategories, viewPager, filteredCategories);

            if (currentItem < filteredCategories.size()) {

                viewPager.setCurrentItem(currentItem, false);

            } else {

                viewPager.setCurrentItem(0, false);

            }

        }

    }



    private void setPagerAdapter(ArrayList<MailER_BgModel> posterDataLists) {

        if (posterDataLists == null || posterDataLists.isEmpty()) return;

        allCategoriesData = new ArrayList<>(posterDataLists); // Save original for More bottom sheet



        MailER_BackgroundFragment.TempisFirstShow = false;

        androidx.recyclerview.widget.RecyclerView rvCategories = activity.findViewById(R.id.rv_category_tabs);

        ViewPager viewPager = activity.findViewById(R.id.viewPager);



        int matchedIndex = -1;



        // 1. Try matching by cat_id

        if (initialCatIdToSelect != null && !initialCatIdToSelect.trim().isEmpty()) {

            for (int i = 0; i < posterDataLists.size(); i++) {

                if (String.valueOf(posterDataLists.get(i).getCategory_id()).equals(initialCatIdToSelect.trim())) {

                    matchedIndex = i;

                    break;

                }

            }

        }



        // 2. Try matching by category name

        if (matchedIndex == -1 && initialCategoryToSelect != null && !initialCategoryToSelect.trim().isEmpty()) {

            String target = initialCategoryToSelect.trim().toLowerCase();

            for (int i = 0; i < posterDataLists.size(); i++) {

                String catName = posterDataLists.get(i).getCategory_name();

                if (catName != null) {

                    String clean = catName.trim().toLowerCase();

                    if (clean.equals(target) || String.valueOf(posterDataLists.get(i).getCategory_id()).equals(target)) {

                        matchedIndex = i;

                        break;

                    }

                }

            }

            if (matchedIndex == -1) {

                for (int i = 0; i < posterDataLists.size(); i++) {

                    String catName = posterDataLists.get(i).getCategory_name();

                    if (catName != null && catName.trim().toLowerCase().contains(target)) {

                        matchedIndex = i;

                        break;

                    }

                }

            }

        }



        int targetIndex;

        if (matchedIndex != -1) {

            targetIndex = matchedIndex;

            currentSelectedCategoryIndex = matchedIndex;

        } else if (currentSelectedCategoryIndex >= 0 && currentSelectedCategoryIndex < posterDataLists.size()) {

            targetIndex = currentSelectedCategoryIndex;

        } else {

            targetIndex = 0;

            currentSelectedCategoryIndex = 0;

        }



        viewPager.setAdapter(new MailER_BackgroundPagerAdapter(supportFragmentManager, posterDataLists));

        viewPager.setCurrentItem(targetIndex, false);

        setupTabsIcons(rvCategories, viewPager, posterDataLists);

        dismissMaterialDialog();

    }



    private void updateTabsData(com.festival.flyer.postermaker.adapter.MailER_BgCategoryTabAdapter adapter, ArrayList<MailER_BgModel> allCategories, int selectedIndex) {

        ArrayList<MailER_BgModel> visibleTabs = new ArrayList<>();

        

        // Add up to first 3 categories

        for (int i = 0; i < Math.min(3, allCategories.size()); i++) {

            visibleTabs.add(allCategories.get(i));

        }

        

        // Handle hidden selected category and More tab

        if (allCategories.size() > 3) {

            if (selectedIndex > 2) {

                // User wants: 3 fixed + Selected Hidden + More (More is not removed)

                visibleTabs.add(allCategories.get(selectedIndex));

            }

            

            // Always add More tab at the end

            MailER_BgModel moreModel = new MailER_BgModel("0", "More", new ArrayList<>());

            visibleTabs.add(moreModel);

        }

        

        adapter.updateData(visibleTabs);

        

        // The selected index in the RecyclerView is either the actual index (0, 1, 2) or the 4th slot (3) if > 2

        int rvSelectedIndex = (selectedIndex > 2) ? 3 : selectedIndex;

        adapter.setSelectedPosition(rvSelectedIndex);

    }

    

    private void setupTabsIcons(androidx.recyclerview.widget.RecyclerView rvCategories, ViewPager viewPager, ArrayList<MailER_BgModel> posterModel) {

        com.festival.flyer.postermaker.adapter.MailER_BgCategoryTabAdapter adapter = new com.festival.flyer.postermaker.adapter.MailER_BgCategoryTabAdapter(activity, new ArrayList<>(), false, null);

        

        adapter = new com.festival.flyer.postermaker.adapter.MailER_BgCategoryTabAdapter(activity, new ArrayList<>(), false, (position, model) -> {

            if ("More".equalsIgnoreCase(model.getCategory_name())) {

                globalSelectionListener = new CategorySelectionListener() {

                    @Override

                    public void onCategorySelected(int actualIndex) {

                        viewPager.setCurrentItem(actualIndex);

                    }

                };

                android.content.Intent intent = new android.content.Intent(activity, com.festival.flyer.postermaker.activities.MailER_AllBgCategoriesActivity.class);

                if (viewPager != null) {

                    intent.putExtra("selected_index", viewPager.getCurrentItem());

                }

                activity.startActivity(intent);

            } else {

                // Find the actual index of the clicked model in the original posterModel list

                int actualIndex = posterModel.indexOf(model);

                if (actualIndex != -1) {

                    viewPager.setCurrentItem(actualIndex);

                }

            }

        });

        rvCategories.setAdapter(adapter);



        // Initial setup

        updateTabsData(adapter, posterModel, viewPager.getCurrentItem());

        

        com.festival.flyer.postermaker.adapter.MailER_BgCategoryTabAdapter finalAdapter = adapter;

        if (tabsPageChangeListener != null) {
            // setupTabsIcons() runs again on every data/filter change; stacked listeners kept old lists
            // alive and called updateTabsData() with them (wrong tab state / IndexOutOfBounds).
            viewPager.removeOnPageChangeListener(tabsPageChangeListener);
        }
        tabsPageChangeListener = new ViewPager.OnPageChangeListener() {

            @Override

            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {}



            @Override

            public void onPageSelected(int position) {

                currentSelectedCategoryIndex = position;
                initialCategoryToSelect = null;
                initialCatIdToSelect = null;
                updateTabsData(finalAdapter, posterModel, position);

                int rvSelectedIndex = (position > 2) ? 3 : position;

                rvCategories.smoothScrollToPosition(rvSelectedIndex);

            }



            @Override

            public void onPageScrollStateChanged(int state) {}

        };
        viewPager.addOnPageChangeListener(tabsPageChangeListener);

    }



    public void openPhotoGallery() {

//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

//            if (activity.checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") != 0

//                    || activity.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != 0) {

//                if (ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.WRITE_EXTERNAL_STORAGE)

//                        || ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_EXTERNAL_STORAGE)) {

//                    activity.requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"}, PERMISSION_GRANTED);

//                } else {

//                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(activity);

//                }

//                return;

//            }

//        }



        com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();

        Intent intent = new Intent();

        intent.setType("image/*");

        intent.setAction("android.intent.action.PICK");

        activity.startActivityForResult(Intent.createChooser(intent, activity.getResources().getString(R.string.select_picture)), GALLERY_INTENT);

    }



    public void openCamera() {

//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

//            if (activity.checkSelfPermission("android.permission.CAMERA") != PERMISSION_GRANTED

//                    || activity.checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") != PERMISSION_GRANTED

//                    || activity.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != PERMISSION_GRANTED) {

//                if (ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.WRITE_EXTERNAL_STORAGE)

//                        || ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_EXTERNAL_STORAGE)) {

//                    activity.requestPermissions(new String[]{"android.permission.CAMERA", "android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"}, PERMISSION_GRANTED);

//                } else {

//                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(activity);

//                }

//                return;

//            }

//        }



        com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();

        Intent intent = new Intent("android.media.action.IMAGE_CAPTURE");

//        camera_file = new File(Environment.getExternalStorageDirectory(), ".temp.jpg");

        camera_file = new File(activity.getCacheDir(), ".temp.jpg");

        intent.putExtra(MediaStore.EXTRA_OUTPUT,

                FileProvider.getUriForFile(activity, BuildConfig.APPLICATION_ID + ".provider",

                        camera_file));



        try {
            activity.startActivityForResult(intent, CAMERA_INTENT);
        } catch (android.content.ActivityNotFoundException | SecurityException e) {
            android.widget.Toast.makeText(activity, "Camera not available", android.widget.Toast.LENGTH_SHORT).show();
        }





    }



    public void openColorDialog() {

//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

//            if (activity.checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") != 0

//                    || activity.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != 0) {

//                if (ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.WRITE_EXTERNAL_STORAGE)

//                        || ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_EXTERNAL_STORAGE)) {

//                    activity.requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"}, PERMISSION_GRANTED);

//                } else {

//                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(activity);

//                }

//                return;

//            }

//        }

        itemColorAdapter();

    }



    public void itemColorAdapter() {

        Dialog dialogColor = new Dialog(activity, R.style.DialogTheme);

        dialogColor.setContentView(R.layout.spawner_color_pallete_layout);



        Objects.requireNonNull(dialogColor.getWindow()).getAttributes().windowAnimations = R.style.DialogAnimation_2;



        dialogColor.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,

                WindowManager.LayoutParams.FLAG_FULLSCREEN);





        ImageView tvBack = dialogColor.findViewById(R.id.tv_back);



        tvBack.setOnClickListener(v -> dialogColor.dismiss());



        ImageView tvCustom = dialogColor.findViewById(R.id.tv_custom);

        tvCustom.setOnClickListener(v -> {

            dialogColor.dismiss();

            openColorPicker();

        });



        RecyclerView rvSubList = dialogColor.findViewById(R.id.rv_sub_list);

        rvSubList.setLayoutManager(new GridLayoutManager(activity, 3));



        DisplayMetrics displayMetrics = new DisplayMetrics();

        activity.getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);

        float screenDensity = activity.getResources().getDisplayMetrics().density;

        int screenWidth = (displayMetrics).widthPixels;

        int cellWidth = (int) (screenWidth - (42 * screenDensity)) / 3;

        int cellHeight = (700 * cellWidth) / 507;



        MailER_ColorPelleteAdapter colorListAdapter = new MailER_ColorPelleteAdapter(activity, cellWidth, cellHeight, (colorCode) -> {

            Bitmap bitmap = Bitmap.createBitmap(480, 800, Bitmap.Config.ARGB_8888);

            bitmap.eraseColor(Color.parseColor(colorCode));

            new MailER_SaveBitmapTask(bitmap, new File(/*Environment.getExternalStorageDirectory()*/activity.getCacheDir(), ".temp.jpg").getPath(), new MailER_SaveBitmapTask.OnColorBitmapListener() {

                @Override

                public void onDownloadComplete() {

                    if (mode.equals("user")) {

                        Intent intent = new Intent();

                        intent.putExtra("local", false);

                        intent.putExtra("bg_image", new File(activity.getCacheDir(), ".temp.jpg").getPath());

//                        intent.putExtra("bg_image", new File(Environment.getExternalStorageDirectory(), ".temp.jpg").getPath());

                        activity.setResult(RESULT_OK, intent);

                        activity.finish();

                    } else {

                        startCrop(Uri.fromFile(new File(activity.getCacheDir(), ".temp.jpg")));

//                        startCrop(Uri.fromFile(new File(Environment.getExternalStorageDirectory(), ".temp.jpg")));

                    }

                }



                @Override

                public void onError() {

                    //Toast.makeText(activity, "Something went wrong!!!", Toast.LENGTH_SHORT).show();

                }

            }).execute();

        });



        rvSubList.setAdapter(colorListAdapter);



        dialogColor.show();

    }



    private void requestPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(activity, new String[]{
                    Manifest.permission.CAMERA
            }, 1);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            ActivityCompat.requestPermissions(activity, new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.CAMERA
            }, 1);
        }
    }

    private boolean checkPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            int camera = ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA);
            return camera == 0;
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int read = ContextCompat.checkSelfPermission(activity, Manifest.permission.READ_EXTERNAL_STORAGE);
            int camera = ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA);
            return read == 0 && camera == 0;
        }
        return true;
    }



    private void openColorPicker() {

        new AmbilWarnaDialog(activity, Color.CYAN, new AmbilWarnaDialog.OnAmbilWarnaListener() {

            public void onOk(AmbilWarnaDialog dialog, int color) {

                Bitmap bitmap = Bitmap.createBitmap(480, 800, Bitmap.Config.ARGB_8888);

                bitmap.eraseColor(color);

                new MailER_SaveBitmapTask(bitmap, new File(/*Environment.getExternalStorageDirectory()*/activity.getCacheDir(), ".temp.jpg").getPath(), new MailER_SaveBitmapTask.OnColorBitmapListener() {

                    @Override

                    public void onDownloadComplete() {

                        if (mode.equals("user")) {

                            Intent intent = new Intent();

                            intent.putExtra("local", false);

//                            intent.putExtra("bg_image", new File(Environment.getExternalStorageDirectory(), ".temp.jpg").getPath());

                            intent.putExtra("bg_image", new File(activity.getCacheDir(), ".temp.jpg").getPath());

                            activity.setResult(RESULT_OK, intent);

                            activity.finish();

                        } else {

//                            startCrop(Uri.fromFile(new File(Environment.getExternalStorageDirectory(), ".temp.jpg")));

                            startCrop(Uri.fromFile(new File(activity.getCacheDir(), ".temp.jpg")));

                        }

                    }



                    @Override

                    public void onError() {

                        // Toast.makeText(activity, "Something went wrong!!!", Toast.LENGTH_SHORT).show();

                    }

                }).execute();

            }



            public void onCancel(AmbilWarnaDialog dialog) {

            }

        }).show();

    }



    public void startCrop(@NonNull Uri uri) {

        String destinationFileName = "SampleCropImage.png";

//        File file=new File(activity.getCacheDir(), destinationFileName);

//        if (file.exists()){

//            file.delete();

//        }

//        UCrop uCrop = UCrop.of(uri, Uri.fromFile(new File(Environment.getExternalStorageDirectory(), destinationFileName)));

        UCrop uCrop = UCrop.of(uri, Uri.fromFile(new File(activity.getCacheDir(), destinationFileName)));

        uCrop = advancedConfig(uCrop);

        uCrop.start(activity);

    }





    private UCrop advancedConfig(@NonNull UCrop uCrop) {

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

        return uCrop.withOptions(options);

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

                if (!((Activity) activity).isFinishing())

                    if (materialDialog != null && materialDialog.isShowing())

                        materialDialog.dismiss();

            }

        } catch (Exception e) {

            e.printStackTrace();

        }



    }



}


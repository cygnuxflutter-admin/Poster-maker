package com.festival.flyer.postermaker.activities;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Point;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.view.WindowCompat;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;

import com.afollestad.materialdialogs.MaterialDialog;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.festival.flyer.postermaker.adManager.MailER_InterstitialAdManager;
import com.festival.flyer.postermaker.adManager.MailER_LoadAds;
import com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil;
import com.festival.flyer.postermaker.MyApplication;
import com.festival.flyer.postermaker.BuildConfig;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.adManager.MailER_RewardVideoManager;
import com.festival.flyer.postermaker.components.MailER_AutofitTextRel;
import com.festival.flyer.postermaker.components.MailER_ResizableStickerView;
import com.festival.flyer.postermaker.components.MailER_StickerInfo;
import com.festival.flyer.postermaker.components.MailER_TemplateInfo;
import com.festival.flyer.postermaker.components.MailER_TextInfo;
import com.festival.flyer.postermaker.controller.MailER_EffectController;
import com.festival.flyer.postermaker.controller.MailER_StickerController;
import com.festival.flyer.postermaker.controller.MailER_TextController;
import com.festival.flyer.postermaker.fragment.MailER_ListFragment;
import com.festival.flyer.postermaker.fragment.MailER_StickerViewPagerAdapter;
import com.festival.flyer.postermaker.fragment.MailER_StickersFragment;
import com.festival.flyer.postermaker.model.MailER_StickerModel;
import com.festival.flyer.postermaker.model.MailER_TemplateModel;
import com.festival.flyer.postermaker.model.MailER_TextModel;
import com.festival.flyer.postermaker.utils.MailER_BitmapUtils;
import com.festival.flyer.postermaker.utils.MailER_DatabaseHandler;
import com.festival.flyer.postermaker.utils.MailER_DesignStore;
import com.festival.flyer.postermaker.utils.MailER_FileUtils;
import com.festival.flyer.postermaker.utils.MailER_MaterialDialogUtils;
import com.festival.flyer.postermaker.utils.MailER_NetworkUtils;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;
import com.festival.flyer.postermaker.utils.MailER_AnalyticsManager;
import com.festival.flyer.postermaker.utils.MailER_SizeUtils;
import com.festival.flyer.postermaker.utils.MailER_TimeUtils;
import com.festival.flyer.postermaker.view.MailER_AspectRatioFrameLayout;
import com.festival.flyer.postermaker.view.MailER_AutoResizeEditText;
import com.festival.flyer.postermaker.view.MailER_GridLine;
import com.festival.flyer.postermaker.view.MailER_PagerSlidingTabStrip;
import com.github.florent37.viewanimator.ViewAnimator;
import com.yalantis.ucrop.UCrop;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

public class MailER_PosterEditActivity extends AppCompatActivity implements View.OnClickListener, MailER_StickersFragment.GetSnapListener, MailER_AutofitTextRel.TouchEventListener, MailER_ResizableStickerView.TouchEventListener {
    private Dialog activeEditorDialog = null;
    private long lastDownloadClickTime = 0;
    private long lastUndoRedoClickTime = 0;

    @SuppressLint("StaticFieldLeak")
    public static RelativeLayout txt_stkr_rel;
    private final int INTENT_FOR_BG = 0x2020;
    private final int SELECT_PICTURE_FROM_CAMERA = 905;
    private final int SELECT_PICTURE_FROM_GALLERY = 907;
    private final float wr = 1.0f;
    private final float hr = 1.0f;
    private MailER_AspectRatioFrameLayout center_rel;
    private RelativeLayout main_rel, save_ly;
    private RelativeLayout btn_layControls;
    private RelativeLayout lay_sticker, lay_TextMain, lay_StkrMain, lay_effects, temp_ll;
    private FrameLayout lay_container;
    private ImageView background_img, trans_img, img_sticker, img_effect, btn_watermark, btn_watermark_remove;
    RelativeLayout rl_watermark;
    private TextView txtHeader;
    private MailER_GridLine guideline;
    private ArrayList<MailER_TemplateModel> posterCos = new ArrayList<>();
    private ArrayList<MailER_StickerModel> sticker_info = new ArrayList<>();
    private ArrayList<MailER_TextModel> text_info = new ArrayList<>();
    private HashMap<Integer, Object> txtShapeList;
    private HashMap<Integer, Object> temp_txtShapeList = new HashMap<>();
    private int screenWidth, screenHeight;
    private MailER_TextController textController;
    private MailER_StickerController stickerController;
    private File camera_file = null;
    private MailER_ListFragment listFragment;
    private MailER_EffectController effectController;
    private Bitmap bg_bitmap;
    private int template_id = 0;
    private String path = MailER_TimeUtils.getTimeStamp();
    private MaterialDialog mMaterialDialog;
    private ImageView btn_undo;
    private ImageView btn_redo;
    private ProgressBar progress_undo_redo;
    private int undo_progress = 0;
    private int redo_progress = 0;
    private int undoRedoActionCount = 0;
    private static int resetActionCount = 0;
    private long lastResetClickTime = 0;
    private com.festival.flyer.postermaker.utils.MailER_EditorButtonAnimHelper buttonAnimHelper;
    private String bg_path;
    private int view_width, view_height;
    private float view_x, view_y, view_rotation;
    private int mainWidth, mainHeight;
    private String template_type;
    private boolean first_click = false;
    private boolean notifyRedoData = false;
    private boolean failedNotifyRedoData = false;
    private RelativeLayout lay_scroll;
    private float parentY;
    private int distanceScroll;
    private String permission_type = "";
    private String savePath = null;
    private Bitmap lastSavedPosterBitmap = null; // what savePath currently contains (see saveTemplateAsync)
    private String savePathWithWaterMark = null;
    private boolean isPosterSaved = false;

    // ---- Saved design / draft of this editing session (see MailER_DesignStore) ----
    private String designUid = "";          // saved design that "save" updates; empty until the first save
    private String draftUid = MailER_DesignStore.newUid(); // automatic draft of this session
    private String baseDraftUid = "";       // older draft that was opened in this session
    private boolean premiumSource = false;  // made from content unlocked with an ad
    private long accessAt = 0L;
    private final ArrayList<String> exportedImages = new ArrayList<>();
    private MailER_TemplateInfo openedRow = null;
    private volatile String loadedFolder = ""; // its files are still used by undo
    private final List<MailER_TemplateInfo> filesToDelete = Collections.synchronizedList(new ArrayList<>());
    private boolean editorReady = false;    // everything is loaded on the canvas
    private boolean hasUnsavedChanges = false;
    private int changeCount = 0, draftedChangeCount = 0;
    private volatile int draftEpoch = 0;    // raised when the draft is no longer wanted; older queued writes are skipped
    private boolean skipDraft = false;
    private Runnable pendingActivityResult = null;
    private final Handler draftHandler = new Handler(android.os.Looper.getMainLooper());
    private final Runnable draftRunnable = this::autoSaveDraft;
    private static final long DRAFT_DELAY_MS = 15000L;

    private boolean isRewarded = false;
    private com.afollestad.materialdialogs.MaterialDialog progressDialog;
    private MailER_PreferenceClass prefManager;
    private String effect_name = "", temp_effect_name;
    private boolean premiumPoster = false;
    private String rewardType = "";
    private float old_x, old_y;
    private float new_x, new_y;
    private int child_position;
    private boolean local_permission = false;
    //    private RelativeLayout  rl_ad;
    public static Uri imguri;

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        if (savedInstanceState == null) {
            resetActionCount = 0;
            undoRedoActionCount = 0;
            // Undo/redo history belongs to one editing session: clear the old one so the tables do not grow forever.
            // Runs on the AsyncTask serial executor, so it finishes before this session's first undo snapshot.
            final android.content.Context appCtx = getApplicationContext();
            AsyncTask.SERIAL_EXECUTOR.execute(() -> {
                try {
                    MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(appCtx);
                    dh.deleteUndoTemplateInfo();
                    dh.deleteRedoTemplateInfo();
                } catch (Exception e) {
                    android.util.Log.w("PosterEdit", "Undo history not cleared: " + e.getMessage());
                }
            });
        }
        
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        setContentView(R.layout.spawner_activity_poster_edit);

        // Preload reward ad when user enters edit screen (for watermark removal)


        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (lay_sticker.getVisibility() == View.VISIBLE) {
                    hideStickerControl();
                    return;
                }
                // Saved, or opened and not changed at all: nothing to lose, so no "Unsaved Work" question
                // (the design and any draft stay as they are)
                if (isPosterSaved || (!hasUnsavedChanges && changeCount == 0)) {
                    com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackScreenBack(MailER_PosterEditActivity.this, "poster_editor", "home_screen");
                    finish();
                    return;
                }
                leaveDialog();
            }
        });

        findById();

        View.OnTouchListener canvasTouchListener = (v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                hideEffectControl();
                hideAllControls();
                hideListControl();
                removeScroll();
            }
            return false;
        };

        main_rel.setOnTouchListener(canvasTouchListener);
        txt_stkr_rel.setOnTouchListener(canvasTouchListener);

        lay_scroll.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                hideEffectControl();
                hideAllControls();
                hideListControl();
                removeScroll();
            }
            return true;
        });

        boolean loadUserFrame = getIntent().getBooleanExtra("loadUserFrame", true);

        assert template_type != null;
        if (!prepareSession(savedInstanceState)) {
            Toast.makeText(this, R.string.design_not_opened, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (template_type.equals("MY_TEMP")) {
            String bg_image = getIntent().getStringExtra("bg_path");
            if (loadUserFrame) {
                new setPosterAsync(true, Uri.parse(bg_image)).execute();
            } else {
                new setPosterAsync(false, null).execute();
            }
        } else {
            new LoadUserPosterAsync(openedRow).execute();
        }
        final android.content.Context appContext = getApplicationContext();
        MailER_DesignStore.IO.execute(() -> MailER_DesignStore.deleteStaleFolders(appContext));
        //  assignPermission();

    }

    /** Opens the editor on a saved design or draft ({@link MailER_DesignStore}). */
    public static void openDesign(android.app.Activity from, int rowId) {
        Intent intent = new Intent(from, MailER_PosterEditActivity.class);
        intent.putExtra("loadUserFrame", false);
        intent.putExtra("Temp_Type", "USER");
        intent.putExtra("template_id", rowId);
        from.startActivity(intent);
    }

    /** Finds out which stored design (if any) this session works on. False = it no longer exists. */
    private boolean prepareSession(Bundle state) {
        if (state != null && state.containsKey("draft_uid")) {
            // Recreated by the system: go on from the automatic draft, else from the saved design
            draftUid = state.getString("draft_uid", draftUid);
            designUid = state.getString("design_uid", "");
            baseDraftUid = state.getString("base_draft_uid", "");
            premiumSource = state.getBoolean("premium_source", false);
            accessAt = state.getLong("access_at", 0L);
            openedRow = MailER_DesignStore.find(this, MailER_DesignStore.TYPE_DRAFT, draftUid);
            hasUnsavedChanges = openedRow != null;
            if (openedRow == null) openedRow = MailER_DesignStore.find(this, MailER_DesignStore.TYPE_DRAFT, baseDraftUid);
            if (openedRow == null) openedRow = MailER_DesignStore.find(this, MailER_DesignStore.TYPE_SAVED, designUid);
        } else if (!template_type.equals("MY_TEMP")) {
            openedRow = MailER_DesignStore.findById(this, template_id);
            if (openedRow != null) {
                MailER_DesignStore.Meta meta = MailER_DesignStore.Meta.parse(openedRow.getSEEK_VALUE());
                if (meta.uid.isEmpty()) { // saved by an older app version
                    meta.uid = MailER_DesignStore.newUid();
                    openedRow.setSEEK_VALUE(meta.toJson());
                    MailER_DatabaseHandler.getDbHandler(this).updateSeekValue(openedRow.getTEMPLATE_ID(), openedRow.getSEEK_VALUE());
                }
                if (MailER_DesignStore.TYPE_DRAFT.equals(openedRow.getTYPE())) {
                    baseDraftUid = meta.uid;
                    designUid = meta.sourceUid;
                    if (!meta.baseUid.isEmpty()) MailER_DesignStore.deleteDraft(this, meta.baseUid);
                } else {
                    designUid = meta.uid;
                }
            }
        }

        editorRewardTimerManager = new com.festival.flyer.postermaker.adManager.MailER_EditorRewardTimerManager(this);
        editorRewardTimerManager.setListener(new com.festival.flyer.postermaker.adManager.MailER_EditorRewardTimerManager.TimerListener() {
            @Override
            public void onRewardEarned() {
                accessAt = System.currentTimeMillis();
            }

            @Override
            public void onExitChosen() {
                discardDraft();
            }
        });

        if (openedRow != null) {
            template_type = "USER";
            template_id = MailER_DesignStore.TYPE_SAVED.equals(openedRow.getTYPE()) ? openedRow.getTEMPLATE_ID() : 0;
            MailER_DesignStore.Meta meta = MailER_DesignStore.Meta.parse(openedRow.getSEEK_VALUE());
            premiumSource = meta.premium;
            accessAt = meta.accessAt;
            exportedImages.addAll(meta.images);
            // Reopening never gives new free time, and premium content whose unlock has run out asks for the ad first
            long unlockMs = MailER_PreferenceClass.getUnlockDurationMs(this, true);
            boolean unlockOver = premiumSource && unlockMs >= 0 && System.currentTimeMillis() - accessAt > unlockMs;
            editorRewardTimerManager.continueFrom(meta.usedMs < 0 || unlockOver
                    ? com.festival.flyer.postermaker.adManager.MailER_EditorRewardTimerManager.USED_UP_MS : meta.usedMs);
            return true;
        }
        if (!template_type.equals("MY_TEMP")) return false;

        if (accessAt == 0L) {
            accessAt = System.currentTimeMillis();
            premiumSource = getIntent().getBooleanExtra("premium_source", false);
            try {
                if (posterCos != null && !posterCos.isEmpty()) {
                    int postId = Integer.parseInt(posterCos.get(0).getPost_id());
                    premiumSource |= MailER_PreferenceClass.isPosterUnlocked(this, postId)
                            || MailER_PreferenceClass.isPosterEditUnlocked(this, postId);
                }
            } catch (Exception ignored) {}
        }
        return true;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("draft_uid", draftUid);
        outState.putString("design_uid", designUid);
        outState.putString("base_draft_uid", baseDraftUid);
        outState.putBoolean("premium_source", premiumSource);
        outState.putLong("access_at", accessAt);
    }

    /** The canvas is completely loaded. */
    private void onEditorReady() {
        editorReady = true;
        if (pendingActivityResult != null) {
            Runnable action = pendingActivityResult;
            pendingActivityResult = null;
            main_rel.post(action);
        }
    }

    /** Call after every change of the design made by the user. */
    public void markDesignChanged() {
        if (isFinishing() || isDestroyed()) return; // a late undo/redo callback must not create a draft for a closed editor
        isPosterSaved = false;
        hasUnsavedChanges = true;
        changeCount++;
        draftHandler.removeCallbacks(draftRunnable);
        draftHandler.postDelayed(draftRunnable, DRAFT_DELAY_MS);
    }

    private Bitmap captureWithoutFrames() {
        setFramesDrawn(false);
        try {
            return MailER_BitmapUtils.viewToBitmap(this, center_rel);
        } finally {
            setFramesDrawn(true);
        }
    }

    private void setFramesDrawn(boolean drawn) {
        for (int i = 0; i < txt_stkr_rel.getChildCount(); i++) {
            View child = txt_stkr_rel.getChildAt(i);
            if (child instanceof MailER_AutofitTextRel) ((MailER_AutofitTextRel) child).setFrameDrawn(drawn);
            else if (child instanceof MailER_ResizableStickerView) ((MailER_ResizableStickerView) child).setFrameDrawn(drawn);
        }
    }

    private MailER_DesignStore.Snapshot captureDesign(Bitmap canvas) {
        MailER_DesignStore.Snapshot s = new MailER_DesignStore.Snapshot();
        s.background = bg_bitmap;
        s.effectName = effect_name;
        s.effectOpacity = effectController.effect_alpha_seekbar.getProgress();
        s.width = main_rel.getWidth();
        s.height = main_rel.getHeight();
        s.children = snapshotEditorChildrenOnMain();
        if (canvas != null) s.thumb = MailER_BitmapUtils.resizeBitmap(canvas, screenWidth / 2, screenHeight / 2);
        return s;
    }

    private MailER_DesignStore.Meta designMeta(boolean draft) {
        MailER_DesignStore.Meta meta = new MailER_DesignStore.Meta();
        meta.uid = draft ? draftUid : designUid;
        if (draft) {
            meta.sourceUid = designUid;
            meta.baseUid = baseDraftUid;
        }
        meta.usedMs = editorRewardTimerManager != null ? editorRewardTimerManager.getUsedMs() : 0L;
        meta.premium = premiumSource;
        meta.accessAt = accessAt;
        meta.images.addAll(exportedImages);
        return meta;
    }

    /** Background thread: removes files of replaced versions, except those undo may still need. */
    private void releaseFiles(android.content.Context context, List<MailER_TemplateInfo> rows) {
        for (MailER_TemplateInfo row : rows) {
            if (loadedFolder.equals(row.getTEMP_PATH())) filesToDelete.add(row);
            else MailER_DesignStore.deleteFiles(context, row);
        }
    }

    /** Background thread: removes a draft that is not needed any more. */
    private void removeDraft(android.content.Context context, String uid) {
        MailER_TemplateInfo row = MailER_DesignStore.find(context, MailER_DesignStore.TYPE_DRAFT, uid);
        if (row != null && MailER_DatabaseHandler.getDbHandler(context).deleteTemplateInfo(row.getTEMPLATE_ID())) {
            releaseFiles(context, Collections.singletonList(row));
        }
    }

    private void autoSaveDraft() {
        draftHandler.removeCallbacks(draftRunnable);
        if (skipDraft || !editorReady || !hasUnsavedChanges || changeCount == draftedChangeCount) return;
        writeDraft(null);
    }

    private void writeDraft(androidx.core.util.Consumer<Boolean> done) {
        final MailER_DesignStore.Snapshot snapshot;
        try {
            snapshot = captureDesign(captureWithoutFrames());
        } catch (Exception | OutOfMemoryError e) {
            Log.e("PosterDraft", "Draft not captured: " + e.getMessage());
            if (done != null) done.accept(false);
            return;
        }
        final MailER_DesignStore.Meta meta = designMeta(true);
        final int epoch = draftEpoch, changes = changeCount;
        final android.content.Context context = getApplicationContext();
        MailER_DesignStore.IO.execute(() -> {
            if (epoch != draftEpoch) return;
            List<MailER_TemplateInfo> replaced = new ArrayList<>();
            boolean ok = MailER_DesignStore.save(context, snapshot, MailER_DesignStore.TYPE_DRAFT, meta, replaced) != null;
            releaseFiles(context, replaced);
            if (ok) MailER_DesignStore.trimDrafts(context, meta);
            runOnUiThread(() -> {
                if (ok) draftedChangeCount = changes;
                if (done != null) done.accept(ok);
            });
        });
    }

    /** Drops the changes of this session; a saved design or an older draft that was opened stays as it was. */
    private void discardDraft() {
        skipDraft = true;
        draftEpoch++;
        draftHandler.removeCallbacks(draftRunnable);
        final android.content.Context context = getApplicationContext();
        final String uid = draftUid;
        MailER_DesignStore.IO.execute(() -> removeDraft(context, uid));
    }

    /** The design is saved, so its drafts are not needed any more. */
    private void onDesignStored() {
        hasUnsavedChanges = false;
        isPosterSaved = true;
        draftEpoch++;
        draftHandler.removeCallbacks(draftRunnable);
        final android.content.Context context = getApplicationContext();
        final String uid = draftUid, base = baseDraftUid;
        baseDraftUid = "";
        MailER_DesignStore.IO.execute(() -> {
            removeDraft(context, uid);
            removeDraft(context, base);
        });
    }

    /*private void assignPermission() {
     *//*if (ContextCompat.checkSelfPermission(this, WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_DENIED) {
            ActivityCompat.requestPermissions(this, new String[]{WRITE_EXTERNAL_STORAGE}, 1);
        }*//*
     *//*if (SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        } else {
            int result = ContextCompat.checkSelfPermission(PosterEditActivity.this, READ_EXTERNAL_STORAGE);
            int result1 = ContextCompat.checkSelfPermission(PosterEditActivity.this, WRITE_EXTERNAL_STORAGE);
            return result == 0 && result1 == 0;
        }*//*
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") != PERMISSION_GRANTED ||
                    checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != PERMISSION_GRANTED) {
                if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        || ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.READ_EXTERNAL_STORAGE)) {
                    local_permission = true;

                    requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"}, PERMISSION_GRANTED);
                } else {
                    //MaterialDialogUtils.getInstance().PermissionDialog(this);
                }
            }
        }
    }*/




/*    private boolean checkExternalMedia() {
        boolean mExternalStorageAvailable = false;
        boolean mExternalStorageWriteable = false;
        String state = Environment.getExternalStorageState();
        if (Environment.MEDIA_MOUNTED.equals(state)) {
            mExternalStorageAvailable = mExternalStorageWriteable = true;
        } else if (Environment.MEDIA_MOUNTED_READ_ONLY.equals(state)) {
            mExternalStorageAvailable = true;
            mExternalStorageWriteable = false;
        } else {
            mExternalStorageAvailable = mExternalStorageWriteable = false;
        }
        return mExternalStorageAvailable && mExternalStorageWriteable;
    }*/

    @SuppressLint("ClickableViewAccessibility")
    private void findById() {
     /*   MobileAds.initialize(
                this,
                new OnInitializationCompleteListener() {
                    @Override
                    public void onInitializationComplete(InitializationStatus initializationStatus) {
                    }
                });*/


        lay_scroll = findViewById(R.id.lay_scroll);
        txtHeader = findViewById(R.id.txtHeader);
        save_ly = findViewById(R.id.save_ly);

        center_rel = findViewById(R.id.center_rel);
        main_rel = findViewById(R.id.main_rel);
        txt_stkr_rel = findViewById(R.id.txt_stkr_rel);
        guideline = findViewById(R.id.guidelines);
        background_img = findViewById(R.id.background_img);
        trans_img = findViewById(R.id.trans_img);

        lay_scroll.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                if (center_rel == null || main_rel == null) return;
                int centerWidth = center_rel.getWidth();
                int mainWidth = main_rel.getWidth();
                
                if (centerWidth > 0 && mainWidth > 0) {
                    float scale = (float) centerWidth / mainWidth;
                    main_rel.setPivotX(mainWidth / 2.0f);
                    main_rel.setPivotY(main_rel.getHeight() / 2.0f);
                    
                    Float targetScale = (Float) main_rel.getTag(R.id.background_img); // safe id to use as key
                    if (targetScale == null || Math.abs(targetScale - scale) > 0.001f) {
                        main_rel.setTag(R.id.background_img, scale);
                        main_rel.animate()
                                .scaleX(scale)
                                .scaleY(scale)
                                .setDuration(250)
                                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                .start();
                    }
                }
            }
        });


        lay_sticker = findViewById(R.id.lay_sticker);
        img_sticker = findViewById(R.id.img_sticker);

        lay_TextMain = findViewById(R.id.lay_textEdit);
        lay_StkrMain = findViewById(R.id.lay_StkrMain);
        temp_ll = findViewById(R.id.temp_ly);

        lay_effects = findViewById(R.id.lay_effects);
        img_effect = findViewById(R.id.img_effect);

        btn_watermark = findViewById(R.id.btn_watermark);
        btn_watermark_remove = findViewById(R.id.btn_watermark_remove);
        rl_watermark = findViewById(R.id.rl_watermark);
        if (btn_watermark_remove != null) {
            btn_watermark_remove.setVisibility(View.GONE);
            btn_watermark_remove.setOnClickListener(null);
        }

        lay_container = findViewById(R.id.lay_container);

        ImageView btn_reset = findViewById(R.id.btn_reset);
        btn_undo = findViewById(R.id.btn_undo);
        btn_redo = findViewById(R.id.btn_redo);
        progress_undo_redo = findViewById(R.id.progress_undo_redo);

        ImageView btn_save_template = findViewById(R.id.btn_save_template);
        View btn_save_poster = findViewById(R.id.btn_save_poster);
        ImageView iv_download_icon = findViewById(R.id.iv_download_icon);
        TextView tv_reset_badge = findViewById(R.id.tv_reset_badge);
        TextView tv_undo_badge = findViewById(R.id.tv_undo_badge);
        TextView tv_redo_badge = findViewById(R.id.tv_redo_badge);
        TextView tv_save_template_badge = findViewById(R.id.tv_save_template_badge);
        TextView tv_save_poster_badge = findViewById(R.id.tv_save_poster_badge);
        TextView tv_floating_pill = findViewById(R.id.tv_floating_pill);

        LinearLayout add_text = findViewById(R.id.add_text);
        LinearLayout add_sticker = findViewById(R.id.add_sticker);
        LinearLayout add_effect = findViewById(R.id.add_effect);
        LinearLayout add_user_image = findViewById(R.id.add_user_image);
        LinearLayout add_bg = findViewById(R.id.add_bg);

        trans_img.setImageAlpha(100);

        Intent intent = getIntent();
        template_type = intent.getStringExtra("Temp_Type");
        posterCos = intent.getParcelableArrayListExtra("template");
        sticker_info = intent.getParcelableArrayListExtra("sticker");
        text_info = intent.getParcelableArrayListExtra("text");
        template_id = intent.getIntExtra("template_id", 0);

        MailER_AnalyticsManager.getInstance().trackEditorOpened(this, template_id, template_type, "template_selection");

        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(metrics);

        this.screenWidth = getResources().getDisplayMetrics().widthPixels;
        this.screenHeight = (getResources().getDisplayMetrics().heightPixels - MailER_SizeUtils.dpToPx(this, 110.0f));//(float) (dimension.heightPixels - ImageUtils.dpToPx(this, R.styleable.AppCompatTheme_checkedTextViewStyle));

        prefManager = new MailER_PreferenceClass(this);

//        RelativeLayout rl_ad = this.findViewById(R.id.rl_ad);
//        RelativeLayout btm = this.findViewById(R.id.btm);
//        ShimmerFrameLayout shimmer_view_container = this.findViewById(R.id.shimmer_view_container);
//        if (MailER_NetworkUtils.isNetworkAvailable(this)) {
//            if (prefManager.getInt("IsEditScreenBannerAD",0) == 1) {
//                btm.setVisibility(View.VISIBLE);
//                MailER_LoadAds.loadAdmobBannerAd(this, rl_ad, shimmer_view_container);
//            }else {
//                btm.setVisibility(View.GONE);
//            }
//
//        }


//        rl_ad = findViewById(R.id.rl_ad);
//        rl_ad.setVisibility(View.VISIBLE);
//        if (NetworkUtils.isNetworkAvailable(this)) {
//            if (prefManager.getAdsId("BannerAdunitID") != null) {
//                LoadAds.loadAdmobBannerAd(this, rl_ad);
//            }
//        }

        textController = new MailER_TextController(this, guideline);
        stickerController = new MailER_StickerController(this, guideline);
        effectController = new MailER_EffectController(this);


        // Lock watermark in position; disable dragging and clicking during editing
        if (rl_watermark != null) {
            rl_watermark.setOnTouchListener(null);
            rl_watermark.setOnClickListener(null);
            rl_watermark.setClickable(false);
            rl_watermark.setFocusable(false);
        }
        if (btn_watermark != null) {
            btn_watermark.setOnClickListener(null);
            btn_watermark.setClickable(false);
            btn_watermark.setFocusable(false);
        }

        this.listFragment = new MailER_ListFragment();
        showFragment(this.listFragment);

        initViewPager();

        add_text.setOnClickListener(this);
        add_sticker.setOnClickListener(this);
        add_effect.setOnClickListener(this);
        add_user_image.setOnClickListener(this);
        add_bg.setOnClickListener(this);

        btn_reset.setOnClickListener(this);
        btn_redo.setOnClickListener(this);
        btn_undo.setOnClickListener(this);

        btn_save_template.setOnClickListener(this);
        btn_save_poster.setOnClickListener(this);

        buttonAnimHelper = new com.festival.flyer.postermaker.utils.MailER_EditorButtonAnimHelper(
                btn_reset,
                btn_undo,
                btn_redo,
                btn_save_template,
                btn_save_poster,
                iv_download_icon,
                tv_reset_badge,
                tv_undo_badge,
                tv_redo_badge,
                tv_save_template_badge,
                tv_save_poster_badge,
                tv_floating_pill
        );
        refreshEditorButtonAnimState();
        buttonAnimHelper.startIdlePulse();

        btn_layControls = findViewById(R.id.btn_layControls);
        btn_layControls.setOnClickListener(this);

        RelativeLayout btn_backPress = findViewById(R.id.btn_backPress);
        btn_backPress.setOnClickListener(v -> onBackPressed());
    }

    private void showFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction().replace(R.id.lay_container, fragment, "fragment").commit();
    }

    private void initViewPager() {
        MailER_PagerSlidingTabStrip tabs = findViewById(R.id.pagerSlidingTabStrip);
        ViewPager _mViewPager = findViewById(R.id.stickerViewPager);
        _mViewPager.setAdapter(new MailER_StickerViewPagerAdapter(getSupportFragmentManager()));
        _mViewPager.setCurrentItem(0);
        tabs.setViewPager(_mViewPager);
    }

    public void notifyUndoRedo(String type, String operation, int position) {
        markDesignChanged();
        new saveTempUndoRedoTaskAsync(type, operation, position).execute();
    }

    @Override
    public void onDelete(View view) {
        com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, "element_deleted_" + (view instanceof MailER_AutofitTextRel ? "text" : "sticker"), template_id);
        child_position = txt_stkr_rel.indexOfChild(view);
        hideAllControls();
        hideEffectControl();
        guideline.setVisibility(View.GONE);
        removeScroll();
        String child_type;
        if (view instanceof MailER_AutofitTextRel) {
            child_type = "text";
        } else {
            child_type = "sticker";
        }

        markDesignChanged();
        new createUndoRedoAsync(true, true, "delete", child_type).execute();
    }

    @Override
    public void onDoubleTap(View view) {
        if (view instanceof MailER_AutofitTextRel) {
            String text = ((MailER_AutofitTextRel) view).getText();
            showTextDialog(text, (MailER_AutofitTextRel) view);
        }
    }

    @Override
    public void onEdit(View view, Uri uri) {

    }

    @Override
    public void onRotateDown(View view) {
        touchDown(view, "viewBorder");
    }

    @Override
    public void onRotateMove(View view) {
        touchMove(view);
    }

    @Override
    public void onRotateUp(View view) {
        touchUp(view);
    }

    @Override
    public void onScaleDown(View view) {
        touchDown(view, "viewBorder");
    }

    @Override
    public void onScaleMove(View view) {
        touchMove(view);
    }

    @Override
    public void onScaleUp(View view) {
        touchUp(view);
    }

    @Override
    public void onTouchDown(View view) {
        touchDown(view, "hideBorder");
    }

    @Override
    public void onTouchMove(View view) {
        touchMove(view);
    }

    @Override
    public void onTouchUp(View view) {
        touchUp(view);
    }

    @Override
    public void onMidX(View view) {
        guideline.setGuildLine(true, false);
    }

    @Override
    public void onMidXY(View view) {
        guideline.setGuildLine(true, true);
    }

    @Override
    public void onMidY(View view) {
        guideline.setGuildLine(false, true);
    }

    @Override
    public void onXY(View view) {
        this.guideline.setGuildLine(false, false);
    }

    private void touchDown(View view, String visible) {
        if (visible.equals("hideBorder")) {
            removeImageViewControl();
        }

        if (view instanceof MailER_ResizableStickerView) {
            ((MailER_ResizableStickerView) view).setBorderVisibility(true);
        }
        if (view instanceof MailER_AutofitTextRel) {
            ((MailER_AutofitTextRel) view).setBorderVisibility(true);
        }

        child_position = txt_stkr_rel.indexOfChild(view);

        view_width = view.getWidth();
        view_height = view.getHeight();
        view_x = view.getX();
        view_y = view.getY();
        view_rotation = view.getRotation();

        lay_effects.setVisibility(View.GONE);
        hideListControl();

        if (view instanceof MailER_AutofitTextRel) {
            lay_StkrMain.setVisibility(View.GONE);
            lay_TextMain.setVisibility(View.VISIBLE);
            textController.setAutofitTextRel((MailER_AutofitTextRel) view, guideline);
        } else if (view instanceof MailER_ResizableStickerView) {
            lay_TextMain.setVisibility(View.GONE);
            lay_StkrMain.setVisibility(View.VISIBLE);
            stickerController.setResizableStickerView((MailER_ResizableStickerView) view, guideline);
        }

        if (guideline.getVisibility() == View.GONE) {
            guideline.setVisibility(View.VISIBLE);
        }
    }

    private void touchMove(View view) {
        if (!first_click) {
            if (view_width != view.getWidth() || view_height != view.getHeight() || view_x != view.getX() || view_y != view.getY() || view_rotation != view.getRotation()) {
                old_x = view_x;
                old_y = view_y;
                child_position = txt_stkr_rel.indexOfChild(view);

                String child_type;
                if (view instanceof MailER_AutofitTextRel) {
                    child_type = "text";
                } else {
                    child_type = "sticker";
                }
                markDesignChanged();
                new createUndoRedoAsync(true, true, "move", child_type).execute();
                first_click = true;
            }
        }

        this.lay_effects.setVisibility(View.GONE);
//        img_effect.setImageTintList(getResources().getColorStateList(R.color.white));
        hideListControl();
    }

    private void touchUp(final View v) {

        child_position = txt_stkr_rel.indexOfChild(v);
        textStickerScrollView(v);
        if (notifyRedoData) {
            MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(getApplicationContext());
            int pos = dh.getUndoLstTemplateId();
            saveUndoData(pos + 1);
        } else {
            failedNotifyRedoData = true;
        }
        notifyRedoData = false;
        if (first_click) markDesignChanged(); // final position of a move / resize / rotate

        if (v instanceof MailER_AutofitTextRel) {
            this.lay_StkrMain.setVisibility(View.GONE);
            this.lay_TextMain.setVisibility(View.VISIBLE);
            textController.setAutofitTextRel((MailER_AutofitTextRel) v, guideline);
        } else if (v instanceof MailER_ResizableStickerView) {
            this.lay_TextMain.setVisibility(View.GONE);
            this.lay_StkrMain.setVisibility(View.VISIBLE);
            stickerController.setResizableStickerView((MailER_ResizableStickerView) v, guideline);
        }
        if (this.guideline.getVisibility() == View.VISIBLE) {
            this.guideline.setVisibility(View.GONE);
        }

        first_click = false;
    }

    public void textStickerScrollView(View v) {
//        if (v != null) {
//            int vH = v.getHeight();
//            int[] los1 = new int[2];
//            this.lay_scroll.getLocationOnScreen(los1);
//            this.parentY = (float) los1[1];
//            float distance = this.parentY - ((float) SizeUtils.dpToPx(this, 55.0f));
//            int[] los = new int[2];
//            v.getLocationOnScreen(los);
//            float bY = (float) (los[1] + vH);
//            int[] los_edittext_lay = new int[2];
//            this.temp_ll.getLocationOnScreen(los_edittext_lay);
//            float pY = (float) los_edittext_lay[1];
//            if (this.parentY + ((float) this.lay_scroll.getHeight()) < bY) {
//                bY = this.parentY + ((float) this.lay_scroll.getHeight());
//            }
//            if (bY > pY) {
//                this.distanceScroll = (int) (bY - pY);
//                if (((float) this.distanceScroll) < distance) {
//                    this.lay_scroll.setY((this.parentY - ((float) SizeUtils.dpToPx(this, 55.0f))) - ((float) this.distanceScroll));
//                } else {
//                    int currentDistanceToScroll = this.lay_scroll.getScrollY();
//                    this.lay_scroll.setLayoutParams(new RelativeLayout.LayoutParams(RelativeLayout.LayoutParams.MATCH_PARENT, -RelativeLayout.LayoutParams.WRAP_CONTENT));
//                    this.lay_scroll.postInvalidate();
//                    this.lay_scroll.requestLayout();
//                    int scrollBy = (int) ((bY - distance) - pY);
//                    int nH = this.lay_scroll.getHeight() - scrollBy;
//                    this.distanceScroll = currentDistanceToScroll + scrollBy;
//                    this.lay_scroll.getLayoutParams().height = nH;
//                    this.lay_scroll.postInvalidate();
//                    this.lay_scroll.requestLayout();
//                }
//                this.lay_scroll.post(() -> {
//                    if (lay_scroll.getY() < 0.0f) {
//                        lay_scroll.setY(0.0f);
//                    }
//                    // lay_scroll.smoothScrollTo(0, distanceScroll);
//                });
//            }
//        }
    }

    private void removeScroll() {
//        RelativeLayout.LayoutParams layoutParams = new RelativeLayout.LayoutParams(RelativeLayout.LayoutParams.MATCH_PARENT, RelativeLayout.LayoutParams.WRAP_CONTENT);
//        layoutParams.addRule(RelativeLayout.CENTER_IN_PARENT);
//        this.lay_scroll.setLayoutParams(layoutParams);
//        this.lay_scroll.postInvalidate();
//        this.lay_scroll.requestLayout();
    }

    public void removeImageViewControl() {
        this.guideline.setVisibility(View.GONE);
        int childCount = txt_stkr_rel.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View view = txt_stkr_rel.getChildAt(i);
            if (view instanceof MailER_AutofitTextRel) {
                ((MailER_AutofitTextRel) view).setBorderVisibility(false);
            }
            if (view instanceof MailER_ResizableStickerView) {
                ((MailER_ResizableStickerView) view).setBorderVisibility(false);
            }
        }
    }

    public void addNewAutofitTextRel(MailER_AutofitTextRel autofitTextRel, MailER_TextInfo textInfo) {
        markDesignChanged();
        new saveTempUndoRedoTaskAsync("text", "nothing", -1).execute();
        txt_stkr_rel.addView(autofitTextRel);
        removeImageViewControl();
        autofitTextRel.setTextInfo(textInfo, true);
        autofitTextRel.setId(View.generateViewId());
        autofitTextRel.setOnTouchCallbackListener(this);
        autofitTextRel.setBorderVisibility(true);
        this.lay_StkrMain.setVisibility(View.GONE);
        this.lay_TextMain.setVisibility(View.VISIBLE);
        textController.setAutofitTextRel(autofitTextRel, guideline);
    }

    public void addNewResizableStickerView(MailER_ResizableStickerView resizableStickerView, MailER_StickerInfo stickerInfo, boolean show) {

        markDesignChanged();
        new saveTempUndoRedoTaskAsync("sticker", "nothing", -1).execute();

        txt_stkr_rel.addView(resizableStickerView);
        removeImageViewControl();
        resizableStickerView.setComponentInfo(stickerInfo, true);
        resizableStickerView.setMainLayoutWH((float) this.main_rel.getWidth(), (float) this.main_rel.getHeight());
        resizableStickerView.setId(View.generateViewId());
        resizableStickerView.setOnTouchCallbackListener(this);
        resizableStickerView.setBorderVisibility(true);
        if (show) {
            this.lay_StkrMain.setVisibility(View.VISIBLE);
            stickerController.setResizableStickerView(resizableStickerView, guideline);
//            this.lay_StkrMain.startAnimation(AnimClass.getAnimUp(this));
        }
    }

    private void hideEffectControl() {
        if (lay_effects.getVisibility() == View.VISIBLE) {
//            lay_effects.startAnimation(AnimClass.getAnimDown(this));
            lay_effects.setVisibility(View.GONE);
//            img_effect.setImageTintList(getResources().getColorStateList(R.color.white));
        }
    }

    private void hideStickerControl() {
        if (lay_sticker.getVisibility() == View.VISIBLE) {
            lay_sticker.setVisibility(View.GONE);
            save_ly.setVisibility(View.VISIBLE);
            txtHeader.setText("");
//            img_sticker.setImageTintList(getResources().getColorStateList(R.color.white));
        }
    }

    private void hideAllControls() {

        removeImageViewControl();

        if (this.lay_TextMain.getVisibility() == View.VISIBLE) {
//            this.lay_TextMain.startAnimation(AnimClass.getAnimDown(this));
            this.lay_TextMain.setVisibility(View.GONE);
        }
        if (this.lay_StkrMain.getVisibility() == View.VISIBLE) {
//            this.lay_StkrMain.startAnimation(AnimClass.getAnimDown(this));
            this.lay_StkrMain.setVisibility(View.GONE);
        }
    }

    @Override
    public void onClick(View v) {
        removeScroll();
        int id = v.getId();

        if (id == R.id.add_text) {
            MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, "add_text", template_id);
            hideAllControls();
            hideStickerControl();
            hideEffectControl();
            hideListControl();
            showTextDialog("", null);

        } else if (id == R.id.add_sticker) {
            MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, "add_sticker", template_id);
            hideAllControls();
            hideEffectControl();
            hideListControl();
            if (lay_sticker.getVisibility() == View.GONE) {
                lay_sticker.setVisibility(View.VISIBLE);
                save_ly.setVisibility(View.GONE);
//                    img_sticker.setImageTintList(getResources().getColorStateList(R.color.blue));
                txtHeader.setText("Choose Sticker");
                return;
            }
            hideStickerControl();

        } else if (id == R.id.add_effect) {
            MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, "add_effect", template_id);
            hideAllControls();
            hideStickerControl();
            hideListControl();
            if (lay_effects.getVisibility() == View.GONE) {
//                lay_effects.startAnimation(AnimClass.getAnimUp(this));
                lay_effects.setVisibility(View.VISIBLE);
//                    img_effect.setImageTintList(getResources().getColorStateList(R.color.blue));
                return;
            }
            hideEffectControl();

        } else if (id == R.id.add_user_image) {
            MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, "add_user_image", template_id);
            hideAllControls();
            hideStickerControl();
            hideEffectControl();
            hideListControl();
            showUserDialog();

        } else if (id == R.id.add_bg) {
            MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, "change_background", template_id);
            hideAllControls();
            hideStickerControl();
            hideEffectControl();
            hideListControl();
            if (MailER_NetworkUtils.isNetworkAvailable(this)) {
                Intent intent = new Intent(this, MailER_BackgroundSelectionActivity.class);
                intent.putExtra("mode", "user");
                startActivityForResult(intent, INTENT_FOR_BG);
            } else {
                Toast.makeText(this, "Make sure you are connected to internet!!", Toast.LENGTH_SHORT).show();
            }

        } else if (id == R.id.btn_layControls) {
            MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, "layer_controls", template_id);
            hideAllControls();
            hideStickerControl();
            hideEffectControl();
            if (lay_container.getVisibility() == View.GONE) {
                this.listFragment.getLayoutChild();
                lay_container.setVisibility(View.VISIBLE);
                ViewAnimator.animate(lay_container, btn_layControls)
                        .translationX(-500, 0)
                        .duration(200)
                        .alpha(0, 1)
                        .start();
                return;
            }
            hideListControl();
        } else if (id == R.id.btn_save_template) {
            MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, "save_template", template_id);
            hideAllControls();
            hideStickerControl();
            hideEffectControl();
            hideListControl();
            if (btn_watermark_remove != null) {
                btn_watermark_remove.setVisibility(View.GONE);
            }
            startDownloadProcess(false);
        } else if (id == R.id.btn_save_poster) {
            hideAllControls();
            hideStickerControl();
            hideEffectControl();
            hideListControl();
            if (btn_watermark_remove != null) {
                btn_watermark_remove.setVisibility(View.GONE);
            }
            startDownloadProcess(true);
        } else if (id == R.id.btn_reset) {
            long now = android.os.SystemClock.elapsedRealtime();
            if (now - lastResetClickTime < 600) {
                return;
            }
            lastResetClickTime = now;
            MailER_MaterialDialogUtils.getInstance().resetDialog(this, materialDialog -> {
                if (materialDialog != null && materialDialog.isShowing())
                    materialDialog.dismiss();
                checkResetAdAndExecute();
            }, materialDialog -> {
                if (materialDialog != null && materialDialog.isShowing())
                    materialDialog.dismiss();
            });
        } else if (id == R.id.btn_undo) {
            if (undo_progress == 0) {
                return;
            }
            checkUndoRedoAdAndExecute(true);
        } else if (id == R.id.btn_redo) {
            if (redo_progress == 0) {
                return;
            }
            checkUndoRedoAdAndExecute(false);
        }

    }

    private void hideListControl() {
        if (lay_container.getVisibility() == View.VISIBLE) {
            btn_layControls.setVisibility(View.GONE);
            lay_container.animate().translationX((float) (-lay_container.getRight())).setDuration(200).setInterpolator(new AccelerateInterpolator()).start();
            new Handler().postDelayed(() -> {
                lay_container.setVisibility(View.GONE);
                btn_layControls.setVisibility(View.VISIBLE);
            }, 200);
        }
    }

    public void hideEverything() {
        hideAllControls();
        hideStickerControl();
        hideEffectControl();
    }

    private void checkResetAdAndExecute() {
        if (prefManager == null) {
            prefManager = new MailER_PreferenceClass(this);
        }

        boolean isResetAdEnabled = prefManager.getBoolean("editor_reset_ad_enabled", true);
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null && rc.getValue("editor_reset_ad_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                isResetAdEnabled = rc.getBoolean("editor_reset_ad_enabled");
            }
        } catch (Exception ignored) {}

        if (!isResetAdEnabled) {
            performResetAction();
            return;
        }

        int freeAllowed = prefManager.getInt("editor_free_reset_allowed", 1);
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null && rc.getValue("editor_free_reset_allowed").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                freeAllowed = (int) rc.getLong("editor_free_reset_allowed");
            }
        } catch (Exception ignored) {}

        if (resetActionCount < freeAllowed) {
            resetActionCount++;
            performResetAction();
        } else {
            showResetAdDialog();
        }
    }

    private void refreshEditorButtonAnimState() {
        if (buttonAnimHelper == null || isFinishing() || isDestroyed()) return;
        if (prefManager == null) {
            prefManager = new MailER_PreferenceClass(this);
        }

        boolean resetAdEnabled = prefManager.getBoolean("editor_reset_ad_enabled", true);
        int freeResets = prefManager.getInt("editor_free_reset_allowed", 1);

        boolean undoRedoAdEnabled = prefManager.getBoolean("editor_undo_redo_ad_enabled", true);
        int freeUndoRedo = prefManager.getInt("editor_free_undo_redo_allowed", 3);

        boolean saveAdEnabled = prefManager.getBoolean("editor_save_ad_enabled", true);
        int freeSaves = prefManager.getInt("editor_free_saves_allowed", 2);

        boolean downloadAdEnabled = prefManager.getBoolean("editor_download_ad_enabled", true);
        int freeDownloads = prefManager.getInt("editor_free_downloads_allowed", 2);

        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, this);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    org.json.JSONObject editorObj = root.optJSONObject("editor");
                    if (editorObj != null) {
                        org.json.JSONObject resetObj = editorObj.optJSONObject("reset");
                        if (resetObj != null) {
                            resetAdEnabled = resetObj.optBoolean("enabled", resetAdEnabled);
                            freeResets = resetObj.optInt("free_resets_allowed", freeResets);
                        }
                        org.json.JSONObject urObj = editorObj.optJSONObject("undo_redo");
                        if (urObj != null) {
                            undoRedoAdEnabled = urObj.optBoolean("enabled", undoRedoAdEnabled);
                            freeUndoRedo = urObj.optInt("free_actions_allowed", freeUndoRedo);
                        }
                        org.json.JSONObject saveObj = editorObj.optJSONObject("save");
                        if (saveObj != null) {
                            saveAdEnabled = saveObj.optBoolean("enabled", saveAdEnabled);
                            freeSaves = saveObj.optInt("free_saves_allowed", freeSaves);
                        }
                        org.json.JSONObject dlObj = editorObj.optJSONObject("download");
                        if (dlObj != null) {
                            downloadAdEnabled = dlObj.optBoolean("enabled", downloadAdEnabled);
                            freeDownloads = dlObj.optInt("free_downloads_allowed", freeDownloads);
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        int resetRem = Math.max(0, freeResets - resetActionCount);
        int undoRem = Math.max(0, freeUndoRedo - undoRedoActionCount);
        int saveRem = Math.max(0, freeSaves);
        int dlRem = Math.max(0, freeDownloads);

        boolean canUndo = undo_progress > 0;
        boolean canRedo = redo_progress > 0;
        boolean hasChanges = canUndo || canRedo || (txt_stkr_rel != null && txt_stkr_rel.getChildCount() > 0);

        buttonAnimHelper.updateUndoRedoResetState(
                canUndo, canRedo, hasChanges,
                undoRem, undoRedoAdEnabled,
                resetRem, resetAdEnabled,
                saveRem, saveAdEnabled,
                dlRem, downloadAdEnabled
        );
    }

    private void performResetAction() {
        if (isFinishing() || isDestroyed()) return;

        runOnUiThread(() -> {
            if (buttonAnimHelper != null) {
                buttonAnimHelper.animateResetClick();
            }
            try {
                MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(this);
                dh.deleteUndoTemplateInfo();
                dh.deleteRedoTemplateInfo();
            } catch (Exception e) {
                e.printStackTrace();
            }

            undo_progress = 0;
            redo_progress = 0;
            if (btn_undo != null) {
                btn_undo.setImageResource(R.drawable.spawner_ic_n_left_rotate);
            }
            if (btn_redo != null) {
                btn_redo.setImageResource(R.drawable.spawner_ic_n_right_rotate);
            }
            refreshEditorButtonAnimState();

            hideAllControls();
            hideStickerControl();
            hideEffectControl();
            hideListControl();

            markDesignChanged();
            editorReady = false; // until the original is loaded again
            if (txt_stkr_rel != null) {
                txt_stkr_rel.removeAllViews();
            }

            if (trans_img != null) {
                trans_img.setImageDrawable(null);
            }
            effect_name = "";
            if (effectController != null && effectController.effect_alpha_seekbar != null) {
                effectController.effect_alpha_seekbar.setProgress(0);
            }

            try {
                if (mMaterialDialog == null || !mMaterialDialog.isShowing()) {
                    mMaterialDialog = MailER_MaterialDialogUtils.getInstance().createAnimationDialog(this);
                    if (mMaterialDialog.getWindow() != null) {
                        mMaterialDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                    }
                    mMaterialDialog.setCancelable(false);
                    mMaterialDialog.show();
                }
            } catch (Exception ignored) {}

            boolean loadUserFrame = getIntent().getBooleanExtra("loadUserFrame", true);
            if (template_type != null && template_type.equals("MY_TEMP")) {
                String bg_image = getIntent().getStringExtra("bg_path");
                if (loadUserFrame && bg_image != null) {
                    new setPosterAsync(true, Uri.parse(bg_image)).execute();
                } else {
                    new setPosterAsync(false, null).execute();
                }
            } else {
                // Back to the last stored version
                MailER_TemplateInfo row = MailER_DesignStore.find(this, MailER_DesignStore.TYPE_SAVED, designUid);
                if (row == null) row = MailER_DesignStore.find(this, MailER_DesignStore.TYPE_DRAFT, baseDraftUid);
                if (row == null) row = MailER_DesignStore.find(this, MailER_DesignStore.TYPE_DRAFT, draftUid);
                new LoadUserPosterAsync(row).execute();
            }
        });
    }

    private void showResetAdDialog() {
        if (isFinishing() || isDestroyed()) return;
        if (activeEditorDialog != null && activeEditorDialog.isShowing()) return;

        Dialog dialog = new Dialog(MailER_PosterEditActivity.this, 16974126);
        activeEditorDialog = dialog;
        dialog.setOnDismissListener(d -> { if (activeEditorDialog == d) activeEditorDialog = null; });
        dialog.requestWindowFeature(1);
        dialog.setContentView(R.layout.spawner_dialog_editor_timer_reward);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvTitle = dialog.findViewById(R.id.tv_dialog_title);
        TextView tvDesc = dialog.findViewById(R.id.tv_dialog_description);
        TextView btnCancel = dialog.findViewById(R.id.btn_dialog_cancel);
        TextView btnWatchAd = dialog.findViewById(R.id.btn_dialog_watch);

        tvTitle.setText("Unlock Reset Poster");
        tvDesc.setText("You've used your free reset limit. Watch a short video to reset your poster design!");
        btnWatchAd.setText("Watch Ad");
        btnCancel.setText("Cancel");

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        String adType = prefManager != null ? prefManager.getDataType("editor_reset_ad_type", "reward") : "reward";
        final String rewardAdId = prefManager != null ? prefManager.getAdsId("editor_reset_ad_id") : null;
        if (!"interstitial".equalsIgnoreCase(adType)) MailER_RewardVideoManager.preload(this, rewardAdId);

        btnWatchAd.setOnClickListener(v -> {
            MailER_AnalyticsManager.getInstance().trackRewardPopup(MailER_PosterEditActivity.this, "accepted", "editor_reset_reward", "poster_editor");
            btnWatchAd.setEnabled(false);
            if ("interstitial".equalsIgnoreCase(adType)) {
                MyApplication.showInterstitialAdWithOutCount(MailER_PosterEditActivity.this, () -> {
                    runOnUiThread(() -> {
                        btnWatchAd.setEnabled(true);
                        try {
                            if (dialog.isShowing()) dialog.dismiss();
                        } catch (Exception ignored) {}
                        resetActionCount = 0;
                        Toast.makeText(MailER_PosterEditActivity.this, "Reset Unlocked!", Toast.LENGTH_SHORT).show();
                        performResetAction();
                    });
                });
            } else {
                MailER_RewardVideoManager.showRewardVideoAd(MailER_PosterEditActivity.this, rewardAdId, new MailER_RewardVideoManager.OnRewardVideoResultListener() {
                    @Override
                    public void onRewardEarned() {
                        runOnUiThread(() -> {
                            btnWatchAd.setEnabled(true);
                            try {
                                if (dialog.isShowing()) dialog.dismiss();
                            } catch (Exception ignored) {}
                            resetActionCount = 0;
                            Toast.makeText(MailER_PosterEditActivity.this, "Reset Unlocked!", Toast.LENGTH_SHORT).show();
                            performResetAction();
                        });
                    }

                    @Override
                    public void onRewardSkipped() {
                        runOnUiThread(() -> {
                            btnWatchAd.setEnabled(true);
                            Toast.makeText(MailER_PosterEditActivity.this, "Watch full ad to reset poster!", Toast.LENGTH_SHORT).show();
                        });
                    }
                });
            }
        });

        dialog.show();
    }

    private void checkUndoRedoAdAndExecute(boolean isUndo) {
        long now = android.os.SystemClock.elapsedRealtime();
        if (now - lastUndoRedoClickTime < 600) {
            return;
        }
        lastUndoRedoClickTime = now;
        if (prefManager == null) {
            prefManager = new MailER_PreferenceClass(this);
        }

        boolean isUndoRedoAdEnabled = prefManager.getBoolean("editor_undo_redo_ad_enabled", true);
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null && rc.getValue("editor_undo_redo_ad_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                isUndoRedoAdEnabled = rc.getBoolean("editor_undo_redo_ad_enabled");
            }
        } catch (Exception ignored) {}

        if (!isUndoRedoAdEnabled) {
            performUndoRedoAction(isUndo);
            return;
        }

        int freeAllowed = prefManager.getInt("editor_free_undo_redo_allowed", 3);
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null && rc.getValue("editor_free_undo_redo_allowed").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                freeAllowed = (int) rc.getLong("editor_free_undo_redo_allowed");
            }
        } catch (Exception ignored) {}

        if (undoRedoActionCount < freeAllowed) {
            undoRedoActionCount++;
            performUndoRedoAction(isUndo);
        } else {
            showUndoRedoAdDialog(isUndo);
        }
    }

    private void performUndoRedoAction(boolean isUndo) {
        if (buttonAnimHelper != null) {
            if (isUndo) {
                buttonAnimHelper.animateUndoClick();
            } else {
                buttonAnimHelper.animateRedoClick();
            }
        }
        hideAllControls();
        hideStickerControl();
        hideEffectControl();
        hideListControl();
        btn_undo.setVisibility(View.GONE);
        btn_redo.setVisibility(View.GONE);
        progress_undo_redo.setVisibility(View.VISIBLE);
        if (isUndo) {
            new saveRedoAsync().execute();
        } else {
            new saveUndoAsync().execute();
        }
    }

    private void showUndoRedoAdDialog(boolean isUndo) {
        if (isFinishing() || isDestroyed()) return;
        if (activeEditorDialog != null && activeEditorDialog.isShowing()) return;

        Dialog dialog = new Dialog(MailER_PosterEditActivity.this, 16974126);
        activeEditorDialog = dialog;
        dialog.setOnDismissListener(d -> { if (activeEditorDialog == d) activeEditorDialog = null; });
        dialog.requestWindowFeature(1);
        dialog.setContentView(R.layout.spawner_dialog_editor_timer_reward);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvTitle = dialog.findViewById(R.id.tv_dialog_title);
        TextView tvDesc = dialog.findViewById(R.id.tv_dialog_description);
        TextView btnCancel = dialog.findViewById(R.id.btn_dialog_cancel);
        TextView btnWatchAd = dialog.findViewById(R.id.btn_dialog_watch);

        tvTitle.setText("Unlock Undo & Redo");
        tvDesc.setText("You've used your free Undo/Redo limit. Watch a short video to unlock more actions!");
        btnWatchAd.setText("Watch Ad");
        btnCancel.setText("Cancel");

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        String adType = prefManager != null ? prefManager.getDataType("editor_undo_redo_ad_type", "reward") : "reward";
        final String rewardAdId = prefManager != null ? prefManager.getAdsId("editor_undo_redo_ad_id") : null;
        if (!"interstitial".equalsIgnoreCase(adType)) MailER_RewardVideoManager.preload(this, rewardAdId);

        btnWatchAd.setOnClickListener(v -> {
            MailER_AnalyticsManager.getInstance().trackRewardPopup(MailER_PosterEditActivity.this, "accepted", "editor_undo_redo_reward", "poster_editor");
            btnWatchAd.setEnabled(false);
            if ("interstitial".equalsIgnoreCase(adType)) {
                MyApplication.showInterstitialAdWithOutCount(MailER_PosterEditActivity.this, () -> {
                    btnWatchAd.setEnabled(true);
                    dialog.dismiss();
                    undoRedoActionCount = 0;
                    Toast.makeText(MailER_PosterEditActivity.this, "Undo & Redo Unlocked!", Toast.LENGTH_SHORT).show();
                    performUndoRedoAction(isUndo);
                });
            } else {
                MailER_RewardVideoManager.showRewardVideoAd(MailER_PosterEditActivity.this, rewardAdId, new MailER_RewardVideoManager.OnRewardVideoResultListener() {
                    @Override
                    public void onRewardEarned() {
                        btnWatchAd.setEnabled(true);
                        dialog.dismiss();
                        undoRedoActionCount = 0;
                        Toast.makeText(MailER_PosterEditActivity.this, "Undo & Redo Unlocked!", Toast.LENGTH_SHORT).show();
                        performUndoRedoAction(isUndo);
                    }

                    @Override
                    public void onRewardSkipped() {
                        btnWatchAd.setEnabled(true);
                        Toast.makeText(MailER_PosterEditActivity.this, "Watch full ad to unlock Undo & Redo!", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });

        dialog.show();
    }

    private void startDownloadProcess(boolean isPoster) {
        long now = android.os.SystemClock.elapsedRealtime();
        if (now - lastDownloadClickTime < 500) {
            return;
        }
        lastDownloadClickTime = now;
        MailER_AnalyticsManager.getInstance().trackDownloadClicked(this, template_id, "poster_editor");
        if (prefManager == null) {
            prefManager = new MailER_PreferenceClass(this);
        }

        boolean isDownloadAdEnabled = prefManager.getBoolean("editor_download_ad_enabled", true);
        boolean askWatermark = prefManager.getBoolean("editor_ask_watermark_removal", true);
        int freeAllowed = isPoster ? prefManager.getInt("editor_free_downloads_allowed", 2) : prefManager.getInt("editor_free_saves_allowed", 2);

        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject obj = new org.json.JSONObject(masterJson);
                    if (obj.has("editor")) {
                        org.json.JSONObject edObj = obj.getJSONObject("editor");
                        if (!isPoster && (edObj.has("save") || edObj.has("save_template"))) {
                            org.json.JSONObject stObj = edObj.has("save") ? edObj.getJSONObject("save") : edObj.getJSONObject("save_template");
                            isDownloadAdEnabled = stObj.optBoolean("enabled", isDownloadAdEnabled);
                            freeAllowed = stObj.optInt("free_saves_allowed", stObj.optInt("free_count", stObj.optInt("free_allowed", freeAllowed)));
                        } else if (edObj.has("download")) {
                            org.json.JSONObject dlObj = edObj.getJSONObject("download");
                            isDownloadAdEnabled = dlObj.optBoolean("enabled", isDownloadAdEnabled);
                            askWatermark = dlObj.optBoolean("ask_watermark_removal", askWatermark);
                            freeAllowed = dlObj.optInt("free_downloads_allowed", freeAllowed);
                        }
                    }
                } else {
                    if (!isPoster && rc.getValue("editor_save_template_ad_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        isDownloadAdEnabled = rc.getBoolean("editor_save_template_ad_enabled");
                    } else if (rc.getValue("editor_download_ad_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        isDownloadAdEnabled = rc.getBoolean("editor_download_ad_enabled");
                    }
                    if (rc.getValue("editor_ask_watermark_removal").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        askWatermark = rc.getBoolean("editor_ask_watermark_removal");
                    }
                    if (!isPoster && rc.getValue("editor_free_saves_allowed").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        freeAllowed = (int) rc.getLong("editor_free_saves_allowed");
                    } else if (rc.getValue("editor_free_downloads_allowed").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        freeAllowed = (int) rc.getLong("editor_free_downloads_allowed");
                    }
                }
            }
        } catch (Exception ignored) {}

        // 1. If download/save ads are completely disabled via Remote Config ("enabled": false)
        // Direct save with NO ADS and NO POPUP!
        if (!isDownloadAdEnabled) {
            new saveTemplateAsync(isPoster).execute();
            return;
        }

        // 2. Check if user still has free downloads/saves remaining
        String countKey = isPoster ? "TotalDownloadsCount" : "TotalSavesCount";
        int totalCount = prefManager.getInt(countKey, 0);
        if (totalCount < freeAllowed) {
            prefManager.setInt(countKey, totalCount + 1);
            new saveTemplateAsync(isPoster).execute();
            return;
        }

        // 3. Free downloads/saves exhausted: prompt for watermark removal ad or download/save ad
        if (isPoster && askWatermark && rl_watermark != null && rl_watermark.getVisibility() == View.VISIBLE) {
            showWatermarkDownloadPromptDialog(isPoster);
        } else {
            showDownloadAdDialog(isPoster);
        }
    }

    private void showWatermarkRemoveDialog() {
        if (isFinishing() || isDestroyed()) return;
        boolean isDownloadAdEnabled = prefManager != null ? prefManager.getBoolean("editor_download_ad_enabled", true) : true;
        if (!isDownloadAdEnabled) {
            if (rl_watermark != null) {
                rl_watermark.setVisibility(View.GONE);
            }
            Toast.makeText(MailER_PosterEditActivity.this, "Watermark removed", Toast.LENGTH_SHORT).show();
            return;
        }
        MailER_MaterialDialogUtils.getInstance().rewardDialog(MailER_PosterEditActivity.this,
                "Remove Watermark(One Time)", "Remove Watermark by watching Ads", materialDialog -> {
                    rewardType = "remWatermark";
                    MailER_PreferenceClass preferenceClass = new MailER_PreferenceClass(MailER_PosterEditActivity.this);
                    if (preferenceClass.getDataType("PremiumAdType") != null && preferenceClass.getDataType("PremiumAdType").equals("Reward")) {
                        MailER_RewardVideoManager.showRewardVideoAd(MailER_PosterEditActivity.this, new MailER_InterstitialAdManager.OnRewardAdLoadInterface() {
                            @Override
                            public void onAdClose() {
                                if (rl_watermark != null) {
                                    rl_watermark.setVisibility(View.GONE);
                                }
                            }
                        });
                    } else {
                        MyApplication.showInterstitialAdWithOutCount(MailER_PosterEditActivity.this, () -> {
                            if (rl_watermark != null) {
                                rl_watermark.setVisibility(View.GONE);
                            }
                        });
                    }
                    if (materialDialog != null && materialDialog.isShowing()) {
                        materialDialog.dismiss();
                    }
                }, materialDialog -> {
                    if (materialDialog != null && materialDialog.isShowing()) {
                        materialDialog.dismiss();
                    }
                });
    }

    private void showWatermarkDownloadPromptDialog(boolean isPoster) {
        if (isFinishing() || isDestroyed()) return;
        if (activeEditorDialog != null && activeEditorDialog.isShowing()) return;

        Dialog dialog = new Dialog(MailER_PosterEditActivity.this, 16974126);
        activeEditorDialog = dialog;
        dialog.setOnDismissListener(d -> { if (activeEditorDialog == d) activeEditorDialog = null; });
        dialog.requestWindowFeature(1);
        dialog.setContentView(R.layout.spawner_dialog_watermark_download);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView btnRemoveWatermark = dialog.findViewById(R.id.btn_remove_watermark);
        TextView btnCancelDialog = dialog.findViewById(R.id.btn_cancel_dialog);

        // Cancel saving
        btnCancelDialog.setOnClickListener(v -> dialog.dismiss());

        // Watch Ad to Download (No Watermark)
        MailER_RewardVideoManager.preload(this, null);
        btnRemoveWatermark.setOnClickListener(v -> {
            btnRemoveWatermark.setEnabled(false);
            MailER_RewardVideoManager.showRewardVideoAd(MailER_PosterEditActivity.this, new MailER_RewardVideoManager.OnRewardVideoResultListener() {
                @Override
                public void onRewardEarned() {
                    btnRemoveWatermark.setEnabled(true);
                    dialog.dismiss();
                    if (rl_watermark != null) {
                        rl_watermark.setVisibility(View.GONE);
                    }
                    Toast.makeText(MailER_PosterEditActivity.this, "Downloading HD Poster...", Toast.LENGTH_SHORT).show();
                    new saveTemplateAsync(isPoster).execute();
                }

                @Override
                public void onRewardSkipped() {
                    btnRemoveWatermark.setEnabled(true);
                    Toast.makeText(MailER_PosterEditActivity.this, "Watch full ad to download poster!", Toast.LENGTH_SHORT).show();
                }
            });
        });

        dialog.show();
    }

    private void proceedDownloadAfterWatermark(boolean isPoster) {
        startDownloadProcess(isPoster);
    }

    private void showDownloadAdDialog(boolean isPoster) {
        if (isFinishing() || isDestroyed()) return;
        if (activeEditorDialog != null && activeEditorDialog.isShowing()) return;

        Dialog dialog = new Dialog(MailER_PosterEditActivity.this, 16974126);
        activeEditorDialog = dialog;
        dialog.setOnDismissListener(d -> { if (activeEditorDialog == d) activeEditorDialog = null; });
        dialog.requestWindowFeature(1);
        dialog.setContentView(R.layout.spawner_dialog_editor_timer_reward);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvTitle = dialog.findViewById(R.id.tv_dialog_title);
        TextView tvDesc = dialog.findViewById(R.id.tv_dialog_description);
        TextView btnCancel = dialog.findViewById(R.id.btn_dialog_cancel);
        TextView btnWatchAd = dialog.findViewById(R.id.btn_dialog_watch);

        if (isPoster) {
            tvTitle.setText("Premium Download");
            tvDesc.setText("Watch a short video to download your poster in High Quality!");
            MailER_AnalyticsManager.getInstance().trackRewardPopup(MailER_PosterEditActivity.this, "shown", "editor_download_reward", "poster_editor");
            MailER_AnalyticsManager.getInstance().trackWatermarkRemoveClicked(MailER_PosterEditActivity.this, "poster_editor");
        } else {
            tvTitle.setText("Save Template");
            tvDesc.setText("Watch a short video to save your template design to My Designs!");
            MailER_AnalyticsManager.getInstance().trackRewardPopup(MailER_PosterEditActivity.this, "shown", "editor_save_template_reward", "poster_editor");
        }
        btnWatchAd.setText("Watch Ad");
        btnCancel.setText("Cancel");

        btnCancel.setOnClickListener(v -> {
            String eventType = isPoster ? "editor_download_reward" : "editor_save_template_reward";
            MailER_AnalyticsManager.getInstance().trackRewardPopup(MailER_PosterEditActivity.this, "dismissed", eventType, "poster_editor");
            dialog.dismiss();
        });

        String adType = "reward";
        String customAdId = null;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject obj = new org.json.JSONObject(masterJson);
                    if (obj.has("editor")) {
                        org.json.JSONObject edObj = obj.getJSONObject("editor");
                        org.json.JSONObject targetObj = (!isPoster && (edObj.has("save") || edObj.has("save_template"))) 
                            ? (edObj.has("save") ? edObj.getJSONObject("save") : edObj.getJSONObject("save_template")) 
                            : (edObj.has("download") ? edObj.getJSONObject("download") : null);
                        if (targetObj != null) {
                            adType = targetObj.optString("ad_type", "reward");
                            customAdId = targetObj.optString("ad_id", null);
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        final String finalAdId = customAdId;
        final String finalAdType = adType;
        if (!"interstitial".equalsIgnoreCase(finalAdType)) MailER_RewardVideoManager.preload(this, finalAdId);

        btnWatchAd.setOnClickListener(v -> {
            btnWatchAd.setEnabled(false);
            if ("interstitial".equalsIgnoreCase(finalAdType)) {
                MyApplication.showInterstitialAdWithOutCount(MailER_PosterEditActivity.this, () -> {
                    btnWatchAd.setEnabled(true);
                    dialog.dismiss();
                    new saveTemplateAsync(isPoster).execute();
                });
            } else {
                MailER_RewardVideoManager.OnRewardVideoResultListener rewardListener = new MailER_RewardVideoManager.OnRewardVideoResultListener() {
                    @Override
                    public void onRewardEarned() {
                        btnWatchAd.setEnabled(true);
                        dialog.dismiss();
                        new saveTemplateAsync(isPoster).execute();
                    }

                    @Override
                    public void onRewardSkipped() {
                        btnWatchAd.setEnabled(true);
                        Toast.makeText(MailER_PosterEditActivity.this, isPoster ? "Watch full ad to download poster!" : "Watch full ad to save template!", Toast.LENGTH_SHORT).show();
                    }
                };

                if (finalAdId != null && !finalAdId.isEmpty()) {
                    MailER_RewardVideoManager.showRewardVideoAd(MailER_PosterEditActivity.this, finalAdId, rewardListener);
                } else {
                    MailER_RewardVideoManager.showRewardVideoAd(MailER_PosterEditActivity.this, rewardListener);
                }
            }
        });

        dialog.show();
    }

    private void showUserDialog() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.spawner_dialog_select_image);
        dialog.setCancelable(true);
        LinearLayout img_camera = dialog.findViewById(R.id.img_camera);
        LinearLayout img_gallery = dialog.findViewById(R.id.img_gallery);

        View ad_layout_container = dialog.findViewById(R.id.ad_layout_container);
        RelativeLayout native_banner_ad_container = dialog.findViewById(R.id.native_banner_ad_container);
        ShimmerFrameLayout shimmer_view_container = dialog.findViewById(R.id.shimmer_view_container);

        boolean isNativeEnabled = new MailER_PreferenceClass(this).getAdsStatus("ExitDialog_NativeAD") == 1;
        String customAdId = null;
        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, this);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("editor")) {
                        org.json.JSONObject edObj = root.optJSONObject("editor");
                        if (edObj != null && edObj.has("exit_dialog_native")) {
                            org.json.JSONObject exObj = edObj.optJSONObject("exit_dialog_native");
                            if (exObj != null) {
                                isNativeEnabled = exObj.optBoolean("enabled", isNativeEnabled);
                                String adId = exObj.optString("ad_id", "");
                                if (!adId.trim().isEmpty()) customAdId = adId.trim();
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        if (isNativeEnabled && MailER_NetworkUtils.isNetworkAvailable(this)) {
            if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
            if (shimmer_view_container != null) {
                shimmer_view_container.setVisibility(View.VISIBLE);
                shimmer_view_container.startShimmer();
            }
            MailER_NativeAdUtil.loadDialogNativeAd(native_banner_ad_container, this, shimmer_view_container, customAdId, new MailER_NativeAdUtil.OnAdLoadListener() {
                @Override
                public void onAdLoaded() {
                    if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
                    if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.VISIBLE);
                    if (shimmer_view_container != null) {
                        shimmer_view_container.stopShimmer();
                        shimmer_view_container.setVisibility(View.GONE);
                    }
                }

                @Override
                public void onAdFailed() {
                    boolean showShimmer = MailER_PreferenceClass.isDialogShimmerOnFail(MailER_PosterEditActivity.this);
                    if (showShimmer) {
                        if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
                        if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.VISIBLE);
                        if (shimmer_view_container != null) {
                            shimmer_view_container.startShimmer();
                            shimmer_view_container.setVisibility(View.VISIBLE);
                        }
                    } else {
                        if (ad_layout_container != null) ad_layout_container.setVisibility(View.GONE);
                        if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.GONE);
                        if (shimmer_view_container != null) {
                            shimmer_view_container.stopShimmer();
                            shimmer_view_container.setVisibility(View.GONE);
                        }
                    }
                }
            });
        } else {
            if (ad_layout_container != null) ad_layout_container.setVisibility(View.GONE);
            if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.GONE);
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(View.GONE);
            }
        }

        dialog.setOnDismissListener(d -> {
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
            }
        });

        img_camera.setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, "image_source_camera", template_id);

//            if (SDK_INT >= Build.VERSION_CODES.M) {
//                if (checkSelfPermission("android.permission.CAMERA") != 0
//                        || checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") != 0
//                        || checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != 0) {
//                    if (ActivityCompat.shouldShowRequestPermissionRationale(MailER_PosterEditActivity.this, WRITE_EXTERNAL_STORAGE)
//                            || ActivityCompat.shouldShowRequestPermissionRationale(MailER_PosterEditActivity.this, READ_EXTERNAL_STORAGE)) {
//                        requestPermissions(new String[]{"android.permission.CAMERA", "android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"}, PERMISSION_GRANTED);
//                    } else {
//                        MailER_MaterialDialogUtils.getInstance().PermissionDialog(this);
//                    }
//                    return;
//                }
//            }

            if (!checkPermission()) {
                try {
                    requestPermission();

//                    if (Build.MANUFACTURER.equals("TECNO MOBILE LIMITED") && Build.BRAND.equals("TECNO") ||
//                            Build.BRAND.equals("samsung") || Build.BRAND.equals("OPPO") ||
//                            Build.BRAND.equals("vivo")) {

                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(MailER_PosterEditActivity.this);
//                        Log.e("#brand", Build.BRAND);
//                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
//                        Uri uri = Uri.fromParts("package", getPackageName(), null);
//                        intent.setData(uri);
//                        startActivity(intent);
//                    }

                } catch (ActivityNotFoundException e) {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);
                    startActivity(intent);
                }
            } else {
                com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();
                Intent intent = new Intent("android.media.action.IMAGE_CAPTURE");
                camera_file = new File(getCacheDir(), ".temp.jpg");
                intent.putExtra(MediaStore.EXTRA_OUTPUT, FileProvider.getUriForFile(this, BuildConfig.APPLICATION_ID + ".provider", camera_file));
                try {
                    startActivityForResult(intent, SELECT_PICTURE_FROM_CAMERA);
                } catch (android.content.ActivityNotFoundException | SecurityException e) {
                    Toast.makeText(this, "Camera not available", Toast.LENGTH_SHORT).show();
                }
                dialog.dismiss();
            }


        });

        img_gallery.setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, "image_source_gallery", template_id);

//            if (SDK_INT >= Build.VERSION_CODES.M) {
//                if (checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") != 0
//                        || checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != 0) {
//                    if (ActivityCompat.shouldShowRequestPermissionRationale(MailER_PosterEditActivity.this, WRITE_EXTERNAL_STORAGE)
//                            || ActivityCompat.shouldShowRequestPermissionRationale(MailER_PosterEditActivity.this, READ_EXTERNAL_STORAGE)) {
//                        requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"}, PERMISSION_GRANTED);
//                    } else {
//                        MailER_MaterialDialogUtils.getInstance().PermissionDialog(this);
//                    }
//                    return;
//                }
//            }

            dialog.dismiss();
            com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();
            Intent intent = new Intent();
            intent.setType("image/*");
            intent.setAction("android.intent.action.PICK");
            startActivityForResult(Intent.createChooser(intent, getResources().getString(R.string.select_picture)), SELECT_PICTURE_FROM_GALLERY);
        });

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
    }

    public void showTextDialog(String text, MailER_AutofitTextRel autofitTextRel) {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.spawner_add_text_popup);
        dialog.setCancelable(false);
        MailER_AutoResizeEditText fitEditText = dialog.findViewById(R.id.auto_fit_edit_text);
        RelativeLayout cancel = dialog.findViewById(R.id.btnCancelDialog);
        RelativeLayout add = dialog.findViewById(R.id.btnAddTextSDialog);
        fitEditText.setText(text);
        cancel.setOnClickListener(v -> dialog.dismiss());
        add.setOnClickListener(v -> {
            String string = fitEditText.getText().toString();
            if (string.length() == 0) {
                Toast.makeText(MailER_PosterEditActivity.this, "Please enter text here.", Toast.LENGTH_SHORT).show();
                return;
            }

            addOrChangeText(string, autofitTextRel);

            dialog.dismiss();
        });

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
    }

    private void requestPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.CAMERA
            }, 1);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.CAMERA
            }, 1);
        }
    }

    private boolean checkPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            int camera = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA);
            return camera == 0;
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int read = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE);
            int camera = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA);
            return read == 0 && camera == 0;
        }
        return true;
    }

    private void addOrChangeText(String text, MailER_AutofitTextRel autofitTextRel) {
        com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, autofitTextRel != null ? "text_updated" : "text_added", template_id);
        notifyUndoRedo("text", "nothing", -1);
        MailER_TextInfo textInfo = new MailER_TextInfo();
        textInfo.setPOS_X((float) ((txt_stkr_rel.getWidth() / 2) - MailER_SizeUtils.dpToPx(this, 100)));
        textInfo.setPOS_Y((float) ((txt_stkr_rel.getHeight() / 2) - MailER_SizeUtils.dpToPx(this, 100)));
        textInfo.setWIDTH(MailER_SizeUtils.dpToPx(this, 200));
        textInfo.setHEIGHT(MailER_SizeUtils.dpToPx(this, 200));
        textInfo.setTEXT(text);
        textInfo.setFONT_NAME("Default.ttf");
        textInfo.setTEXT_COLOR(getResources().getColor(R.color.black));
        textInfo.setTEXT_ALPHA(100);
        textInfo.setSHADOW_COLOR(Color.parseColor("#7641b6"));
        textInfo.setSHADOW_PROG(0);
        textInfo.setBG_COLOR(0);
        textInfo.setBG_DRAWABLE("0");
        textInfo.setBG_ALPHA(0);
        textInfo.setROTATION(0.0f);
        textInfo.setFIELD_TWO("");

        if (autofitTextRel != null) {
            autofitTextRel.setText(text);
            autofitTextRel.setBorderVisibility(true);
            this.lay_StkrMain.setVisibility(View.GONE);
            this.lay_TextMain.setVisibility(View.VISIBLE);
            textController.setAutofitTextRel(autofitTextRel, guideline);
        } else {
            MailER_AutofitTextRel rl = new MailER_AutofitTextRel(this);
            txt_stkr_rel.addView(rl);
            rl.setTextInfo(textInfo, true);
            rl.setId(View.generateViewId());
            rl.setMainLayoutWH((float) this.main_rel.getWidth(), (float) this.main_rel.getHeight());
            rl.setOnTouchCallbackListener(this);
            rl.setBorderVisibility(true);
            this.lay_StkrMain.setVisibility(View.GONE);
            this.lay_TextMain.setVisibility(View.VISIBLE);
            textController.setAutofitTextRel(rl, guideline);
//            this.lay_TextMain.startAnimation(AnimClass.getAnimUp(this));
        }
    }

    @Override
    public void onRequestPermissionsResult(int permsRequestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (grantResults.length > 0 && grantResults[0] == 0) {
            if (permission_type.equals("template")) {
                new saveTemplateAsync(false).execute();
                return;
            }
            if (permission_type.equals("poster")) {
                new saveTemplateAsync(true).execute();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (!editorReady) {
            // The system closed the editor while the camera / gallery was open: wait until the design is loaded again
            pendingActivityResult = () -> handleActivityResult(requestCode, resultCode, data);
            return;
        }
        handleActivityResult(requestCode, resultCode, data);
    }

    private void handleActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        int CROP_REQUEST_CODE = 0x2019;
        if (resultCode == RESULT_OK && requestCode == SELECT_PICTURE_FROM_CAMERA) {
            if (this.camera_file == null) this.camera_file = new File(getCacheDir(), ".temp.jpg"); // lost after process death
            Uri selectedImage = Uri.fromFile(this.camera_file);
            imguri = selectedImage;
            Intent intent = new Intent(this, MailER_PhotoCropActivity.class);
            intent.putExtra("selectedImage", selectedImage.toString());
            startActivityForResult(intent, CROP_REQUEST_CODE);
        }
        if (resultCode == RESULT_OK && requestCode == SELECT_PICTURE_FROM_GALLERY && data != null) {
            Uri selectedImage = data.getData();
            imguri = selectedImage;
            Log.e("#selectedImage", String.valueOf(selectedImage));
            Intent intent = new Intent(this, MailER_PhotoCropActivity.class);
            assert selectedImage != null;
            intent.putExtra("selectedImage", selectedImage.toString());
            startActivityForResult(intent, CROP_REQUEST_CODE);
        }
        if (resultCode == RESULT_OK && requestCode == CROP_REQUEST_CODE && data != null) {
            String selectedImage = data.getStringExtra("sticker");
            addSticker(selectedImage, "user");
        }
        if (resultCode == RESULT_OK && requestCode == INTENT_FOR_BG && data != null) {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackEditorToolUsed(this, "background_selected", template_id);
            String path = data.getStringExtra("bg_image");
            boolean local = data.getBooleanExtra("local", true);

            if (local) {
                startCrop(Uri.parse(path));
                return;
            }

            if (path != null) {
//                Uri uri = MailER_FileUtils.getUriFromPath(this, path);
                    startCrop(Uri.fromFile(new File(path)));
            } else {
                Toast.makeText(this, "Something went wrong!!", Toast.LENGTH_SHORT).show();
            }

        }
        if (resultCode == RESULT_OK && requestCode == UCrop.REQUEST_CROP) {
            assert data != null;
            final Uri resultUri = UCrop.getOutput(data);
            try {
                Bitmap bitmap = MailER_BitmapUtils.getCompressedBitmap(this, resultUri, screenWidth, screenHeight);
                bitmap = MailER_BitmapUtils.bitmapRatio("", bitmap, screenWidth, screenHeight);
                background_img.setImageBitmap(bitmap);
                this.bg_bitmap = bitmap;
                if (txt_stkr_rel != null) {
                    txt_stkr_rel.bringToFront();
                }
                if (main_rel != null) {
                    main_rel.invalidate();
                }
                markDesignChanged();
                new createUndoRedoAsync(false, false, "nothing", "both").execute();
                if (buttonAnimHelper != null) {
                    buttonAnimHelper.highlightResetButton();
                }
            } catch (IOException e) {
                Toast.makeText(this, "Something went wrong!!", Toast.LENGTH_SHORT).show();
                e.printStackTrace();
            }
        } else if (resultCode == UCrop.RESULT_ERROR) {
            Toast.makeText(this, "Something went wrong!!", Toast.LENGTH_SHORT).show();
        }
    }

    public String getFileName() {
        String timeStamp = new SimpleDateFormat("yyyy-MM-dd_HH:mm:ss").format(new Date());
        return "SampleCropImage" + timeStamp + "_.png";
    }

    private void startCrop(@NonNull Uri uri) {
        String destinationFileName = "SampleCropImage.png";
//        File file=new File(getCacheDir(), destinationFileName);
//        if (file.exists()){
//            file.delete();
//        }
//        UCrop uCrop = UCrop.of(uri, Uri.fromFile(new File(getCacheDir(), destinationFileName)));
        UCrop uCrop = UCrop.of(uri, Uri.fromFile(new File(getCacheDir(), destinationFileName)));
        uCrop = advancedConfig(uCrop);
        uCrop.start(this);
    }

    private UCrop advancedConfig(@NonNull UCrop uCrop) {
        UCrop.Options options = new UCrop.Options();
        int gcd = MailER_SizeUtils.getAspectRatio(main_rel.getWidth(), main_rel.getHeight());
        int ratioX = main_rel.getWidth() / gcd;
        int ratioY = main_rel.getHeight() / gcd;
        options.withAspectRatio(ratioX, ratioY);
        options.withMaxResultSize(screenWidth, screenHeight);
        
        options.setToolbarColor(Color.parseColor("#7B2FF7")); // Primary Purple
        options.setStatusBarColor(Color.parseColor("#5A18C9")); // Darker Purple
        options.setToolbarWidgetColor(Color.WHITE);
        options.setActiveControlsWidgetColor(Color.parseColor("#7B2FF7")); // Purple controls
        options.setRootViewBackgroundColor(Color.WHITE); // Cleaner background
        options.setCropFrameColor(Color.WHITE); // White crop frame
        options.setCropGridColor(Color.WHITE); // White grid
        
        return uCrop.withOptions(options);
    }

    private void leaveDialog() {
        if (activeEditorDialog != null && activeEditorDialog.isShowing()) return;
        @SuppressLint("ResourceType")
        Dialog dialog = new Dialog(this, 16974126);
        activeEditorDialog = dialog;
        dialog.setOnDismissListener(d -> { if (activeEditorDialog == d) activeEditorDialog = null; });
        dialog.requestWindowFeature(1);
        dialog.setContentView(R.layout.spawner_leave_dialog);
        dialog.setCancelable(true);

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setGravity(android.view.Gravity.CENTER);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        RelativeLayout ad_layout_container = dialog.findViewById(R.id.ad_layout_container);
        RelativeLayout native_banner_ad_container = dialog.findViewById(R.id.native_banner_ad_containers);
        ShimmerFrameLayout shimmer_view_container = dialog.findViewById(R.id.shimmer_view_container);

        if (prefManager == null) {
            prefManager = new MailER_PreferenceClass(this);
        }

        boolean isNativeEnabled = prefManager.getBoolean("editor_exit_dialog_native_enabled", prefManager.getAdsStatus("ExitDialog_NativeAD") == 1);
        String customAdId = prefManager.getAdsId("editor_exit_dialog_native_id");

        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, this);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("editor")) {
                        org.json.JSONObject edObj = root.optJSONObject("editor");
                        if (edObj != null && edObj.has("exit_dialog_native")) {
                            org.json.JSONObject exObj = edObj.optJSONObject("exit_dialog_native");
                            if (exObj != null) {
                                isNativeEnabled = exObj.optBoolean("enabled", isNativeEnabled);
                                String adId = exObj.optString("ad_id", "");
                                if (!adId.trim().isEmpty()) customAdId = adId.trim();
                            }
                        }
                    }
                }
                if (rc.getValue("editor_exit_dialog_native_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    isNativeEnabled = rc.getBoolean("editor_exit_dialog_native_enabled");
                }
                if (rc.getValue("editor_exit_dialog_native_id").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    String remoteId = rc.getString("editor_exit_dialog_native_id");
                    if (!remoteId.trim().isEmpty()) customAdId = remoteId.trim();
                }
            }
        } catch (Exception ignored) {}

        if (isNativeEnabled && MailER_NetworkUtils.isNetworkAvailable(this)) {
            if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
            if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.VISIBLE);
            if (shimmer_view_container != null) {
                shimmer_view_container.setVisibility(View.VISIBLE);
                shimmer_view_container.startShimmer();
            }
            MailER_NativeAdUtil.loadDialogNativeAd(native_banner_ad_container, this, shimmer_view_container, customAdId, new MailER_NativeAdUtil.OnAdLoadListener() {
                @Override
                public void onAdLoaded() {
                    if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
                    if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.VISIBLE);
                    if (shimmer_view_container != null) {
                        shimmer_view_container.stopShimmer();
                        shimmer_view_container.setVisibility(View.GONE);
                    }
                }

                @Override
                public void onAdFailed() {
                    boolean showShimmer = MailER_PreferenceClass.isDialogShimmerOnFail(MailER_PosterEditActivity.this);
                    if (showShimmer) {
                        if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
                        if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.VISIBLE);
                        if (shimmer_view_container != null) {
                            shimmer_view_container.startShimmer();
                            shimmer_view_container.setVisibility(View.VISIBLE);
                        }
                    } else {
                        if (ad_layout_container != null) ad_layout_container.setVisibility(View.GONE);
                        if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.GONE);
                        if (shimmer_view_container != null) {
                            shimmer_view_container.stopShimmer();
                            shimmer_view_container.setVisibility(View.GONE);
                        }
                    }
                }
            });
        } else {
            if (ad_layout_container != null) ad_layout_container.setVisibility(View.GONE);
            if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.GONE);
            if (shimmer_view_container != null) shimmer_view_container.setVisibility(View.GONE);
        }

        TextView btn_yes = dialog.findViewById(R.id.btn_yes);
        btn_yes.setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackGenericEvent(this, "editor_discard_changes", null);
            dialog.dismiss();
            discardDraft();
            finish();
        });

        TextView btn_save_draft = dialog.findViewById(R.id.btn_save_draft);
        btn_save_draft.setVisibility(hasUnsavedChanges && editorReady ? View.VISIBLE : View.GONE);
        btn_save_draft.setOnClickListener(v -> {
            btn_save_draft.setEnabled(false);
            btn_yes.setEnabled(false);
            dialog.setCancelable(false);
            draftHandler.removeCallbacks(draftRunnable);
            writeDraft(ok -> {
                if (isFinishing() || isDestroyed()) return;
                if (!ok) {
                    btn_save_draft.setEnabled(true);
                    btn_yes.setEnabled(true);
                    dialog.setCancelable(true);
                    Toast.makeText(this, R.string.draft_not_saved, Toast.LENGTH_LONG).show();
                    return;
                }
                com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackGenericEvent(this, "editor_draft_saved", null);
                skipDraft = true;
                final android.content.Context context = getApplicationContext();
                final String base = baseDraftUid;
                baseDraftUid = "";
                MailER_DesignStore.IO.execute(() -> removeDraft(context, base));
                Toast.makeText(this, R.string.draft_saved, Toast.LENGTH_LONG).show();
                dialog.dismiss();
                finish();
            });
        });

        TextView btn_no = dialog.findViewById(R.id.btn_no);
        btn_no.setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackGenericEvent(this, "editor_discard_cancelled", null);
            dialog.dismiss();
        });

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
    }

    @Override
    public void onSnapFilter(String str) {
        hideStickerControl();
        addSticker(str, "sticker");
    }

    private void addSticker(String str, String type) {
//        new createUndoRedoAsync(true, false, "nothing", "sticker").execute();
        Bitmap bitmap;
        if (type.equals("sticker")) {
            bitmap = MailER_BitmapUtils.getBitmapFromAsset(this, str);
            str = MailER_BitmapUtils.saveBitmapObject1(MailER_PosterEditActivity.this, "temp", bitmap);
            bitmap.recycle();
        }
        MailER_StickerInfo stickerInfo = new MailER_StickerInfo();

        main_rel.post(() -> {
            stickerInfo.setPOS_X((float) ((this.main_rel.getWidth() / 2) - MailER_SizeUtils.dpToPx(this, 70)));
            stickerInfo.setPOS_Y((float) ((this.main_rel.getHeight() / 2) - MailER_SizeUtils.dpToPx(this, 70)));
        });

        stickerInfo.setWIDTH(MailER_SizeUtils.dpToPx(this, 140));
        stickerInfo.setHEIGHT(MailER_SizeUtils.dpToPx(this, 140));

        stickerInfo.setROTATION(0.0f);
        stickerInfo.setRES_ID("");
        stickerInfo.setBITMAP(null);
        stickerInfo.setCOLORTYPE("colored");
        stickerInfo.setTYPE("STICKER");
        stickerInfo.setSTC_OPACITY(100);
        stickerInfo.setSTC_COLOR(0);
        stickerInfo.setSTKR_PATH(str);
        stickerInfo.setSTC_HUE(1);
        stickerInfo.setFIELD_TWO("0,0");
        MailER_ResizableStickerView riv = new MailER_ResizableStickerView(this);
        addNewResizableStickerView(riv, stickerInfo, true);
    }

    /**
     * Text/sticker state of the editor, read on the MAIN thread. The undo/redo AsyncTasks used to walk
     * txt_stkr_rel from a background thread; an item deleted or moved meanwhile made getChildAt(i) return
     * null or another view type, which crashed with NullPointerException / ClassCastException.
     * Each entry is a MailER_TextInfo, a MailER_StickerInfo, or null (other view), at its child index.
     */
    private List<Object> snapshotEditorChildren() {
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            return snapshotEditorChildrenOnMain();
        }
        final java.util.concurrent.atomic.AtomicReference<List<Object>> out =
                new java.util.concurrent.atomic.AtomicReference<>(new ArrayList<>());
        final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
        runOnUiThread(() -> {
            try {
                out.set(snapshotEditorChildrenOnMain());
            } finally {
                latch.countDown();
            }
        });
        try {
            latch.await(3, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        return out.get();
    }

    private List<Object> snapshotEditorChildrenOnMain() {
        List<Object> list = new ArrayList<>();
        if (txt_stkr_rel == null) return list;
        for (int i = 0; i < txt_stkr_rel.getChildCount(); i++) {
            View child = txt_stkr_rel.getChildAt(i);
            if (child instanceof MailER_AutofitTextRel) {
                list.add(((MailER_AutofitTextRel) child).getTextInfo());
            } else if (child instanceof MailER_ResizableStickerView) {
                list.add(((MailER_ResizableStickerView) child).getComponentInfo());
            } else {
                list.add(null);
            }
        }
        return list;
    }

    private void saveUndoData(long templateId, MailER_DatabaseHandler dh) {
        List<Object> children = snapshotEditorChildren();
        for (int i = 0; i < children.size(); i++) {
            Object info = children.get(i);
            if (info instanceof MailER_TextInfo) {
                MailER_TextInfo textInfo = (MailER_TextInfo) info;
                textInfo.setTEMPLATE_ID((int) templateId);
                textInfo.setORDER(i);
                textInfo.setTYPE("TEXT");
                dh.insertUndoTextRow(textInfo);
            } else if (info instanceof MailER_StickerInfo) {
                MailER_StickerInfo ci = (MailER_StickerInfo) info;
                ci.setTEMPLATE_ID((int) templateId);
                ci.setTYPE("STICKER");
                ci.setORDER(i);
                dh.insertUndoComponentInfoRow(ci);
            }
        }
    }

    private void saveUndoData(int templateId) {
        List<Object> children = snapshotEditorChildren();
        temp_txtShapeList.clear();
        for (int i = 0; i < children.size(); i++) {
            Object info = children.get(i);
            if (info instanceof MailER_TextInfo) {
                MailER_TextInfo textInfo = (MailER_TextInfo) info;
                textInfo.setTEMPLATE_ID(templateId);
                textInfo.setORDER(i);
                textInfo.setTYPE("TEXT");
                temp_txtShapeList.put(textInfo.getORDER(), textInfo);
            } else if (info instanceof MailER_StickerInfo) {
                MailER_StickerInfo ci = (MailER_StickerInfo) info;
                ci.setTEMPLATE_ID(templateId);
                ci.setTYPE("STICKER");
                ci.setORDER(i);
                temp_txtShapeList.put(ci.getORDER(), ci);
            }
        }
    }

    private void saveRedoData(long templateId, MailER_DatabaseHandler dh) {
        List<Object> children = snapshotEditorChildren();
        for (int i = 0; i < children.size(); i++) {
            Object info = children.get(i);
            if (info instanceof MailER_TextInfo) {
                MailER_TextInfo textInfo = (MailER_TextInfo) info;
                textInfo.setTEMPLATE_ID((int) templateId);
                textInfo.setORDER(i);
                textInfo.setTYPE("TEXT");
                dh.insertRedoTextRow(textInfo);
            } else if (info instanceof MailER_StickerInfo) {
                MailER_StickerInfo ci = (MailER_StickerInfo) info;
                ci.setTEMPLATE_ID((int) templateId);
                ci.setTYPE("STICKER");
                ci.setORDER(i);
                dh.insertRedoComponentInfoRow(ci);
            }
        }
    }

    public void saveUndoSticker(long templateId, int i, MailER_DatabaseHandler dh) {
        MailER_StickerInfo ci = ((MailER_ResizableStickerView) txt_stkr_rel.getChildAt(i)).getComponentInfo();
        ci.setTEMPLATE_ID((int) templateId);
        ci.setTYPE("STICKER");
        ci.setORDER(i);
        dh.insertUndoComponentInfoRow(ci);
    }

    public void saveUndoSticker(int templateId, int i) {
        MailER_StickerInfo ci = ((MailER_ResizableStickerView) txt_stkr_rel.getChildAt(i)).getComponentInfo();
        ci.setTEMPLATE_ID(templateId);
        ci.setTYPE("STICKER");
        ci.setORDER(i);
        temp_txtShapeList.put(ci.getORDER(), ci);
    }

    public void saveRedoSticker(long templateId, int i, MailER_DatabaseHandler dh) {
        MailER_StickerInfo ci = ((MailER_ResizableStickerView) txt_stkr_rel.getChildAt(i)).getComponentInfo();
        ci.setTEMPLATE_ID((int) templateId);
        ci.setTYPE("STICKER");
        ci.setORDER(i);
        dh.insertRedoComponentInfoRow(ci);
    }

    private void saveDialog() {
        View currentFocus = getCurrentFocus();
        if (currentFocus != null) {
            currentFocus.clearFocus();
            android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(currentFocus.getWindowToken(), 0);
            }
        }

        if (activeEditorDialog != null && activeEditorDialog.isShowing()) return;
        @SuppressLint("ResourceType")
        Dialog dialog = new Dialog(this, 16974126);
        activeEditorDialog = dialog;
        dialog.setOnDismissListener(d -> { if (activeEditorDialog == d) activeEditorDialog = null; });
        dialog.requestWindowFeature(1);
        dialog.setCancelable(false);
        dialog.setContentView(R.layout.spawner_save_dialog);
        TextView btn_ok = dialog.findViewById(R.id.btn_ok);
        btn_ok.setOnClickListener(v -> dialog.dismiss());

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setGravity(android.view.Gravity.CENTER);
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
        com.festival.flyer.postermaker.utils.MailER_ConfettiView.show(this);

        RelativeLayout ad_layout_container = dialog.findViewById(R.id.ad_layout_container);
        RelativeLayout native_banner_ad_container = dialog.findViewById(R.id.native_banner_ad_containers);
        ShimmerFrameLayout shimmer_view_container = dialog.findViewById(R.id.shimmer_view_container);

        if (prefManager == null) {
            prefManager = new MailER_PreferenceClass(this);
        }

        boolean isNativeEnabled = prefManager.getBoolean("editor_exit_dialog_native_enabled", prefManager.getAdsStatus("ExitDialog_NativeAD") == 1);
        String customAdId = prefManager.getAdsId("editor_exit_dialog_native_id");

        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                if (rc.getValue("editor_exit_dialog_native_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    isNativeEnabled = rc.getBoolean("editor_exit_dialog_native_enabled");
                }
                if (rc.getValue("editor_exit_dialog_native_id").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                    String remoteId = rc.getString("editor_exit_dialog_native_id");
                    if (!remoteId.trim().isEmpty()) customAdId = remoteId.trim();
                }
            }
        } catch (Exception ignored) {}

        if (isNativeEnabled && MailER_NetworkUtils.isNetworkAvailable(this)) {
            if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
            if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.VISIBLE);
            if (shimmer_view_container != null) {
                shimmer_view_container.setVisibility(View.VISIBLE);
                shimmer_view_container.startShimmer();
            }
            MailER_NativeAdUtil.loadDialogNativeAd(native_banner_ad_container, this, shimmer_view_container, customAdId, new MailER_NativeAdUtil.OnAdLoadListener() {
                @Override
                public void onAdLoaded() {
                    if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
                    if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.VISIBLE);
                    if (shimmer_view_container != null) {
                        shimmer_view_container.stopShimmer();
                        shimmer_view_container.setVisibility(View.GONE);
                    }
                }

                @Override
                public void onAdFailed() {
                    boolean showShimmer = MailER_PreferenceClass.isDialogShimmerOnFail(MailER_PosterEditActivity.this);
                    if (showShimmer) {
                        if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
                        if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.VISIBLE);
                        if (shimmer_view_container != null) {
                            shimmer_view_container.startShimmer();
                            shimmer_view_container.setVisibility(View.VISIBLE);
                        }
                    } else {
                        if (ad_layout_container != null) ad_layout_container.setVisibility(View.GONE);
                        if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.GONE);
                        if (shimmer_view_container != null) {
                            shimmer_view_container.stopShimmer();
                            shimmer_view_container.setVisibility(View.GONE);
                        }
                    }
                }
            });
        } else {
            if (ad_layout_container != null) ad_layout_container.setVisibility(View.GONE);
            if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(android.view.View.GONE);
            if (shimmer_view_container != null) shimmer_view_container.setVisibility(android.view.View.GONE);
        }
    }

    public int colorParse(String color_string) {
        int color;
        try {
            color = Color.parseColor(color_string);
        } catch (Throwable e) {
            color = Color.BLACK;
        }
        return color;
    }

    private void startIntent() {
//        Constant.imgPath = savePath;
//        Constant.bitmap = BitmapFactory.decodeFile(savePath);
        MailER_AnalyticsManager.getInstance().trackPosterEditCompleted(this, template_id, !premiumPoster);
        MailER_AnalyticsManager.getInstance().trackPosterDownloaded(this, template_id, true);

        Intent intent = new Intent(this, MailER_ShareActivity.class);
        intent.putExtra("imagePath", savePath);
        intent.putExtra("imagePathWithWaterMark", savePathWithWaterMark);
        intent.putExtra("premiumPoster", premiumPoster);
        intent.putExtra("template_id", template_id);
        startActivity(intent);
    }

    private void startLoader() {
//        progressDialog = new ProgressDialog(this);
//        progressDialog.setCancelable(false);
//        progressDialog.setMessage("Loading...");
//        progressDialog.show();
    }

    private void DismissLoader() {
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }

    private com.festival.flyer.postermaker.adManager.MailER_EditorRewardTimerManager editorRewardTimerManager;

    private void startEditAdTimer() {
        if (editorRewardTimerManager == null) {
            editorRewardTimerManager = new com.festival.flyer.postermaker.adManager.MailER_EditorRewardTimerManager(this);
        }
        editorRewardTimerManager.startTimer();
    }

    private void stopEditAdTimer() {
        if (editorRewardTimerManager != null) {
            editorRewardTimerManager.stopTimer();
        }
    }

    @Override
    public void onResume() {
        if (listFragment == null) {
            this.listFragment = new MailER_ListFragment();
            showFragment(this.listFragment);
        }

        super.onResume();
        if (editorRewardTimerManager == null) {
            editorRewardTimerManager = new com.festival.flyer.postermaker.adManager.MailER_EditorRewardTimerManager(this);
        }
        editorRewardTimerManager.resumeTimer();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (editorRewardTimerManager != null) {
            editorRewardTimerManager.pauseTimer();
        }
        autoSaveDraft();
        // Keep the used free time with every stored version, so closing and reopening gives no extra free editing
        if (editorRewardTimerManager != null) {
            final android.content.Context context = getApplicationContext();
            final String design = designUid, draft = draftUid, base = baseDraftUid;
            final long usedMs = editorRewardTimerManager.getUsedMs(), access = accessAt;
            MailER_DesignStore.IO.execute(() -> {
                MailER_DesignStore.updateAccess(context, MailER_DesignStore.TYPE_SAVED, design, usedMs, access);
                MailER_DesignStore.updateAccess(context, MailER_DesignStore.TYPE_DRAFT, draft, usedMs, access);
                MailER_DesignStore.updateAccess(context, MailER_DesignStore.TYPE_DRAFT, base, usedMs, access);
            });
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (isFinishing()) {
            resetActionCount = 0;
            undoRedoActionCount = 0;
            final android.content.Context context = getApplicationContext();
            MailER_DesignStore.IO.execute(() -> {
                for (MailER_TemplateInfo row : new ArrayList<>(filesToDelete)) MailER_DesignStore.deleteFiles(context, row);
            });
        }
        draftHandler.removeCallbacks(draftRunnable);
        if (editorRewardTimerManager != null) {
            editorRewardTimerManager.destroy();
        }
        if (buttonAnimHelper != null) {
            buttonAnimHelper.destroy();
        }
    }

    public void setOverlayImg(String effect_name) {
        try {
            this.effect_name = effect_name;
            Drawable drawable = Drawable.createFromResourceStream(getResources(), new TypedValue(), getAssets().open(effect_name), null);
            trans_img.setImageDrawable(drawable);
            markDesignChanged();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void setOverlayOpacity(int progress) {
        trans_img.setImageAlpha(progress);
    }

    @SuppressLint("StaticFieldLeak")
    private class LoadUserPosterAsync extends AsyncTask<String, String, String> {

        Bitmap bg_bitmap;
        Drawable drawable = null;
        int overlay_opacity = 0;
        final MailER_TemplateInfo row;
        ArrayList<MailER_TextInfo> textInfoList = new ArrayList<>();
        ArrayList<MailER_StickerInfo> stickerInfoList = new ArrayList<>();

        public LoadUserPosterAsync(MailER_TemplateInfo row) {
            this.row = row;
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
        }

        @Override
        protected String doInBackground(String... strings) {
            MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(getApplicationContext());
            if (row == null) return null;
            try {
                textInfoList = dh.getTextInfoList(row.getTEMPLATE_ID());
                stickerInfoList = dh.getComponentInfoList(row.getTEMPLATE_ID(), "STICKER");

                String overlay_Name = row.getOVERLAY_NAME() == null ? "" : row.getOVERLAY_NAME();
                overlay_opacity = row.getOVERLAY_OPACITY();
                path = row.getTEMP_PATH();
                loadedFolder = path == null ? "" : path;
                effect_name = overlay_Name;

                // Positions are pixels of the canvas the design was saved on, so use exactly that canvas again
                String[] concat = row.getRATIO().split(":");
                mainWidth = Integer.parseInt(concat[0]);
                mainHeight = Integer.parseInt(concat[1]);

                bg_path = row.getFRAME_NAME();
                Bitmap decoded = BitmapFactory.decodeFile(bg_path);
                if (decoded != null && (decoded.getWidth() != mainWidth || decoded.getHeight() != mainHeight)) {
                    decoded = Bitmap.createScaledBitmap(decoded, mainWidth, mainHeight, true);
                }
                bg_bitmap = decoded;

                if (!overlay_Name.equals("")) {
                    drawable = Drawable.createFromResourceStream(getResources(), new TypedValue(), getAssets().open(overlay_Name), null);
                }
            } catch (Exception | OutOfMemoryError e) {
                Log.e("LoadDesign", "Design not loaded: " + e.getMessage());
            }

            MailER_PosterEditActivity.this.txtShapeList = new HashMap<>();
            for (MailER_StickerInfo ci : stickerInfoList) {
                MailER_PosterEditActivity.this.txtShapeList.put(ci.getORDER(), ci);
            }
            for (MailER_TextInfo ti : textInfoList) {
                MailER_PosterEditActivity.this.txtShapeList.put(ti.getORDER(), ti);
            }
            return null;
        }

        @Override
        protected void onPostExecute(String s) {
            super.onPostExecute(s);
            if (isFinishing() || isDestroyed()) return;
            if (bg_bitmap == null) {
                if (mMaterialDialog != null && mMaterialDialog.isShowing())
                    mMaterialDialog.dismiss();
                Toast.makeText(MailER_PosterEditActivity.this, R.string.design_not_opened, Toast.LENGTH_LONG).show();
                skipDraft = true;
                finish();
                return;
            }
            try {

                center_rel.setAspectRatio((float) bg_bitmap.getWidth() / bg_bitmap.getHeight());
                main_rel.getLayoutParams().width = bg_bitmap.getWidth();
                main_rel.getLayoutParams().height = bg_bitmap.getHeight();

                main_rel.postInvalidate();
                main_rel.requestLayout();
                background_img.setImageBitmap(bg_bitmap);
                MailER_PosterEditActivity.this.bg_bitmap = bg_bitmap;
                trans_img.setImageDrawable(drawable);
                effectController.effect_alpha_seekbar.setProgress(overlay_opacity);
                setOverlayOpacity(overlay_opacity);

                int[] los1 = new int[2];
                MailER_PosterEditActivity.this.lay_scroll.getLocationOnScreen(los1);
                MailER_PosterEditActivity.this.parentY = (float) los1[1];

                runAfterMainRelLayout(this::addElements);
            } catch (Exception e) {
                Log.e("LoadDesign", "Design not shown: " + e.getMessage());
            }
        }

        private void addElements() {
            try {
                List<Integer> sortedKeys = new ArrayList<>(MailER_PosterEditActivity.this.txtShapeList.keySet());
                Collections.sort(sortedKeys);
                int len = sortedKeys.size();
                for (int i = 0; i < len; i++) {
                    Object obj = MailER_PosterEditActivity.this.txtShapeList.get(sortedKeys.get(i));
                    if (obj instanceof MailER_StickerInfo) {
                        MailER_ResizableStickerView riv;
                        riv = new MailER_ResizableStickerView(MailER_PosterEditActivity.this);
                        txt_stkr_rel.addView(riv);
                        riv.optimizeScreen(MailER_PosterEditActivity.this.screenWidth, MailER_PosterEditActivity.this.screenHeight);
                        riv.setMainLayoutWH(mainWidth, mainHeight);
                        riv.setComponentInfo((MailER_StickerInfo) obj, false);
                        riv.setId(View.generateViewId());
                        riv.optimize(MailER_PosterEditActivity.this.wr, MailER_PosterEditActivity.this.hr);
                        riv.setOnTouchCallbackListener(MailER_PosterEditActivity.this);
                        riv.setBorderVisibility(false);
                    } else if (obj instanceof MailER_TextInfo) {
                        MailER_AutofitTextRel rl = new MailER_AutofitTextRel(MailER_PosterEditActivity.this);
                        txt_stkr_rel.addView(rl);
                        rl.setTextInfo((MailER_TextInfo) obj, false);
                        rl.setId(View.generateViewId());
                        rl.setMainLayoutWH(mainWidth, mainHeight);
                        rl.optimize(MailER_PosterEditActivity.this.wr, MailER_PosterEditActivity.this.hr);
                        rl.setOnTouchCallbackListener(MailER_PosterEditActivity.this);
                        rl.setBorderVisibility(false);
                    }
                }
                new createUndoRedoAsync(false, false, "nothing", "both").execute();
                if (mMaterialDialog != null && mMaterialDialog.isShowing())
                    mMaterialDialog.dismiss();

                rl_watermark.setVisibility(View.VISIBLE); // visible

                main_rel.startAnimation(AnimationUtils.loadAnimation(MailER_PosterEditActivity.this, R.anim.spawner_bounce));
                onEditorReady();
            } catch (Exception e) {
                // An incomplete canvas must never be stored over the saved design
                Log.e("LoadDesign", "Design not shown completely: " + e.getMessage());
                Toast.makeText(MailER_PosterEditActivity.this, R.string.design_not_opened, Toast.LENGTH_LONG).show();
                skipDraft = true;
                finish();
            }
        }
    }

    @SuppressLint("StaticFieldLeak")
    private class setPosterAsync extends AsyncTask<String, String, String> {
        Bitmap bitmap;
        boolean loadUserFrame;
        Uri bg_image;

        public setPosterAsync(boolean loadUserFrame, Uri bg_image) {
            this.loadUserFrame = loadUserFrame;
            this.bg_image = bg_image;
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
        }

        @Override
        protected String doInBackground(String... strings) {
            if (loadUserFrame) {
                bg_path = bg_image.getPath();
                BitmapFactory.Options bmOptions = new BitmapFactory.Options();
                bitmap = BitmapFactory.decodeFile(bg_path, bmOptions);

//                bitmap = Bitmap.createScaledBitmap(bitmap, screenWidth, screenHeight, true);
//                bitmap = BitmapFactory.decodeFile(bg_path);
//                bitmap = BitmapUtils.getCompressedBitmap(PosterEditActivity.this, bg_image, screenWidth, screenHeight);
                bitmap = MailER_BitmapUtils.bitmapRatio("", bitmap, screenWidth, screenHeight);
            } else {

                bg_path = MailER_FileUtils.getFile(MailER_PosterEditActivity.this, posterCos.get(0).getBack_image());
                bitmap = BitmapFactory.decodeFile(MailER_FileUtils.getFile(MailER_PosterEditActivity.this, posterCos.get(0).getBack_image()));
                bitmap = MailER_BitmapUtils.bitmapRatio("", bitmap, screenWidth, screenHeight);
            }

///storage/emulated/0/DCIM/BM Infotech/Festival Adbanao/.poster_data/.temp/.framedata/5b77b6e63f71a_18-08-2018__1534572262.jpg+
///storage/emulated/0/DCIM/BM Infotech/Festival Adbanao/.poster_data/.temp/.framedata/5b77baae8aa9f_18-08-2018__1534573230.jpg
            return null;
        }

        @Override
        protected void onPostExecute(String s) {
            super.onPostExecute(s);
            if(bitmap!=null) {
                center_rel.setAspectRatio((float) bitmap.getWidth() / bitmap.getHeight());
                main_rel.getLayoutParams().width = bitmap.getWidth();
                main_rel.getLayoutParams().height = bitmap.getHeight();

                main_rel.postInvalidate();
                main_rel.requestLayout();
                background_img.setImageBitmap(bitmap);
                MailER_PosterEditActivity.this.bg_bitmap = bitmap;

                int[] los1 = new int[2];
                MailER_PosterEditActivity.this.lay_scroll.getLocationOnScreen(los1);
                MailER_PosterEditActivity.this.parentY = (float) los1[1];

                mainWidth = bitmap.getWidth();
                mainHeight = bitmap.getHeight();

                rl_watermark.setVisibility(View.VISIBLE); // visible

                if (!loadUserFrame) {
                    // Sticker positions/sizes are percentages of main_rel's size. main_rel was just resized above
                    // (requestLayout), but the new size only exists after the next layout pass. Starting right away
                    // sometimes scaled the stickers to the OLD size, so images (e.g. the big title artwork) landed
                    // in the wrong place on some opens. Wait for the layout pass first (with a safety timeout).
                    runAfterMainRelLayout(() -> new SetPosterDataAsync().execute());
                } else {
                    onEditorReady();
                    new createUndoRedoAsync(false, false, "nothing", "both").execute();
                    if (mMaterialDialog != null && mMaterialDialog.isShowing())
                        mMaterialDialog.dismiss();
                }
            } else {
                if (mMaterialDialog != null && mMaterialDialog.isShowing())
                    mMaterialDialog.dismiss();
                Toast.makeText(MailER_PosterEditActivity.this, "Failed to load image. If this is a remote background, it needs to be downloaded first.", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    /** Runs {@code action} once, after main_rel's pending layout has been applied (or after 600 ms at most). */
    private void runAfterMainRelLayout(Runnable action) {
        final boolean[] done = {false};
        final Runnable once = () -> {
            if (done[0] || isFinishing() || isDestroyed()) return;
            done[0] = true;
            action.run();
        };
        final android.view.ViewTreeObserver vto = main_rel.getViewTreeObserver();
        vto.addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                if (main_rel.isLayoutRequested()) return; // still waiting for the new size
                main_rel.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                once.run();
            }
        });
        main_rel.postDelayed(once, 600);
    }

    @SuppressLint("StaticFieldLeak")
    private class SetPosterDataAsync extends AsyncTask<String, String, String> {

        ArrayList<MailER_StickerInfo> stickerInfoList = new ArrayList<>();

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
        }

        @Override
        protected String doInBackground(String... strings) {
            for (int i = 0; i < sticker_info.size(); i++) {
                if (!sticker_info.get(i).getSt_image().equals("")) {
                    Bitmap icon = null;
                    try {

                        icon = StringToBitMap(sticker_info.get(i).getSt_image());

//                        icon = Glide.with(PosterEditActivity.this)
//                                .load(FileUtils.getFile(PosterEditActivity.this, sticker_info.get(i).getSt_image()))
//                                .asBitmap()
//                                .into(screenWidth, screenHeight)
//                                .get();

                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    int w = MailER_SizeUtils.getNewWidth(main_rel, Float.parseFloat(sticker_info.get(i).getSt_x_pos()), Float.parseFloat(sticker_info.get(i).getSt_width()));
                    int h = MailER_SizeUtils.getNewHeight(main_rel, Float.parseFloat(sticker_info.get(i).getSt_y_pos()), Float.parseFloat(sticker_info.get(i).getSt_height()));

                    if (w < 10) {
                        w = 20;
                    } else if (w > 10 && w <= 20) {
                        w = 35;
                    }
                    if (h < 10) {
                        h = 20;
                    } else if (h > 10 && h <= 20) {
                        h = 35;
                    }

                    stickerInfoList.add(new MailER_StickerInfo(Integer.parseInt(posterCos.get(0).getPost_id()),
                            MailER_SizeUtils.getXPosition(main_rel, Float.parseFloat(sticker_info.get(i).getSt_x_pos())),
                            MailER_SizeUtils.getYPosition(main_rel, Float.parseFloat(sticker_info.get(i).getSt_y_pos())),
                            w,
                            h,
                            0.0f, 0.0f, "", "STICKER",
                            Integer.parseInt(sticker_info.get(i).getSt_order()), 0, 100, 0, 0, 0,
                            0, MailER_FileUtils.getFile(MailER_PosterEditActivity.this, sticker_info.get(i).getSt_image()), "colored", 1, 0, "", "",
                            "", null, icon));
                }
            }

            MailER_PosterEditActivity.this.txtShapeList = new HashMap<>();
            for (MailER_StickerInfo ci : stickerInfoList) {
                MailER_PosterEditActivity.this.txtShapeList.put(ci.getORDER(), ci);
            }

            return null;
        }

        @Override
        protected void onPostExecute(String s) {
            super.onPostExecute(s);

            List<Integer> sortedKeys = new ArrayList<>(MailER_PosterEditActivity.this.txtShapeList.keySet());
            Collections.sort(sortedKeys);
            int len = sortedKeys.size();
            for (int i = 0; i < len; i++) {
                Object obj = MailER_PosterEditActivity.this.txtShapeList.get(sortedKeys.get(i));
                if (obj instanceof MailER_StickerInfo) {
                    MailER_ResizableStickerView riv;
                    riv = new MailER_ResizableStickerView(MailER_PosterEditActivity.this);
                    txt_stkr_rel.addView(riv);
                    riv.optimizeScreen(MailER_PosterEditActivity.this.screenWidth, MailER_PosterEditActivity.this.screenHeight);
                    riv.setMainLayoutWH((float) MailER_PosterEditActivity.this.main_rel.getWidth(), (float) MailER_PosterEditActivity.this.main_rel.getHeight());
                    riv.setComponentInfo((MailER_StickerInfo) obj, false);
                    riv.setId(View.generateViewId());
                    riv.optimize(MailER_PosterEditActivity.this.wr, MailER_PosterEditActivity.this.hr);
                    riv.setOnTouchCallbackListener(MailER_PosterEditActivity.this);
                    riv.setBorderVisibility(false);
                }
            }

            new setTextData().execute();
        }
    }

    public Bitmap StringToBitMap(String image) {
        try {
            byte[] encodeByte = Base64.decode(image, Base64.DEFAULT);

            InputStream inputStream = new ByteArrayInputStream(encodeByte);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            return bitmap;
        } catch (Exception e) {
            e.getMessage();
            return null;
        }
    }

    @SuppressLint("StaticFieldLeak")
    private class setTextData extends AsyncTask<String, String, String> {

        ArrayList<MailER_TextInfo> textInfoList = new ArrayList<>();

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
        }

        @Override
        protected String doInBackground(String... strings) {
            for (int i = 0; i < text_info.size(); i++) {

                textInfoList.add(new MailER_TextInfo(Integer.parseInt(posterCos.get(0).getPost_id()),
                        text_info.get(i).getText(),
                        text_info.get(i).getFont_family(),
                        colorParse(text_info.get(i).getTxt_color()),
                        100, -16777216, 0, "0", -16777216, 0,
                        MailER_SizeUtils.getXPosition(main_rel, Float.parseFloat(text_info.get(i).getTxt_x_pos())),
                        MailER_SizeUtils.getYPosition(main_rel, Float.parseFloat(text_info.get(i).getTxt_y_pos())),
                        MailER_SizeUtils.getNewWidth(main_rel, Float.parseFloat(text_info.get(i).getTxt_x_pos()), Float.parseFloat(text_info.get(i).getTxt_width())),
                        MailER_SizeUtils.getNewHeightText(main_rel, Float.parseFloat(text_info.get(i).getTxt_y_pos()), Float.parseFloat(text_info.get(i).getTxt_height())),
                        Float.parseFloat(text_info.get(i).getTxt_rotation()),
                        "TEXT",
                        Integer.parseInt(text_info.get(i).getTxt_order()),
                        0, 0, 0, 0, 0, "", "", ""));
            }
            MailER_PosterEditActivity.this.txtShapeList = new HashMap<>();
            for (MailER_TextInfo ti : textInfoList) {
                MailER_PosterEditActivity.this.txtShapeList.put(ti.getORDER(), ti);
            }
            return null;
        }

        @Override
        protected void onPostExecute(String s) {
            super.onPostExecute(s);

            List<Integer> sortedKeys = new ArrayList<>(MailER_PosterEditActivity.this.txtShapeList.keySet());
            Collections.sort(sortedKeys);
            int len = sortedKeys.size();
            for (int i = 0; i < len; i++) {
                Object obj = MailER_PosterEditActivity.this.txtShapeList.get(sortedKeys.get(i));
                if (obj instanceof MailER_TextInfo) {
                    MailER_AutofitTextRel rl = new MailER_AutofitTextRel(MailER_PosterEditActivity.this);
                    txt_stkr_rel.addView(rl);
                    rl.setTextInfo((MailER_TextInfo) obj, false);
                    rl.setId(View.generateViewId());
                    rl.setMainLayoutWH((float) MailER_PosterEditActivity.this.main_rel.getWidth(), (float) MailER_PosterEditActivity.this.main_rel.getHeight());
                    rl.optimize(MailER_PosterEditActivity.this.wr, MailER_PosterEditActivity.this.hr);
                    rl.setOnTouchCallbackListener(MailER_PosterEditActivity.this);
                    rl.setBorderVisibility(false);
                }
            }

            onEditorReady();
            new createUndoRedoAsync(false, false, "nothing", "both").execute();
            if (mMaterialDialog != null && mMaterialDialog.isShowing())
                mMaterialDialog.dismiss();

            rl_watermark.setVisibility(View.VISIBLE); // visible

            main_rel.startAnimation(AnimationUtils.loadAnimation(MailER_PosterEditActivity.this, R.anim.spawner_bounce));
        }
    }

    @SuppressLint("StaticFieldLeak")
    private class saveTemplateAsync extends AsyncTask<String, String, String> {

        Bitmap capturedPosterBitmap = null;
        Bitmap capturedThumbBitmap = null;
        boolean isWatermarkGone = false;
        boolean save;
        MailER_DesignStore.Snapshot design = null;
        MailER_TemplateInfo storedRow = null;

        public saveTemplateAsync(boolean save) {
            this.save = save;
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            if (buttonAnimHelper != null) {
                buttonAnimHelper.startDownloadArrowAnim();
            }
            isWatermarkGone = (rl_watermark == null || rl_watermark.getVisibility() == View.GONE);
            try {
                // Pre-capture view bitmaps safely on Main UI thread before launching background thread
                capturedPosterBitmap = MailER_BitmapUtils.viewToBitmap(MailER_PosterEditActivity.this, isWatermarkGone ? main_rel : center_rel);
                capturedThumbBitmap = MailER_BitmapUtils.viewToBitmap(MailER_PosterEditActivity.this, center_rel);
                if (editorReady) design = captureDesign(capturedThumbBitmap);
            } catch (Exception | OutOfMemoryError e) {
                android.util.Log.e("saveTemplateAsync", "Error capturing view bitmaps: " + e.getMessage());
            }

            mMaterialDialog = MailER_MaterialDialogUtils.getInstance().createAnimationDialog(MailER_PosterEditActivity.this);
            Objects.requireNonNull(mMaterialDialog.getWindow()).setBackgroundDrawableResource(android.R.color.transparent);
            mMaterialDialog.setCancelable(false);
            mMaterialDialog.show();
        }

        @Override
        protected String doInBackground(String... strings) {
            try {
                // 1. Save full poster image to disk & MediaStore so it ALWAYS appears in My Creations & Gallery
                // Re-save whenever the rendered poster differs from the last saved one. Previously the first
                // saved file was reused forever, so a download/share after further edits sent the OLD image.
                Bitmap current = (capturedPosterBitmap != null) ? capturedPosterBitmap : capturedThumbBitmap;
                boolean unchanged = savePath != null && current != null && lastSavedPosterBitmap != null
                        && !lastSavedPosterBitmap.isRecycled() && current.sameAs(lastSavedPosterBitmap);
                if (!unchanged && current != null) {
                    savePath = MailER_BitmapUtils.saveBitmap(MailER_PosterEditActivity.this, current);
                    premiumPoster = isWatermarkGone;
                    lastSavedPosterBitmap = current;
                }

                // 2. Store the editable design. The previous version is replaced only after the new one is complete.
                if (design != null) {
                    if (designUid.isEmpty()) designUid = MailER_DesignStore.newUid();
                    if (savePath != null) {
                        String image = new File(savePath).getName();
                        if (!exportedImages.contains(image)) exportedImages.add(image);
                    }
                    List<MailER_TemplateInfo> replaced = new ArrayList<>();
                    storedRow = MailER_DesignStore.save(getApplicationContext(), design, MailER_DesignStore.TYPE_SAVED, designMeta(false), replaced);
                    releaseFiles(getApplicationContext(), replaced);
                }

                return savePath;
            } catch (Exception | OutOfMemoryError e) {
                android.util.Log.e("saveTemplateAsync", "Fatal error in doInBackground: " + e.getMessage());
                return savePath;
            }
        }

        @Override
        protected void onPostExecute(String path) {
            super.onPostExecute(path);
            try {
                if (mMaterialDialog != null && mMaterialDialog.isShowing()) mMaterialDialog.dismiss();
            } catch (Exception ignored) {
            }

            if (storedRow != null) {
                template_id = storedRow.getTEMPLATE_ID();
                onDesignStored();
            }
            // The user left the editor while saving (e.g. Exit in the time-over popup): no dialog, no Share screen.
            if (isFinishing() || isDestroyed()) return;

            if (save) {
                if (path != null && !path.isEmpty()) {
                    if (storedRow == null) {
                        // The image is safe, the editable design is not: the changes still count as unsaved
                        Toast.makeText(MailER_PosterEditActivity.this, R.string.design_not_saved, Toast.LENGTH_LONG).show();
                    }
                    if (buttonAnimHelper != null) {
                        buttonAnimHelper.showSaveSuccessAnim(true);
                    }
                    startIntent();
                } else {
                    if (buttonAnimHelper != null) {
                        buttonAnimHelper.stopDownloadArrowAnim();
                    }
                    Toast.makeText(MailER_PosterEditActivity.this, "Something went wrong saving the poster!", Toast.LENGTH_SHORT).show();
                }
                return;
            }
            if (storedRow == null) {
                if (buttonAnimHelper != null) {
                    buttonAnimHelper.stopDownloadArrowAnim();
                }
                Toast.makeText(MailER_PosterEditActivity.this, R.string.design_not_saved, Toast.LENGTH_LONG).show();
                return;
            }
            if (buttonAnimHelper != null) {
                buttonAnimHelper.showSaveSuccessAnim(false);
            }
            saveDialog();
        }
    }

    @SuppressLint("StaticFieldLeak")
    private class createUndoRedoAsync extends AsyncTask<String, String, String> {

        boolean increment, notify;
        String operation, child_type;
        ArrayList<MailER_TextInfo> textInfoList = new ArrayList<>();
        ArrayList<MailER_StickerInfo> stickerInfoList = new ArrayList<>();

        public createUndoRedoAsync(boolean increment, boolean notify, String operation, String child_type) {
            this.increment = increment;
            this.notify = notify;
            this.operation = operation;
            this.child_type = child_type;
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
        }

        @Override
        protected String doInBackground(String... strings) {
            MailER_DatabaseHandler dh;
            MailER_TemplateInfo ti = new MailER_TemplateInfo();
            ti.setTHUMB_URI("");
            ti.setFRAME_NAME(bg_path);
            ti.setTYPE("USER");
            ti.setTEMP_PATH(path);
            ti.setOVERLAY_NAME(effect_name);
            ti.setOVERLAY_OPACITY(effectController.effect_alpha_seekbar.getProgress());
            ti.setOPERATION(operation);
            ti.setCHILD_TYPE(child_type);
            ti.setCHILD_POSITION(child_position);
            ti.setOLD_X((int) old_x);
            ti.setOLD_Y((int) old_y);

            if (template_type.equals("USER")) {
                ti.setRATIO(mainWidth + ":" + mainHeight);
            } else {
                ti.setRATIO(main_rel.getWidth() + ":" + main_rel.getHeight());
            }

            dh = MailER_DatabaseHandler.getDbHandler(MailER_PosterEditActivity.this);

            if (!notify) {
                int id = (int) dh.insertUndoTemplateRow(ti);
                MailER_PosterEditActivity.this.saveUndoData(id, dh);
                saveUndoData(id + 1);
            } else {
                dh.insertUndoTemplateRow(ti);
                List<Integer> sortedKeys = new ArrayList<>(MailER_PosterEditActivity.this.temp_txtShapeList.keySet());
                Collections.sort(sortedKeys);
                int len = sortedKeys.size();
                for (int i = 0; i < len; i++) {
                    Object obj = MailER_PosterEditActivity.this.temp_txtShapeList.get(sortedKeys.get(i));
                    if (obj instanceof MailER_StickerInfo) {
                        dh.insertUndoComponentInfoRow((MailER_StickerInfo) obj);
                    } else if (obj instanceof MailER_TextInfo) {
                        dh.insertUndoTextRow((MailER_TextInfo) obj);
                    }
                }
            }
            if (increment) {
                dh.deleteRedoTemplateInfo();
                undo_progress += 1;
                redo_progress = 0;
            }

            return null;
        }

        @Override
        protected void onPostExecute(String path) {
            super.onPostExecute(path);
            if (undo_progress > 0) {
                btn_undo.setImageResource(R.drawable.spawner_ic_n_left_rotate);
            }
            if (redo_progress == 0) {
                btn_redo.setImageResource(R.drawable.spawner_ic_n_right_rotate);
            }
            refreshEditorButtonAnimState();
            if (notify) {
                notifyRedoData = true;
                MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(getApplicationContext());
                int pos = dh.getUndoLstTemplateId();
                saveUndoData(pos + 1);
            }

            if (failedNotifyRedoData) {
                MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(getApplicationContext());
                int pos = dh.getUndoLstTemplateId();
                saveUndoData(pos + 1);
                notifyRedoData = false;
            }
        }
    }

    @SuppressLint("StaticFieldLeak")
    private class saveRedoAsync extends AsyncTask<String, String, String> {

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            mMaterialDialog = MailER_MaterialDialogUtils.getInstance().createAnimationDialog(MailER_PosterEditActivity.this);
            Objects.requireNonNull(mMaterialDialog.getWindow()).setBackgroundDrawableResource(android.R.color.transparent);
            mMaterialDialog.setCancelable(false);
            mMaterialDialog.show();
        }

        @Override
        protected String doInBackground(String... strings) {
            MailER_DatabaseHandler dh;
            MailER_TemplateInfo ti = new MailER_TemplateInfo();

            ti.setTHUMB_URI("");
            ti.setFRAME_NAME(bg_path);
            ti.setTYPE("USER");
            ti.setTEMP_PATH(path);
            ti.setOVERLAY_NAME(effect_name);
            ti.setOVERLAY_OPACITY(effectController.effect_alpha_seekbar.getProgress());

            if (template_type.equals("USER")) {
                ti.setRATIO(mainWidth + ":" + mainHeight);
            } else {
                ti.setRATIO(main_rel.getWidth() + ":" + main_rel.getHeight());
            }

            dh = MailER_DatabaseHandler.getDbHandler(MailER_PosterEditActivity.this);

            int pos = dh.getUndoLstTemplateId();
            ti.setOPERATION(dh.getUndoOperation(pos));
            child_position = dh.getUndoChildPosition(pos);
            ti.setCHILD_POSITION(child_position);

            Point xyPos = dh.getUndoXYPosition(pos);

            ti.setOLD_X(xyPos.x);
            ti.setOLD_Y(xyPos.y);

            if (child_position != -1) {
                View view = txt_stkr_rel.getChildAt(child_position);
                if (view != null) {
                    old_x = view.getX();
                    old_y = view.getY();
                }
            }

            MailER_PosterEditActivity.this.saveRedoData(dh.insertRedoTemplateRow(ti), dh);
            return null;
        }

        @Override
        protected void onPostExecute(String path) {
            super.onPostExecute(path);
            new loadUndoTaskAsync().execute();
        }
    }

    @SuppressLint("StaticFieldLeak")
    private class saveUndoAsync extends AsyncTask<String, String, String> {

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            mMaterialDialog = MailER_MaterialDialogUtils.getInstance().createAnimationDialog(MailER_PosterEditActivity.this);
            Objects.requireNonNull(mMaterialDialog.getWindow()).setBackgroundDrawableResource(android.R.color.transparent);
            mMaterialDialog.setCancelable(false);
            mMaterialDialog.show();
        }

        @Override
        protected String doInBackground(String... strings) {

            MailER_DatabaseHandler dh;
            MailER_TemplateInfo ti = new MailER_TemplateInfo();
            ti.setTHUMB_URI("");
            ti.setFRAME_NAME(bg_path);
            ti.setTYPE("USER");
            ti.setTEMP_PATH(path);
            ti.setOVERLAY_NAME(effect_name);
            ti.setOVERLAY_OPACITY(effectController.effect_alpha_seekbar.getProgress());

            if (template_type.equals("USER")) {
                ti.setRATIO(mainWidth + ":" + mainHeight);
            } else {
                ti.setRATIO(main_rel.getWidth() + ":" + main_rel.getHeight());
            }

            dh = MailER_DatabaseHandler.getDbHandler(MailER_PosterEditActivity.this);

            int pos = dh.getRedoLstTemplateId();
            ti.setOPERATION(dh.getRedoOperation(pos));
            child_position = dh.getRedoChildPosition(pos);
            ti.setCHILD_POSITION(child_position);

            Point xyPos = dh.getRedoXYPosition(pos);

            ti.setOLD_X(xyPos.x);
            ti.setOLD_Y(xyPos.y);

            String child_type = dh.getRedoChildType(pos);
            if (child_type != null) {
                if (child_type.equals("text") || child_type.equals("sticker")) {
                    if (child_position != -1) {
                        old_x = xyPos.x;
                        old_y = xyPos.y;
                    }
                }
            } else {
                if (child_position != -1) {
                    View view = txt_stkr_rel.getChildAt(child_position);
                    if (view != null) {
                        old_x = view.getX();
                        old_y = view.getY();
                    }
                }
            }


            MailER_PosterEditActivity.this.saveUndoData(dh.insertUndoTemplateRow(ti), dh);

            return null;
        }

        @Override
        protected void onPostExecute(String path) {
            super.onPostExecute(path);
            new loadRedoTaskAsync().execute();
        }
    }

    @SuppressLint("StaticFieldLeak")
    private class loadUndoTaskAsync extends AsyncTask<String, String, String> {

        Bitmap bg_bitmap;
        Drawable drawable = null;
        int overlay_opacity = 0;
        String operation;
        List<MailER_TemplateInfo> templateList = new ArrayList<>();
        ArrayList<MailER_TextInfo> textInfoList = new ArrayList<>();
        ArrayList<MailER_StickerInfo> stickerInfoList = new ArrayList<>();

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
        }

        @Override
        protected String doInBackground(String... strings) {
            MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(getApplicationContext());
            int pos = dh.getUndoLstTemplateId();
            operation = dh.getUndoOperation(pos);

            textInfoList = dh.getUndoTextInfoList(pos);
            stickerInfoList = dh.getUndoComponentInfoList(pos, "STICKER");
            dh.deleteUndoTemplateInfo(pos);

            undo_progress -= 1;
            redo_progress += 1;
            MailER_PosterEditActivity.this.txtShapeList = new HashMap<>();
            for (MailER_StickerInfo ci : stickerInfoList) {
                MailER_PosterEditActivity.this.txtShapeList.put(ci.getORDER(), ci);
            }
            for (MailER_TextInfo ti : textInfoList) {
                MailER_PosterEditActivity.this.txtShapeList.put(ti.getORDER(), ti);
            }

            return null;
        }

        @Override
        protected void onPostExecute(String s) {
            super.onPostExecute(s);
            if (mMaterialDialog != null && mMaterialDialog.isShowing())
                mMaterialDialog.dismiss();
            if (undo_progress == 0) {
                btn_undo.setImageResource(R.drawable.spawner_ic_n_left_rotate);
            }
            if (redo_progress > 0) {
                btn_redo.setImageResource(R.drawable.spawner_ic_n_right_rotate);
            }
            txt_stkr_rel.removeAllViews();

            ViewAnimator.animate(main_rel)
                    .flash()
                    .duration(500)
                    .alpha(0.0f, 1)
                    .start();

            List<Integer> sortedKeys = new ArrayList<>(MailER_PosterEditActivity.this.txtShapeList.keySet());
            Collections.sort(sortedKeys);

            int len = sortedKeys.size();
            for (int i = 0; i < len; i++) {
                Object obj = MailER_PosterEditActivity.this.txtShapeList.get(sortedKeys.get(i));
                if (obj instanceof MailER_StickerInfo) {
                    MailER_ResizableStickerView riv;
                    riv = new MailER_ResizableStickerView(MailER_PosterEditActivity.this);
                    txt_stkr_rel.addView(riv);
                    riv.optimizeScreen(MailER_PosterEditActivity.this.screenWidth, MailER_PosterEditActivity.this.screenHeight);
                    riv.setMainLayoutWH(mainWidth, mainHeight);
                    riv.setComponentInfo((MailER_StickerInfo) obj, false);
                    riv.setId(View.generateViewId());
                    riv.optimize(MailER_PosterEditActivity.this.wr, MailER_PosterEditActivity.this.hr);
                    riv.setOnTouchCallbackListener(MailER_PosterEditActivity.this);
                    riv.setBorderVisibility(false);
                } else if (obj instanceof MailER_TextInfo) {
                    MailER_AutofitTextRel rl = new MailER_AutofitTextRel(MailER_PosterEditActivity.this);
                    txt_stkr_rel.addView(rl);
                    rl.setTextInfo((MailER_TextInfo) obj, false);
                    rl.setId(View.generateViewId());
                    rl.setMainLayoutWH(mainWidth, mainHeight);
                    rl.optimize(MailER_PosterEditActivity.this.wr, MailER_PosterEditActivity.this.hr);
                    rl.setOnTouchCallbackListener(MailER_PosterEditActivity.this);
                    rl.setBorderVisibility(false);
                }
            }

            MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(getApplicationContext());
            int t_pos = dh.getUndoLstTemplateId();
            saveUndoData(t_pos + 1);

            if (operation != null && operation.equals("move")) {
                View view = txt_stkr_rel.getChildAt(child_position);
                if (view != null) {
                    new_x = view.getX();
                    new_y = view.getY();

                    view.setX(old_x);
                    view.setY(old_y);

                    ViewAnimator.animate(view)
                            .translationX(new_x)
                            .translationY(new_y)
                            .duration(500)
                            .start();
                }
            }
            new Handler().postDelayed(() -> {
                btn_undo.setVisibility(View.VISIBLE);
                btn_redo.setVisibility(View.VISIBLE);
                progress_undo_redo.setVisibility(View.GONE);
                markDesignChanged(); // undo / redo finished
                refreshEditorButtonAnimState();
            }, 500);
        }
    }

    @SuppressLint("StaticFieldLeak")
    private class loadRedoTaskAsync extends AsyncTask<String, String, String> {

        Bitmap bg_bitmap;
        Drawable drawable = null;
        int overlay_opacity = 0;
        ArrayList<MailER_TextInfo> textInfoList = new ArrayList<>();
        ArrayList<MailER_StickerInfo> stickerInfoList = new ArrayList<>();
        String operation;

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
        }

        @Override
        protected String doInBackground(String... strings) {
            MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(getApplicationContext());
            int pos = dh.getRedoLstTemplateId();
            operation = dh.getRedoOperation(pos);
            MailER_TemplateInfo templateInfo = dh.getRedoTemplateDes(pos);
            textInfoList = dh.getRedoTextInfoList(pos);
            stickerInfoList = dh.getRedoComponentInfoList(pos, "STICKER");
            dh.deleteRedoTemplateInfo(pos);

            undo_progress += 1;
            redo_progress -= 1;
            MailER_PosterEditActivity.this.txtShapeList = new HashMap<>();
            for (MailER_StickerInfo ci : stickerInfoList) {
                MailER_PosterEditActivity.this.txtShapeList.put(ci.getORDER(), ci);
            }
            for (MailER_TextInfo ti : textInfoList) {
                MailER_PosterEditActivity.this.txtShapeList.put(ti.getORDER(), ti);
            }
            return null;
        }

        @Override
        protected void onPostExecute(String s) {
            super.onPostExecute(s);
            if (mMaterialDialog != null && mMaterialDialog.isShowing())
                mMaterialDialog.dismiss();
            if (undo_progress > 0) {
                btn_undo.setImageResource(R.drawable.spawner_ic_n_left_rotate);
            }
            if (redo_progress == 0) {
                btn_redo.setImageResource(R.drawable.spawner_ic_n_right_rotate);
            }
            refreshEditorButtonAnimState();
            txt_stkr_rel.removeAllViews();

            ViewAnimator.animate(main_rel)
                    .flash()
                    .duration(500)
                    .alpha(0.0f, 1)
                    .start();

            List<Integer> sortedKeys = new ArrayList<>(MailER_PosterEditActivity.this.txtShapeList.keySet());
            Collections.sort(sortedKeys);
            int len = sortedKeys.size();
            for (int i = 0; i < len; i++) {
                Object obj = MailER_PosterEditActivity.this.txtShapeList.get(sortedKeys.get(i));
                if (obj instanceof MailER_StickerInfo) {
                    MailER_ResizableStickerView riv;
                    riv = new MailER_ResizableStickerView(MailER_PosterEditActivity.this);
                    txt_stkr_rel.addView(riv);
                    riv.optimizeScreen(MailER_PosterEditActivity.this.screenWidth, MailER_PosterEditActivity.this.screenHeight);
                    riv.setMainLayoutWH(mainWidth, mainHeight);
                    riv.setComponentInfo((MailER_StickerInfo) obj, false);
                    riv.setId(View.generateViewId());
                    riv.optimize(MailER_PosterEditActivity.this.wr, MailER_PosterEditActivity.this.hr);
                    riv.setOnTouchCallbackListener(MailER_PosterEditActivity.this);
                    riv.setBorderVisibility(false);
                } else if (obj instanceof MailER_TextInfo) {
                    MailER_AutofitTextRel rl = new MailER_AutofitTextRel(MailER_PosterEditActivity.this);
                    txt_stkr_rel.addView(rl);
                    rl.setTextInfo((MailER_TextInfo) obj, false);
                    rl.setId(View.generateViewId());
                    rl.setMainLayoutWH(mainWidth, mainHeight);
                    rl.optimize(MailER_PosterEditActivity.this.wr, MailER_PosterEditActivity.this.hr);
                    rl.setOnTouchCallbackListener(MailER_PosterEditActivity.this);
                    rl.setBorderVisibility(false);
                }
            }

            MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(getApplicationContext());
            int pos = dh.getUndoLstTemplateId();
            saveUndoData(pos + 1);

            if (operation != null && operation.equals("move")) {
                View view = txt_stkr_rel.getChildAt(child_position);
                if (view != null) {
                    new_x = view.getX();
                    new_y = view.getY();

                    view.setX(old_x);
                    view.setY(old_y);

                    ViewAnimator.animate(view)
                            .translationX(new_x)
                            .translationY(new_y)
                            .duration(500)
                            .start();
                }
            }


            new Handler().postDelayed(() -> {
                btn_undo.setVisibility(View.VISIBLE);
                btn_redo.setVisibility(View.VISIBLE);
                progress_undo_redo.setVisibility(View.GONE);
                markDesignChanged(); // undo / redo finished
                refreshEditorButtonAnimState();
            }, 500);

        }
    }

    @SuppressLint("StaticFieldLeak")
    private class saveTempUndoRedoTaskAsync extends AsyncTask<String, String, String> {
        String child_type, operation;
        int position;

        public saveTempUndoRedoTaskAsync(String child_type, String operation, int position) {
            this.child_type = child_type;
            this.operation = operation;
            this.position = position;
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
        }

        @Override
        protected String doInBackground(String... strings) {
            MailER_DatabaseHandler dh = MailER_DatabaseHandler.getDbHandler(getApplicationContext());

            MailER_TemplateInfo ti = new MailER_TemplateInfo();
            ti.setTHUMB_URI("");
            ti.setFRAME_NAME(bg_path);
            ti.setTYPE("USER");
            ti.setTEMP_PATH(path);
            ti.setOVERLAY_NAME(effect_name);
            ti.setOVERLAY_OPACITY(effectController.effect_alpha_seekbar.getProgress());
            ti.setOPERATION(operation);
            ti.setCHILD_TYPE(child_type);
            ti.setCHILD_POSITION(position);
            ti.setOLD_X((int) old_x);
            ti.setOLD_Y((int) old_y);

            if (template_type.equals("USER")) {
                ti.setRATIO(mainWidth + ":" + mainHeight);
            } else {
                ti.setRATIO(main_rel.getWidth() + ":" + main_rel.getHeight());
            }

            int id = (int) dh.insertUndoTemplateRow(ti);
            List<Integer> sortedKeys = new ArrayList<>(MailER_PosterEditActivity.this.temp_txtShapeList.keySet());
            Collections.sort(sortedKeys);
            int len = sortedKeys.size();
            for (int i = 0; i < len; i++) {
                Object obj = MailER_PosterEditActivity.this.temp_txtShapeList.get(sortedKeys.get(i));
                if (obj instanceof MailER_StickerInfo) {
                    ((MailER_StickerInfo) obj).setTEMPLATE_ID(id);
                    dh.insertUndoComponentInfoRow((MailER_StickerInfo) obj);
                } else if (obj instanceof MailER_TextInfo) {
                    ((MailER_TextInfo) obj).setTEMPLATE_ID(id);
                    dh.insertUndoTextRow((MailER_TextInfo) obj);
                }
            }

            saveUndoData(id + 1);

            undo_progress += 1;
            dh.deleteRedoTemplateInfo();
            redo_progress = 0;

            return null;
        }

        @Override
        protected void onPostExecute(String s) {
            super.onPostExecute(s);

            if (undo_progress > 0) {
                btn_undo.setImageResource(R.drawable.spawner_ic_n_left_rotate);
            }
            if (redo_progress == 0) {
                btn_redo.setImageResource(R.drawable.spawner_ic_n_right_rotate);
            }
            refreshEditorButtonAnimState();
        }
    }

}
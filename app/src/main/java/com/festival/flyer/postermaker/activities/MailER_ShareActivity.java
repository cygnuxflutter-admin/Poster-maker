package com.festival.flyer.postermaker.activities;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.print.PrintHelper;

import android.net.Uri;
import com.afollestad.materialdialogs.MaterialDialog;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.festival.flyer.postermaker.BuildConfig;
import com.festival.flyer.postermaker.MyApplication;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.adManager.MailER_LoadAds;
import com.festival.flyer.postermaker.adManager.MailER_RewardVideoManager;
import com.festival.flyer.postermaker.utils.MailER_Constant;
import com.festival.flyer.postermaker.utils.MailER_FileUtils;
import com.festival.flyer.postermaker.utils.MailER_MaterialDialogUtils;
import com.festival.flyer.postermaker.utils.MailER_NetworkUtils;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import java.io.File;
import java.util.Objects;

public class MailER_ShareActivity extends AppCompatActivity implements View.OnClickListener {

    private String imagePath;
    //    private String imagePathWithWaterMark="";
    private RelativeLayout rl_ad;
    private LinearLayout ic_print_ll;
    private ImageView preview_image, ic_back, iv_whatsapp, iv_facebook, ic_twitter, iv_instagram, iv_more;
    private com.afollestad.materialdialogs.MaterialDialog progressDialog;
    private MailER_PreferenceClass preferenceClass;
    private boolean premiumPoster = false;
    Boolean rateSubmit = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.spawner_activity_share);

        View statusBarSpacer = findViewById(R.id.status_bar_spacer);
        ViewCompat.setOnApplyWindowInsetsListener(statusBarSpacer, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.getLayoutParams().height = systemBars.top;
            v.requestLayout();
            return insets;
        });

        View activity_share = findViewById(R.id.activity_share);
        ViewCompat.setOnApplyWindowInsetsListener(activity_share, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), systemBars.bottom);
            return insets;
        });


        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                com.festival.flyer.postermaker.MyApplication.showBackPressInterstitialAd(MailER_ShareActivity.this, () -> finish());
            }
        });
        findByID();
        setImage();

        ic_back.setOnClickListener(v -> {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsManager.getInstance().trackScreenBack(this, "share_screen", "previous");
            getOnBackPressedDispatcher().onBackPressed();
        });

        ic_print_ll.setOnClickListener(this);
        iv_whatsapp.setOnClickListener(this);
        iv_facebook.setOnClickListener(this);
        ic_twitter.setOnClickListener(this);
        iv_instagram.setOnClickListener(this);
        iv_more.setOnClickListener(this);

        ShimmerFrameLayout shimmer_view_container = findViewById(R.id.shimmer_view_container);
        boolean isBannerEnabled = preferenceClass.getBoolean("share_banner_ad_enabled", true);
        String customAdId = preferenceClass.getAdsId("share_banner_ad_id");
        if (isBannerEnabled && MailER_NetworkUtils.isNetworkAvailable(this)) {
            rl_ad.setVisibility(View.VISIBLE);
            MailER_LoadAds.loadAdmobBannerAd(this, rl_ad, shimmer_view_container, customAdId);
        } else {
            rl_ad.setVisibility(View.GONE);
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(View.GONE);
            }
        }


//        rateSubmit = preferenceClass.getRateSubmited("rateSubmitted");
//        MyApplication.getInstance().appReview(MailER_ShareActivity.this);

com.festival.flyer.postermaker.utils.MailER_RatingManager.showRateDialogIfEligible(this);
    }

    private void findByID() {
        rl_ad = findViewById(R.id.rl_ad);
        preview_image = findViewById(R.id.preview_image);
        ic_back = findViewById(R.id.ic_back);

        ic_print_ll = findViewById(R.id.ic_print_ll);
        iv_whatsapp = findViewById(R.id.iv_whatsapp);
        iv_facebook = findViewById(R.id.iv_facebook);
        iv_instagram = findViewById(R.id.iv_instagram);
        ic_twitter = findViewById(R.id.ic_twitter);
        iv_more = findViewById(R.id.iv_more);

        preferenceClass = new MailER_PreferenceClass(this);

        imagePath = getIntent().getStringExtra("imagePath");
        premiumPoster = getIntent().getBooleanExtra("premiumPoster", false);

    }

    private void setImage() {
        Bitmap bitmap = BitmapFactory.decodeFile(imagePath);
        preview_image.setImageBitmap(bitmap);
//        if (Constant.bitmap != null) {
//            preview_image.setImageBitmap(Constant.bitmap);
//        }
    }

    private void startLoader() {
        progressDialog = com.festival.flyer.postermaker.utils.MailER_MaterialDialogUtils.getInstance().createAnimationDialog(this);
        progressDialog.setCancelable(false);
        progressDialog.show();
    }

    private void DismissLoader() {
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }


    @Override
    public void onResume() {
        super.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
    }



    @Override
    public void onClick(View v) {
        int id = v.getId();

//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
//            if (checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") != PackageManager.PERMISSION_GRANTED
//                    || checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != PackageManager.PERMISSION_GRANTED) {
//                if (ActivityCompat.shouldShowRequestPermissionRationale(MailER_ShareActivity.this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
//                        || ActivityCompat.shouldShowRequestPermissionRationale(MailER_ShareActivity.this, Manifest.permission.READ_EXTERNAL_STORAGE)) {
//                    requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE"}, PERMISSION_GRANTED);
//                } else {
//                    MailER_MaterialDialogUtils.getInstance().PermissionDialog(this);
//                }
//                return;
//            }
//        }

        String posterName = (imagePath != null) ? new File(imagePath).getName() : "poster_export";

        if (id == R.id.ic_print_ll) {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logPosterShare(this, 0, posterName, "print", "share_screen");
            printImage();
        } else if (id == R.id.iv_whatsapp) {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logPosterShare(this, 0, posterName, "whatsapp", "share_screen");
            shareIntent("com.whatsapp", "WhatsApp app isn't found!", false);
        } else if (id == R.id.iv_facebook) {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logPosterShare(this, 0, posterName, "facebook", "share_screen");
            shareIntent("com.facebook.katana", "Facebook app isn't found!", false);
        } else if (id == R.id.iv_instagram) {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logPosterShare(this, 0, posterName, "instagram", "share_screen");
            shareIntent("com.instagram.android", "Instagram app isn't found!", false);
        } else if (id == R.id.ic_twitter) {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logPosterShare(this, 0, posterName, "twitter", "share_screen");
            shareIntent("com.twitter.android", "Twitter app isn't found!", false);
        } else if (id == R.id.iv_more) {
            com.festival.flyer.postermaker.utils.MailER_AnalyticsUtils.logPosterShare(this, 0, posterName, "system_chooser", "share_screen");
            shareIntent("", "", true);
        }
    }

    private void printImage() {
        com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();
        PrintHelper photoPrinter = new PrintHelper(this);
        photoPrinter.setScaleMode(PrintHelper.SCALE_MODE_FIT);
        Bitmap bitmap = BitmapFactory.decodeFile(imagePath);
        if (bitmap != null) {
            photoPrinter.printBitmap("poster_maker.jpg", bitmap);
        }
    }

    public void shareIntent(String package_name, String error_msg, boolean more) {
        com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();

        String shareBody = "I'm using amazing Poster maker App, I just created a new poster within 2 min and it's completely free. I recommend you to try this app. \n\n" +
                "https://play.google.com/store/apps/details?id=" + getApplicationContext().getPackageName();

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("image/*");
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareBody);
        shareIntent.putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(this, BuildConfig.APPLICATION_ID + ".provider", new File(imagePath)));

        if (more) {
            startActivity(Intent.createChooser(shareIntent, "Share Image using"));
            return;
        }

        try {
            shareIntent.setPackage(package_name);
            startActivity(shareIntent);
        } catch (Exception e2) {
            Toast.makeText(this, error_msg, Toast.LENGTH_LONG).show();
        }
    }




}
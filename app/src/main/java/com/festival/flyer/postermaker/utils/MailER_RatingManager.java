package com.festival.flyer.postermaker.utils;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.festival.flyer.postermaker.BuildConfig;
import com.festival.flyer.postermaker.R;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MailER_RatingManager {

    private static final String TAG = "RatingManager";
    public static final String KEY_RATE_SUBMITTED = "rateSubmitted";
    public static final String KEY_POSTER_DOWNLOAD_COUNT = "poster_download_count";
    public static final String KEY_HOME_LAUNCH_COUNT = "home_launch_count";

    private static int selectedStars = 5; // Default to 5 stars

    /**
     * Checks if user has launched/visited the Home screen 3-4 times.
     * Respects Remote Config: if rating_dialog_enabled is false, dialog will not show.
     */
    public static void checkAndShowHomeRatingDialog(@NonNull Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        if (!MailER_PreferenceClass.isRatingDialogEnabled(activity)) {
            Log.d(TAG, "Rating dialog disabled by Remote Config. Skipping Home dialog.");
            return;
        }

        MailER_PreferenceClass preferenceClass = new MailER_PreferenceClass(activity);
        if (!BuildConfig.DEBUG && preferenceClass.getRateSubmited(KEY_RATE_SUBMITTED)) {
            Log.d(TAG, "User has already rated the app. Skipping Home dialog.");
            return;
        }

        int launchCount = preferenceClass.getInt(KEY_HOME_LAUNCH_COUNT, 0) + 1;
        preferenceClass.setInt(KEY_HOME_LAUNCH_COUNT, launchCount);
        Log.d(TAG, "Home launch visit count: " + launchCount);

        // Trigger on 3rd or 4th session
        if (launchCount == 3 || launchCount == 4) {
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (!activity.isFinishing() && !activity.isDestroyed()) {
                    showSmartRatingDialog(activity, preferenceClass);
                }
            }, 1200); // 1.2s delay after home screen loads
        }
    }

    /**
     * Shows the Smart Rating Dialog on Share / Download Activity if user hasn't rated yet.
     * In DEBUG mode, always allows showing so developer can test freely.
     * Respects Remote Config: if rating_dialog_enabled is false, dialog will not show.
     */
    public static void showRateDialogIfEligible(@NonNull Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        if (!MailER_PreferenceClass.isRatingDialogEnabled(activity)) {
            Log.d(TAG, "Rating dialog disabled by Remote Config. Skipping Download dialog.");
            return;
        }

        MailER_PreferenceClass preferenceClass = new MailER_PreferenceClass(activity);
        if (!BuildConfig.DEBUG && preferenceClass.getRateSubmited(KEY_RATE_SUBMITTED)) {
            Log.d(TAG, "User has already rated the app. Skipping dialog.");
            return;
        }

        // Increment poster export / download counter
        int downloadCount = preferenceClass.getInt(KEY_POSTER_DOWNLOAD_COUNT, 0) + 1;
        preferenceClass.setInt(KEY_POSTER_DOWNLOAD_COUNT, downloadCount);
        Log.d(TAG, "Poster export count: " + downloadCount);

        // Show dialog on download screen
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!activity.isFinishing() && !activity.isDestroyed()) {
                showSmartRatingDialog(activity, preferenceClass);
            }
        }, 600);
    }

    /**
     * Shows the Interactive 5-Star Smart Rating Dialog.
     * - 4 or 5 Stars -> Navigates directly to Google Play Store!
     * - 1, 2, or 3 Stars -> Saves user feedback silently to Firebase Realtime Database!
     */
    public static void showSmartRatingDialog(@NonNull Activity activity, @NonNull MailER_PreferenceClass preferenceClass) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.spawner_dialog_rate_us);
        dialog.setCancelable(true);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.88f);
            dialog.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        }

        ImageView ivStar1 = dialog.findViewById(R.id.iv_star_1);
        ImageView ivStar2 = dialog.findViewById(R.id.iv_star_2);
        ImageView ivStar3 = dialog.findViewById(R.id.iv_star_3);
        ImageView ivStar4 = dialog.findViewById(R.id.iv_star_4);
        ImageView ivStar5 = dialog.findViewById(R.id.iv_star_5);

        TextView tvFeedbackLabel = dialog.findViewById(R.id.tv_star_feedback_label);
        LinearLayout layoutFeedbackContainer = dialog.findViewById(R.id.layout_feedback_container);
        EditText etFeedback = dialog.findViewById(R.id.et_feedback_input);
        TextView btnSubmit = dialog.findViewById(R.id.btn_rate_submit);
        TextView btnNotNow = dialog.findViewById(R.id.btn_rate_not_now);

        ImageView[] stars = new ImageView[]{ivStar1, ivStar2, ivStar3, ivStar4, ivStar5};

        // Initialize with 5 stars selected
        selectedStars = 5;
        updateStarUI(activity, stars, tvFeedbackLabel, layoutFeedbackContainer, btnSubmit, 5);

        for (int i = 0; i < stars.length; i++) {
            final int starIndex = i + 1;
            stars[i].setOnClickListener(v -> {
                selectedStars = starIndex;
                updateStarUI(activity, stars, tvFeedbackLabel, layoutFeedbackContainer, btnSubmit, starIndex);
            });
        }

        btnSubmit.setOnClickListener(v -> {
            dialog.dismiss();
            preferenceClass.setRateSubmited(KEY_RATE_SUBMITTED, true);

            if (selectedStars >= 4) {
                // 4 or 5 Stars -> Immediately navigate to Google Play Store
                openPlayStoreDirectly(activity);
            } else {
                // 1, 2, or 3 Stars -> keep the private feedback, AND still offer Google Play.
                // Sending only happy users to Play ("review gating") is against Google Play policy.
                String feedback = etFeedback != null ? etFeedback.getText().toString().trim() : "";
                saveFeedbackToFirebase(activity, selectedStars, feedback);
                openPlayStoreDirectly(activity);
            }
        });

        btnNotNow.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private static void updateStarUI(@NonNull Context context, ImageView[] stars, TextView tvLabel, View feedbackContainer, TextView btnSubmit, int count) {
        for (int i = 0; i < stars.length; i++) {
            if (i < count) {
                stars[i].setImageResource(R.drawable.spawner_ic_star_filled);
            } else {
                stars[i].setImageResource(R.drawable.spawner_ic_star_outline);
            }
        }

        if (count >= 4) {
            // 4 or 5 Stars -> Hide feedback container, show Google Play button
            if (feedbackContainer != null) {
                feedbackContainer.setVisibility(View.GONE);
            }
            btnSubmit.setText("Rate on Google Play ⭐");
            btnSubmit.setBackgroundResource(R.drawable.spawner_bg_btn_rate_primary);

            if (count == 4) {
                tvLabel.setText("Great Experience! ⭐⭐⭐⭐");
                tvLabel.setTextColor(Color.parseColor("#43A047")); // Green
            } else {
                tvLabel.setText("Loved It! 5 Stars! ⭐⭐⭐⭐⭐");
                tvLabel.setTextColor(Color.parseColor("#7B2FF7")); // Purple
            }
        } else {
            // 1, 2, or 3 Stars -> Show feedback input container, show Submit Feedback button
            if (feedbackContainer != null) {
                feedbackContainer.setVisibility(View.VISIBLE);
            }
            btnSubmit.setText("Submit & Rate on Google Play");
            btnSubmit.setBackgroundResource(R.drawable.spawner_bg_btn_rate_feedback);

            switch (count) {
                case 1:
                    tvLabel.setText("Needs Work 😞");
                    tvLabel.setTextColor(Color.parseColor("#E53935")); // Red
                    break;
                case 2:
                    tvLabel.setText("Could Be Better 😕");
                    tvLabel.setTextColor(Color.parseColor("#FB8C00")); // Orange
                    break;
                case 3:
                default:
                    tvLabel.setText("It's Okay 🙂");
                    tvLabel.setTextColor(Color.parseColor("#FBC02D")); // Amber/Yellow
                    break;
            }
        }
    }

    /**
     * Handles 1, 2, or 3 Star Ratings: Saves user feedback silently to Firebase Realtime Database.
     * Keeps negative reviews off Google Play Store and requires zero app switching!
     */
    private static void saveFeedbackToFirebase(@NonNull Activity activity, int stars, @NonNull String userComment) {
        try {
            FirebaseDatabase database = FirebaseDatabase.getInstance();
            DatabaseReference ref = database.getReference("user_feedbacks");
            String feedbackId = ref.push().getKey();

            Map<String, Object> data = new HashMap<>();
            data.put("stars", stars);
            data.put("feedback", (userComment == null || userComment.trim().isEmpty()) ? "No comment" : userComment.trim());
            data.put("device_model", Build.MANUFACTURER + " " + Build.MODEL);
            data.put("android_version", Build.VERSION.RELEASE);
            data.put("app_version", BuildConfig.VERSION_NAME);
            data.put("timestamp", System.currentTimeMillis());
            data.put("date_time", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));

            if (feedbackId != null) {
                ref.child(feedbackId).setValue(data).addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Feedback saved to Realtime Database successfully at: user_feedbacks/" + feedbackId);
                    } else {
                        Log.e(TAG, "Failed to save feedback to Realtime Database: " + (task.getException() != null ? task.getException().getMessage() : "unknown"));
                    }
                });
            }

            Toast.makeText(activity, "Thank you for your valuable feedback! 🙏", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(activity, "Thank you for your valuable feedback! 🙏", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Error saving feedback to Firebase: " + e.getMessage());
        }
    }

    /**
     * Directly navigates to Google Play Store page of the app.
     */
    public static void openPlayStoreDirectly(@NonNull Context context) {
        // Leaving for the Play Store: no App Open ad when the user comes back.
        com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();
        try {
            String packageName = context.getPackageName();
            Toast.makeText(context, "Opening Google Play Store...", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + packageName));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            try {
                String packageName = context.getPackageName();
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + packageName));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            } catch (Exception ignored) {}
        }
    }
}

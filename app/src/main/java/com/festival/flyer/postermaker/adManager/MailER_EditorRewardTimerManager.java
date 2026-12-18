package com.festival.flyer.postermaker.adManager;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;

import org.json.JSONObject;

/**
 * Manages the free editing reward timer on editor screens.
 * Fully configurable via Firebase Remote Config JSON ("reward_timer") or direct keys.
 * Supports configuring duration in Minutes (priority) or Seconds.
 */
public class MailER_EditorRewardTimerManager {
    private static final String TAG = "EditorRewardTimer";
    private static final int DEFAULT_SECONDS = 50;

    private final Activity activity;
    private final MailER_PreferenceClass prefManager;
    private Handler timerHandler;
    private Runnable timerRunnable;
    private Dialog editorRewardDialog;
    private boolean isTimerRunning = false;

    /** Use as the used time when a design must ask for the ad before any more editing. */
    public static final long USED_UP_MS = 365L * 24L * 60L * 60L * 1000L;

    public interface TimerListener {
        void onRewardEarned();

        void onExitChosen();
    }

    private TimerListener listener;
    // Editing time since the last rewarded ad. Stored with a saved design / draft.
    private long usedMs = 0L;
    private long runningSince = 0L;
    // A reopened design continues its own free time instead of getting a new full interval.
    private boolean continueUsedTime = false;

    public void setListener(TimerListener listener) {
        this.listener = listener;
    }

    /** For a design that was saved before: {@code usedMs} of its free editing time is already used. */
    public void continueFrom(long usedMs) {
        this.continueUsedTime = true;
        this.usedMs = Math.max(0L, usedMs);
    }

    public long getUsedMs() {
        long running = isTimerRunning ? android.os.SystemClock.elapsedRealtime() - runningSince : 0L;
        return Math.min(USED_UP_MS, usedMs + running);
    }

    public static class TimerConfig {
        public final boolean enabled;
        public final int seconds;
        public final String adId;

        public TimerConfig(boolean enabled, int seconds, String adId) {
            this.enabled = enabled;
            this.seconds = seconds;
            this.adId = adId;
        }
    }

    public MailER_EditorRewardTimerManager(Activity activity) {
        this.activity = activity;
        this.prefManager = new MailER_PreferenceClass(activity);
        this.timerHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Resolves the timer configuration using 3 layers:
     * 1. Firebase Remote Config Master JSON ("reward_timer" / "editor" -> "reward_timer")
     * 2. Firebase Remote Config direct keys (reward_timer_minutes, reward_timer_seconds, etc.)
     * 3. Local SharedPreferences fallback values
     *
     * Priority Logic:
     * - If minutes > 0, it takes precedence (seconds = minutes * 60)
     * - Otherwise fallback to seconds (default: 50s)
     * - If enabled is false or calculated seconds <= 0, timer is completely disabled.
     */
    public static TimerConfig getTimerConfig(Context context) {
        boolean enabled = true;
        int minutes = 0;
        int seconds = DEFAULT_SECONDS;
        String adId = "";

        MailER_PreferenceClass pref = (context != null) ? new MailER_PreferenceClass(context) : null;

        try {
            FirebaseRemoteConfig rc = FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                // Layer 1: Check Master JSON
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, context);
                if (masterJson != null && !masterJson.trim().isEmpty()) {
                    JSONObject root = new JSONObject(masterJson);
                    JSONObject rewardObj = null;

                    if (root.has("reward_timer")) {
                        rewardObj = root.optJSONObject("reward_timer");
                    } else if (root.has("editor")) {
                        JSONObject edObj = root.optJSONObject("editor");
                        if (edObj != null && edObj.has("reward_timer")) {
                            rewardObj = edObj.optJSONObject("reward_timer");
                        }
                    }

                    if (rewardObj != null) {
                        enabled = rewardObj.optBoolean("enabled", true);
                        if (rewardObj.has("minutes")) {
                            minutes = rewardObj.optInt("minutes", 0);
                        } else if (rewardObj.has("timer_minutes")) {
                            minutes = rewardObj.optInt("timer_minutes", 0);
                        }

                        if (rewardObj.has("seconds")) {
                            seconds = rewardObj.optInt("seconds", DEFAULT_SECONDS);
                        } else if (rewardObj.has("timer_seconds")) {
                            seconds = rewardObj.optInt("timer_seconds", DEFAULT_SECONDS);
                        }

                        adId = rewardObj.optString("ad_id", "");
                    }
                }

                // Layer 2: Check Direct Keys from Remote Config if available
                if (rc.getKeysByPrefix("").contains("reward_timer_enabled")) {
                    enabled = rc.getBoolean("reward_timer_enabled");
                } else if (rc.getKeysByPrefix("").contains("editor_reward_timer_enabled")) {
                    enabled = rc.getBoolean("editor_reward_timer_enabled");
                }

                if (rc.getKeysByPrefix("").contains("reward_timer_minutes")) {
                    int directMin = (int) rc.getLong("reward_timer_minutes");
                    if (directMin > 0) minutes = directMin;
                } else if (rc.getKeysByPrefix("").contains("editor_reward_timer_minutes")) {
                    int directMin = (int) rc.getLong("editor_reward_timer_minutes");
                    if (directMin > 0) minutes = directMin;
                }

                if (rc.getKeysByPrefix("").contains("reward_timer_seconds")) {
                    int directSec = (int) rc.getLong("reward_timer_seconds");
                    if (directSec > 0) seconds = directSec;
                } else if (rc.getKeysByPrefix("").contains("editor_reward_timer_seconds")) {
                    int directSec = (int) rc.getLong("editor_reward_timer_seconds");
                    if (directSec > 0) seconds = directSec;
                }

                if (adId.isEmpty()) {
                    if (rc.getKeysByPrefix("").contains("reward_timer_ad_id")) {
                        adId = rc.getString("reward_timer_ad_id");
                    } else if (rc.getKeysByPrefix("").contains("editor_reward_ad_id")) {
                        adId = rc.getString("editor_reward_ad_id");
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Error resolving remote config for reward_timer: " + e.getMessage());
        }

        // Layer 3: Fallback to SharedPreferences if still default
        if (pref != null) {
            if (pref.contains("reward_timer_enabled")) {
                enabled = pref.getBoolean("reward_timer_enabled", enabled);
            } else if (pref.contains("editor_reward_timer_enabled")) {
                enabled = pref.getBoolean("editor_reward_timer_enabled", enabled);
            }

            if (minutes <= 0) {
                minutes = pref.getInt("reward_timer_minutes", pref.getInt("editor_reward_timer_minutes", 0));
            }

            if (seconds == DEFAULT_SECONDS) {
                seconds = pref.getInt("reward_timer_seconds", pref.getInt("editor_reward_timer_seconds", DEFAULT_SECONDS));
            }

            if (adId.isEmpty()) {
                adId = pref.getAdsId("reward_timer_ad_id");
                if (adId.isEmpty()) {
                    adId = pref.getAdsId("editor_reward_ad_id");
                }
            }
        }

        // Priority Logic:
        // 1. If disabled, finalSeconds = 0
        // 2. If minutes > 0, convert to seconds
        // 3. Fallback to seconds
        int finalSeconds;
        if (!enabled) {
            finalSeconds = 0;
        } else if (minutes > 0) {
            finalSeconds = minutes * 60;
        } else {
            finalSeconds = Math.max(0, seconds);
        }

        boolean finalEnabled = enabled && (finalSeconds > 0);
        return new TimerConfig(finalEnabled, finalSeconds, adId);
    }

    public void startTimer() {
        TimerConfig config = getTimerConfig(activity);
        if (!config.enabled || config.seconds <= 0) {
            Log.d(TAG, "Edit screen reward timer is DISABLED in Remote Config. Free editing allowed.");
            stopTimer();
            dismissDialog();
            return;
        }

        stopTimer();

        final int durationSeconds = config.seconds;
        // A short minimum so the prompt never opens before the screen itself is visible
        // Free time already used counts for new posters too, so leaving for Gallery/Crop and coming back
        // continues the countdown instead of starting the full time again. usedMs is 0 for a new session or after a reward.
        final long delayMs = Math.max(800L, durationSeconds * 1000L - usedMs);
        final String adUnitId = config.adId;

        timerRunnable = () -> {
            stopTimer();
            usedMs = Math.max(usedMs, durationSeconds * 1000L);
            if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
                Log.d(TAG, "⏰ Edit screen " + durationSeconds + "s timer elapsed! Prompting Rewarded Video Ad...");
                showRewardPromptDialog(adUnitId);
            }
        };

        isTimerRunning = true;
        runningSince = android.os.SystemClock.elapsedRealtime();
        Log.d(TAG, "⏱️ Edit screen reward timer started: " + (delayMs / 1000L) + " of " + durationSeconds + " seconds.");
        timerHandler.postDelayed(timerRunnable, delayMs);
    }

    public void stopTimer() {
        usedMs = getUsedMs();
        isTimerRunning = false;
        if (timerHandler != null && timerRunnable != null) {
            timerHandler.removeCallbacks(timerRunnable);
            timerRunnable = null;
        }
    }

    public void pauseTimer() {
        stopTimer();
    }

    public void resumeTimer() {
        if (editorRewardDialog == null || !editorRewardDialog.isShowing()) {
            startTimer();
        }
    }

    public void destroy() {
        stopTimer();
        dismissDialog();
    }

    public void dismissDialog() {
        if (editorRewardDialog != null && editorRewardDialog.isShowing()) {
            try {
                editorRewardDialog.dismiss();
            } catch (Exception ignored) {}
        }
        editorRewardDialog = null;
    }

    public void showRewardPromptDialog(final String customAdId) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        if (editorRewardDialog != null && editorRewardDialog.isShowing()) {
            return;
        }

        try {
            editorRewardDialog = new Dialog(activity, 16974126);
            editorRewardDialog.requestWindowFeature(1);
            editorRewardDialog.setContentView(R.layout.spawner_dialog_editor_timer_reward);
            editorRewardDialog.setCancelable(false);
            editorRewardDialog.setCanceledOnTouchOutside(false);

            if (editorRewardDialog.getWindow() != null) {
                int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.90);
                editorRewardDialog.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
                editorRewardDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            }

            TextView btnCancel = editorRewardDialog.findViewById(R.id.btn_dialog_cancel);
            TextView btnWatchAd = editorRewardDialog.findViewById(R.id.btn_dialog_watch);

            // Exit / Cancel button -> Close dialog and exit editor
            if (btnCancel != null) {
                btnCancel.setOnClickListener(v -> {
                    dismissDialog();
                    if (listener != null) listener.onExitChosen();
                    activity.finish();
                });
            }

            // Hardware Back Key -> Close dialog and exit editor
            editorRewardDialog.setOnKeyListener((dialogInterface, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP) {
                    dismissDialog();
                    if (listener != null) listener.onExitChosen();
                    activity.finish();
                    return true;
                }
                return false;
            });

            // Watch Video Ad Button
            if (btnWatchAd != null) {
                MailER_RewardVideoManager.preload(activity, customAdId);
                btnWatchAd.setOnClickListener(v -> {
                    btnWatchAd.setEnabled(false);
                    MailER_RewardVideoManager.showRewardVideoAd(activity, customAdId, new MailER_RewardVideoManager.OnRewardVideoResultListener() {
                        @Override
                        public void onRewardEarned() {
                            if (btnWatchAd != null) btnWatchAd.setEnabled(true);
                            dismissDialog();
                            Toast.makeText(activity, "Editing Unlocked!", Toast.LENGTH_SHORT).show();
                            stopTimer();
                            usedMs = 0L;
                            if (listener != null) listener.onRewardEarned();
                            // Restart timer so user can continue editing for the next interval
                            startTimer();
                        }

                        @Override
                        public void onRewardSkipped() {
                            if (btnWatchAd != null) btnWatchAd.setEnabled(true);
                            Toast.makeText(activity, "You must watch the full ad to continue editing!", Toast.LENGTH_LONG).show();
                            // Re-ensure dialog is shown if user skipped/closed early
                            if (editorRewardDialog != null && !editorRewardDialog.isShowing() && !activity.isFinishing() && !activity.isDestroyed()) {
                                try {
                                    editorRewardDialog.show();
                                } catch (Exception ignored) {}
                            }
                        }
                    });
                });
            }

            editorRewardDialog.show();
        } catch (Exception e) {
            Log.e(TAG, "Error displaying editor reward dialog: " + e.getMessage());
        }
    }
}

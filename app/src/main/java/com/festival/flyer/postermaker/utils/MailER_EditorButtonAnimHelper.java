package com.festival.flyer.postermaker.utils;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import com.festival.flyer.postermaker.R;

/**
 * Handles tactile touch-bounce, undo/redo/reset rotations, Remote-Config free/AD badge pops,
 * floating action pills, and download button idle/saving/success animations in the Editor.
 */
public class MailER_EditorButtonAnimHelper {

    private final View btnReset;
    private final View btnUndo;
    private final View btnRedo;
    private final View btnSaveTemplate;
    private final View btnSavePoster;
    private final ImageView ivDownloadIcon;

    private final TextView tvResetBadge;
    private final TextView tvUndoBadge;
    private final TextView tvRedoBadge;
    private final TextView tvSaveTemplateBadge;
    private final TextView tvSavePosterBadge;
    private final TextView tvFloatingPill;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ObjectAnimator downloadArrowAnimator;
    private boolean isDestroyed = false;
    private boolean wasUndoEnabled = false;
    private boolean wasRedoEnabled = false;
    private boolean wasResetActive = false;

    private final Runnable hidePillRunnable = new Runnable() {
        @Override
        public void run() {
            if (isDestroyed || tvFloatingPill == null) return;
            tvFloatingPill.animate()
                    .alpha(0f)
                    .translationY(-10f)
                    .setDuration(200)
                    .withEndAction(() -> {
                        if (tvFloatingPill != null) {
                            tvFloatingPill.setVisibility(View.GONE);
                        }
                    })
                    .start();
        }
    };

    private final Runnable saveIdlePulseRunnable = new Runnable() {
        @Override
        public void run() {
            if (isDestroyed) return;
            pulseDownloadButton();
            handler.postDelayed(this, 7000L);
        }
    };

    private final Runnable resetSaveSuccessRunnable = new Runnable() {
        @Override
        public void run() {
            if (isDestroyed) return;
            if (btnSavePoster != null) {
                btnSavePoster.setBackgroundResource(R.drawable.spawner_bg_rounded_purple);
            }
            if (ivDownloadIcon != null) {
                ivDownloadIcon.setImageResource(R.drawable.spawner_ic_download_white);
            }
        }
    };

    public MailER_EditorButtonAnimHelper(
            View btnReset,
            View btnUndo,
            View btnRedo,
            View btnSaveTemplate,
            View btnSavePoster,
            ImageView ivDownloadIcon,
            TextView tvResetBadge,
            TextView tvUndoBadge,
            TextView tvRedoBadge,
            TextView tvSaveTemplateBadge,
            TextView tvSavePosterBadge,
            TextView tvFloatingPill
    ) {
        this.btnReset = btnReset;
        this.btnUndo = btnUndo;
        this.btnRedo = btnRedo;
        this.btnSaveTemplate = btnSaveTemplate;
        this.btnSavePoster = btnSavePoster;
        this.ivDownloadIcon = ivDownloadIcon;
        this.tvResetBadge = tvResetBadge;
        this.tvUndoBadge = tvUndoBadge;
        this.tvRedoBadge = tvRedoBadge;
        this.tvSaveTemplateBadge = tvSaveTemplateBadge;
        this.tvSavePosterBadge = tvSavePosterBadge;
        this.tvFloatingPill = tvFloatingPill;

        attachMainBottomBounce(btnUndo);
        attachMainBottomBounce(btnRedo);
        attachMainBottomBounce(btnReset);
        attachMainBottomBounce(btnSaveTemplate);
        attachMainBottomBounce(btnSavePoster);
    }

    @SuppressLint("ClickableViewAccessibility")
    public void attachMainBottomBounce(View view) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    v.animate()
                            .scaleX(0.88f)
                            .scaleY(0.88f)
                            .setDuration(100)
                            .setInterpolator(new AccelerateDecelerateInterpolator())
                            .start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(160)
                            .setInterpolator(new OvershootInterpolator(2.0f))
                            .start();
                    break;
            }
            return false;
        });
    }

    public void animateUndoClick() {
        if (btnUndo == null || isDestroyed) return;
        btnUndo.animate().cancel();
        btnUndo.animate()
                .rotation(-45f)
                .scaleX(0.85f)
                .scaleY(0.85f)
                .setDuration(120)
                .withEndAction(() -> {
                    if (btnUndo != null && !isDestroyed) {
                        btnUndo.animate()
                                .rotation(0f)
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(180)
                                .setInterpolator(new OvershootInterpolator(2.0f))
                                .start();
                    }
                })
                .start();
        showFloatingPill("Undo");
    }

    public void animateRedoClick() {
        if (btnRedo == null || isDestroyed) return;
        btnRedo.animate().cancel();
        btnRedo.animate()
                .rotation(45f)
                .scaleX(0.85f)
                .scaleY(0.85f)
                .setDuration(120)
                .withEndAction(() -> {
                    if (btnRedo != null && !isDestroyed) {
                        btnRedo.animate()
                                .rotation(0f)
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(180)
                                .setInterpolator(new OvershootInterpolator(2.0f))
                                .start();
                    }
                })
                .start();
        showFloatingPill("Redo");
    }

    public void animateResetClick() {
        if (btnReset == null || isDestroyed) return;
        btnReset.animate().cancel();
        btnReset.setRotation(0f);
        btnReset.animate()
                .rotation(-360f)
                .scaleX(0.85f)
                .scaleY(0.85f)
                .setDuration(350)
                .withEndAction(() -> {
                    if (btnReset != null && !isDestroyed) {
                        btnReset.setRotation(0f);
                        btnReset.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(150)
                                .setInterpolator(new OvershootInterpolator(2.0f))
                                .start();
                    }
                })
                .start();
    }

    public void highlightResetButton() {
        if (btnReset == null || isDestroyed) return;
        btnReset.animate().cancel();
        btnReset.setRotation(0f);
        btnReset.animate()
                .rotation(360f)
                .scaleX(1.35f)
                .scaleY(1.35f)
                .alpha(1.0f)
                .setDuration(380)
                .withEndAction(() -> {
                    if (btnReset != null && !isDestroyed) {
                        btnReset.setRotation(0f);
                        btnReset.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(200)
                                .setInterpolator(new OvershootInterpolator(1.8f))
                                .start();
                    }
                })
                .start();

        if (tvResetBadge != null && tvResetBadge.getVisibility() == View.VISIBLE) {
            tvResetBadge.animate()
                    .scaleX(1.45f)
                    .scaleY(1.45f)
                    .setDuration(250)
                    .withEndAction(() -> {
                        if (tvResetBadge != null && !isDestroyed) {
                            tvResetBadge.animate().scaleX(1.0f).scaleY(1.0f).setDuration(200).start();
                        }
                    })
                    .start();
        }
        showFloatingPill("Reset available");
    }

    public void updateUndoRedoResetState(
            boolean canUndo,
            boolean canRedo,
            boolean hasChanges,
            int undoFreeRemaining,
            boolean isUndoAdEnabled,
            int resetFreeRemaining,
            boolean isResetAdEnabled,
            int saveTemplateFreeRemaining,
            boolean isSaveTemplateAdEnabled,
            int downloadFreeRemaining,
            boolean isDownloadAdEnabled
    ) {
        if (isDestroyed) return;

        if (btnUndo != null) {
            float targetAlpha = canUndo ? 1.0f : 0.35f;
            btnUndo.animate().alpha(targetAlpha).setDuration(200).start();
            if (canUndo && !wasUndoEnabled) {
                animatePop(btnUndo);
            }
            wasUndoEnabled = canUndo;
        }

        if (btnRedo != null) {
            float targetAlpha = canRedo ? 1.0f : 0.35f;
            btnRedo.animate().alpha(targetAlpha).setDuration(200).start();
            if (canRedo && !wasRedoEnabled) {
                animatePop(btnRedo);
            }
            wasRedoEnabled = canRedo;
        }

        if (btnReset != null) {
            float targetAlpha = hasChanges ? 1.0f : 0.45f;
            btnReset.animate().alpha(targetAlpha).setDuration(200).start();
            if (hasChanges && !wasResetActive) {
                animatePop(btnReset);
            }
            wasResetActive = hasChanges;
        }

        updateBadge(tvUndoBadge, isUndoAdEnabled && canUndo, undoFreeRemaining);
        updateBadge(tvRedoBadge, isUndoAdEnabled && canRedo, undoFreeRemaining);
        updateBadge(tvResetBadge, isResetAdEnabled && hasChanges, resetFreeRemaining);
        updateBadge(tvSaveTemplateBadge, isSaveTemplateAdEnabled, saveTemplateFreeRemaining);
        updateBadge(tvSavePosterBadge, false, downloadFreeRemaining);
    }

    private void updateBadge(TextView badge, boolean show, int remainingFree) {
        if (badge == null) return;
        if (!show) {
            if (badge.getVisibility() == View.VISIBLE) {
                badge.setVisibility(View.GONE);
            }
            return;
        }
        String label = remainingFree > 0 ? String.valueOf(remainingFree) : "AD";
        CharSequence currentText = badge.getText();
        boolean changed = (badge.getVisibility() != View.VISIBLE) || currentText == null || !label.contentEquals(currentText);
        badge.setText(label);
        if (changed) {
            animateBadgePop(badge);
        }
    }

    public void animatePop(View view) {
        if (view == null || isDestroyed) return;
        view.animate()
                .scaleX(0.85f)
                .scaleY(0.85f)
                .setDuration(80)
                .withEndAction(() -> {
                    if (view != null && !isDestroyed) {
                        view.animate()
                                .scaleX(1.30f)
                                .scaleY(1.30f)
                                .setDuration(130)
                                .withEndAction(() -> {
                                    if (view != null && !isDestroyed) {
                                        view.animate()
                                                .scaleX(1.0f)
                                                .scaleY(1.0f)
                                                .setDuration(120)
                                                .setInterpolator(new OvershootInterpolator())
                                                .start();
                                    }
                                })
                                .start();
                    }
                })
                .start();
    }

    public void animateBadgePop(TextView badge) {
        if (badge == null || isDestroyed) return;
        badge.setVisibility(View.VISIBLE);
        badge.setScaleX(0f);
        badge.setScaleY(0f);
        badge.animate()
                .scaleX(1.0f)
                .scaleY(1.0f)
                .setDuration(200)
                .setInterpolator(new OvershootInterpolator(2.0f))
                .start();
    }

    public void startIdlePulse() {
        if (isDestroyed) return;
        handler.removeCallbacks(saveIdlePulseRunnable);
        handler.postDelayed(saveIdlePulseRunnable, 5000L);
    }

    public void pulseDownloadButton() {
        if (btnSavePoster == null || isDestroyed) return;
        btnSavePoster.animate()
                .scaleX(1.14f)
                .scaleY(1.14f)
                .setDuration(180)
                .withEndAction(() -> {
                    if (btnSavePoster != null && !isDestroyed) {
                        btnSavePoster.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(180)
                                .setInterpolator(new OvershootInterpolator())
                                .start();
                    }
                })
                .start();
    }

    public void startDownloadArrowAnim() {
        if (ivDownloadIcon == null || isDestroyed) return;
        stopDownloadArrowAnim();
        float density = ivDownloadIcon.getResources().getDisplayMetrics().density;
        downloadArrowAnimator = ObjectAnimator.ofFloat(ivDownloadIcon, "translationY", 0f, 3f * density, 0f);
        downloadArrowAnimator.setDuration(500L);
        downloadArrowAnimator.setRepeatCount(ValueAnimator.INFINITE);
        downloadArrowAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        downloadArrowAnimator.start();
    }

    public void stopDownloadArrowAnim() {
        if (downloadArrowAnimator != null) {
            downloadArrowAnimator.cancel();
            downloadArrowAnimator = null;
        }
        if (ivDownloadIcon != null) {
            ivDownloadIcon.setTranslationY(0f);
        }
    }

    public void showSaveSuccessAnim(boolean isPoster) {
        if (isDestroyed) return;
        stopDownloadArrowAnim();
        handler.removeCallbacks(resetSaveSuccessRunnable);

        if (btnSavePoster != null) {
            btnSavePoster.setBackgroundResource(R.drawable.bg_btn_save_success);
            btnSavePoster.animate()
                    .scaleX(1.18f)
                    .scaleY(1.18f)
                    .setDuration(150)
                    .withEndAction(() -> {
                        if (btnSavePoster != null && !isDestroyed) {
                            btnSavePoster.animate()
                                    .scaleX(1.0f)
                                    .scaleY(1.0f)
                                    .setDuration(180)
                                    .setInterpolator(new OvershootInterpolator())
                                    .start();
                        }
                    })
                    .start();
        }
        if (ivDownloadIcon != null) {
            ivDownloadIcon.setImageResource(R.drawable.ic_poster_save_done);
        }

        showFloatingPill(isPoster ? "✓ Downloaded to Gallery!" : "✓ Draft Template Saved!");
        handler.postDelayed(resetSaveSuccessRunnable, 1800L);
    }

    public void showFloatingPill(String text) {
        if (tvFloatingPill == null || isDestroyed || text == null) return;
        handler.removeCallbacks(hidePillRunnable);
        tvFloatingPill.animate().cancel();
        tvFloatingPill.setText(text);
        tvFloatingPill.setVisibility(View.VISIBLE);
        tvFloatingPill.setAlpha(0f);
        tvFloatingPill.setTranslationY(-12f);
        tvFloatingPill.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(180)
                .setInterpolator(new OvershootInterpolator(1.2f))
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (!isDestroyed) {
                            handler.postDelayed(hidePillRunnable, 1400L);
                        }
                    }
                })
                .start();
    }

    public void destroy() {
        isDestroyed = true;
        stopDownloadArrowAnim();
        handler.removeCallbacksAndMessages(null);
    }
}

package com.festival.flyer.postermaker.utils;

import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;

import com.festival.flyer.postermaker.R;

public class MailER_LockAnimationHelper {

    public static void startLockAnimation(final ImageView ivShackle) {
        if (ivShackle == null) return;

        // Stop existing animator if already running on this recycled view
        stopLockAnimation(ivShackle);

        ivShackle.post(() -> {
            if (ivShackle.getWidth() == 0 || ivShackle.getHeight() == 0) return;

            // Anchor rotation pivot around the left leg of the shackle (X: 10/36, Y: 16/36)
            float pivotX = ivShackle.getWidth() * (10f / 36f);
            float pivotY = ivShackle.getHeight() * (16f / 36f);
            ivShackle.setPivotX(pivotX);
            ivShackle.setPivotY(pivotY);

            final float liftDistance = ivShackle.getHeight() * (5.5f / 36f);

            ValueAnimator animator = ValueAnimator.ofFloat(0f, 4000f);
            animator.setDuration(4000);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());

            animator.addUpdateListener(animation -> {
                float t = (float) animation.getAnimatedValue();

                if (t < 1400f) {
                    // 1. Fully Closed / Locked State
                    ivShackle.setTranslationY(0f);
                    ivShackle.setRotation(0f);
                } else if (t < 1700f) {
                    // 2. Shackle Pops Up (Clears right hole)
                    float p = (t - 1400f) / 300f;
                    float ease = (float) Math.sin(p * Math.PI / 2.0);
                    ivShackle.setTranslationY(-liftDistance * ease);
                    ivShackle.setRotation(0f);
                } else if (t < 2050f) {
                    // 3. Shackle Swings Wide Open (-32 degrees)
                    float p = (t - 1700f) / 350f;
                    ivShackle.setTranslationY(-liftDistance);
                    ivShackle.setRotation(-32f * p);
                } else if (t < 3000f) {
                    // 4. Stays Open (User clearly sees the unlocked animation)
                    ivShackle.setTranslationY(-liftDistance);
                    ivShackle.setRotation(-32f);
                } else if (t < 3300f) {
                    // 5. Swings Back Closed
                    float p = (t - 3000f) / 300f;
                    ivShackle.setTranslationY(-liftDistance);
                    ivShackle.setRotation(-32f * (1f - p));
                } else if (t < 3500f) {
                    // 6. Snaps Down into lock body with crisp metallic click
                    float p = (t - 3300f) / 200f;
                    float bounce = (float) (Math.sin(p * Math.PI) * 0.12);
                    ivShackle.setTranslationY(-liftDistance * (1f - p) + (liftDistance * bounce));
                    ivShackle.setRotation(0f);
                } else {
                    // 7. Rest in Locked state
                    ivShackle.setTranslationY(0f);
                    ivShackle.setRotation(0f);
                }
            });

            ivShackle.setTag(R.id.iv_lock_shackle, animator);
            animator.start();
        });
    }

    public static void stopLockAnimation(ImageView ivShackle) {
        if (ivShackle == null) return;
        Object tag = ivShackle.getTag(R.id.iv_lock_shackle);
        if (tag instanceof ValueAnimator) {
            ValueAnimator animator = (ValueAnimator) tag;
            animator.cancel();
            animator.removeAllUpdateListeners();
        }
        ivShackle.setTag(R.id.iv_lock_shackle, null);
        ivShackle.setTranslationY(0f);
        ivShackle.setRotation(0f);
    }
}

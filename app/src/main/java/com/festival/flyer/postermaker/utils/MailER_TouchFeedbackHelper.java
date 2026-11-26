package com.festival.flyer.postermaker.utils;

import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

public class MailER_TouchFeedbackHelper {

    private static final float PRESSED_SCALE = 0.94f;
    private static final int DURATION_PRESS = 85;
    private static final int DURATION_RELEASE = 200;

    /**
     * Attaches tactile spring bounce feedback to any view on touch down and touch release.
     */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachSpringTouch(View view, View.OnClickListener clickListener) {
        if (view == null) return;

        view.setOnTouchListener(new View.OnTouchListener() {
            private boolean isInside = false;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        isInside = true;
                        v.animate().cancel();
                        v.animate()
                                .scaleX(PRESSED_SCALE)
                                .scaleY(PRESSED_SCALE)
                                .setDuration(DURATION_PRESS)
                                .setInterpolator(new DecelerateInterpolator())
                                .start();
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float x = event.getX();
                        float y = event.getY();
                        isInside = (x >= 0 && x <= v.getWidth() && y >= 0 && y <= v.getHeight());
                        return true;

                    case MotionEvent.ACTION_UP:
                        v.animate().cancel();
                        v.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(DURATION_RELEASE)
                                .setInterpolator(new OvershootInterpolator(2.5f))
                                .start();
                        if (isInside && clickListener != null) {
                            v.post(new Runnable() {
                                @Override
                                public void run() {
                                    clickListener.onClick(v);
                                }
                            });
                        }
                        return true;

                    case MotionEvent.ACTION_CANCEL:
                        v.animate().cancel();
                        v.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(DURATION_RELEASE)
                                .setInterpolator(new OvershootInterpolator(2.0f))
                                .start();
                        return true;
                }
                return false;
            }
        });
    }

    /**
     * Animate a heart like button pop (scale 0.6 -> 1.35 -> 1.0)
     */
    public static void animateHeartPop(View view) {
        if (view == null) return;
        view.animate().cancel();
        view.setScaleX(0.6f);
        view.setScaleY(0.6f);
        view.animate()
                .scaleX(1.35f)
                .scaleY(1.35f)
                .setDuration(130)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        view.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(180)
                                .setInterpolator(new OvershootInterpolator(3.0f))
                                .start();
                    }
                })
                .start();
    }

    /**
     * Programmatic spring card bounce on click
     */
    public static void animateCardBounce(View view, Runnable onEnd) {
        if (view == null) {
            if (onEnd != null) onEnd.run();
            return;
        }
        view.animate().cancel();
        view.animate()
                .scaleX(PRESSED_SCALE)
                .scaleY(PRESSED_SCALE)
                .setDuration(80)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        view.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(DURATION_RELEASE)
                                .setInterpolator(new OvershootInterpolator(2.5f))
                                .withEndAction(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (onEnd != null) onEnd.run();
                                    }
                                })
                                .start();
                    }
                })
                .start();
    }
}

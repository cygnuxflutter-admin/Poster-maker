package com.festival.flyer.postermaker.utils;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MailER_ConfettiView extends View {

    private static final int PARTICLE_COUNT = 85;
    private static final long DURATION_MS = 2400;

    private static final int[] FESTIVE_COLORS = new int[]{
            Color.parseColor("#FFD700"), // Gold
            Color.parseColor("#FF2E93"), // Vivid Pink
            Color.parseColor("#7B2FF7"), // Royal Purple
            Color.parseColor("#00E5FF"), // Neon Cyan
            Color.parseColor("#00E676"), // Emerald Green
            Color.parseColor("#FF9100"), // Bright Orange
            Color.parseColor("#FF3366"), // Coral Red
            Color.parseColor("#651FFF")  // Indigo
    };

    private final List<ConfettiParticle> particles = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path starPath = new Path();
    private final RectF rectF = new RectF();
    private ValueAnimator animator;
    private float animatedFraction = 0f;

    public MailER_ConfettiView(Context context) {
        super(context);
        init();
    }

    public MailER_ConfettiView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setElevation(100f);
    }

    public static void show(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        try {
            ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
            show(decor);
        } catch (Exception ignored) {}
    }

    public static void show(Dialog dialog) {
        if (dialog == null || !dialog.isShowing() || dialog.getWindow() == null) return;
        try {
            ViewGroup decor = (ViewGroup) dialog.getWindow().getDecorView();
            show(decor);
        } catch (Exception ignored) {}
    }

    public static void show(ViewGroup parent) {
        if (parent == null) return;
        try {
            MailER_ConfettiView confettiView = new MailER_ConfettiView(parent.getContext());
            ViewGroup.LayoutParams lp = new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            parent.addView(confettiView, lp);
            confettiView.start();
        } catch (Exception ignored) {}
    }

    private void createParticles() {
        particles.clear();
        int width = getWidth();
        int height = getHeight();
        if (width <= 0) width = getResources().getDisplayMetrics().widthPixels;
        if (height <= 0) height = getResources().getDisplayMetrics().heightPixels;

        float originX = width / 2.0f;
        float originY = height * 0.42f;

        Random random = new Random();
        float density = getResources().getDisplayMetrics().density;

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            ConfettiParticle p = new ConfettiParticle();
            p.x = originX + (random.nextFloat() - 0.5f) * (width * 0.35f);
            p.y = originY + (random.nextFloat() - 0.5f) * (height * 0.15f);

            // Initial explosion velocity (cannon burst upward & outward)
            float angle = (float) (Math.toRadians(-90 + (random.nextFloat() - 0.5f) * 150));
            float speed = (18f + random.nextFloat() * 26f) * density;
            p.vx = (float) (Math.cos(angle) * speed);
            p.vy = (float) (Math.sin(angle) * speed);

            p.gravity = (0.58f + random.nextFloat() * 0.28f) * density;
            p.drag = 0.962f;

            p.color = FESTIVE_COLORS[random.nextInt(FESTIVE_COLORS.length)];
            p.shapeType = random.nextInt(3); // 0: rectangle, 1: circle, 2: diamond

            p.width = (7f + random.nextFloat() * 8f) * density;
            p.height = (4f + random.nextFloat() * 7f) * density;

            p.rotZ = random.nextFloat() * 360f;
            p.rotSpeedZ = (random.nextFloat() - 0.5f) * 16f;
            p.rot3DAngle = random.nextFloat() * (float) Math.PI * 2;
            p.rot3DSpeed = 0.08f + random.nextFloat() * 0.14f;

            particles.add(p);
        }
    }

    public void start() {
        post(new Runnable() {
            @Override
            public void run() {
                createParticles();
                animator = ValueAnimator.ofFloat(0f, 1f);
                animator.setDuration(DURATION_MS);
                animator.setInterpolator(new DecelerateInterpolator(1.2f));
                animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator animation) {
                        animatedFraction = animation.getAnimatedFraction();
                        updateParticles();
                        invalidate();
                    }
                });
                animator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (getParent() instanceof ViewGroup) {
                            ((ViewGroup) getParent()).removeView(MailER_ConfettiView.this);
                        }
                    }
                });
                animator.start();
            }
        });
    }

    private void updateParticles() {
        for (ConfettiParticle p : particles) {
            p.x += p.vx;
            p.y += p.vy;
            p.vx *= p.drag;
            p.vy = (p.vy * p.drag) + p.gravity;

            p.rotZ += p.rotSpeedZ;
            p.rot3DAngle += p.rot3DSpeed;

            // Fade out towards the end
            if (animatedFraction > 0.65f) {
                float fadeFraction = (animatedFraction - 0.65f) / 0.35f;
                p.alpha = Math.max(0f, 1f - fadeFraction);
            } else {
                p.alpha = 1f;
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (particles.isEmpty()) return;

        for (ConfettiParticle p : particles) {
            if (p.alpha <= 0.01f) continue;

            paint.setColor(p.color);
            paint.setAlpha((int) (p.alpha * 255));

            canvas.save();
            canvas.translate(p.x, p.y);
            canvas.rotate(p.rotZ);

            // 3D tumble flip effect
            float scaleY = (float) Math.cos(p.rot3DAngle);
            canvas.scale(1.0f, scaleY);

            if (p.shapeType == 0) {
                // Rectangle Ribbon
                rectF.set(-p.width / 2f, -p.height / 2f, p.width / 2f, p.height / 2f);
                canvas.drawRoundRect(rectF, 2f, 2f, paint);
            } else if (p.shapeType == 1) {
                // Circle
                float radius = p.width / 2f;
                canvas.drawCircle(0, 0, radius, paint);
            } else {
                // Diamond / Star
                starPath.reset();
                float hw = p.width / 2f;
                float hh = p.height / 2f;
                starPath.moveTo(0, -hh);
                starPath.lineTo(hw, 0);
                starPath.lineTo(0, hh);
                starPath.lineTo(-hw, 0);
                starPath.close();
                canvas.drawPath(starPath, paint);
            }

            canvas.restore();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null && animator.isRunning()) {
            animator.cancel();
        }
    }

    private static class ConfettiParticle {
        float x, y;
        float vx, vy;
        float gravity;
        float drag;
        int color;
        int shapeType;
        float width, height;
        float rotZ;
        float rotSpeedZ;
        float rot3DAngle;
        float rot3DSpeed;
        float alpha = 1f;
    }
}

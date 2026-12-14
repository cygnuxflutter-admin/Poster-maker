package com.festival.flyer.postermaker.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.Random;

/**
 * Lightweight, touch-pass-through festive overlay drawing gentle falling snowflakes
 * (for Christmas/Winter) or colorful sparkles/confetti for other festivals.
 */
public class MailER_FestiveParticleView extends View {

    public static final int MODE_SNOW = 0;
    public static final int MODE_SPARKLE = 1;
    public static final int MODE_FIREWORKS = 2;
    public static final int MODE_HEARTS = 3;

    private static class Particle {
        float x;
        float y;
        float radius;
        float speedY;
        float driftX;
        float phase;
        int alpha;
        int color;
    }

    private static class FireworkBurst {
        float cx;
        float cy;
        float progress;
        float speed;
        float maxRadius;
        int color;
        int sparkCount;
        float[] angles;
        float[] lengthScales;
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path heartPath = new Path();
    private final Random random = new Random();
    private Particle[] particles;
    private FireworkBurst[] bursts;
    private int mode = MODE_SNOW;
    private int primaryColor = Color.parseColor("#B91C1C");
    private int accentColor = Color.parseColor("#16A34A");
    private boolean isRunning = false;
    private int particleCount = 28;

    public MailER_FestiveParticleView(Context context) {
        super(context);
        init();
    }

    public MailER_FestiveParticleView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MailER_FestiveParticleView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setClickable(false);
        setFocusable(false);
    }

    public void configure(int mode, int primaryColor, int accentColor, int particleCount) {
        this.mode = mode;
        this.primaryColor = primaryColor;
        this.accentColor = accentColor;
        this.particleCount = Math.max(10, Math.min(particleCount, 45));
        this.particles = null;
        this.bursts = null;
        if (getWidth() > 0 && getHeight() > 0) {
            initParticles(getWidth(), getHeight());
        }
        invalidate();
    }

    public void start() {
        isRunning = true;
        setVisibility(VISIBLE);
        invalidate();
    }

    public void stop() {
        isRunning = false;
        setVisibility(GONE);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            initParticles(w, h);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        isRunning = false;
        super.onDetachedFromWindow();
    }

    private void initParticles(int w, int h) {
        float density = getResources().getDisplayMetrics().density;
        if (mode == MODE_FIREWORKS) {
            bursts = new FireworkBurst[3];
            for (int i = 0; i < bursts.length; i++) {
                FireworkBurst b = new FireworkBurst();
                b.sparkCount = 14;
                b.angles = new float[b.sparkCount];
                b.lengthScales = new float[b.sparkCount];
                resetBurst(b, w, h, density);
                b.progress = i * 0.34f;
                bursts[i] = b;
            }
            return;
        }
        particles = new Particle[particleCount];
        int goldColor = Color.parseColor("#F59E0B");
        int[] heartColors = new int[]{
                Color.WHITE,
                Color.parseColor("#FFE4E6"),
                Color.parseColor("#FB7185"),
                Color.parseColor("#F43F5E"),
                Color.parseColor("#FDE68A")
        };
        for (int i = 0; i < particleCount; i++) {
            Particle p = new Particle();
            p.x = random.nextFloat() * w;
            p.y = random.nextFloat() * h;
            p.phase = random.nextFloat() * 6.28f;
            p.alpha = 130 + random.nextInt(110);
            if (mode == MODE_HEARTS) {
                p.radius = (4.5f + random.nextFloat() * 4.0f) * density;
                p.speedY = -(0.65f + random.nextFloat() * 1.15f) * density;
                p.driftX = 0f;
                p.color = heartColors[i % heartColors.length];
            } else if (mode == MODE_SNOW) {
                p.radius = (2.2f + random.nextFloat() * 3.2f) * density;
                p.speedY = (0.7f + random.nextFloat() * 1.4f) * density;
                p.driftX = (random.nextFloat() - 0.5f) * 0.5f * density;
                p.color = (i % 4 == 0) ? Color.parseColor("#FDE68A") : Color.WHITE;
            } else {
                p.radius = (2.2f + random.nextFloat() * 3.2f) * density;
                p.speedY = (0.7f + random.nextFloat() * 1.4f) * density;
                p.driftX = (random.nextFloat() - 0.5f) * 0.5f * density;
                int mod = i % 3;
                p.color = (mod == 0) ? primaryColor : (mod == 1 ? accentColor : goldColor);
            }
            particles[i] = p;
        }
    }

    private void resetBurst(FireworkBurst b, int w, int h, float density) {
        int[] palette = new int[]{
                Color.parseColor("#FDE047"),
                Color.parseColor("#38BDF8"),
                Color.parseColor("#FB7185"),
                Color.parseColor("#F59E0B"),
                Color.WHITE
        };
        b.cx = w * (0.14f + random.nextFloat() * 0.72f);
        b.cy = h * (0.14f + random.nextFloat() * 0.58f);
        b.progress = 0f;
        b.speed = 0.013f + random.nextFloat() * 0.008f;
        b.maxRadius = (34f + random.nextFloat() * 26f) * density;
        b.color = palette[random.nextInt(palette.length)];
        for (int j = 0; j < b.sparkCount; j++) {
            float baseAngle = (float) (2.0 * Math.PI * j / b.sparkCount);
            b.angles[j] = baseAngle + (random.nextFloat() - 0.5f) * 0.22f;
            b.lengthScales[j] = 0.7f + random.nextFloat() * 0.45f;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!isRunning || getVisibility() != VISIBLE) return;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float density = getResources().getDisplayMetrics().density;

        if (mode == MODE_FIREWORKS) {
            if (bursts == null) {
                initParticles(w, h);
            }
            for (FireworkBurst b : bursts) {
                b.progress += b.speed;
                if (b.progress >= 1f) {
                    resetBurst(b, w, h, density);
                }
                float t = b.progress;
                float easeOut = 1f - (1f - t) * (1f - t);
                int alpha = Math.max(0, Math.min(255, (int) ((1f - t) * 235f)));
                paint.setColor(b.color);
                paint.setStrokeCap(Paint.Cap.ROUND);

                for (int j = 0; j < b.sparkCount; j++) {
                    float dist = b.maxRadius * easeOut * b.lengthScales[j];
                    float tail = Math.max(0f, dist - (10f * density * (1f - t * 0.5f)));
                    float cos = (float) Math.cos(b.angles[j]);
                    float sin = (float) Math.sin(b.angles[j]);
                    float x1 = b.cx + cos * tail;
                    float y1 = b.cy + sin * tail;
                    float x2 = b.cx + cos * dist;
                    float y2 = b.cy + sin * dist;

                    paint.setAlpha((int) (alpha * 0.7f));
                    paint.setStrokeWidth(1.6f * density);
                    canvas.drawLine(x1, y1, x2, y2, paint);

                    paint.setAlpha(alpha);
                    canvas.drawCircle(x2, y2, (2.2f - t * 1.1f) * density, paint);
                }
            }
            postInvalidateOnAnimation();
            return;
        }

        if (particles == null) {
            initParticles(w, h);
        }

        for (Particle p : particles) {
            p.phase += 0.04f;
            p.y += p.speedY;
            p.x += p.driftX + (float) Math.sin(p.phase) * 0.65f;

            if (mode == MODE_HEARTS) {
                if (p.y < -p.radius * 2f) {
                    p.y = h + p.radius * 2f;
                    p.x = random.nextFloat() * w;
                }
            } else if (p.y > h + p.radius) {
                p.y = -p.radius;
                p.x = random.nextFloat() * w;
            }
            if (p.x < -p.radius) p.x = w + p.radius;
            if (p.x > w + p.radius) p.x = -p.radius;

            paint.setColor(p.color);
            paint.setAlpha(p.alpha);
            if (mode == MODE_HEARTS) {
                drawHeart(canvas, p.x, p.y, p.radius, paint);
            } else {
                canvas.drawCircle(p.x, p.y, p.radius, paint);
            }

            if (mode == MODE_SNOW && p.radius > 3.5f * density) {
                paint.setAlpha(Math.min(255, p.alpha + 40));
                float arm = p.radius * 1.3f;
                paint.setStrokeWidth(1.2f * density);
                canvas.drawLine(p.x - arm, p.y, p.x + arm, p.y, paint);
                canvas.drawLine(p.x, p.y - arm, p.x, p.y + arm, paint);
            }
        }

        postInvalidateOnAnimation();
    }

    private void drawHeart(Canvas canvas, float cx, float cy, float r, Paint p) {
        heartPath.reset();
        float topY = cy - r * 0.35f;
        heartPath.moveTo(cx, cy + r * 0.85f);
        heartPath.cubicTo(cx - r * 1.25f, cy + r * 0.05f, cx - r * 1.15f, topY - r * 0.75f, cx, topY);
        heartPath.cubicTo(cx + r * 1.15f, topY - r * 0.75f, cx + r * 1.25f, cy + r * 0.05f, cx, cy + r * 0.85f);
        heartPath.close();
        canvas.drawPath(heartPath, p);
    }
}

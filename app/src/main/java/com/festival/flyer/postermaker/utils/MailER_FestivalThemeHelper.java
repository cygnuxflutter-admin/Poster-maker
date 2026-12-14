package com.festival.flyer.postermaker.utils;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.bumptech.glide.Glide;
import com.festival.flyer.postermaker.R;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Applies dynamic festival themes (colors, splash gradient/badge, snowfall/sparkles, and optional
 * image URLs) driven by Firebase Remote Config `festival_theme` without requiring app updates.
 */
public class MailER_FestivalThemeHelper {

    private static final String PREF_NAME = "festival_theme_prefs";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_FESTIVAL = "festival_key";
    private static final String KEY_PRIMARY = "primary_color";
    private static final String KEY_ACCENT = "accent_color";
    private static final String KEY_SPLASH_BADGE = "splash_badge_text";
    private static final String KEY_HOME_BADGE = "home_badge_text";
    private static final String KEY_SPLASH_BG_URL = "splash_bg_url";
    private static final String KEY_SPLASH_ENABLED = "splash_enabled";
    private static final String KEY_LOADING_ENABLED = "loading_enabled";
    private static final String KEY_HOME_ENABLED = "home_enabled";

    public static class FestivalTheme {
        public final boolean enabled;
        public final String festivalKey;
        public final int primaryColor;
        public final int accentColor;
        public final String splashBadgeText;
        public final String homeBadgeText;
        public final String splashBgUrl;
        public final boolean splashEnabled;
        public final boolean loadingEnabled;
        public final boolean homeEnabled;

        FestivalTheme(
                boolean enabled,
                String festivalKey,
                int primaryColor,
                int accentColor,
                String splashBadgeText,
                String homeBadgeText,
                String splashBgUrl,
                boolean splashEnabled,
                boolean loadingEnabled,
                boolean homeEnabled
        ) {
            this.enabled = enabled;
            this.festivalKey = festivalKey;
            this.primaryColor = primaryColor;
            this.accentColor = accentColor;
            this.splashBadgeText = splashBadgeText;
            this.homeBadgeText = homeBadgeText;
            this.splashBgUrl = splashBgUrl;
            this.splashEnabled = splashEnabled;
            this.loadingEnabled = loadingEnabled;
            this.homeEnabled = homeEnabled;
        }

        public boolean isSnowTheme() {
            String k = festivalKey.toLowerCase(Locale.US);
            return k.contains("christmas") || k.contains("xmas") || k.contains("winter");
        }

        public boolean isNewYearTheme() {
            String k = festivalKey.toLowerCase(Locale.US);
            return k.contains("new_year") || k.contains("newyear");
        }

        public boolean isValentineTheme() {
            String k = festivalKey.toLowerCase(Locale.US);
            return k.contains("valentine");
        }
    }

    private static final String DEFAULT_SCHEDULE_JSON = "{"
            + "\"enabled\":true,"
            + "\"festivals\":["
            + "{\"festival\":\"christmas\",\"enabled\":true,\"start_date\":\"2026-12-22\",\"end_date\":\"2026-12-27\","
            + "\"primary_color\":\"#B91C1C\",\"accent_color\":\"#16A34A\",\"app_icon\":\"christmas\","
            + "\"splash_enabled\":true,\"loading_enabled\":true,\"home_enabled\":true},"
            + "{\"festival\":\"newyear\",\"enabled\":true,\"start_date\":\"2026-12-30\",\"end_date\":\"2027-01-03\","
            + "\"primary_color\":\"#1E3A8A\",\"accent_color\":\"#F59E0B\",\"app_icon\":\"new_year\","
            + "\"splash_enabled\":true,\"loading_enabled\":true,\"home_enabled\":true},"
            + "{\"festival\":\"valentine\",\"enabled\":true,\"start_date\":\"2027-02-10\",\"end_date\":\"2027-02-15\","
            + "\"primary_color\":\"#DB2777\",\"accent_color\":\"#E11D48\",\"app_icon\":\"default\","
            + "\"splash_enabled\":true,\"loading_enabled\":true,\"home_enabled\":true}"
            + "]}";

    private static JSONObject getScheduleObject(JSONObject root) {
        if (root != null) {
            JSONObject obj = root.optJSONObject("festival_schedule");
            if (obj != null) return obj;
            JSONObject ft = root.optJSONObject("festival_theme");
            if (ft != null && ft.has("festivals")) return ft;
        }
        try {
            FirebaseRemoteConfig rc = FirebaseRemoteConfig.getInstance();
            if (rc.getKeysByPrefix("festival_schedule").contains("festival_schedule")) {
                String raw = rc.getString("festival_schedule");
                if (raw != null && !raw.trim().isEmpty()) {
                    return new JSONObject(raw.trim());
                }
            }
            // Firebase has delivered a config but it has no festival_schedule: the owner removed it, so there is no
            // schedule. The built-in schedule below is only a first-launch fallback before any config has arrived;
            // it used to override a deliberately removed schedule (festival theme + icon came back).
            if (rc.getInfo().getFetchTimeMillis() > 0) {
                return null;
            }
        } catch (Exception ignored) {}
        if (root != null && root.has("festival_theme")) {
            return null;
        }
        try {
            return new JSONObject(DEFAULT_SCHEDULE_JSON);
        } catch (Exception ignored) {}
        return null;
    }

    /**
     * Resolves date-wise festival from standalone RC param `festival_schedule`,
     * Master JSON `festival_schedule`, or `festival_theme.festivals`
     * for the 3 currently enabled festivals: christmas, newyear/new_year, valentine.
     * Returns null when no active schedule exists so manual `festival_theme` stays untouched.
     */
    public static JSONObject resolveScheduledFestival(JSONObject root) {
        try {
            JSONObject scheduleObj = getScheduleObject(root);
            if (scheduleObj == null || !scheduleObj.optBoolean("enabled", false)) {
                return null;
            }

            JSONArray arr = scheduleObj.optJSONArray("festivals");
            if (arr == null) {
                return null;
            }

            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item == null || !item.optBoolean("enabled", true)) continue;

                String rawKey = item.optString("festival", item.optString("festival_key", "")).trim();
                String normalized = normalizeSupportedScheduledFestival(rawKey);
                if (normalized == null) continue; // Only Christmas, New Year, Valentine for now

                String start = item.optString("start_date", "").trim();
                String end = item.optString("end_date", "").trim();
                if (start.length() == 10 && end.length() == 10
                        && today.compareTo(start) >= 0 && today.compareTo(end) <= 0) {
                    JSONObject resolved = new JSONObject(item.toString());
                    resolved.put("enabled", true);
                    resolved.put("resolved_key", normalized);
                    return resolved;
                }
            }

            JSONObject off = new JSONObject();
            off.put("enabled", false);
            off.put("resolved_key", "default");
            return off;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String normalizeSupportedScheduledFestival(String raw) {
        if (raw == null) return null;
        String k = raw.trim().toLowerCase(Locale.US);
        if (k.contains("christmas") || k.contains("xmas") || k.contains("winter")) return "christmas";
        if (k.contains("new_year") || k.contains("newyear")) return "new_year";
        if (k.contains("valentine")) return "valentine";
        return null;
    }

    public static void syncFromMasterJson(Context context, String masterJson) {
        if (context == null || masterJson == null || masterJson.trim().isEmpty()) return;
        try {
            JSONObject root = new JSONObject(masterJson);
            SharedPreferences.Editor editor = context.getApplicationContext()
                    .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit();

            JSONObject themeObj = root.optJSONObject("festival_theme");
            JSONObject scheduleObj = getScheduleObject(root);
            JSONObject scheduled = resolveScheduledFestival(root);

            if (scheduled != null) {
                boolean enabled = scheduled.optBoolean("enabled", false);
                String key = scheduled.optString("resolved_key", "default");
                if (!enabled) {
                    editor.putBoolean(KEY_ENABLED, false)
                            .putString(KEY_FESTIVAL, "default")
                            .apply();
                    return;
                }

                String primary = scheduled.optString("primary_color", "").trim();
                String accent = scheduled.optString("accent_color", "").trim();
                boolean splashOn = scheduled.has("splash_enabled") ? scheduled.optBoolean("splash_enabled", true)
                        : (scheduleObj != null && scheduleObj.has("splash_enabled") ? scheduleObj.optBoolean("splash_enabled", true)
                        : (themeObj == null || themeObj.optBoolean("splash_enabled", true)));
                boolean loadingOn = scheduled.has("loading_enabled") ? scheduled.optBoolean("loading_enabled", true)
                        : (scheduleObj != null && scheduleObj.has("loading_enabled") ? scheduleObj.optBoolean("loading_enabled", true)
                        : (themeObj == null || themeObj.optBoolean("loading_enabled", true)));
                boolean homeOn = scheduled.has("home_enabled") ? scheduled.optBoolean("home_enabled", true)
                        : (scheduleObj != null && scheduleObj.has("home_enabled") ? scheduleObj.optBoolean("home_enabled", true)
                        : (themeObj == null || themeObj.optBoolean("home_enabled", true)));

                editor.putBoolean(KEY_ENABLED, true);
                editor.putString(KEY_FESTIVAL, key);
                editor.putString(KEY_PRIMARY, primary);
                editor.putString(KEY_ACCENT, accent);
                editor.putString(KEY_SPLASH_BADGE, scheduled.optString("splash_badge_text", "").trim());
                editor.putString(KEY_HOME_BADGE, scheduled.optString("home_badge_text", "").trim());
                editor.putString(KEY_SPLASH_BG_URL, scheduled.optString("splash_bg_url", "").trim());
                editor.putBoolean(KEY_SPLASH_ENABLED, splashOn);
                editor.putBoolean(KEY_LOADING_ENABLED, loadingOn);
                editor.putBoolean(KEY_HOME_ENABLED, homeOn);
                editor.apply();
                return;
            }

            if (themeObj == null) {
                editor.putBoolean(KEY_ENABLED, false).apply();
                return;
            }

            String key = themeObj.optString("festival_key", "default").trim();
            boolean enabled = themeObj.optBoolean("enabled", false)
                    && !key.isEmpty()
                    && !"default".equalsIgnoreCase(key)
                    && !"none".equalsIgnoreCase(key);

            editor.putBoolean(KEY_ENABLED, enabled);
            editor.putString(KEY_FESTIVAL, key);
            editor.putString(KEY_PRIMARY, themeObj.optString("primary_color", "").trim());
            editor.putString(KEY_ACCENT, themeObj.optString("accent_color", "").trim());
            editor.putString(KEY_SPLASH_BADGE, themeObj.optString("splash_badge_text", "").trim());
            editor.putString(KEY_HOME_BADGE, themeObj.optString("home_badge_text", "").trim());
            editor.putString(KEY_SPLASH_BG_URL, themeObj.optString("splash_bg_url", "").trim());
            editor.putBoolean(KEY_SPLASH_ENABLED, themeObj.optBoolean("splash_enabled", true));
            editor.putBoolean(KEY_LOADING_ENABLED, themeObj.optBoolean("loading_enabled", true));
            editor.putBoolean(KEY_HOME_ENABLED, themeObj.optBoolean("home_enabled", true));
            editor.apply();
        } catch (Exception ignored) {}
    }

    public static FestivalTheme getActiveTheme(Context context) {
        if (context == null) {
            return new FestivalTheme(false, "default", Color.parseColor("#7B2FF7"), Color.parseColor("#6200EE"), "", "", "", true, true, true);
        }

        // Try live Remote Config first if already fetched
        try {
            FirebaseRemoteConfig rc = FirebaseRemoteConfig.getInstance();
            String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, context);
            syncFromMasterJson(context, (masterJson != null && !masterJson.trim().isEmpty()) ? masterJson : "{}");
        } catch (Exception ignored) {}

        SharedPreferences sp = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        boolean enabled = sp.getBoolean(KEY_ENABLED, false);
        String key = sp.getString(KEY_FESTIVAL, "default");
        String primaryHex = sp.getString(KEY_PRIMARY, "");
        String accentHex = sp.getString(KEY_ACCENT, "");
        String splashBadge = sp.getString(KEY_SPLASH_BADGE, "");
        String homeBadge = sp.getString(KEY_HOME_BADGE, "");
        String splashBgUrl = sp.getString(KEY_SPLASH_BG_URL, "");
        boolean splashEnabled = sp.getBoolean(KEY_SPLASH_ENABLED, true);
        boolean loadingEnabled = sp.getBoolean(KEY_LOADING_ENABLED, true);
        boolean homeEnabled = sp.getBoolean(KEY_HOME_ENABLED, true);

        int defaultPrimary = presetPrimary(key);
        int defaultAccent = presetAccent(key);
        int primary = parseColorOrDefault(primaryHex, defaultPrimary);
        int accent = parseColorOrDefault(accentHex, defaultAccent);

        if (splashBadge.isEmpty() && enabled) {
            splashBadge = presetBadge(key);
        }
        if (homeBadge.isEmpty()) {
            homeBadge = splashBadge;
        }

        return new FestivalTheme(enabled, key, primary, accent, splashBadge, homeBadge, splashBgUrl, splashEnabled, loadingEnabled, homeEnabled);
    }

    public static void applyToSplash(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        FestivalTheme theme = getActiveTheme(activity);

        View root = activity.findViewById(R.id.splash_root);
        ImageView ivWaves = activity.findViewById(R.id.iv_splash_waves);
        ImageView ivOrbit = activity.findViewById(R.id.splash_orbit_bg);
        ImageView ivSparkle = activity.findViewById(R.id.iv_splash_sparkle);
        ImageView ivBgUrl = activity.findViewById(R.id.iv_splash_festival_bg);
        ImageView ivChristmasTrees = activity.findViewById(R.id.iv_splash_christmas_trees);
        TextView tvAppName = activity.findViewById(R.id.tv_splash_app_name);
        TextView tvBadge = activity.findViewById(R.id.tv_splash_festival_badge);
        MailER_FestiveParticleView particleView = activity.findViewById(R.id.festive_particle_view);

        if (tvBadge != null) {
            tvBadge.setVisibility(View.GONE);
        }

        if (!theme.enabled || !theme.splashEnabled) {
            if (root != null) root.setBackgroundColor(Color.WHITE);
            if (ivWaves != null) ivWaves.clearColorFilter();
            if (ivOrbit != null) {
                ivOrbit.clearColorFilter();
                ivOrbit.animate().cancel();
            }
            if (ivBgUrl != null) ivBgUrl.setVisibility(View.GONE);
            if (ivChristmasTrees != null) ivChristmasTrees.setVisibility(View.GONE);
            if (particleView != null) particleView.stop();
            return;
        }

        boolean isSnow = theme.isSnowTheme();
        boolean isNewYear = theme.isNewYearTheme();
        boolean isValentine = theme.isValentineTheme();

        // Soft festive gradient background on Splash (stronger top tint on snow/fireworks/hearts themes so particles pop)
        if (root != null) {
            float topStrength = isSnow ? 0.36f : ((isNewYear || isValentine) ? 0.30f : 0.14f);
            float midStrength = isSnow ? 0.14f : ((isNewYear || isValentine) ? 0.12f : 0.04f);
            int topTint = ColorUtils.blendARGB(Color.WHITE, theme.primaryColor, topStrength);
            int midTint = ColorUtils.blendARGB(Color.WHITE, theme.primaryColor, midStrength);
            int bottomTint = ColorUtils.blendARGB(Color.WHITE, theme.accentColor, 0.08f);
            GradientDrawable bg = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{topTint, midTint, Color.WHITE, bottomTint}
            );
            root.setBackground(bg);
        }

        if (ivChristmasTrees != null) {
            ivChristmasTrees.setVisibility(isSnow ? View.VISIBLE : View.GONE);
        }

        if (ivWaves != null) {
            ivWaves.setColorFilter(ColorUtils.setAlphaComponent(theme.primaryColor, 95));
        }

        if (ivOrbit != null) {
            ivOrbit.setColorFilter(ColorUtils.setAlphaComponent(theme.primaryColor, 110));
            if (ivOrbit.getTag() == null) {
                ivOrbit.setTag("rotating");
                android.animation.ObjectAnimator orbitAnim = android.animation.ObjectAnimator.ofFloat(ivOrbit, "rotation", 0f, 360f);
                orbitAnim.setDuration(24000L);
                orbitAnim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
                orbitAnim.setInterpolator(new android.view.animation.LinearInterpolator());
                orbitAnim.start();
            }
        }

        if (ivSparkle != null) {
            ivSparkle.setImageTintList(ColorStateList.valueOf(theme.primaryColor));
        }

        if (tvAppName != null) {
            tvAppName.post(() -> {
                float width = tvAppName.getPaint().measureText(tvAppName.getText().toString());
                Shader textShader = new LinearGradient(0, 0, Math.max(1f, width), 0,
                        new int[]{theme.primaryColor, theme.accentColor},
                        null, Shader.TileMode.CLAMP);
                tvAppName.getPaint().setShader(textShader);
                tvAppName.invalidate();
            });
        }

        if (ivBgUrl != null) {
            if (!theme.splashBgUrl.isEmpty()) {
                ivBgUrl.setVisibility(View.VISIBLE);
                Glide.with(activity).load(theme.splashBgUrl).centerCrop().into(ivBgUrl);
            } else {
                ivBgUrl.setVisibility(View.GONE);
            }
        }

        if (particleView != null) {
            int mode = isSnow
                    ? MailER_FestiveParticleView.MODE_SNOW
                    : (isNewYear ? MailER_FestiveParticleView.MODE_FIREWORKS
                    : (isValentine ? MailER_FestiveParticleView.MODE_HEARTS : MailER_FestiveParticleView.MODE_SPARKLE));
            int pPrimary = isSnow ? Color.WHITE : theme.primaryColor;
            int pAccent = isSnow ? Color.parseColor("#FDE68A") : theme.accentColor;
            particleView.configure(mode, pPrimary, pAccent, isValentine ? 22 : 26);
            particleView.start();
        }
    }

    public static void applyToHome(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        FestivalTheme theme = getActiveTheme(activity);

        View festiveHeader = activity.findViewById(R.id.ll_home_festive_header);
        View toolbar = activity.findViewById(R.id.rl_home_toolbar);
        View heroSliderRoot = activity.findViewById(R.id.hero_slider_root);
        TextView tvTitle = activity.findViewById(R.id.tv_home_title);
        TextView tvSubtitle = activity.findViewById(R.id.tv_home_subtitle);
        TextView tvHomeBadge = activity.findViewById(R.id.tv_home_festival_badge);
        ImageView ivNotification = activity.findViewById(R.id.iv_home_notification);
        ImageView ivSantaCap = activity.findViewById(R.id.iv_home_santa_cap);
        ImageView ivSearchIcon = activity.findViewById(R.id.iv_search_icon_home);
        MailER_FestiveParticleView homeParticles = activity.findViewById(R.id.home_festive_particles);

        if (tvHomeBadge != null) {
            tvHomeBadge.setVisibility(View.GONE);
        }

        if (!theme.enabled || !theme.homeEnabled) {
            float d = activity.getResources().getDisplayMetrics().density;
            applyStatusBarColor(activity, ContextCompat.getColor(activity, R.color.home_bg), true);
            if (festiveHeader != null) festiveHeader.setBackgroundColor(Color.TRANSPARENT);
            if (toolbar != null) {
                toolbar.setBackgroundColor(Color.TRANSPARENT);
                toolbar.setPadding(
                        toolbar.getPaddingLeft(),
                        toolbar.getPaddingTop(),
                        toolbar.getPaddingRight(),
                        (int) (4f * d)
                );
            }
            if (heroSliderRoot != null) {
                heroSliderRoot.setBackground(null);
                heroSliderRoot.setPadding(0, 0, 0, 0);
            }
            if (tvTitle != null) tvTitle.setTextColor(Color.parseColor("#111827"));
            if (tvSubtitle != null) {
                tvSubtitle.setText("Create. Design. Impress.");
                tvSubtitle.setTextColor(Color.parseColor("#9E9E9E"));
            }
            if (ivNotification != null) ivNotification.setImageTintList(null);
            if (ivSantaCap != null) ivSantaCap.setVisibility(View.GONE);
            if (ivSearchIcon != null) ivSearchIcon.setImageTintList(ColorStateList.valueOf(Color.parseColor("#7B2FF7")));
            if (homeParticles != null) homeParticles.stop();
            return;
        }

        float density = activity.getResources().getDisplayMetrics().density;

        // Keep Search Bar, Hero Banner & Category Bar clean on @color/home_bg
        if (festiveHeader != null) {
            festiveHeader.setBackgroundColor(Color.TRANSPARENT);
        }

        // Apply matching Status Bar + crisp festive vector banner ONLY behind top toolbar
        if (theme.isSnowTheme()) {
            applyStatusBarColor(activity, Color.parseColor("#B91C1C"), false);
            if (toolbar != null) toolbar.setBackgroundResource(R.drawable.bg_home_festive_header_christmas);
        } else if (theme.isNewYearTheme()) {
            applyStatusBarColor(activity, Color.parseColor("#172554"), false);
            if (toolbar != null) toolbar.setBackgroundResource(R.drawable.bg_home_festive_header_newyear);
        } else if (theme.isValentineTheme()) {
            applyStatusBarColor(activity, Color.parseColor("#9D174D"), false);
            if (toolbar != null) toolbar.setBackgroundResource(R.drawable.bg_home_festive_header_valentine);
        } else {
            int topColor = ColorUtils.blendARGB(theme.primaryColor, Color.BLACK, 0.15f);
            applyStatusBarColor(activity, topColor, false);
            if (toolbar != null) {
                GradientDrawable fallbackBg = new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{topColor, theme.primaryColor}
                );
                toolbar.setBackground(fallbackBg);
            }
        }
        if (toolbar != null) {
            toolbar.setPadding(
                    toolbar.getPaddingLeft(),
                    toolbar.getPaddingTop(),
                    toolbar.getPaddingRight(),
                    (int) (28f * density)
            );
        }

        if (tvTitle != null) {
            tvTitle.setTextColor(Color.WHITE);
        }
        if (tvSubtitle != null) {
            tvSubtitle.setText("Create. Design. Impress.");
            tvSubtitle.setTextColor(Color.parseColor("#FFF1F2"));
        }
        if (ivNotification != null) {
            ivNotification.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        }
        if (ivSantaCap != null) {
            ivSantaCap.setVisibility(View.GONE);
        }

        // Keep Hero Banner original (no outer cover box)
        if (heroSliderRoot != null) {
            heroSliderRoot.setBackground(null);
            heroSliderRoot.setPadding(0, 0, 0, 0);
        }

        if (ivSearchIcon != null) {
            ivSearchIcon.setImageTintList(ColorStateList.valueOf(Color.parseColor("#7B2FF7")));
        }

        // Gentle particles strictly inside the @dimen/_85sdp top festive header
        if (homeParticles != null) {
            int mode = theme.isSnowTheme()
                    ? MailER_FestiveParticleView.MODE_SNOW
                    : (theme.isNewYearTheme() ? MailER_FestiveParticleView.MODE_FIREWORKS
                    : (theme.isValentineTheme() ? MailER_FestiveParticleView.MODE_HEARTS : MailER_FestiveParticleView.MODE_SPARKLE));
            homeParticles.configure(mode, Color.WHITE, Color.parseColor("#FDE68A"), 18);
            homeParticles.start();
        }
    }

    private static void applyStatusBarColor(Activity activity, int color, boolean lightIconsBar) {
        try {
            if (activity.getWindow() == null) return;
            activity.getWindow().setStatusBarColor(color);
            WindowInsetsControllerCompat controller =
                    WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
            if (controller != null) {
                controller.setAppearanceLightStatusBars(lightIconsBar);
            }
        } catch (Exception ignored) {}
    }

    public static void applyToAppLoading(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        FestivalTheme theme = getActiveTheme(activity);

        View miniPosterBg = activity.findViewById(R.id.rl_mini_poster_bg);
        TextView tvMiniBadge = activity.findViewById(R.id.tv_mini_badge);
        TextView tvMiniTitle = activity.findViewById(R.id.tv_mini_poster_title);
        TextView tvMiniSubtitle = activity.findViewById(R.id.tv_mini_poster_subtitle);
        TextView tvAppSubtitle = activity.findViewById(R.id.tv_app_subtitle);
        TextView tvLoadingPct = activity.findViewById(R.id.tv_loading_percentage);
        View flSantaTrack = activity.findViewById(R.id.fl_santa_track);

        if (!theme.enabled || !theme.loadingEnabled) {
            if (miniPosterBg != null) miniPosterBg.setBackgroundResource(R.drawable.spawner_bg_mini_poster);
            if (tvMiniBadge != null) {
                tvMiniBadge.setText("✨ STUDIO PRO");
                tvMiniBadge.setTextColor(Color.parseColor("#7C3AED"));
            }
            if (tvMiniTitle != null) tvMiniTitle.setText("BUSINESS FLYERS");
            if (tvMiniSubtitle != null) tvMiniSubtitle.setText("CREATIVE TEMPLATES");
            if (tvAppSubtitle != null) tvAppSubtitle.setTextColor(Color.parseColor("#7C3AED"));
            if (tvLoadingPct != null) tvLoadingPct.setTextColor(Color.parseColor("#7C3AED"));
            if (flSantaTrack != null) flSantaTrack.setVisibility(View.GONE);
            return;
        }

        String k = theme.festivalKey.toLowerCase(Locale.US);
        boolean isSnow = theme.isSnowTheme();

        if (miniPosterBg != null) {
            int topColor = theme.primaryColor;
            int bottomColor = isSnow
                    ? ColorUtils.blendARGB(theme.primaryColor, Color.BLACK, 0.25f)
                    : theme.accentColor;
            GradientDrawable cardBg = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{topColor, bottomColor}
            );
            miniPosterBg.setBackground(cardBg);
        }

        if (tvMiniBadge != null) {
            if (isSnow) tvMiniBadge.setText("🎄 CHRISTMAS SALE");
            else if (k.contains("new_year") || k.contains("newyear")) tvMiniBadge.setText("🎉 NEW YEAR SALE");
            else if (k.contains("valentine")) tvMiniBadge.setText("💖 VALENTINE SALE");
            else if (k.contains("uttarayan") || k.contains("sankranti")) tvMiniBadge.setText("🪁 FESTIVAL SALE");
            tvMiniBadge.setTextColor(theme.primaryColor);
        }

        if (tvMiniTitle != null && tvMiniSubtitle != null) {
            if (isSnow) {
                tvMiniTitle.setText("MERRY CHRISTMAS");
                tvMiniSubtitle.setText("FESTIVE TEMPLATES");
            } else if (k.contains("new_year") || k.contains("newyear")) {
                tvMiniTitle.setText("HAPPY NEW YEAR");
                tvMiniSubtitle.setText("NEW TEMPLATES");
            } else if (k.contains("valentine")) {
                tvMiniTitle.setText("HAPPY VALENTINE");
                tvMiniSubtitle.setText("LOVE TEMPLATES");
            } else if (k.contains("uttarayan") || k.contains("sankranti")) {
                tvMiniTitle.setText("HAPPY UTTARAYAN");
                tvMiniSubtitle.setText("FESTIVE TEMPLATES");
            } else if (k.contains("diwali")) {
                tvMiniTitle.setText("SHUBH DIWALI");
                tvMiniSubtitle.setText("FLAT 50% OFF");
            }
        }

        if (tvAppSubtitle != null) {
            tvAppSubtitle.setTextColor(theme.primaryColor);
        }
        if (tvLoadingPct != null) {
            tvLoadingPct.setTextColor(theme.primaryColor);
        }
        if (flSantaTrack != null) {
            boolean isNewYear = theme.isNewYearTheme();
            boolean isValentine = theme.isValentineTheme();
            boolean showRunner = isSnow || isNewYear || isValentine;
            flSantaTrack.setVisibility(showRunner ? View.VISIBLE : View.GONE);
            ImageView ivRunner = activity.findViewById(R.id.iv_loading_santa_runner);
            if (ivRunner != null && showRunner) {
                ivRunner.setImageResource(isSnow
                        ? R.drawable.ic_loading_santa_runner
                        : (isNewYear ? R.drawable.ic_loading_newyear_rocket : R.drawable.ic_loading_valentine_heart));
            }
        }
    }

    public static void updateLoadingSantaProgress(Activity activity, int progress) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        View flSantaTrack = activity.findViewById(R.id.fl_santa_track);
        View ivSanta = activity.findViewById(R.id.iv_loading_santa_runner);
        if (flSantaTrack == null || ivSanta == null || flSantaTrack.getVisibility() != View.VISIBLE) return;

        int trackWidth = flSantaTrack.getWidth();
        int santaWidth = ivSanta.getWidth();
        if (trackWidth <= 0 || santaWidth <= 0) return;

        float maxX = Math.max(0f, trackWidth - santaWidth);
        float targetX = maxX * (Math.max(0, Math.min(100, progress)) / 100f);
        float density = activity.getResources().getDisplayMetrics().density;
        float hopY = -Math.abs((float) Math.sin(progress * 0.45f)) * (4f * density);
        float tilt = (float) Math.sin(progress * 0.45f) * 6f;

        ivSanta.setTranslationX(targetX);
        ivSanta.setTranslationY(hopY);
        ivSanta.setRotation(tilt);
    }

    private static int parseColorOrDefault(String hex, int fallback) {
        try {
            if (hex != null && !hex.trim().isEmpty()) {
                return Color.parseColor(hex.trim());
            }
        } catch (Exception ignored) {}
        return fallback;
    }

    private static int presetPrimary(String key) {
        String k = key != null ? key.toLowerCase(Locale.US) : "";
        if (k.contains("christmas") || k.contains("xmas")) return Color.parseColor("#B91C1C");
        if (k.contains("new_year") || k.contains("newyear")) return Color.parseColor("#1E3A8A");
        if (k.contains("valentine")) return Color.parseColor("#DB2777");
        if (k.contains("uttarayan") || k.contains("sankranti") || k.contains("republic")) return Color.parseColor("#EA580C");
        if (k.contains("diwali")) return Color.parseColor("#B45309");
        return Color.parseColor("#7B2FF7");
    }

    private static int presetAccent(String key) {
        String k = key != null ? key.toLowerCase(Locale.US) : "";
        if (k.contains("christmas") || k.contains("xmas")) return Color.parseColor("#16A34A");
        if (k.contains("new_year") || k.contains("newyear")) return Color.parseColor("#F59E0B");
        if (k.contains("valentine")) return Color.parseColor("#E11D48");
        if (k.contains("uttarayan") || k.contains("sankranti")) return Color.parseColor("#0284C7");
        if (k.contains("republic")) return Color.parseColor("#15803D");
        if (k.contains("diwali")) return Color.parseColor("#DC2626");
        return Color.parseColor("#6200EE");
    }

    private static String presetBadge(String key) {
        String k = key != null ? key.toLowerCase(Locale.US) : "";
        if (k.contains("christmas") || k.contains("xmas")) return "🎄 Christmas Edition";
        if (k.contains("new_year") || k.contains("newyear")) return "🎉 Happy New Year";
        if (k.contains("valentine")) return "💖 Valentine Special";
        if (k.contains("uttarayan") || k.contains("sankranti")) return "🪁 Happy Uttarayan";
        if (k.contains("republic")) return "🇮🇳 Republic Day Special";
        if (k.contains("diwali")) return "🪔 Diwali Special";
        return "";
    }
}

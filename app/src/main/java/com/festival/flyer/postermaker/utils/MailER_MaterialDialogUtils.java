package com.festival.flyer.postermaker.utils;

import static com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil.loadNativeAd;
import static com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil.loadDialogNativeAd;
import static com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil.loadCompactNativeAd;
import static com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil.loadMediumNativeAd;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.afollestad.materialdialogs.MaterialDialog;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.festival.flyer.postermaker.BuildConfig;
import com.festival.flyer.postermaker.MyApplication;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.interfaces.MailER_DialogClickListener;

import java.util.Objects;

public class MailER_MaterialDialogUtils {
    private Dialog activeRewardDialog = null;
    private long lastRewardDialogCallTime = 0;

    private MailER_MaterialDialogUtils() {
    }

    public static MailER_MaterialDialogUtils getInstance() {
        return SingletonHolder.INSTANCE;
    }

    private boolean isNetworkError(Context context, String msg) {
        if (context == null) return false;
        if (!MailER_NetworkUtils.isNetworkAvailable(context)) {
            return true;
        }
        if (msg != null) {
            String lower = msg.toLowerCase();
            return lower.contains("unknownhostexception")
                    || lower.contains("unable to resolve host")
                    || lower.contains("noconnectionerror")
                    || lower.contains("connectexception")
                    || lower.contains("socketexception")
                    || lower.contains("timeout")
                    || lower.contains("networkerror")
                    || lower.contains("connected to internet");
        }
        return false;
    }

    private String sanitizeMessage(Activity activity, String msg) {
        if (msg == null || msg.trim().isEmpty() || msg.startsWith("java.") || msg.startsWith("javax.") || msg.contains("Exception:")) {
            return activity != null ? activity.getResources().getString(R.string.something_went_wrong) : "Something went wrong";
        }
        return msg;
    }

    public MaterialDialog createAnimationDialog(Context activity) {
        MaterialDialog materialDialog = new MaterialDialog.Builder(activity)
                .customView(R.layout.spawner_lottie_anim_dialog, false)
                .build();
        if (materialDialog.getWindow() != null) {
            materialDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            materialDialog.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        return materialDialog;
    }

    private static class SingletonHolder {
        static final MailER_MaterialDialogUtils INSTANCE = new MailER_MaterialDialogUtils();
    }

    public void errorDialog(Activity activity, String msg) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (isNetworkError(activity, msg)) {
            MyApplication.getInstance().showNoInternetDialog(activity);
            return;
        }
        msg = sanitizeMessage(activity, msg);

        MaterialDialog materialDialog = new MaterialDialog.Builder(activity)
                .customView(R.layout.spawner_error_dialog, false)
                .contentColor(Color.TRANSPARENT)
                .backgroundColor(Color.TRANSPARENT)
                .cancelable(false)
                .build();

        Objects.requireNonNull(materialDialog.getWindow()).setBackgroundDrawableResource(android.R.color.transparent);

        materialDialog.show();

        TextView description = (TextView) materialDialog.findViewById(R.id.description);

        description.setText(msg);

        TextView btn_ok = (TextView) materialDialog.findViewById(R.id.btn_ok);

        btn_ok.setOnClickListener(v -> {
            materialDialog.dismiss();
            activity.finish();
        });
    }

    public void errorDialog2(Activity activity, String msg) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (isNetworkError(activity, msg)) {
            MyApplication.getInstance().showNoInternetDialog(activity);
            return;
        }
        msg = sanitizeMessage(activity, msg);

        @SuppressLint("ResourceType")
        Dialog materialDialog = new Dialog(activity, 16974126);
        materialDialog.requestWindowFeature(1);
        materialDialog.setContentView(R.layout.spawner_error_dialog);
        materialDialog.setCancelable(false);

        if (materialDialog.getWindow() != null) {
            int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.90);
            materialDialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            materialDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        materialDialog.show();

        TextView description = materialDialog.findViewById(R.id.description);

        description.setText(msg);

        TextView btn_ok = materialDialog.findViewById(R.id.btn_ok);

        btn_ok.setOnClickListener(v -> {
            materialDialog.dismiss();
            activity.finish();
        });
    }

    public void errorDialog3(Activity activity, String msg) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (isNetworkError(activity, msg)) {
            MyApplication.getInstance().showNoInternetDialog(activity);
            return;
        }
        msg = sanitizeMessage(activity, msg);

        @SuppressLint("ResourceType")
        Dialog materialDialog = new Dialog(activity, 16974126);
        materialDialog.requestWindowFeature(1);
        materialDialog.setContentView(R.layout.spawner_error_dialog);
        materialDialog.setCancelable(false);

        if (materialDialog.getWindow() != null) {
            int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.90);
            materialDialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            materialDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        materialDialog.show();

        TextView description = materialDialog.findViewById(R.id.description);

        description.setText(msg);

        TextView btn_ok = materialDialog.findViewById(R.id.btn_ok);

        btn_ok.setOnClickListener(v -> {
            materialDialog.dismiss();
        });
    }

    public synchronized void rewardDialog(Activity activity, String title, String message, MailER_DialogClickListener positiveButton, MailER_DialogClickListener negativeButton) {
        if (activity == null || activity.isFinishing()) {
            return;
        }

        long now = android.os.SystemClock.elapsedRealtime();
        if (now - lastRewardDialogCallTime < 800) {
            android.util.Log.d("DialogUtils", "⚠️ Rapid duplicate call to rewardDialog ignored!");
            return;
        }
        if (activeRewardDialog != null && activeRewardDialog.isShowing()) {
            android.util.Log.d("DialogUtils", "⚠️ Reward dialog is already open! Ignoring duplicate popup.");
            return;
        }
        lastRewardDialogCallTime = now;

        @SuppressLint("ResourceType")
        Dialog materialDialog = new Dialog(activity, 16974126);
        activeRewardDialog = materialDialog;
        materialDialog.setOnDismissListener(dialog -> {
            if (activeRewardDialog == dialog) {
                activeRewardDialog = null;
            }
        });
        materialDialog.requestWindowFeature(1);
        materialDialog.setContentView(R.layout.spawner_reward_dialog);
        materialDialog.setCancelable(false);

        if (materialDialog.getWindow() != null) {
            int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.90);
            materialDialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            materialDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        materialDialog.show();

        TextView tv_title = materialDialog.findViewById(R.id.title);
        TextView tv_description = materialDialog.findViewById(R.id.description);

        TextView button1 = materialDialog.findViewById(R.id.button1);
        TextView button2 = materialDialog.findViewById(R.id.button2);

        tv_title.setText(title);
        tv_description.setText(message);

        button2.setOnClickListener(v -> {
            if (materialDialog != null && materialDialog.isShowing()) {
                try { materialDialog.dismiss(); } catch (Exception ignored) {}
            }
            activeRewardDialog = null;
            if (positiveButton != null) {
                positiveButton.onClick(materialDialog);
            }
        });
        button1.setOnClickListener(v -> {
            if (materialDialog != null && materialDialog.isShowing()) {
                try { materialDialog.dismiss(); } catch (Exception ignored) {}
            }
            activeRewardDialog = null;
            if (negativeButton != null) {
                negativeButton.onClick(materialDialog);
            }
        });

        View ad_layout_container = materialDialog.findViewById(R.id.ad_layout_container);
        RelativeLayout native_banner_ad_container = materialDialog.findViewById(R.id.native_banner_ad_containers);
        ShimmerFrameLayout shimmer_view_container = materialDialog.findViewById(R.id.shimmer_view_container);

        MailER_PreferenceClass preferenceClass = new MailER_PreferenceClass(activity);
        boolean isNativeEnabled = preferenceClass.getBoolean("premium_dialog_native_enabled", false);
        String customAdId = preferenceClass.getAdsId("premium_dialog_native_id");

        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, activity);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("reward_dialog")) {
                        org.json.JSONObject rdObj = root.optJSONObject("reward_dialog");
                        if (rdObj != null) {
                            if (rdObj.has("native_ad")) {
                                org.json.JSONObject nObj = rdObj.optJSONObject("native_ad");
                                if (nObj != null) {
                                    isNativeEnabled = nObj.optBoolean("enabled", false);
                                    String nid = nObj.optString("ad_id", "");
                                    if (!nid.trim().isEmpty()) customAdId = nid.trim();
                                }
                            } else if (rdObj.has("dialog_native_ad")) {
                                org.json.JSONObject nObj = rdObj.optJSONObject("dialog_native_ad");
                                if (nObj != null) {
                                    isNativeEnabled = nObj.optBoolean("enabled", false);
                                    String nid = nObj.optString("ad_id", "");
                                    if (!nid.trim().isEmpty()) customAdId = nid.trim();
                                }
                            } else {
                                isNativeEnabled = rdObj.optBoolean("enabled", false);
                            }
                        }
                    } else if (root.has("premium_dialog")) {
                        org.json.JSONObject pdObj = root.optJSONObject("premium_dialog");
                        if (pdObj != null) {
                            if (pdObj.has("native_ad")) {
                                org.json.JSONObject nObj = pdObj.optJSONObject("native_ad");
                                if (nObj != null) {
                                    isNativeEnabled = nObj.optBoolean("enabled", false);
                                    String nid = nObj.optString("ad_id", "");
                                    if (!nid.trim().isEmpty()) customAdId = nid.trim();
                                }
                            } else if (pdObj.has("dialog_native_ad")) {
                                org.json.JSONObject nObj = pdObj.optJSONObject("dialog_native_ad");
                                if (nObj != null) {
                                    isNativeEnabled = nObj.optBoolean("enabled", false);
                                    String nid = nObj.optString("ad_id", "");
                                    if (!nid.trim().isEmpty()) customAdId = nid.trim();
                                }
                            } else {
                                isNativeEnabled = pdObj.optBoolean("enabled", false);
                            }
                        }
                    } else if (root.has("premium_config")) {
                        org.json.JSONObject pcObj = root.optJSONObject("premium_config");
                        if (pcObj != null) {
                            if (pcObj.has("dialog_native_ad")) {
                                org.json.JSONObject nObj = pcObj.optJSONObject("dialog_native_ad");
                                if (nObj != null) {
                                    isNativeEnabled = nObj.optBoolean("enabled", false);
                                    String nid = nObj.optString("ad_id", "");
                                    if (!nid.trim().isEmpty()) customAdId = nid.trim();
                                }
                            } else if (pcObj.has("native_ad")) {
                                org.json.JSONObject nObj = pcObj.optJSONObject("native_ad");
                                if (nObj != null) {
                                    isNativeEnabled = nObj.optBoolean("enabled", false);
                                    String nid = nObj.optString("ad_id", "");
                                    if (!nid.trim().isEmpty()) customAdId = nid.trim();
                                }
                            } else if (pcObj.has("dialog_native")) {
                                org.json.JSONObject nObj = pcObj.optJSONObject("dialog_native");
                                if (nObj != null) {
                                    isNativeEnabled = nObj.optBoolean("enabled", false);
                                    String nid = nObj.optString("ad_id", "");
                                    if (!nid.trim().isEmpty()) customAdId = nid.trim();
                                }
                            } else if (pcObj.has("reward_dialog_native")) {
                                org.json.JSONObject nObj = pcObj.optJSONObject("reward_dialog_native");
                                if (nObj != null) {
                                    isNativeEnabled = nObj.optBoolean("enabled", false);
                                    String nid = nObj.optString("ad_id", "");
                                    if (!nid.trim().isEmpty()) customAdId = nid.trim();
                                }
                            }
                        }
                    }
                    if (root.has("premium_dialog_native_enabled")) {
                        isNativeEnabled = root.optBoolean("premium_dialog_native_enabled", false);
                    }
                    if (root.has("reward_dialog_native_enabled")) {
                        isNativeEnabled = root.optBoolean("reward_dialog_native_enabled", false);
                    }
                } else {
                    if (rc.getValue("premium_dialog_native_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        isNativeEnabled = rc.getBoolean("premium_dialog_native_enabled");
                    }
                    if (rc.getValue("premium_dialog_native_id").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        String remoteId = rc.getString("premium_dialog_native_id");
                        if (!remoteId.trim().isEmpty()) customAdId = remoteId.trim();
                    }
                }
            }
        } catch (Exception ignored) {}

        if (isNativeEnabled && MailER_NetworkUtils.isNetworkAvailable(activity)) {
            if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
            loadDialogNativeAd(native_banner_ad_container, activity, shimmer_view_container, customAdId, new com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil.OnAdLoadListener() {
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
                    boolean showShimmer = com.festival.flyer.postermaker.utils.MailER_PreferenceClass.isDialogShimmerOnFail(activity);
                    if (showShimmer) {
                        if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
                        if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.GONE);
                        if (shimmer_view_container != null) {
                            shimmer_view_container.setVisibility(View.VISIBLE);
                            shimmer_view_container.startShimmer();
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
            if (shimmer_view_container != null) {
                shimmer_view_container.stopShimmer();
                shimmer_view_container.setVisibility(android.view.View.GONE);
            }
        }

    }

    @SuppressLint("SetTextI18n")
    public void resetDialog(Activity activity, MailER_DialogClickListener positiveButton, MailER_DialogClickListener negativeButton) {
//        MaterialDialog materialDialog = new MaterialDialog.Builder(activity)
//                .customView(R.layout.reset_dialog, false)
//                .contentColor(Color.TRANSPARENT)
//                .backgroundColor(Color.TRANSPARENT)
//                .cancelable(false)
//                .build();

        @SuppressLint("ResourceType")
        Dialog materialDialog = new Dialog(activity, 16974126);
        materialDialog.requestWindowFeature(1);
        materialDialog.setContentView(R.layout.spawner_reset_dialog);
        materialDialog.setCancelable(false);

        if (materialDialog.getWindow() != null) {
            int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.90);
            materialDialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            materialDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        materialDialog.show();

        TextView tv_heater = materialDialog.findViewById(R.id.tv_heater);
        tv_heater.setText("Reset");

        TextView tv_description = materialDialog.findViewById(R.id.tv_description);
        tv_description.setText("Do you want to reset it?");

        TextView btn_yes = materialDialog.findViewById(R.id.btn_yes);
        TextView btn_no = materialDialog.findViewById(R.id.btn_no);

        btn_yes.setOnClickListener(v -> positiveButton.onClick(materialDialog));
        btn_no.setOnClickListener(v -> negativeButton.onClick(materialDialog));

        View ad_layout_container = materialDialog.findViewById(R.id.ad_layout_container);
        RelativeLayout native_banner_ad_container = materialDialog.findViewById(R.id.native_banner_ad_containers);
        ShimmerFrameLayout shimmer_view_container = materialDialog.findViewById(R.id.shimmer_view_container);
        if (new MailER_PreferenceClass(activity).getAdsStatus("ExitDialog_NativeAD") == 1) {
            if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
            loadDialogNativeAd(native_banner_ad_container, activity, shimmer_view_container, null, new com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil.OnAdLoadListener() {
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
                    boolean showShimmer = com.festival.flyer.postermaker.utils.MailER_PreferenceClass.isDialogShimmerOnFail(activity);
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

    public void exitAlertDialog(Activity activity, String title, String message, MailER_DialogClickListener dialogClickListener) {
//
//        MaterialDialog materialDialog = new MaterialDialog.Builder(activity)
//                .customView(R.layout.exitalert_dialog, false)
//                .contentColor(Color.TRANSPARENT)
//                .backgroundColor(Color.TRANSPARENT)
//                .cancelable(false)
//                .build();

        @SuppressLint("ResourceType")
        Dialog materialDialog = new Dialog(activity, 16974126);
        materialDialog.requestWindowFeature(1);
        materialDialog.setContentView(R.layout.spawner_exitalert_dialog);
        materialDialog.setCancelable(false);

        if (materialDialog.getWindow() != null) {
            int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.90);
            materialDialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            materialDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        materialDialog.show();

        TextView tv_title = materialDialog.findViewById(R.id.title);
        TextView tv_description = materialDialog.findViewById(R.id.description);

        TextView button1 = materialDialog.findViewById(R.id.button1);
        TextView button2 = materialDialog.findViewById(R.id.button2);

        tv_title.setText(title);
        tv_description.setText(message);

        button1.setOnClickListener(v -> materialDialog.dismiss());
//        button2.setOnClickListener(v -> dialogClickListener.onClick(materialDialog));
        button2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(Intent.ACTION_MAIN);
                intent.addCategory(Intent.CATEGORY_HOME);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                activity.startActivity(intent);
                activity.finish();
                System.exit(0);
            }
        });



        View ad_layout_container = materialDialog.findViewById(R.id.ad_layout_container);
        RelativeLayout native_banner_ad_container = materialDialog.findViewById(R.id.native_banner_ad_containers);
        ShimmerFrameLayout shimmer_view_container = materialDialog.findViewById(R.id.shimmer_view_container);

        MailER_PreferenceClass preferenceClass = new MailER_PreferenceClass(activity);
        boolean isNativeEnabled = preferenceClass.getBoolean("app_exit_native_enabled", preferenceClass.getAdsStatus("ExitDialog_NativeAD") == 1);
        String customAdId = preferenceClass.getAdsId("app_exit_native_id");
        String adType = preferenceClass.getDataType("app_exit_native_type", "medium");

        try {
            com.google.firebase.remoteconfig.FirebaseRemoteConfig rc = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance();
            if (rc != null) {
                String masterJson = MailER_PreferenceClass.getMasterConfigJson(rc, activity);
                if (masterJson != null && !masterJson.isEmpty()) {
                    org.json.JSONObject root = new org.json.JSONObject(masterJson);
                    if (root.has("app_exit_dialog")) {
                        org.json.JSONObject exitObj = root.getJSONObject("app_exit_dialog");
                        if (exitObj.has("native_ad")) {
                            org.json.JSONObject nObj = exitObj.getJSONObject("native_ad");
                            isNativeEnabled = nObj.optBoolean("enabled", isNativeEnabled);
                            String nid = nObj.optString("ad_id", "");
                            if (!nid.trim().isEmpty()) customAdId = nid.trim();
                            adType = nObj.optString("ad_type", adType);
                        } else {
                            isNativeEnabled = exitObj.optBoolean("native_ad_enabled", isNativeEnabled);
                            String nid = exitObj.optString("native_ad_id", "");
                            if (!nid.trim().isEmpty()) customAdId = nid.trim();
                            adType = exitObj.optString("ad_type", adType);
                        }
                    }
                } else {
                    if (rc.getValue("app_exit_native_enabled").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        isNativeEnabled = rc.getBoolean("app_exit_native_enabled");
                    }
                    if (rc.getValue("app_exit_native_id").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        String remoteId = rc.getString("app_exit_native_id");
                        if (!remoteId.trim().isEmpty()) customAdId = remoteId.trim();
                    }
                    if (rc.getValue("app_exit_native_type").getSource() == com.google.firebase.remoteconfig.FirebaseRemoteConfig.VALUE_SOURCE_REMOTE) {
                        String remoteType = rc.getString("app_exit_native_type");
                        if (!remoteType.trim().isEmpty()) adType = remoteType.trim();
                    }
                }
            }
        } catch (Exception ignored) {}

        if (isNativeEnabled && MailER_NetworkUtils.isNetworkAvailable(activity)) {
            if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
            com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil.OnAdLoadListener dialogAdListener = new com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil.OnAdLoadListener() {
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
                    boolean showShimmer = com.festival.flyer.postermaker.utils.MailER_PreferenceClass.isDialogShimmerOnFail(activity);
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
            };
            if ("compact".equalsIgnoreCase(adType)) {
                loadCompactNativeAd(native_banner_ad_container, activity, shimmer_view_container, customAdId, dialogAdListener);
            } else if ("medium".equalsIgnoreCase(adType)) {
                loadMediumNativeAd(native_banner_ad_container, activity, shimmer_view_container, customAdId, dialogAdListener);
            } else {
                loadDialogNativeAd(native_banner_ad_container, activity, shimmer_view_container, customAdId, dialogAdListener);
            }
        } else {
            if (ad_layout_container != null) ad_layout_container.setVisibility(View.GONE);
            if (native_banner_ad_container != null) native_banner_ad_container.setVisibility(View.GONE);
            if (shimmer_view_container != null) shimmer_view_container.setVisibility(View.GONE);
        }
    }


    public void PermissionDialog(Activity activity) {
//        MaterialDialog materialDialog = new MaterialDialog.Builder(activity)
//                .customView(R.layout.permission_dialog, false)
//                .contentColor(Color.TRANSPARENT)
//                .backgroundColor(Color.TRANSPARENT)
//                .cancelable(false)
//                .build();
        try {
            @SuppressLint("ResourceType")
            Dialog materialDialog = new Dialog(activity, 16974126);
            materialDialog.requestWindowFeature(1);
            materialDialog.setContentView(R.layout.spawner_permission_dialog);
            materialDialog.setCancelable(false);

            if (materialDialog.getWindow() != null) {
                int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.90);
                materialDialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
                materialDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            }
            materialDialog.show();

            TextView btn_cancel = materialDialog.findViewById(R.id.btn_cancel);
            TextView btn_settings = materialDialog.findViewById(R.id.btn_settings);

            btn_cancel.setOnClickListener(v -> materialDialog.dismiss());

            btn_settings.setOnClickListener(v -> {
                materialDialog.dismiss();
                com.festival.flyer.postermaker.adManager.MailER_AppOpenManager.notifyExternalActionStarted();
                activity.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + BuildConfig.APPLICATION_ID)));
//            Log.e("#brand", Build.BRAND);
//            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
//            Uri uri = Uri.fromParts("package", getPackageName(), null);
//            intent.setData(uri);
//            activity.startActivity(intent);
            });
        } catch (Exception e) {

        }

    }

    @SuppressLint("SetTextI18n")
    public void DeleteDialog(Activity activity, MailER_DialogClickListener dialogClickListener) {

        @SuppressLint("ResourceType")
        Dialog materialDialog = new Dialog(activity, 16974126);
        materialDialog.requestWindowFeature(1);
        materialDialog.setContentView(R.layout.spawner_reset_dialog);
        materialDialog.setCancelable(false);

        if (materialDialog.getWindow() != null) {
            int width = (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.90);
            materialDialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            materialDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        materialDialog.show();

        TextView tv_heater = materialDialog.findViewById(R.id.tv_heater);
        tv_heater.setText("Delete Poster");

        TextView tv_description = materialDialog.findViewById(R.id.tv_description);
        tv_description.setText("Are you sure you want to delete this poster?");

        TextView btn_yes = materialDialog.findViewById(R.id.btn_yes);
        TextView btn_no = materialDialog.findViewById(R.id.btn_no);

        btn_no.setOnClickListener(v -> materialDialog.dismiss());

        btn_yes.setOnClickListener(v -> dialogClickListener.onClick(materialDialog));

        View ad_layout_container = materialDialog.findViewById(R.id.ad_layout_container);
        RelativeLayout native_banner_ad_container = materialDialog.findViewById(R.id.native_banner_ad_containers);
        ShimmerFrameLayout shimmer_view_container = materialDialog.findViewById(R.id.shimmer_view_container);
        if (new MailER_PreferenceClass(activity).getAdsStatus("ExitDialog_NativeAD") == 1) {
            if (ad_layout_container != null) ad_layout_container.setVisibility(View.VISIBLE);
            loadDialogNativeAd(native_banner_ad_container, activity, shimmer_view_container, null, new com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil.OnAdLoadListener() {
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
                    boolean showShimmer = com.festival.flyer.postermaker.utils.MailER_PreferenceClass.isDialogShimmerOnFail(activity);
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

}

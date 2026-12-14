package com.festival.flyer.postermaker.adapter;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.ProgressBar;
import com.festival.flyer.postermaker.utils.MailER_LikeManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.festival.flyer.postermaker.adManager.MailER_NativeAdUtil;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.utils.MailER_AnalyticsManager;
import com.festival.flyer.postermaker.model.MailER_BgImage;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.festival.flyer.postermaker.utils.MailER_PreferenceClass;

import java.util.ArrayList;

public class MailER_BackgroundChildAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public static final MailER_BgImage LOADER_ITEM = new MailER_BgImage(-9999, "", "", false);

    private final Activity activity;
    private final ArrayList<MailER_BgImage> bgImages;
    private final int cellWidth;
    private final int cellHeight;
    private final OnBgClickListener onBgClickListener;
    private OnLoadMoreListener onLoadMoreListener;
    private final MailER_NativeAdUtil nativeAdUtil;
    private MailER_PreferenceClass preferenceClass;
    private final MailER_LikeManager likeManager;

    public interface OnLoadMoreListener {
        void onLoadMore();
    }

    public void setOnLoadMoreListener(OnLoadMoreListener listener) {
        this.onLoadMoreListener = listener;
    }

    public MailER_BackgroundChildAdapter(Activity activity, ArrayList<MailER_BgImage> bgImages, int cellWidth, int cellHeight, OnBgClickListener onBgClickListener) {
        this.activity = activity;
        this.bgImages = bgImages;
        this.cellWidth = cellWidth;
        this.cellHeight = cellHeight;
        this.onBgClickListener = onBgClickListener;
        this.nativeAdUtil = new MailER_NativeAdUtil(activity, cellWidth, cellHeight);
        preferenceClass = new MailER_PreferenceClass(activity);
        this.likeManager = new MailER_LikeManager(activity);
    }

    private static final int TYPE_BG = 0;
    private static final int TYPE_AD = 1;
    private static final int TYPE_LOADER = 2;

    @Override
    public int getItemViewType(int position) {
        if (position < bgImages.size()) {
            MailER_BgImage item = bgImages.get(position);
            if (item == null) return TYPE_AD;
            if (item == LOADER_ITEM) return TYPE_LOADER;
        }
        return TYPE_BG;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_LOADER) {
            View loaderView = LayoutInflater.from(parent.getContext()).inflate(R.layout.spawner_grid_loader_item, parent, false);
            return new LoaderViewHolder(loaderView);
        }
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.spawner_poster_rv, parent, false);
        return new MyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull final RecyclerView.ViewHolder rawHolder, final int position) {
        if (rawHolder instanceof LoaderViewHolder) {
            if (onLoadMoreListener != null) {
                onLoadMoreListener.onLoadMore();
            }
            return;
        }
        final MyViewHolder holder = (MyViewHolder) rawHolder;
        if (bgImages.get(position) != null) {
            holder.itemView.setVisibility(View.VISIBLE);
            if (holder.rlMain != null) {
                holder.rlMain.setVisibility(View.VISIBLE);
            }
            ViewGroup.LayoutParams lp = holder.itemView.getLayoutParams();
            if (lp != null) {
                lp.width = cellWidth;
                lp.height = cellHeight;
                holder.itemView.setLayoutParams(lp);
            }
            if (holder.iv_image.getLayoutParams() != null) {
                holder.iv_image.getLayoutParams().width = cellWidth;
                holder.iv_image.getLayoutParams().height = cellHeight;
                holder.iv_image.invalidate();
            }

            String bgKey = bgImages.get(position).getImage_url() != null && !bgImages.get(position).getImage_url().isEmpty()
                    ? bgImages.get(position).getImage_url() : bgImages.get(position).getThumb_url();
            boolean isPremium = bgImages.get(position).isPremium();
            boolean isUnlocked = com.festival.flyer.postermaker.utils.MailER_PreferenceClass.isBackgroundUnlocked(activity, bgKey);
            boolean isLocked = isPremium && !isUnlocked && com.festival.flyer.postermaker.utils.MailER_PreferenceClass.isProOpenPopupEnabled(activity, false);

            if (isLocked) {
                holder.iv_lock.setVisibility(View.VISIBLE);
                if (holder.layout_frosted_lock != null) {
                    holder.layout_frosted_lock.setVisibility(View.VISIBLE);
                }
                com.festival.flyer.postermaker.utils.MailER_LockAnimationHelper.startLockAnimation(holder.iv_lock_shackle);
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    holder.iv_image.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(4f, 4f, android.graphics.Shader.TileMode.CLAMP));
                }
            } else {
                holder.iv_lock.setVisibility(View.GONE);
                if (holder.layout_frosted_lock != null) {
                    holder.layout_frosted_lock.setVisibility(View.GONE);
                }
                com.festival.flyer.postermaker.utils.MailER_LockAnimationHelper.stopLockAnimation(holder.iv_lock_shackle);
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    holder.iv_image.setRenderEffect(null);
                }
            }

            holder.content_layout.setVisibility(View.VISIBLE);
            holder.ad_layout.setVisibility(View.GONE);
            holder.progress_bar.setVisibility(View.VISIBLE);

            com.bumptech.glide.RequestBuilder<Drawable> bgGlideRequest = Glide.with(activity)
                    .load(bgImages.get(position).getThumb_url())
                    .thumbnail(0.1f)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .skipMemoryCache(false);

            if (isLocked) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    bgGlideRequest = bgGlideRequest.centerCrop();
                } else {
                    bgGlideRequest = bgGlideRequest.transform(
                            new com.bumptech.glide.load.resource.bitmap.CenterCrop(),
                            new com.festival.flyer.postermaker.utils.MailER_BlurTransformation(4, 1)
                    );
                }
            } else {
                bgGlideRequest = bgGlideRequest.centerCrop();
            }

            bgGlideRequest.into(new CustomTarget<Drawable>() {
                        @Override
                        public void onResourceReady(@NonNull Drawable resource, @Nullable Transition<? super Drawable> transition) {
                            holder.progress_bar.setVisibility(View.GONE);
                            holder.iv_image.setImageDrawable(resource);
                            float aspectRatio = (float) resource.getIntrinsicWidth() / (float) resource.getIntrinsicHeight();
                            if (aspectRatio > 1) {
                                holder.iv_image.setLayoutParams(new RelativeLayout.LayoutParams(
                                        RelativeLayout.LayoutParams.WRAP_CONTENT,
                                        RelativeLayout.LayoutParams.MATCH_PARENT));
                            } else {
                                holder.iv_image.setLayoutParams(new RelativeLayout.LayoutParams(
                                        RelativeLayout.LayoutParams.MATCH_PARENT,
                                        RelativeLayout.LayoutParams.MATCH_PARENT));
                            }
                        }

                        @Override
                        public void onLoadFailed(@Nullable Drawable errorDrawable) {
                            super.onLoadFailed(errorDrawable);
                            holder.progress_bar.setVisibility(View.GONE);
                        }

                        @Override
                        public void onLoadCleared(@Nullable Drawable placeholder) {

                        }
                    });

            Log.e("TAG", "onBindViewHolder: " + bgImages.get(position).getThumb_url());

            String bgUrl = bgImages.get(position).getImage_url();
            holder.iv_like.setImageResource(likeManager.isLiked(bgUrl) ? R.drawable.spawner_ic_heart_filled : R.drawable.spawner_ic_heart_outline);

            holder.iv_like.setOnClickListener(v -> {
                boolean isPrem = false;
                if (bgImages.get(position) != null) {
                    isPrem = bgImages.get(position).isPremium();
                }
                likeManager.toggleLike(bgUrl, isPrem);
                holder.iv_like.setImageResource(likeManager.isLiked(bgUrl) ? R.drawable.spawner_ic_heart_filled : R.drawable.spawner_ic_heart_outline);
                com.festival.flyer.postermaker.utils.MailER_TouchFeedbackHelper.animateHeartPop(holder.iv_like);
            });

            View.OnClickListener bgClickListener = v -> {
                if (holder.iv_image.getDrawable() == null) {
                    return;
                }

                boolean currentLocked = holder.iv_lock.getVisibility() == View.VISIBLE;
                String screen = (activity != null) ? MailER_AnalyticsManager.getNormalizedScreenName(activity) : "background_grid";
                String bgName = "bg_" + position;
                if (bgUrl != null && !bgUrl.isEmpty()) {
                    try {
                        int slash = bgUrl.lastIndexOf('/');
                        if (slash != -1 && slash + 1 < bgUrl.length()) {
                            bgName = bgUrl.substring(slash + 1);
                        }
                    } catch (Exception ignored) {}
                }
                MailER_AnalyticsManager.getInstance().trackPosterSelected(activity, position, 0, bgName, currentLocked, screen);
                onBgClickListener.onClick(bgUrl, currentLocked);
            };
            com.festival.flyer.postermaker.utils.MailER_TouchFeedbackHelper.attachSpringTouch(holder.content_layout, bgClickListener);
            com.festival.flyer.postermaker.utils.MailER_TouchFeedbackHelper.attachSpringTouch(holder.iv_image, bgClickListener);
            if (holder.layout_frosted_lock != null) {
                com.festival.flyer.postermaker.utils.MailER_TouchFeedbackHelper.attachSpringTouch(holder.layout_frosted_lock, bgClickListener);
            }
        } else {
            // Full Width Native Ad Item (covering height of 2 backgrounds in the row)
            boolean showShimmerOnFail = MailER_PreferenceClass.isNativeShimmerOnFail(activity);
            boolean isCached = (nativeAdUtil != null && nativeAdUtil.hasCachedAd(position));
            boolean isFailed = (nativeAdUtil != null && nativeAdUtil.isPositionFailed(position));
            boolean canLoadNow = (nativeAdUtil != null && nativeAdUtil.canAttemptGridLoad(position));

            if (isFailed && !showShimmerOnFail) {
                if (holder.itemView != null) {
                    holder.itemView.setVisibility(View.GONE);
                    ViewGroup.LayoutParams lp = holder.itemView.getLayoutParams();
                    if (lp != null) {
                        lp.width = 0;
                        lp.height = 0;
                        holder.itemView.setLayoutParams(lp);
                    }
                }
                if (holder.rlMain != null) holder.rlMain.setVisibility(View.GONE);
                if (holder.ad_layout != null) holder.ad_layout.setVisibility(View.GONE);
                if (holder.native_banner_ad_container != null) holder.native_banner_ad_container.setVisibility(View.GONE);
                return;
            }

            if (holder.native_banner_ad_container != null) {
                holder.native_banner_ad_container.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            }
            if (!isCached && holder.native_banner_ad_container != null && holder.native_banner_ad_container.getChildCount() > 0
                    && holder.native_banner_ad_container.getChildAt(0) instanceof com.google.android.gms.ads.nativead.NativeAdView) {
                holder.native_banner_ad_container.removeAllViews();
            }

            if (isCached || showShimmerOnFail || canLoadNow) {
                holder.itemView.setVisibility(View.VISIBLE);
                if (holder.rlMain != null) holder.rlMain.setVisibility(View.VISIBLE);
                ViewGroup.LayoutParams lp = holder.itemView.getLayoutParams();
                if (lp != null) {
                    lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                    lp.height = cellHeight;
                    holder.itemView.setLayoutParams(lp);
                }
                if (holder.native_banner_ad_container.getLayoutParams() != null) {
                    holder.native_banner_ad_container.getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
                    holder.native_banner_ad_container.getLayoutParams().height = cellHeight;
                    holder.native_banner_ad_container.invalidate();
                }
                if (holder.ad_layout.getLayoutParams() != null) {
                    holder.ad_layout.getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
                    holder.ad_layout.getLayoutParams().height = cellHeight;
                    holder.ad_layout.invalidate();
                }
                holder.content_layout.setVisibility(View.GONE);
                holder.ad_layout.setVisibility(View.VISIBLE);
                if (holder.native_banner_ad_container != null) {
                    holder.native_banner_ad_container.setVisibility(View.VISIBLE);
                }
            } else {
                // Throttled/skipped: collapse immediately without empty space
                holder.itemView.setVisibility(View.GONE);
                ViewGroup.LayoutParams lp = holder.itemView.getLayoutParams();
                if (lp != null) {
                    lp.width = 0;
                    lp.height = 0;
                    holder.itemView.setLayoutParams(lp);
                }
                if (holder.rlMain != null) holder.rlMain.setVisibility(View.GONE);
                holder.content_layout.setVisibility(View.GONE);
                holder.ad_layout.setVisibility(View.GONE);
            }

            holder.iv_lock.setVisibility(View.GONE);
            if (holder.layout_frosted_lock != null) {
                holder.layout_frosted_lock.setVisibility(View.GONE);
            }
            com.festival.flyer.postermaker.utils.MailER_LockAnimationHelper.stopLockAnimation(holder.iv_lock_shackle);
            nativeAdUtil.fillAdmobNativeAd(holder.native_banner_ad_container, position, null, new MailER_NativeAdUtil.OnAdLoadListener() {
                @Override
                public void onAdLoaded() {
                    if (holder.itemView != null) {
                        holder.itemView.setVisibility(View.VISIBLE);
                        ViewGroup.LayoutParams lp = holder.itemView.getLayoutParams();
                        if (lp != null) {
                            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                            lp.height = cellHeight;
                            holder.itemView.setLayoutParams(lp);
                        }
                    }
                    if (holder.rlMain != null) holder.rlMain.setVisibility(View.VISIBLE);
                    if (holder.ad_layout != null) {
                        holder.ad_layout.setVisibility(View.VISIBLE);
                        ViewGroup.LayoutParams adLp = holder.ad_layout.getLayoutParams();
                        if (adLp != null) {
                            adLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                            adLp.height = cellHeight;
                            holder.ad_layout.setLayoutParams(adLp);
                        }
                    }
                    if (holder.native_banner_ad_container != null) {
                        holder.native_banner_ad_container.setVisibility(View.VISIBLE);
                        ViewGroup.LayoutParams nbLp = holder.native_banner_ad_container.getLayoutParams();
                        if (nbLp != null) {
                            nbLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                            nbLp.height = cellHeight;
                            holder.native_banner_ad_container.setLayoutParams(nbLp);
                        }
                    }
                }

                @Override
                public void onAdFailed() {
                    boolean showShimmerOnFail = MailER_PreferenceClass.isNativeShimmerOnFail(activity);
                    if (!showShimmerOnFail) {
                        if (holder.itemView != null) {
                            holder.itemView.setVisibility(View.GONE);
                            ViewGroup.LayoutParams lp = holder.itemView.getLayoutParams();
                            if (lp != null) {
                                lp.width = 0;
                                lp.height = 0;
                                holder.itemView.setLayoutParams(lp);
                            }
                        }
                        if (holder.rlMain != null) holder.rlMain.setVisibility(View.GONE);
                        if (holder.ad_layout != null) holder.ad_layout.setVisibility(View.GONE);
                        if (holder.native_banner_ad_container != null) holder.native_banner_ad_container.setVisibility(View.GONE);
                    }
                }
            });
        }
    }

    /** Releases every NativeAd this grid loaded. Call when the owning screen/fragment view is destroyed. */
    public void destroyAds() {
        if (nativeAdUtil != null) {
            nativeAdUtil.destroy();
        }
    }

    /** Clears "failed" ad slots remembered for the previous list (call after the list is filtered/rebuilt). */
    public void resetFailedAdSlots() {
        if (nativeAdUtil != null) {
            nativeAdUtil.resetFailedPositions();
        }
    }

    @Override
    public int getItemCount() {
        return bgImages.size();
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder rawHolder) {
        super.onViewRecycled(rawHolder);
        if (rawHolder instanceof MyViewHolder) {
            MyViewHolder holder = (MyViewHolder) rawHolder;
            com.festival.flyer.postermaker.utils.MailER_LockAnimationHelper.stopLockAnimation(holder.iv_lock_shackle);
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                holder.iv_image.setRenderEffect(null);
            }
        }
    }

    public interface OnBgClickListener {
        void onClick(String path, boolean premium);
    }

    static class LoaderViewHolder extends RecyclerView.ViewHolder {
        LoaderViewHolder(View itemView) {
            super(itemView);
        }
    }

    static class MyViewHolder extends RecyclerView.ViewHolder {

        private final RelativeLayout content_layout, ad_layout, native_banner_ad_container, rlMain;
        private final ImageView iv_image, iv_like, iv_lock_shackle;
        private final TextView iv_lock;
        private final View layout_frosted_lock;
        private final ProgressBar progress_bar;

        MyViewHolder(View itemView) {
            super(itemView);

            rlMain = itemView.findViewById(R.id.rlMain);
            iv_image = itemView.findViewById(R.id.iv_image);
            progress_bar = itemView.findViewById(R.id.progress_bar);
            iv_like = itemView.findViewById(R.id.iv_like);
            iv_lock = itemView.findViewById(R.id.iv_lock);
            layout_frosted_lock = itemView.findViewById(R.id.layout_frosted_lock);
            iv_lock_shackle = itemView.findViewById(R.id.iv_lock_shackle);
            content_layout = itemView.findViewById(R.id.content_layout);
            ad_layout = itemView.findViewById(R.id.ad_layout);
            native_banner_ad_container = itemView.findViewById(R.id.native_banner_ad_container);
        }
    }
}

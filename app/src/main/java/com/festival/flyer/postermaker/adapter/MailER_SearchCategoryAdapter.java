package com.festival.flyer.postermaker.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.model.MailER_SearchCategoryItem;

import java.util.ArrayList;
import java.util.List;

public class MailER_SearchCategoryAdapter extends RecyclerView.Adapter<MailER_SearchCategoryAdapter.ViewHolder> {

    public interface OnCategoryClickListener {
        void onCategoryClick(MailER_SearchCategoryItem item);
    }

    private final Context context;
    private final List<MailER_SearchCategoryItem> itemList;
    private final OnCategoryClickListener listener;

    public MailER_SearchCategoryAdapter(Context context, List<MailER_SearchCategoryItem> itemList, OnCategoryClickListener listener) {
        this.context = context;
        this.itemList = itemList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.spawner_item_search_category, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MailER_SearchCategoryItem item = itemList.get(position);

        holder.tvCategoryName.setText(item.getName());

        if (item.getType() == MailER_SearchCategoryItem.CategoryType.TEMPLATE) {
            holder.tvCategoryBadge.setText("🎨 Template");
            holder.tvCategoryBadge.setBackgroundResource(R.drawable.spawner_bg_badge_template);
            holder.tvCategoryBadge.setTextColor(Color.parseColor("#7B2FF7"));
        } else {
            holder.tvCategoryBadge.setText("🖼️ Background");
            holder.tvCategoryBadge.setBackgroundResource(R.drawable.spawner_bg_badge_background);
            holder.tvCategoryBadge.setTextColor(Color.parseColor("#00897B"));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCategoryClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategoryName;
        TextView tvCategoryBadge;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategoryName = itemView.findViewById(R.id.tv_category_name);
            tvCategoryBadge = itemView.findViewById(R.id.tv_category_badge);
        }
    }
}

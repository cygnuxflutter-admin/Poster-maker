package com.festival.flyer.postermaker.adapter;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.festival.flyer.postermaker.R;
import com.festival.flyer.postermaker.components.MailER_TemplateInfo;
import com.festival.flyer.postermaker.utils.MailER_DesignStore;
import com.festival.flyer.postermaker.utils.MailER_MaterialDialogUtils;

import java.io.File;
import java.util.ArrayList;

public class MailER_MyDesignAdapter extends RecyclerView.Adapter<MailER_MyDesignAdapter.MyViewHolder> {

    private final Activity activity;
    private final ArrayList<MailER_TemplateInfo> templateInfoArrayList;
    private final int cellWidth, cellHeight;
    private final MyDesignClickListener designClickListener;

    public MailER_MyDesignAdapter(Activity activity, ArrayList<MailER_TemplateInfo> templateInfoArrayList, int cellWidth, int cellHeight, MyDesignClickListener designClickListener) {
        this.activity = activity;
        this.templateInfoArrayList = templateInfoArrayList;
        this.cellWidth = cellWidth;
        this.cellHeight = cellHeight;
        this.designClickListener = designClickListener;
    }

    @NonNull
    @Override
    public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.spawner_design_rv, parent, false);
        return new MyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull final MyViewHolder holder, int position) {

        holder.imageView.getLayoutParams().width = cellWidth;
        holder.imageView.getLayoutParams().height = cellHeight;
        holder.imageView.invalidate();

        String preview = templateInfoArrayList.get(position).getTHUMB_URI();
        if (preview == null || !new java.io.File(preview).exists()) preview = templateInfoArrayList.get(position).getFRAME_NAME();
        Glide.with(this.activity)
                .load(preview)
                .thumbnail(0.1f).dontAnimate()
                .placeholder(R.drawable.spawner_no_image)
                .error(R.drawable.spawner_no_image)
                .into(holder.imageView);

        final MailER_TemplateInfo row = templateInfoArrayList.get(position);
        holder.txt_draft.setVisibility(MailER_DesignStore.TYPE_DRAFT.equals(row.getTYPE()) ? View.VISIBLE : View.GONE);
        holder.btn_share.setVisibility(View.GONE);
        holder.btn_edit.setVisibility(View.VISIBLE);
        holder.btn_del.setVisibility(View.VISIBLE);

        View.OnClickListener open = view -> {
            // Without its background a design cannot be shown; a missing thumbnail or sticker does not block it
            if (row.getFRAME_NAME() == null || !new File(row.getFRAME_NAME()).exists()) {
                Toast.makeText(activity, R.string.design_not_opened, Toast.LENGTH_SHORT).show();
                return;
            }
            designClickListener.onPostClick(row.getTEMPLATE_ID(), position);
        };
        holder.imageView.setOnClickListener(open);
        holder.btn_edit.setOnClickListener(open);

        holder.btn_del.setOnClickListener(view -> MailER_MaterialDialogUtils.getInstance().DeleteDialog(activity, dialog -> {
            MailER_DesignStore.delete(activity, row);
            templateInfoArrayList.remove(row);
            notifyDataSetChanged();
            if (templateInfoArrayList.size() == 0) {
                designClickListener.onEmptyAdapter();
            }

            if (dialog != null && dialog.isShowing())
                dialog.dismiss();
        }));
    }

    @Override
    public int getItemCount() {
        return templateInfoArrayList.size();
    }

    public interface MyDesignClickListener {
        void onPostClick(int post_id, int position);

        void onEmptyAdapter();
    }

    public static class MyViewHolder extends RecyclerView.ViewHolder {

        private final ImageView imageView;
        private final ImageView btn_del, btn_share, btn_edit;
        private final View txt_draft;

        public MyViewHolder(View v) {
            super(v);
            imageView = itemView.findViewById(R.id.kenBurnsView);
            btn_del = itemView.findViewById(R.id.btn_del);
            btn_share = itemView.findViewById(R.id.btn_share);
            btn_edit = itemView.findViewById(R.id.btn_edit);
            txt_draft = itemView.findViewById(R.id.txt_draft);
        }
    }
}

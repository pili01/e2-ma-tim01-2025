package com.example.habittrackerrpg.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.models.Level;

import java.util.List;

public class LevelGridAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_SPACER = 0;
    private static final int TYPE_LEVEL = 1;

    private final List<Level> levels;
    private final Context ctx;
    private final String userAvatar;

    public LevelGridAdapter(List<Level> levels, Context ctx, String userAvatar) {
        this.levels = levels;
        this.ctx = ctx;
        this.userAvatar = userAvatar;
    }

    @Override
    public int getItemCount() {
        return levels.size() * 2; // svaki nivo = 2 ćelije (level + spacer) ili (spacer + level)
    }

    // block = position/2; ukoliko je block parni -> [level, spacer], inače -> [spacer, level]
    @Override
    public int getItemViewType(int position) {
        int block = position / 2;
        boolean blockIsEven = (block % 2 == 0);
        if (position % 2 == 0) {
            return blockIsEven ? TYPE_LEVEL : TYPE_SPACER;
        } else {
            return blockIsEven ? TYPE_SPACER : TYPE_LEVEL;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_LEVEL) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_level_cell, parent, false);
            return new LevelVH(v);
        } else {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_spacer, parent, false);
            return new SpacerVH(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (getItemViewType(position) == TYPE_LEVEL) {
            int levelIndex = position / 2;
            Level level = levels.get(levelIndex);
            LevelVH vh = (LevelVH) holder;
            vh.label.setText(level.label);

            if (level.completed) {
                vh.circle.setImageDrawable(ContextCompat.getDrawable(ctx, R.drawable.level_circle_active));
                vh.image.setImageDrawable(ContextCompat.getDrawable(ctx, R.drawable.check));
                vh.image.setScaleX(0.5f);
                vh.image.setScaleY(0.5f);
            } else if (level.current) {
                vh.circle.setImageDrawable(ContextCompat.getDrawable(ctx, R.drawable.level_circle_current));
                int resId = ctx.getResources().getIdentifier(userAvatar, "drawable", ctx.getPackageName());
                vh.image.setImageDrawable(ContextCompat.getDrawable(ctx, resId == 0 ? R.drawable.avatar_1 : resId));
            } else {
                vh.circle.setImageDrawable(ContextCompat.getDrawable(ctx, R.drawable.level_circle_inactive));
            }
        }
        // spacer nema binding
    }

    static class LevelVH extends RecyclerView.ViewHolder {
        ImageView circle;
        ImageView image;
        TextView label;

        LevelVH(View v) {
            super(v);
            circle = v.findViewById(R.id.levelCircle);
            image = v.findViewById(R.id.levelImage);
            label = v.findViewById(R.id.levelLabel);
        }
    }

    static class SpacerVH extends RecyclerView.ViewHolder {
        SpacerVH(View v) {
            super(v);
        }
    }
}

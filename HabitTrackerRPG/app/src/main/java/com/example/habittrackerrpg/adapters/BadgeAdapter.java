package com.example.habittrackerrpg.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;

import java.util.ArrayList;
import java.util.List;

public class BadgeAdapter extends RecyclerView.Adapter<BadgeAdapter.BadgeViewHolder> {
    private List<BadgeItem> badges;
    private Context context;

    public BadgeAdapter(Context context) {
        this.context = context;
        this.badges = new ArrayList<>();
    }

    @NonNull
    @Override
    public BadgeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_badge, parent, false);
        return new BadgeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BadgeViewHolder holder, int position) {
        BadgeItem badge = badges.get(position);
        holder.bind(badge);
    }

    @Override
    public int getItemCount() {
        return badges.size();
    }

    public void updateBadges(int totalBadges) {
        this.badges.clear();
        
        // Create badge items only for badges that are earned
        for (int i = 1; i <= totalBadges; i++) {
            BadgeItem badge = new BadgeItem(i);
            this.badges.add(badge);
        }
        
        notifyDataSetChanged();
    }

    static class BadgeItem {
        int level;

        BadgeItem(int level) {
            this.level = level;
        }
    }

    class BadgeViewHolder extends RecyclerView.ViewHolder {
        private ImageView badgeImage;
        private TextView badgeLevel;

        public BadgeViewHolder(@NonNull View itemView) {
            super(itemView);
            badgeImage = itemView.findViewById(R.id.badge_image);
            badgeLevel = itemView.findViewById(R.id.badge_level);
        }

        public void bind(BadgeItem badge) {
            // Set badge image based on level
            String imageName = "badge_" + badge.level;
            int resId = context.getResources().getIdentifier(imageName, "drawable", context.getPackageName());
            if (resId != 0) {
                badgeImage.setImageResource(resId);
            } else {
                // Fallback to badge_1 if image not found
                badgeImage.setImageResource(R.drawable.badge_1);
            }

            // Set badge level
            badgeLevel.setText(String.valueOf(badge.level));
        }
    }
}

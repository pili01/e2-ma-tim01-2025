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

    public void updateBadges(int bronzeBadges, int silverBadges, int goldBadges) {
        this.badges.clear();
        
        // Add bronze badges
        for (int i = 0; i < bronzeBadges; i++) {
            BadgeItem badge = new BadgeItem("bronze_badge", "Bronze");
            this.badges.add(badge);
        }
        
        // Add silver badges
        for (int i = 0; i < silverBadges; i++) {
            BadgeItem badge = new BadgeItem("silver_badge", "Silver");
            this.badges.add(badge);
        }
        
        // Add gold badges
        for (int i = 0; i < goldBadges; i++) {
            BadgeItem badge = new BadgeItem("gold_badge", "Gold");
            this.badges.add(badge);
        }
        
        notifyDataSetChanged();
    }

    static class BadgeItem {
        String imageUrl;
        String type;

        BadgeItem(String imageUrl, String type) {
            this.imageUrl = imageUrl;
            this.type = type;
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
            // Set badge image
            int resId = context.getResources().getIdentifier(badge.imageUrl, "drawable", context.getPackageName());
            if (resId != 0) {
                badgeImage.setImageResource(resId);
            } else {
                // Fallback to bronze_badge if image not found
                badgeImage.setImageResource(R.drawable.bronze_badge);
            }

            // Set badge type
            badgeLevel.setText(badge.type);
        }
    }
}
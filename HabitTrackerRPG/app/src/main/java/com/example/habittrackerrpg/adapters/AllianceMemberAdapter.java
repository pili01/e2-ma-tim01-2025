package com.example.habittrackerrpg.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.models.MemberProgress;

import java.util.ArrayList;
import java.util.List;

public class AllianceMemberAdapter extends RecyclerView.Adapter<AllianceMemberAdapter.MemberViewHolder> {
    private List<MemberProgress> members;
    private Context context;

    public AllianceMemberAdapter(Context context) {
        this.context = context;
        this.members = new ArrayList<>();
    }

    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_alliance_member, parent, false);
        return new MemberViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position) {
        MemberProgress member = members.get(position);
        holder.bind(member);
    }

    @Override
    public int getItemCount() {
        return members.size();
    }

    public void updateMembers(List<MemberProgress> newMembers) {
        this.members = newMembers != null ? newMembers : new ArrayList<>();
        notifyDataSetChanged();
    }

    static class MemberViewHolder extends RecyclerView.ViewHolder {
        private TextView memberNameText;
        private TextView shopPurchasesText;
        private TextView bossAttacksText;
        private TextView easyTasksText;
        private TextView hardTasksText;
        private TextView messageDaysText;
        private TextView noUnfinishedText;
        private TextView totalDamageText;

        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);
            memberNameText = itemView.findViewById(R.id.memberNameText);
            shopPurchasesText = itemView.findViewById(R.id.shopPurchasesText);
            bossAttacksText = itemView.findViewById(R.id.bossAttacksText);
            easyTasksText = itemView.findViewById(R.id.easyTasksText);
            hardTasksText = itemView.findViewById(R.id.hardTasksText);
            messageDaysText = itemView.findViewById(R.id.messageDaysText);
            noUnfinishedText = itemView.findViewById(R.id.noUnfinishedText);
            totalDamageText = itemView.findViewById(R.id.totalDamageText);
        }

        public void bind(MemberProgress member) {
            // Set member name (using userId as name for now - could be improved to show username)
            String displayName = "Member " + member.getUserId().substring(0, Math.min(8, member.getUserId().length()));
            memberNameText.setText(displayName);
            
            // Set progress data
            shopPurchasesText.setText("Shop: " + member.getShopPurchases() + "/5");
            bossAttacksText.setText("Boss: " + member.getSuccessfulBossAttacks() + "/10");
            easyTasksText.setText("Easy: " + member.getEasyTasksCompleted() + "/10");
            hardTasksText.setText("Hard: " + member.getHardTasksCompleted() + "/6");
            // Check if message was sent today
            boolean messageSentToday = checkIfMessageSentToday(member);
            if (messageSentToday) {
                messageDaysText.setText("Message Today: ✓");
                messageDaysText.setTextColor(itemView.getContext().getResources().getColor(android.R.color.holo_green_dark));
            } else {
                messageDaysText.setText("Message Today: ✗");
                messageDaysText.setTextColor(itemView.getContext().getResources().getColor(android.R.color.holo_red_dark));
            }
            
            if (member.isNoUnfinishedTasksBonus()) {
                noUnfinishedText.setText("No Unfinished: ✓");
                noUnfinishedText.setTextColor(itemView.getContext().getResources().getColor(android.R.color.holo_green_dark));
            } else {
                noUnfinishedText.setText("No Unfinished: ✗");
                noUnfinishedText.setTextColor(itemView.getContext().getResources().getColor(android.R.color.holo_red_dark));
            }
            
            totalDamageText.setText("Damage: " + member.getTotalDamageDealt() + " HP");
        }
        
        private boolean checkIfMessageSentToday(MemberProgress member) {
            long currentTime = System.currentTimeMillis();
            long lastMessageTime = member.getLastMessageTimestamp();
            long oneDayInMillis = 24 * 60 * 60 * 1000; // 24 hours in milliseconds
            
            if (lastMessageTime == 0) {
                return false; // No message ever sent
            }
            
            // Check if message was sent within last 24 hours
            return (currentTime - lastMessageTime) < oneDayInMillis;
        }
    }
}

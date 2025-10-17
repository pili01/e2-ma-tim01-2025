package com.example.habittrackerrpg.adapters;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.models.Alliance;
import com.example.habittrackerrpg.models.User;

import java.util.ArrayList;
import java.util.List;

public class FriendsAdapter extends RecyclerView.Adapter<FriendsAdapter.FriendViewHolder> {

    private List<User> friends = new ArrayList<>();
    private final OnFriendClickListener listener;
    private InviteListener inviteListener;
    private final String allianceId; // ID saveza, koristi se za pozivanje
    private Alliance alliance;

    public interface OnFriendClickListener {
        void onFriendClick(User user);
    }

    public interface InviteListener {
        void onInvite(User user);
    }

    public FriendsAdapter(String allianceId, OnFriendClickListener listener) {
        this.listener = listener;
        this.allianceId = allianceId;
    }

    public void setInviteListener(InviteListener listener) {
        this.inviteListener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submitList(List<User> friends) {
        this.friends = friends;
        notifyDataSetChanged();
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submitAlliance(Alliance alliance) {
        this.alliance = alliance;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FriendViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_friend, parent, false);
        return new FriendViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FriendViewHolder holder, int position) {
        User user = friends.get(position);
        holder.username.setText(user.getUsername());
        holder.itemView.setOnClickListener(v -> listener.onFriendClick(user));
        holder.avatar.setImageResource(
                holder.avatar.getContext().getResources().getIdentifier(
                        user.getAvatar(), "drawable", holder.avatar.getContext().getPackageName()
                )
        );
        // Prikaz dugmeta za poziv u savez
        if (holder.inviteButton != null) {
            if (inviteListener != null && (user.getAllianceId() == null || !user.getAllianceId().equals(allianceId))) {
                holder.inviteButton.setVisibility(View.VISIBLE);
                holder.inviteButton.setOnClickListener(v -> inviteListener.onInvite(user));
            } else {
                holder.inviteButton.setVisibility(View.GONE);
            }
        }
        if (holder.vlasnik_saveza != null && alliance != null) {
            if (user.getUid().equals(alliance.getLeaderId())) {
                holder.vlasnik_saveza.setVisibility(View.VISIBLE);
            } else {
                holder.vlasnik_saveza.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public int getItemCount() {
        return friends != null ? friends.size() : 0;
    }

    public static class FriendViewHolder extends RecyclerView.ViewHolder {
        ImageView avatar;
        TextView username;
        View inviteButton;
        TextView vlasnik_saveza;

        public FriendViewHolder(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.friend_avatar);
            username = itemView.findViewById(R.id.friend_username);
            inviteButton = itemView.findViewById(R.id.invite_button);
            vlasnik_saveza = itemView.findViewById(R.id.vlasnik_saveza);
        }
    }
}

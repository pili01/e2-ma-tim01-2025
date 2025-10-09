package com.example.habittrackerrpg.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.models.User;

import java.util.ArrayList;
import java.util.List;

public class FriendsAdapter extends RecyclerView.Adapter<FriendsAdapter.FriendViewHolder> {

    private List<User> friends = new ArrayList<>();
    private final OnFriendClickListener listener;

    public interface OnFriendClickListener {
        void onFriendClick(User user);
    }

    public FriendsAdapter(OnFriendClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<User> friends) {
        this.friends = friends;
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
    }

    @Override
    public int getItemCount() {
        return friends != null ? friends.size() : 0;
    }

    static class FriendViewHolder extends RecyclerView.ViewHolder {
        TextView username;
        ImageView avatar;

        FriendViewHolder(View itemView) {
            super(itemView);
            username = itemView.findViewById(R.id.friend_username);
            avatar = itemView.findViewById(R.id.friend_avatar);
        }
    }
}

package com.example.habittrackerrpg.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.enums.NotificationType;
import com.example.habittrackerrpg.models.Notification;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.NotificationViewHolder> {

    private List<Notification> notifications;
    private final OnMarkAsReadListener markAsReadListener;
    private final OnNotificationClickedListener notificationClickedListener;

    public interface OnMarkAsReadListener {
        void onMarkAsRead(String notificationId);
    }

    public interface OnNotificationClickedListener {
        void onNotificationClicked(String notificationId);
        void onAllianceInviteClicked(String inviteId, String allianceId, String allianceName, String fromUsername);
    }

    public NotificationsAdapter(OnMarkAsReadListener listener, OnNotificationClickedListener notificationClickedListener) {
        this.notificationClickedListener = notificationClickedListener;
        this.markAsReadListener = listener;
    }

    public void submitList(List<Notification> notifications) {
        this.notifications = notifications;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        Notification notification = notifications.get(position);
        holder.username.setText(notification.getFromUsername());
        holder.message.setText(notification.getMessage());
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
        holder.dateTime.setText(sdf.format(notification.getTimestamp()));
        holder.markAsRead.setImageResource(notification.isRead() ? R.drawable.ic_eye_closed : R.drawable.ic_eye_open);
        holder.notificaation.setBackgroundResource(notification.isRead() ? 0 : R.drawable.transparent_primary);
        holder.markAsRead.setOnClickListener(v -> {
            markAsReadListener.onMarkAsRead(notification.getId());
            notification.setRead(true);
            holder.markAsRead.setImageResource(notification.isRead() ? R.drawable.ic_eye_closed : R.drawable.ic_eye_open);
            holder.notificaation.setBackgroundResource(notification.isRead() ? 0 : R.drawable.transparent_primary);
        });
        holder.notificaation.setOnClickListener(v -> {
            if (!notification.isRead()) {
                markAsReadListener.onMarkAsRead(notification.getId());
                notification.setRead(true);
                holder.markAsRead.setImageResource(notification.isRead() ? R.drawable.ic_eye_closed : R.drawable.ic_eye_open);
                holder.notificaation.setBackgroundResource(notification.isRead() ? 0 : R.drawable.transparent_primary);
            }
            if (notification.getType() == NotificationType.FRIEND_REQUEST) {
                notificationClickedListener.onNotificationClicked(notification.getFromUserId());
            } else if (notification.getType() == NotificationType.ALLIANCE_INVITE) {
                // Extract alliance invite data from customData
                if (notification.getCustomData() != null) {
                    String inviteId = (String) notification.getCustomData().get("inviteId");
                    String allianceId = (String) notification.getCustomData().get("allianceId");
                    String allianceName = (String) notification.getCustomData().get("allianceName");
                    String fromUsername = notification.getFromUsername();
                    
                    if (inviteId != null && allianceId != null && allianceName != null) {
                        notificationClickedListener.onAllianceInviteClicked(inviteId, allianceId, allianceName, fromUsername);
                    }
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return notifications != null ? notifications.size() : 0;
    }

    static class NotificationViewHolder extends RecyclerView.ViewHolder {
        TextView username, message, dateTime;
        ImageButton markAsRead;
        LinearLayout notificaation;

        NotificationViewHolder(View itemView) {
            super(itemView);
            username = itemView.findViewById(R.id.notification_username);
            message = itemView.findViewById(R.id.notification_message);
            dateTime = itemView.findViewById(R.id.notification_date_time);
            markAsRead = itemView.findViewById(R.id.notification_mark_as_read);
            notificaation = itemView.findViewById(R.id.notification_item);
        }
    }
}

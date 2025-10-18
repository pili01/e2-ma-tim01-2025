package com.example.habittrackerrpg.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.example.habittrackerrpg.MainActivity;
import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.receivers.AllianceInviteActionReceiver;

import java.util.Map;

public class AllianceInviteNotificationService extends Service {
    private static final String TAG = "AllianceInviteService";
    private static final String CHANNEL_ID = "alliance_invite_notifications";
    private static final int NOTIFICATION_ID = 1001;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String title = intent.getStringExtra("title");
            String body = intent.getStringExtra("body");
            String allianceId = intent.getStringExtra("allianceId");
            String allianceName = intent.getStringExtra("allianceName");
            String inviteId = intent.getStringExtra("inviteId");
            String fromUsername = intent.getStringExtra("fromUsername");

            Log.d(TAG, "Starting alliance invite notification service");
            Log.d(TAG, "Title: " + title);
            Log.d(TAG, "Body: " + body);
            Log.d(TAG, "Alliance ID: " + allianceId);
            Log.d(TAG, "Invite ID: " + inviteId);

            // Create notification with action buttons
            Notification notification = createAllianceInviteNotification(
                    title, body, allianceId, allianceName, inviteId, fromUsername);

            // Start as foreground service to keep notification alive
            startForeground(NOTIFICATION_ID, notification);
        }

        return START_STICKY;
    }

    private Notification createAllianceInviteNotification(String title, String body, 
            String allianceId, String allianceName, String inviteId, String fromUsername) {
        
        // Main intent (when notification is tapped)
        Intent mainIntent = new Intent(this, MainActivity.class);
        mainIntent.putExtra("open_fragment", "notifications");
        PendingIntent mainPendingIntent = PendingIntent.getActivity(this, 0, mainIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        // Accept action
        Intent acceptIntent = new Intent(this, AllianceInviteActionReceiver.class);
        acceptIntent.setAction("ACCEPT_INVITE");
        acceptIntent.putExtra("inviteId", inviteId);
        acceptIntent.putExtra("allianceId", allianceId);
        acceptIntent.putExtra("allianceName", allianceName);
        acceptIntent.putExtra("fromUsername", fromUsername);

        PendingIntent acceptPendingIntent = PendingIntent.getBroadcast(this,
                (int) System.currentTimeMillis(), acceptIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        // Decline action
        Intent declineIntent = new Intent(this, AllianceInviteActionReceiver.class);
        declineIntent.setAction("DECLINE_INVITE");
        declineIntent.putExtra("inviteId", inviteId);
        declineIntent.putExtra("allianceId", allianceId);
        declineIntent.putExtra("allianceName", allianceName);
        declineIntent.putExtra("fromUsername", fromUsername);

        PendingIntent declinePendingIntent = PendingIntent.getBroadcast(this,
                (int) System.currentTimeMillis() + 1, declineIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title != null ? title : "Poziv u savez")
                .setContentText(body != null ? body : "Imate novi poziv u savez")
                .setContentIntent(mainPendingIntent)
                .setOngoing(true) // Make persistent
                .setAutoCancel(false) // Don't auto-cancel
                .setDeleteIntent(null) // Remove delete intent
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setShowWhen(true)
                .addAction(R.drawable.ic_check, "Prihvati", acceptPendingIntent)
                .addAction(R.drawable.ic_close, "Odbij", declinePendingIntent)
                .build();
    }

    private void createNotificationChannel() {
        CharSequence name = "Alliance Invite Notifications";
        String description = "Persistent notifications for alliance invites";
        int importance = NotificationManager.IMPORTANCE_HIGH;

        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
        channel.setDescription(description);
        channel.enableLights(true);
        channel.enableVibration(true);
        channel.setShowBadge(true);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        channel.setBypassDnd(true);

        NotificationManager notificationManager = getSystemService(NotificationManager.class);
        if (notificationManager != null) {
            notificationManager.createNotificationChannel(channel);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "Alliance invite notification service destroyed");
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    // Method to stop the service when invite is handled
    public static void stopService(Context context) {
        Intent serviceIntent = new Intent(context, AllianceInviteNotificationService.class);
        context.stopService(serviceIntent);
    }
}

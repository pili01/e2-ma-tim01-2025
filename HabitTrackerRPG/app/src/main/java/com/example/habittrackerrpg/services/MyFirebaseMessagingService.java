package com.example.habittrackerrpg.services;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.example.habittrackerrpg.receivers.AllianceInviteActionReceiver;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import com.example.habittrackerrpg.MainActivity;
import com.example.habittrackerrpg.R;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "MyFirebaseMsgService";
    private static final String CHANNEL_ID = "habit_tracker_notifications";

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        Log.d(TAG, "=== FCM MESSAGE RECEIVED ===");
        Log.d(TAG, "From: " + remoteMessage.getFrom());
        Log.d(TAG, "Message ID: " + remoteMessage.getMessageId());
        Log.d(TAG, "Message Type: " + remoteMessage.getMessageType());
        Log.d(TAG, "Sent Time: " + remoteMessage.getSentTime());
        Log.d(TAG, "App in foreground: " + isAppInForeground());

        // Handle data payload
        if (!remoteMessage.getData().isEmpty()) {
            Log.d(TAG, "Message data payload: " + remoteMessage.getData());
        } else {
            Log.d(TAG, "No data payload in message");
        }

        // Handle notification payload
        if (remoteMessage.getNotification() != null) {
            Log.d(TAG, "Message Notification Title: " + remoteMessage.getNotification().getTitle());
            Log.d(TAG, "Message Notification Body: " + remoteMessage.getNotification().getBody());
            
            RemoteMessage.Notification notification = remoteMessage.getNotification();
            sendNotification(notification.getTitle(), notification.getBody(), remoteMessage.getData(), notification);
        } else {
            Log.d(TAG, "No notification payload in message");
        }
        Log.d(TAG, "=== END FCM MESSAGE ===");
    }

    // Koristi se kada se FCM token osvježi
    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "=== FCM TOKEN REFRESHED ===");
        Log.d(TAG, "New token: " + token);

        // Send token to your server if needed
        sendRegistrationToServer(token);
        Log.d(TAG, "=== END TOKEN REFRESH ===");
    }

    private void sendRegistrationToServer(String token) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();
            FirebaseFirestore firestore = FirebaseFirestore.getInstance();

            firestore.collection("users").document(userId).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            Map<String, Object> userData = documentSnapshot.getData();
                            List<String> fcmTokens = new ArrayList<>();

                            // Get existing tokens or create new list
                            if (userData != null && userData.containsKey("fcmTokens")) {
                                Object existingTokens = userData.get("fcmTokens");
                                if (existingTokens instanceof List) {
                                    fcmTokens.addAll((List<String>) existingTokens);
                                }
                            }

                            // Add new token if not already present
                            if (!fcmTokens.contains(token)) {
                                fcmTokens.add(token);

                                Map<String, Object> updates = new HashMap<>();
                                updates.put("fcmTokens", fcmTokens);

                                firestore.collection("users").document(userId)
                                        .update(updates)
                                        .addOnSuccessListener(aVoid -> {
                                            Log.d(TAG, "FCM token refreshed and saved to Firestore for user: " + userId + ", total tokens: " + fcmTokens.size());
                                        })
                                        .addOnFailureListener(e -> {
                                            Log.e(TAG, "Error saving refreshed FCM token to Firestore", e);
                                        });
                            } else {
                                Log.d(TAG, "Refreshed FCM token already exists for user: " + userId);
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error getting user document for FCM token refresh", e);
                    });
        } else {
            Log.w(TAG, "User not logged in, cannot save FCM token");
        }
    }

    private void sendNotification(String title, String messageBody, Map<String, String> data, RemoteMessage.Notification notification) {
        Log.d(TAG, "sendNotification called with data: " + data);
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (data != null && data.containsKey("type") && "ALLIANCE_MESSAGE".equals(data.get("type"))) {
            intent.putExtra("open_fragment", "chat");
            Log.d(TAG, "Setting open_fragment to chat for ALLIANCE_MESSAGE");
        } else {
            intent.putExtra("open_fragment", "notifications");
            Log.d(TAG, "Setting open_fragment to notifications for other types");
        }

        // Use unique ID to prevent intent reuse
        int notificationId = (int) System.currentTimeMillis();
        PendingIntent pendingIntent = PendingIntent.getActivity(this, notificationId, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_ONE_SHOT);

        createNotificationChannel();

        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title != null ? title : "Habit Tracker RPG")
                .setContentText(messageBody)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                // Make notification persistent and show on lock screen
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                // Ensure notification appears even when device is in doze mode
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                // Use unique ID to prevent notification overwrites
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                // Show timestamp
                .setShowWhen(true);

        // Check if this is an alliance invite notification with action buttons
        if (data != null && data.containsKey("type") && "ALLIANCE_INVITE".equals(data.get("type"))) {
            Log.d(TAG, "Starting alliance invite notification service");
            startAllianceInviteService(data);
            return; // Don't show regular notification
        } else {
            Log.d(TAG, "Not an alliance invite notification. Type: " + (data != null ? data.get("type") : "null"));
        }

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        // Use the same ID as PendingIntent
        notificationManager.notify(notificationId, notificationBuilder.build());

        Log.d(TAG, "Notification sent with ID: " + notificationId);
    }

    private void startAllianceInviteService(Map<String, String> data) {
        Intent serviceIntent = new Intent(this, AllianceInviteNotificationService.class);
        serviceIntent.putExtra("title", "Poziv u savez");
        serviceIntent.putExtra("body", data.get("body"));
        serviceIntent.putExtra("allianceId", data.get("allianceId"));
        serviceIntent.putExtra("allianceName", data.get("allianceName"));
        serviceIntent.putExtra("inviteId", data.get("inviteId"));
        serviceIntent.putExtra("fromUsername", data.get("fromUsername"));
        
        startForegroundService(serviceIntent);
        Log.d(TAG, "Alliance invite notification service started");
    }

    private void addAllianceInviteActions(NotificationCompat.Builder builder, Map<String, String> data) {
        String allianceId = data.get("allianceId");
        String allianceName = data.get("allianceName");
        String inviteId = data.get("inviteId");
        String fromUsername = data.get("fromUsername");

        Log.d(TAG, "Adding alliance invite actions with data:");
        Log.d(TAG, "  Alliance ID: " + allianceId);
        Log.d(TAG, "  Alliance Name: " + allianceName);
        Log.d(TAG, "  Invite ID: " + inviteId);
        Log.d(TAG, "  From Username: " + fromUsername);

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

        PendingIntent declinePendingIntent = PendingIntent.getBroadcast(this,
                (int) System.currentTimeMillis() + 1, declineIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        // Add action buttons
        builder.addAction(R.drawable.ic_check, "Prihvati", acceptPendingIntent)
                .addAction(R.drawable.ic_close, "Odbij", declinePendingIntent);
    }

    private void createNotificationChannel() {
        CharSequence name = "Habit Tracker Notifications";
        String description = "Notifications for habit tracking and RPG elements";
        // HIGH importance ensures notifications appear even in doze mode
        int importance = NotificationManager.IMPORTANCE_HIGH;

        NotificationChannel channel = getNotificationChannel(name, importance, description);

        NotificationManager notificationManager = getSystemService(NotificationManager.class);
        if (notificationManager != null) {
            notificationManager.createNotificationChannel(channel);
        }
    }

    @NonNull
    private static NotificationChannel getNotificationChannel(CharSequence name, int importance, String description) {
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
        channel.setDescription(description);

        // Enable notifications even when device is in doze mode
        channel.enableLights(true);
        channel.enableVibration(true);
        channel.setShowBadge(true);
        channel.setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC);

        channel.setBypassDnd(true);
        return channel;
    }

    private boolean isAppInForeground() {
        android.app.ActivityManager activityManager = (android.app.ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (activityManager != null) {
            java.util.List<android.app.ActivityManager.RunningAppProcessInfo> runningProcesses = activityManager.getRunningAppProcesses();
            if (runningProcesses != null) {
                for (android.app.ActivityManager.RunningAppProcessInfo processInfo : runningProcesses) {
                    if (processInfo.processName.equals(getPackageName())) {
                        return processInfo.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND;
                    }
                }
            }
        }
        return false;
    }
}

package com.example.habittrackerrpg.services;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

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
            sendNotification(notification.getTitle(), notification.getBody());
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

    private void sendNotification(String title, String messageBody) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("open_fragment", "notifications");

        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        createNotificationChannel();

        // Create notification with better offline handling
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

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        // Use timestamp as unique ID to prevent overwrites
        int notificationId = (int) System.currentTimeMillis();
        notificationManager.notify(notificationId, notificationBuilder.build());

        Log.d(TAG, "Notification sent with ID: " + notificationId);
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
}

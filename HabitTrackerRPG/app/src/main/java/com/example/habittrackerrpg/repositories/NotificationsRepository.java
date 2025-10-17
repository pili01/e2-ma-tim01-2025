package com.example.habittrackerrpg.repositories;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.BuildConfig;
import com.example.habittrackerrpg.enums.NotificationType;
import com.example.habittrackerrpg.models.Notification;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.gson.Gson;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class NotificationsRepository {
    private static final String TAG = "NotificationsRepository";
    private static final String BACKEND_URL = BuildConfig.BACKEND_URL;
    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private final OkHttpClient httpClient;
    private final Gson gson;
    private final MutableLiveData<List<Notification>> notificationsLiveData;
    private final MutableLiveData<String> errorLiveData;

    @Inject
    public NotificationsRepository() {
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        httpClient = new OkHttpClient();
        gson = new Gson();
        notificationsLiveData = new MutableLiveData<>();
        errorLiveData = new MutableLiveData<>();
    }

    public void fetchNotifications() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            db.collection("notifications")
                    .whereEqualTo("toUserId", uid)
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        List<Notification> notifications = querySnapshot.toObjects(Notification.class);
                        notificationsLiveData.setValue(notifications);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error fetching notifications: ", e);
                        errorLiveData.setValue("Error fetching notifications: " + e.getMessage());
                    });
        } else {
            errorLiveData.setValue("No authenticated user.");
        }
    }

    public void markAsRead(String notificationId) {
        db.collection("notifications")
                .document(notificationId)
                .update("read", true)
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error marking notification as read: ", e);
                    errorLiveData.setValue("Error marking notification as read: " + e.getMessage());
                });
    }

    public MutableLiveData<List<Notification>> getNotificationsLiveData() {
        return notificationsLiveData;
    }

    public MutableLiveData<String> getErrorLiveData() {
        return errorLiveData;
    }

    public void sendNotification(String toUserId, String fromUsername, String message, NotificationType type) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String fromUserId = fUser.getUid();

            Notification notification = new Notification();
            notification.setFromUserId(fromUserId);
            notification.setFromUsername(fromUsername);
            notification.setToUserId(toUserId);
            notification.setMessage(message);
            notification.setType(type);
            notification.setTimestamp(new java.util.Date());
            notification.setRead(false);
            db.collection("notifications")
                    .add(notification)
                    .addOnSuccessListener(documentReference -> {
                        String generatedId = documentReference.getId();
                        notification.setId(generatedId);
                        // Optionally update the document with the ID field
                        documentReference.update("id", generatedId);
                        sendPushNotification(toUserId, message, type);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error sending notification: ", e);
                        errorLiveData.setValue("Error sending notification: " + e.getMessage());
                    });
        } else {
            errorLiveData.setValue("No authenticated user.");
        }
    }

    private void sendPushNotification(String toUserId, String message, NotificationType type) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", toUserId);
        data.put("title", type.getDisplayName());
        data.put("body", message);
        data.put("type", type.toString());

        // Convert to JSON
        String json = gson.toJson(data);

        // Create HTTP request
        RequestBody requestBody = RequestBody.create(
                MediaType.parse("application/json"),
                json
        );

        Request request = new Request.Builder()
                .url(BACKEND_URL + "/send-notification-to-user")
                .post(requestBody)
                .addHeader("Content-Type", "application/json")
                .build();

        // Send HTTP request
        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e(TAG, "Error sending push notification", e);
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (response.isSuccessful()) {
                    Log.d(TAG, "Push notification sent successfully");
                } else {
                    Log.e(TAG, "Failed to send push notification. Response: " + response.code());
                }
                response.close();
            }
        });
    }
}

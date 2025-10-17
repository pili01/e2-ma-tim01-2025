package com.example.habittrackerrpg.repositories;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.models.AllianceMessage;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

@Singleton
public class AllianceChatRepository {
    private static final String TAG = "AllianceChatRepository";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private final OkHttpClient httpClient;

    private final MutableLiveData<List<AllianceMessage>> messagesLiveData = new MutableLiveData<>();
    private ListenerRegistration listenerRegistration;

    @Inject
    public AllianceChatRepository() {
        this.auth = FirebaseAuth.getInstance();
        this.db = FirebaseFirestore.getInstance();
        this.httpClient = new OkHttpClient();
    }

    public LiveData<List<AllianceMessage>> getMessagesLiveData() {
        return messagesLiveData;
    }

    public void listenForMessages(String allianceId) {
        detachListener();
        CollectionReference chatRef = db.collection("alliances")
                .document(allianceId)
                .collection("messages");

        listenerRegistration = chatRef
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((querySnapshot, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Listen failed:", e);
                        return;
                    }
                    if (querySnapshot == null) return;
                    List<AllianceMessage> items = querySnapshot.toObjects(AllianceMessage.class);
                    messagesLiveData.postValue(items);
                });
    }

    public void sendMessage(String allianceId, String senderId, String senderUsername, String text) {
        if (text == null || text.trim().isEmpty()) return;
        Map<String, Object> data = new HashMap<>();
        data.put("allianceId", allianceId);
        data.put("senderId", senderId);
        data.put("senderUsername", senderUsername);
        data.put("text", text.trim());
        data.put("timestamp", Timestamp.now());

        db.collection("alliances")
                .document(allianceId)
                .collection("messages")
                .add(data)
                .addOnSuccessListener(docRef -> notifyAllianceMembers(allianceId, senderUsername, text))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to send message", e));
    }

    private void notifyAllianceMembers(String allianceId, String senderUsername, String text) {
        // Backend will fan-out to all members based on allianceId
        try {
            String backendUrl = com.example.habittrackerrpg.BuildConfig.BACKEND_URL;
            if (backendUrl == null || backendUrl.isEmpty()) return;
            String url = backendUrl + "/send-notification-to-alliance"; // We will add this route in Node server
            String json = "{\"allianceId\":\"" + allianceId + "\",\"title\":\"Nova poruka u savezu\",\"body\":\"" +
                    escapeJson(senderUsername + ": " + text) + "\",\"type\":\"ALLIANCE_MESSAGE\",\"senderUsername\":\"" + senderUsername + "\"}";

            RequestBody body = RequestBody.create(json, JSON);
            Request request = new Request.Builder().url(url).post(body).build();
            httpClient.newCall(request).enqueue(new okhttp3.Callback() {
                @Override
                public void onFailure(@NonNull okhttp3.Call call, @NonNull IOException e) {
                    Log.e(TAG, "Notify failed", e);
                }

                @Override
                public void onResponse(@NonNull okhttp3.Call call, @NonNull Response response) {
                    response.close();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Notification error", e);
        }
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public void detachListener() {
        if (listenerRegistration != null) {
            listenerRegistration.remove();
            listenerRegistration = null;
        }
    }
}



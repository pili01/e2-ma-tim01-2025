package com.example.habittrackerrpg.repositories;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.enums.RequestResponseStatus;
import com.example.habittrackerrpg.models.FriendRequest;
import com.example.habittrackerrpg.models.Statistic;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.models.XPProgress;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class FriendsRepository {
    private static final String TAG = "FriendsRepository";
    private final FirebaseAuth auth;
    private final MutableLiveData<List<FriendRequest>> requestsLiveData;
    private final MutableLiveData<List<User>> searchLiveData;
    private final MutableLiveData<List<User>> friendsLiveData;
    private final MutableLiveData<String> requestSentLiveData;
    private final MutableLiveData<RequestResponseStatus> requestSentToUserLiveData;
    private final MutableLiveData<String> errorLiveData;
    private final FirebaseFirestore db;

    @Inject
    public FriendsRepository() {
        auth = FirebaseAuth.getInstance();
        requestsLiveData = new MutableLiveData<>();
        requestSentLiveData = new MutableLiveData<>();
        friendsLiveData = new MutableLiveData<>();
        errorLiveData = new MutableLiveData<>();
        searchLiveData = new MutableLiveData<>();
        requestSentToUserLiveData = new MutableLiveData<>();
        db = FirebaseFirestore.getInstance();
    }

    public void searchForUsers(String query) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            Query userQuery = db.collection("users")
                    .whereGreaterThanOrEqualTo("username", query)
                    .whereLessThanOrEqualTo("username", query + '\uf8ff')
                    .limit(10);
            userQuery.get().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    List<User> users = task.getResult().toObjects(User.class);
                    // Exclude current user from results
                    users.removeIf(user -> Objects.equals(user.getUid(), uid));
                    searchLiveData.setValue(users);
                } else {
                    Log.e(TAG, "Error searching users: ", task.getException());
                    errorLiveData.setValue("Error searching users: " + task.getException().getMessage());
                }
            });
        } else {
            errorLiveData.setValue("No authenticated user.");
        }
    }

    public void fetchFriendRequests() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            db.collection("friend_requests")
                    .whereEqualTo("toUid", uid)
                    .whereEqualTo("status", "pending")
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            List<FriendRequest> requests = task.getResult().toObjects(FriendRequest.class);
                            requestsLiveData.setValue(requests);
                        } else {
                            Log.e(TAG, "Error fetching friend requests: ", task.getException());
                            errorLiveData.setValue("Error fetching friend requests: " + task.getException().getMessage());
                        }
                    });
        } else {
            errorLiveData.setValue("No authenticated user.");
        }
    }

    public void sendFriendRequest(String toUid) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String fromUid = fUser.getUid();
            if (fromUid.equals(toUid)) {
                errorLiveData.setValue("You cannot send a friend request to yourself.");
                return;
            }
            Map<String, Object> request = new HashMap<>();
            request.put("fromUid", fromUid);
            request.put("toUid", toUid);
            request.put("status", "pending");
            request.put("timestamp", new Date());
            db.collection("friend_requests")
                    .add(request)
                    .addOnSuccessListener(documentReference -> {
                        requestSentLiveData.setValue("Friend request sent.");
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error sending friend request: ", e);
                        errorLiveData.setValue("Error sending friend request: " + e.getMessage());
                    });
        } else {
            errorLiveData.setValue("No authenticated user.");
        }
    }

    public void checkIfRequestPending(String otherUid) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String myUid = fUser.getUid();

            // Query: I sent to other
            Query sentQuery = db.collection("friend_requests")
                    .whereEqualTo("fromUid", myUid)
                    .whereEqualTo("toUid", otherUid)
                    .whereEqualTo("status", "pending");

            // Query: Other sent to me
            Query receivedQuery = db.collection("friend_requests")
                    .whereEqualTo("fromUid", otherUid)
                    .whereEqualTo("toUid", myUid)
                    .whereEqualTo("status", "pending");

            sentQuery.get().addOnCompleteListener(sentTask -> {
                if (sentTask.isSuccessful()) {
                    boolean sentPending = !sentTask.getResult().isEmpty();
                    receivedQuery.get().addOnCompleteListener(receivedTask -> {
                        if (receivedTask.isSuccessful()) {
                            boolean receivedPending = !receivedTask.getResult().isEmpty();
                            if (sentPending) {
                                requestSentToUserLiveData.setValue(RequestResponseStatus.SENT);
                            } else if (receivedPending) {
                                requestSentToUserLiveData.setValue(RequestResponseStatus.RECEIVED);
                            } else {
                                requestSentToUserLiveData.setValue(RequestResponseStatus.NONE);
                            }
                        } else {
                            Log.e(TAG, "Error checking received request: ", receivedTask.getException());
                            errorLiveData.setValue("Error checking received request: " + receivedTask.getException().getMessage());
                        }
                    });
                } else {
                    Log.e(TAG, "Error checking sent request: ", sentTask.getException());
                    errorLiveData.setValue("Error checking sent request: " + sentTask.getException().getMessage());
                }
            });
        } else {
            errorLiveData.setValue("No authenticated user.");
        }
    }

    public void acceptFriendRequest(String requestId) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            db.collection("friend_requests")
                    .whereEqualTo("toUid", uid)
                    .whereEqualTo("fromUid", requestId)
                    .whereEqualTo("status", "pending")
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            doc.getReference().update("status", "accepted");
                            String fromUid = doc.getString("fromUid");
                            String toUid = doc.getString("toUid");
                            if (fromUid != null && toUid != null) {
                                db.collection("users")
                                        .document(fromUid)
                                        .update("friends", FieldValue.arrayUnion(toUid));
                                db.collection("users")
                                        .document(toUid)
                                        .update("friends", FieldValue.arrayUnion(fromUid));
                                requestSentLiveData.setValue("Friend request accepted.");
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error accepting friend request: ", e);
                        errorLiveData.setValue("Error accepting friend request: " + e.getMessage());
                    });
        } else {
            errorLiveData.setValue("No authenticated user.");
        }
    }

    public void fetchFriends() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            db.collection("users")
                    .document(uid)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        User currentUser = documentSnapshot.toObject(User.class);
                        if (currentUser != null && currentUser.getFriends() != null && !currentUser.getFriends().isEmpty()) {
                            db.collection("users")
                                    .whereIn("uid", currentUser.getFriends())
                                    .get()
                                    .addOnSuccessListener(querySnapshot -> {
                                        List<User> friends = querySnapshot.toObjects(User.class);
                                        friendsLiveData.setValue(friends);
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "Error fetching friends: ", e);
                                        errorLiveData.setValue("Error fetching friends: " + e.getMessage());
                                    });
                        } else {
                            friendsLiveData.setValue(List.of()); // No friends
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error fetching user data: ", e);
                        errorLiveData.setValue("Error fetching user data: " + e.getMessage());
                    });
        } else {
            errorLiveData.setValue("No authenticated user.");
        }
    }


    public void clearMessages() {
        requestSentLiveData.setValue(null);
        requestSentToUserLiveData.setValue(null);
        errorLiveData.setValue(null);
        searchLiveData.setValue(null);
        requestsLiveData.setValue(null);
        friendsLiveData.setValue(null);
    }

    public MutableLiveData<List<FriendRequest>> getRequestsLiveData() {
        return requestsLiveData;
    }

    public MutableLiveData<List<User>> getFriendsLiveData() {
        return friendsLiveData;
    }

    public MutableLiveData<String> getRequestSentLiveData() {
        return requestSentLiveData;
    }

    public MutableLiveData<String> getErrorLiveData() {
        return errorLiveData;
    }

    public MutableLiveData<List<User>> getSearchLiveData() {
        return searchLiveData;
    }

    public MutableLiveData<RequestResponseStatus> getRequestSentToUserLiveData() {
        return requestSentToUserLiveData;
    }

}

package com.example.habittrackerrpg.repositories;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.models.Alliance;
import com.example.habittrackerrpg.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.example.habittrackerrpg.repositories.NotificationsRepository;

import java.util.List;
import java.util.ArrayList;
import java.util.function.Consumer;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class AllianceRepository {
    private static final String TAG = "AllianceRepository";
    private final FirebaseAuth auth;
    private final MutableLiveData<Boolean> allianceCreatedLiveData;
    private final MutableLiveData<String> errorLiveData;
    private final FirebaseFirestore db;
    private final MutableLiveData<Boolean> updateUserLiveDataFromAllianceRepository;
    private final NotificationsRepository notificationsRepository;

    @Inject
    public AllianceRepository(NotificationsRepository notificationsRepository) {
        auth = FirebaseAuth.getInstance();
        allianceCreatedLiveData = new MutableLiveData<>();
        updateUserLiveDataFromAllianceRepository = new MutableLiveData<>();

        errorLiveData = new MutableLiveData<>();
        db = FirebaseFirestore.getInstance();
        this.notificationsRepository = notificationsRepository;
    }

    public MutableLiveData<Boolean> getUpdateUserLiveData() {
        return updateUserLiveDataFromAllianceRepository;
    }

    public void createAlliance(String allianceId, String allianceName) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            Alliance alliance = new Alliance(allianceId, allianceName, uid, true);
            db.collection("alliances")
                    .document(allianceId)
                    .set(alliance)
                    .addOnSuccessListener(aVoid -> {
                        // Update user's allianceId
                        db.collection("users")
                                .document(uid)
                                .update("allianceId", allianceId)
                                .addOnSuccessListener(aVoid1 -> {
                                    updateUserLiveDataFromAllianceRepository.setValue(true);
                                    allianceCreatedLiveData.setValue(true);
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Greška pri ažuriranju allianceId korisnika: ", e);
                                    errorLiveData.setValue("Greška pri ažuriranju allianceId korisnika: " + e.getMessage());
                                });
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Greška pri kreiranju saveza: ", e);
                        errorLiveData.setValue("Greška pri kreiranju saveza: " + e.getMessage());
                    });
        } else {
            errorLiveData.setValue("Nema prijavljenog korisnika.");
        }
    }

    public LiveData<Boolean> getAllianceCreatedLiveData() {
        return allianceCreatedLiveData;
    }

    public void getAlliance(String allianceId, Consumer<Alliance> callback) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            db.collection("alliances")
                    .document(allianceId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            Alliance fetchedAlliance = documentSnapshot.toObject(Alliance.class);
                            if (fetchedAlliance != null && fetchedAlliance.getActive()) {
                                callback.accept(fetchedAlliance);
                            } else {
                                errorLiveData.setValue("Savez nije pronađen ili nije aktivan.");
                            }
                        } else {
                            errorLiveData.setValue("Savez nije pronađen.");
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Greška pri preuzimanju saveza: ", e);
                        errorLiveData.setValue("Greška pri preuzimanju saveza: " + e.getMessage());
                    });
        } else {
            errorLiveData.setValue("Nema prijavljenog korisnika.");
        }
    }

    public void getAllianceMembers(String allianceId, Consumer<List<User>> callback) {
        List<User> members = new ArrayList<>();
        callback.accept(members);
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            db.collection("users")
                    .whereEqualTo("allianceId", allianceId)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        for (var doc : queryDocumentSnapshots) {
                            User user = doc.toObject(User.class);
                            members.add(user);
                        }
                        callback.accept(members);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Greška pri preuzimanju članova saveza: ", e);
                        errorLiveData.setValue("Greška pri preuzimanju članova saveza: " + e.getMessage());
                    });
        } else {
            errorLiveData.setValue("Nema prijavljenog korisnika.");
        }
    }

    public void searchUsers(String query, Consumer<List<User>> callback) {
        List<User> users = new ArrayList<>();
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            db.collection("users")
                    .whereGreaterThanOrEqualTo("username", query)
                    .whereLessThanOrEqualTo("username", query + "\uf8ff")
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        for (var doc : queryDocumentSnapshots) {
                            User user = doc.toObject(User.class);
                            users.add(user);
                        }
                        callback.accept(users);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Greška pri pretrazi korisnika: ", e);
                        errorLiveData.setValue("Greška pri pretrazi korisnika: " + e.getMessage());
                        callback.accept(users);
                    });
        } else {
            errorLiveData.setValue("Nema prijavljenog korisnika.");
        }
    }

    public void inviteToAlliance(String allianceId, String userId, Consumer<String> callback, Consumer<String> invitedUserCallback) {
        db.collection("alliance_invites")
                .whereEqualTo("allianceId", allianceId)
                .whereEqualTo("userId", userId)
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        callback.accept("Zahtjev je već poslat ovom korisniku.");
                    } else {
                        // Kreiraj podatke za poziv
                        java.util.Map<String, Object> invite = new java.util.HashMap<>();
                        invite.put("allianceId", allianceId);
                        invite.put("userId", userId);
                        invite.put("status", "pending");
                        invite.put("timestamp", System.currentTimeMillis());
                        db.collection("alliance_invites")
                                .add(invite)
                                .addOnSuccessListener(documentReference -> {
                                    callback.accept("Korisnik je uspješno pozvan u savez.");
                                    invitedUserCallback.accept(userId);

                                    // Send notification to invited user
                                    sendAllianceInviteNotification(userId, allianceId, documentReference.getId());
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Greška pri slanju poziva u savez: ", e);
                                    errorLiveData.setValue("Greška pri slanju poziva u savez: " + e.getMessage());
                                    callback.accept("Greška pri slanju poziva: " + e.getMessage());
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Greška pri proveri postojećeg poziva: ", e);
                    errorLiveData.setValue("Greška pri proveri postojećeg poziva: " + e.getMessage());
                    callback.accept("Greška pri proveri poziva: " + e.getMessage());
                });
    }

    public void disbandAlliance(String allianceId, Consumer<String> callback) {
        assert auth.getCurrentUser() != null;
        checkCanUserDisband(allianceId, auth.getCurrentUser().getUid(), canDisband -> {
            if (canDisband) {
                proceedToDisband(allianceId, callback);
            } else {
                errorLiveData.setValue("Samo vođa saveza može ukinuti savez.");
            }
        });
    }

    private void proceedToDisband(String allianceId, Consumer<String> callback) {
        assert auth.getCurrentUser() != null;
        checkCanUserLeave(allianceId, auth.getCurrentUser().getUid(), canLeave -> {
            if (canLeave) {
                deactivateAlliance(allianceId, callback);
            } else {
                errorLiveData.setValue("Ne možete ukinuti savez dok postoje aktivne specijalne misije.");
            }
        });
    }

    private void deactivateAlliance(String allianceId, Consumer<String> callback) {
        db.collection("alliances")
                .document(allianceId)
                .update("active", false)
                .addOnSuccessListener(aVoid -> {
                    // Dohvati sve korisnike sa tim allianceId
                    db.collection("users")
                            .whereEqualTo("allianceId", allianceId)
                            .get()
                            .addOnSuccessListener(queryDocumentSnapshots -> {
                                for (var doc : queryDocumentSnapshots) {
                                    db.collection("users")
                                            .document(doc.getId())
                                            .update("allianceId", null);
                                }
                                callback.accept("Savez je uspešno ukinut.");
                                updateUserLiveDataFromAllianceRepository.setValue(true);
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Greška pri uklanjanju allianceId iz korisnika: ", e);
                                errorLiveData.setValue("Greška pri uklanjanju allianceId iz korisnika: " + e.getMessage());
                                callback.accept("Savez je ukinut, ali korisnici nisu ažurirani.");
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Greška pri ukidanju saveza: ", e);
                    errorLiveData.setValue("Greška pri ukidanju saveza: " + e.getMessage());
                });
    }

    public void leaveAlliance(String allianceId, String userId, Consumer<String> callback) {
        assert auth.getCurrentUser() != null;
        checkCanUserLeave(allianceId, auth.getCurrentUser().getUid(), canLeave -> {
            if (canLeave) {
                db.collection("users")
                        .document(userId)
                        .update("allianceId", null)
                        .addOnSuccessListener(aVoid -> {
                            callback.accept("Uspešno ste napustili savez.");
                            updateUserLiveDataFromAllianceRepository.setValue(true);
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Greška pri napuštanju saveza: ", e);
                            errorLiveData.setValue("Greška pri napuštanju saveza: " + e.getMessage());
                        });
            } else {
                errorLiveData.setValue("Ne možete napustiti savez dok postoje aktivne specijalne misije.");
            }
        });
    }

    public MutableLiveData<String> getErrorLiveData() {
        return errorLiveData;
    }

    public void checkCanUserLeave(String allianceId, String userId, Consumer<Boolean> callback) {
        db.collection("special_missions")
                .whereEqualTo("allianceId", allianceId)
                .whereEqualTo("active", true)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    boolean canLeave = queryDocumentSnapshots.isEmpty();
                    callback.accept(canLeave);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Greška pri proveri specijalnih misija: ", e);
                    errorLiveData.setValue("Greška pri proveri specijalnih misija: " + e.getMessage());
                    callback.accept(false);
                });
    }

    public void checkCanUserDisband(String allianceId, String userId, Consumer<Boolean> callback) {
        db.collection("alliances")
                .whereEqualTo("id", allianceId)
                .whereEqualTo("leaderId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    boolean canDisband = !queryDocumentSnapshots.isEmpty();
                    callback.accept(canDisband);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Greška pri proveri vođe saveza: ", e);
                    errorLiveData.setValue("Greška pri proveri vođe saveza: " + e.getMessage());
                    callback.accept(false);
                });
    }

    // Handle alliance invite response
    public void respondToAllianceInvite(String inviteId, String userId, boolean accepted, Consumer<String> callback) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser == null) {
            callback.accept("Nema prijavljenog korisnika.");
            return;
        }

        String currentUserId = fUser.getUid();

        // Check if user is already in an alliance
        db.collection("users").document(currentUserId).get()
                .addOnSuccessListener(userDoc -> {
                    if (userDoc.exists()) {
                        String currentAllianceId = userDoc.getString("allianceId");

                        if (accepted) {
                            // Check if user can leave current alliance (no active missions)
                            if (currentAllianceId != null && !currentAllianceId.isEmpty()) {
                                checkCanUserLeave(currentAllianceId, currentUserId, canLeave -> {
                                    if (!canLeave) {
                                        callback.accept("Ne možete napustiti trenutni savez dok postoje aktivne specijalne misije.");
                                    } else {
                                        proceedWithInviteResponse(inviteId, userId, accepted, currentAllianceId, callback);
                                    }
                                });
                            } else {
                                proceedWithInviteResponse(inviteId, userId, accepted, null, callback);
                            }
                        } else {
                            // Just decline the invite
                            updateInviteStatus(inviteId, "declined", callback);
                        }
                    } else {
                        callback.accept("Korisnik nije pronađen.");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Greška pri dohvatanju korisnika: ", e);
                    callback.accept("Greška pri dohvatanju podataka korisnika: " + e.getMessage());
                });
    }

    private void proceedWithInviteResponse(String inviteId, String userId, boolean accepted, String currentAllianceId, Consumer<String> callback) {
        // Null check for inviteId
        if (inviteId == null || inviteId.isEmpty()) {
            callback.accept("Greška: ID poziva je null ili prazan.");
            return;
        }

        // Get invite details
        db.collection("alliance_invites").document(inviteId).get()
                .addOnSuccessListener(inviteDoc -> {
                    if (!inviteDoc.exists()) {
                        callback.accept("Poziv nije pronađen.");
                        return;
                    }

                    String allianceId = inviteDoc.getString("allianceId");
                    String invitedUserId = inviteDoc.getString("userId");

                    if (!userId.equals(invitedUserId)) {
                        callback.accept("Nemate dozvolu da odgovorite na ovaj poziv.");
                        return;
                    }

                    if (inviteDoc.getString("status").equals("accepted")) {
                        callback.accept("Već ste prihvatili ovaj poziv.");
                        return;
                    }

                    if (inviteDoc.getString("status").equals("declined")) {
                        callback.accept("Već ste odbili ovaj poziv.");
                        return;
                    }

                    if (accepted) {
                        // Leave current alliance if exists
                        if (currentAllianceId != null && !currentAllianceId.isEmpty()) {
                            db.collection("users").document(userId).update("allianceId", null)
                                    .addOnSuccessListener(aVoid -> {
                                        joinNewAlliance(allianceId, userId, inviteId, callback);
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "Greška pri napuštanju trenutnog saveza: ", e);
                                        callback.accept("Greška pri napuštanju trenutnog saveza: " + e.getMessage());
                                    });
                        } else {
                            joinNewAlliance(allianceId, userId, inviteId, callback);
                        }
                    } else {
                        updateInviteStatus(inviteId, "declined", callback);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Greška pri dohvatanju poziva: ", e);
                    callback.accept("Greška pri dohvatanju poziva: " + e.getMessage());
                });
    }

    private void joinNewAlliance(String allianceId, String userId, String inviteId, Consumer<String> callback) {
        // Add user to new alliance
        db.collection("users").document(userId).update("allianceId", allianceId)
                .addOnSuccessListener(aVoid -> {
                    // Update invite status
                    updateInviteStatus(inviteId, "accepted", callback);

                    // Notify alliance creator
                    notifyAllianceCreator(allianceId, userId);

                    updateUserLiveDataFromAllianceRepository.setValue(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Greška pri pridruživanju savezu: ", e);
                    callback.accept("Greška pri pridruživanju savezu: " + e.getMessage());
                });
    }

    private void updateInviteStatus(String inviteId, String status, Consumer<String> callback) {
        // Null check for inviteId
        if (inviteId == null || inviteId.isEmpty()) {
            callback.accept("Greška: ID poziva je null ili prazan.");
            return;
        }

        db.collection("alliance_invites").document(inviteId).update("status", status)
                .addOnSuccessListener(aVoid -> {
                    String message = status.equals("accepted") ? "Uspešno ste se pridružili savezu." : "Poziv je odbijen.";
                    callback.accept(message);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Greška pri ažuriranju statusa poziva: ", e);
                    callback.accept("Greška pri ažuriranju statusa poziva: " + e.getMessage());
                });
    }

    private void notifyAllianceCreator(String allianceId, String newMemberId) {
        // Get alliance details
        db.collection("alliances").document(allianceId).get()
                .addOnSuccessListener(allianceDoc -> {
                    if (allianceDoc.exists()) {
                        String creatorId = allianceDoc.getString("leaderId");
                        String allianceName = allianceDoc.getString("name");

                        // Get new member details
                        db.collection("users").document(newMemberId).get()
                                .addOnSuccessListener(memberDoc -> {
                                    if (memberDoc.exists()) {
                                        String memberUsername = memberDoc.getString("username");

                                        // Send notification to alliance creator
                                        if (creatorId != null && !creatorId.equals(newMemberId)) {
                                            notificationsRepository.sendAllianceJoinNotification(creatorId, memberUsername, allianceName);
                                            Log.d(TAG, "New member " + memberUsername + " joined alliance " + allianceName + ". Creator: " + creatorId);
                                        }
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Greška pri dohvatanju podataka novog člana: ", e);
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Greška pri dohvatanju podataka saveza: ", e);
                });
    }

    public void getAllianceCreatorId(String allianceId, Consumer<String> callback) {
        db.collection("alliances").document(allianceId).get()
                .addOnSuccessListener(allianceDoc -> {
                    if (allianceDoc.exists()) {
                        String creatorId = allianceDoc.getString("leaderId");
                        callback.accept(creatorId);
                    } else {
                        callback.accept(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting alliance creator ID: ", e);
                    callback.accept(null);
                });
    }

    private void sendAllianceInviteNotification(String userId, String allianceId, String inviteId) {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser != null) {
            // Get current user's username and alliance name
            db.collection("users").document(currentUser.getUid()).get()
                    .addOnSuccessListener(userDoc -> {
                        if (userDoc.exists()) {
                            String fromUsername = userDoc.getString("username");

                            // Get alliance name
                            db.collection("alliances").document(allianceId).get()
                                    .addOnSuccessListener(allianceDoc -> {
                                        if (allianceDoc.exists()) {
                                            String allianceName = allianceDoc.getString("name");

                                            // Send notification
                                            notificationsRepository.sendAllianceInviteNotification(userId, fromUsername, allianceName, allianceId, inviteId);
                                        }
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "Error getting alliance details for notification: ", e);
                                    });
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error getting current user details for notification: ", e);
                    });
        }
    }

    public void clearMessages() {
        allianceCreatedLiveData.setValue(null);
        updateUserLiveDataFromAllianceRepository.setValue(null);
        errorLiveData.setValue(null);
    }
}

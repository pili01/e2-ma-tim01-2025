package com.example.habittrackerrpg.repositories;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.models.MemberProgress;
import com.example.habittrackerrpg.models.SpecialMission;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Transaction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class SpecialMissionRepository {
    private static final String TAG = "SpecialMissionRepository";
    private final FirebaseFirestore db;
    private final MutableLiveData<SpecialMission> currentMissionLiveData;
    private final MutableLiveData<String> errorLiveData;
    private final MutableLiveData<Boolean> missionUpdatedLiveData;
    private final MutableLiveData<Boolean> missionCreatedLiveData;
    private final MutableLiveData<Boolean> leaderHasActiveMissionLiveData;

    @Inject
    public SpecialMissionRepository() {
        this.db = FirebaseFirestore.getInstance();
        this.currentMissionLiveData = new MutableLiveData<>();
        this.errorLiveData = new MutableLiveData<>();
        this.missionUpdatedLiveData = new MutableLiveData<>();
        this.missionCreatedLiveData = new MutableLiveData<>();
        this.leaderHasActiveMissionLiveData = new MutableLiveData<>();
    }

    // Create new special mission for alliance
    public void createMissionForAlliance(String allianceId) {
        // FIRST: Check if current user already has active mission
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            errorLiveData.setValue("User not logged in");
            return;
        }
        
        String currentUserId = currentUser.getUid();
        Log.d(TAG, "Checking if user has active mission: " + currentUserId);
        
        db.collection("special_missions")
                .whereEqualTo("leaderId", currentUserId)
                .whereEqualTo("active", true)  // ← KORISTIM "active" NE "isActive"
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        Log.e(TAG, "User already has active mission - BLOCKING");
                        errorLiveData.setValue("You already have an active mission running!");
                        missionCreatedLiveData.setValue(false);
                        return;
                    }
                    
                    // If no active mission, proceed with creation
                    Log.d(TAG, "No active mission found, proceeding with creation");
                    getAllianceDetailsAndCreateMission(allianceId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking for active mission", e);
                    errorLiveData.setValue("Failed to check for active mission: " + e.getMessage());
                    missionCreatedLiveData.setValue(false);
                });
    }

    private void getAllianceDetailsAndCreateMission(String allianceId) {
        // Get alliance info
        db.collection("alliances")
                .document(allianceId)
                .get()
                .addOnSuccessListener(allianceDoc -> {
                    if (!allianceDoc.exists()) {
                        errorLiveData.setValue("Alliance not found");
                        return;
                    }
                    
                    String allianceName = allianceDoc.getString("name");
                    String leaderId = allianceDoc.getString("leaderId");
                    
                    // Get alliance members
                    db.collection("users")
                            .whereEqualTo("allianceId", allianceId)
                            .get()
                            .addOnSuccessListener(membersSnapshot -> {
                                List<String> memberIds = new ArrayList<>();
                                for (var doc : membersSnapshot.getDocuments()) {
                                    memberIds.add(doc.getId());
                                }
                                
                                if (memberIds.isEmpty()) {
                                    errorLiveData.setValue("Alliance has no members");
                                    return;
                                }
                                
                                // Create mission
                                createMission(allianceId, allianceName, leaderId, memberIds);
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Error getting alliance members", e);
                                errorLiveData.setValue("Failed to get alliance members: " + e.getMessage());
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting alliance details", e);
                    errorLiveData.setValue("Failed to get alliance details: " + e.getMessage());
                });
    }

    // Create new special mission - SIMPLE creation (duplicate check already done)
    public void createMission(String allianceId, String allianceName, String leaderId, 
                              List<String> memberIds) {
        
        Log.d(TAG, "Creating mission for alliance: " + allianceId + ", leader: " + leaderId);
        
        // Create mission directly (duplicate check already done in createMissionForAlliance)
        String missionId = db.collection("special_missions").document().getId();
        
        SpecialMission mission = new SpecialMission(
            missionId, 
            allianceId, 
            allianceName, 
            leaderId, 
            memberIds
        );

        db.collection("special_missions")
                .document(missionId)
                .set(mission)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Mission created successfully: " + missionId);
                    currentMissionLiveData.setValue(mission);
                    missionCreatedLiveData.setValue(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating mission", e);
                    errorLiveData.setValue("Failed to create mission: " + e.getMessage());
                    missionCreatedLiveData.setValue(false);
                });
    }

    // Get mission by ID
    public void getMissionById(String missionId) {
        db.collection("special_missions")
                .document(missionId)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        SpecialMission mission = document.toObject(SpecialMission.class);
                        currentMissionLiveData.setValue(mission);
                    } else {
                        errorLiveData.setValue("Mission not found");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting mission", e);
                    errorLiveData.setValue("Failed to load mission: " + e.getMessage());
                });
    }

    // Get active mission for alliance
    public void getActiveMissionForAlliance(String allianceId) {
        db.collection("special_missions")
                .whereEqualTo("allianceId", allianceId)
                .whereEqualTo("active", true)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        SpecialMission mission = querySnapshot.getDocuments().get(0)
                                .toObject(SpecialMission.class);
                        currentMissionLiveData.setValue(mission);
                    } else {
                        currentMissionLiveData.setValue(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting active mission for alliance", e);
                    errorLiveData.setValue("Failed to load active mission: " + e.getMessage());
                });
    }

    // Check if leader has active mission
    public void checkLeaderHasActiveMission(String leaderId) {
        Log.d(TAG, "Checking if leader has active mission: " + leaderId);
        db.collection("special_missions")
                .whereEqualTo("leaderId", leaderId)
                .whereEqualTo("active", true)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    boolean hasActiveMission = !querySnapshot.isEmpty();
                    Log.d(TAG, "Leader has active mission: " + hasActiveMission);
                    leaderHasActiveMissionLiveData.setValue(hasActiveMission);
                    
                    if (!querySnapshot.isEmpty()) {
                        SpecialMission mission = querySnapshot.getDocuments().get(0)
                                .toObject(SpecialMission.class);
                        currentMissionLiveData.setValue(mission);
                    } else {
                        currentMissionLiveData.setValue(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking leader mission", e);
                    errorLiveData.setValue("Failed to check leader mission: " + e.getMessage());
                    leaderHasActiveMissionLiveData.setValue(false);
                });
    }

    // Get active mission for user
    public void getActiveMissionForUser(String userId) {
        db.collection("special_missions")
                .whereArrayContains("memberIds", userId)
                .whereEqualTo("active", true)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        SpecialMission mission = querySnapshot.getDocuments().get(0)
                                .toObject(SpecialMission.class);
                        currentMissionLiveData.setValue(mission);
                    } else {
                        currentMissionLiveData.setValue(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting active mission", e);
                    errorLiveData.setValue("Failed to load active mission: " + e.getMessage());
                });
    }

    // Update mission
    public void updateMission(SpecialMission mission) {
        db.collection("special_missions")
                .document(mission.getMissionId())
                .set(mission)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Mission updated successfully");
                    currentMissionLiveData.setValue(mission);
                    missionUpdatedLiveData.setValue(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating mission", e);
                    errorLiveData.setValue("Failed to update mission: " + e.getMessage());
                });
    }

    // Update member progress
    public void updateMemberProgress(String missionId, String userId, MemberProgress progress) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("memberProgress." + userId, progress);

        db.collection("special_missions")
                .document(missionId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Member progress updated for user: " + userId);
                    missionUpdatedLiveData.setValue(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating member progress", e);
                    errorLiveData.setValue("Failed to update progress: " + e.getMessage());
                });
    }

    // Deal damage to boss
    public void dealDamageToBoss(String missionId, int damage) {
        db.collection("special_missions")
                .document(missionId)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        SpecialMission mission = document.toObject(SpecialMission.class);
                        if (mission != null) {
                            mission.dealDamage(damage);
                            updateMission(mission);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error dealing damage", e);
                    errorLiveData.setValue("Failed to deal damage: " + e.getMessage());
                });
    }

    // Complete mission
    public void completeMission(String missionId, boolean isSuccessful) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("active", false);
        updates.put("isCompleted", true);
        updates.put("isSuccessful", isSuccessful);

        db.collection("special_missions")
                .document(missionId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Mission completed: " + missionId);
                    missionUpdatedLiveData.setValue(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error completing mission", e);
                    errorLiveData.setValue("Failed to complete mission: " + e.getMessage());
                });
    }

    // LiveData getters
    public LiveData<SpecialMission> getCurrentMissionLiveData() {
        return currentMissionLiveData;
    }

    public LiveData<String> getErrorLiveData() {
        return errorLiveData;
    }

    public LiveData<Boolean> getMissionUpdatedLiveData() {
        return missionUpdatedLiveData;
    }

    public LiveData<Boolean> getMissionCreatedLiveData() {
        return missionCreatedLiveData;
    }

    public LiveData<Boolean> getLeaderHasActiveMissionLiveData() {
        return leaderHasActiveMissionLiveData;
    }

    public void resetValues() {
        currentMissionLiveData.setValue(null);
        errorLiveData.setValue(null);
        missionUpdatedLiveData.setValue(false);
        missionCreatedLiveData.setValue(false);
        leaderHasActiveMissionLiveData.setValue(false);
    }
}

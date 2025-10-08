package com.example.habittrackerrpg.repositories;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.models.MemberProgress;
import com.example.habittrackerrpg.models.SpecialMission;
import com.google.firebase.firestore.FirebaseFirestore;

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

    @Inject
    public SpecialMissionRepository() {
        this.db = FirebaseFirestore.getInstance();
        this.currentMissionLiveData = new MutableLiveData<>();
        this.errorLiveData = new MutableLiveData<>();
        this.missionUpdatedLiveData = new MutableLiveData<>();
    }

    // Create new special mission
    public void createMission(String allianceId, String allianceName, String leaderId, 
                              List<String> memberIds) {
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
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating mission", e);
                    errorLiveData.setValue("Failed to create mission: " + e.getMessage());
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

    // Get active mission for user
    public void getActiveMissionForUser(String userId) {
        db.collection("special_missions")
                .whereArrayContains("memberIds", userId)
                .whereEqualTo("isActive", true)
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
        updates.put("isActive", false);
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

    public void resetValues() {
        currentMissionLiveData.setValue(null);
        errorLiveData.setValue(null);
        missionUpdatedLiveData.setValue(false);
    }
}

package com.example.habittrackerrpg.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.models.MemberProgress;
import com.example.habittrackerrpg.models.SpecialMission;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.repositories.SpecialMissionRepository;
import com.example.habittrackerrpg.services.SpecialMissionService;
import com.example.habittrackerrpg.repositories.TaskRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class SpecialMissionViewModel extends AndroidViewModel {
    private static final String TAG = "SpecialMissionViewModel";
    
    private final SpecialMissionService service;
    private final SpecialMissionRepository repository;
    private final TaskRepository taskRepository;
    
    private final LiveData<SpecialMission> currentMission;
    private final LiveData<String> errorMessage;
    private final LiveData<Boolean> missionUpdated;
    private final LiveData<Boolean> missionCreated;
    private final LiveData<Boolean> leaderHasActiveMission;
    
    private final MutableLiveData<MemberProgress> userProgress;
    private final MutableLiveData<List<MemberProgress>> allMembersProgress;

    @Inject
    public SpecialMissionViewModel(@NonNull Application application, 
                                    SpecialMissionService service,
                                    SpecialMissionRepository repository,
                                    TaskRepository taskRepository) {
        super(application);
        this.service = service;
        this.repository = repository;
        this.taskRepository = taskRepository;
        
        this.currentMission = repository.getCurrentMissionLiveData();
        this.errorMessage = repository.getErrorLiveData();
        this.missionUpdated = repository.getMissionUpdatedLiveData();
        this.missionCreated = repository.getMissionCreatedLiveData();
        this.leaderHasActiveMission = repository.getLeaderHasActiveMissionLiveData();
        
        this.userProgress = new MutableLiveData<>();
        this.allMembersProgress = new MutableLiveData<>();
    }

    // Load mission for alliance
    public void loadMissionForAlliance(String allianceId) {
        repository.getActiveMissionForAlliance(allianceId);
    }

    // Check if leader has active mission
    public void checkLeaderHasActiveMission(String leaderId) {
        repository.checkLeaderHasActiveMission(leaderId);
    }

    // Load mission for user
    public void loadMissionForUser(String userId) {
        repository.getActiveMissionForUser(userId);
    }

    // Load mission by ID
    public void loadMissionById(String missionId) {
        repository.getMissionById(missionId);
    }

    // Create new mission for alliance
    public void createMissionForAlliance(String allianceId) {
        repository.createMissionForAlliance(allianceId);
    }

    // Create new mission (for testing - hardcoded alliance)
    public void createTestMission(String leaderId, List<String> memberIds) {
        String allianceId = "test_alliance_" + System.currentTimeMillis();
        String allianceName = "Test Alliance";
        repository.createMission(allianceId, allianceName, leaderId, memberIds);
    }

    // Get user progress from current mission
    public void extractUserProgress(String userId) {
        SpecialMission mission = currentMission.getValue();
        if (mission != null) {
            MemberProgress progress = mission.getMemberProgressById(userId);
            userProgress.setValue(progress);
        }
    }

    // Get all members progress from current mission
    public void extractAllMembersProgress() {
        SpecialMission mission = currentMission.getValue();
        if (mission != null) {
            Map<String, MemberProgress> progressMap = mission.getMemberProgress();
            if (progressMap != null) {
                List<MemberProgress> progressList = new ArrayList<>(progressMap.values());
                allMembersProgress.setValue(progressList);
            }
        }
    }

    // Process actions
    public void processShopPurchase(String missionId, String userId) {
        service.processShopPurchase(missionId, userId);
    }

    public void processBossAttack(String missionId, String userId) {
        service.processBossAttack(missionId, userId);
    }

    public void processTaskCompletion(String missionId, String userId, Task task) {
        service.processTaskCompletion(missionId, userId, task);
    }

    public void processMessageSent(String missionId, String userId) {
        service.processMessageSent(missionId, userId);
    }

    public void checkNoUnfinishedTasksBonus(String missionId, String userId, boolean hasUnfinishedTasks) {
        service.checkNoUnfinishedTasksBonus(missionId, userId, hasUnfinishedTasks);
    }

    // Check mission expiration
    public void checkMissionExpiration() {
        SpecialMission mission = currentMission.getValue();
        if (mission != null) {
            service.checkMissionExpiration(mission);
        }
    }

    public void checkAndProcessMissionExpirationForAlliance(String allianceId) {
        repository.getActiveMissionForAlliance(allianceId);
        androidx.lifecycle.Observer<com.example.habittrackerrpg.models.SpecialMission> observer = new androidx.lifecycle.Observer<com.example.habittrackerrpg.models.SpecialMission>() {
            @Override
            public void onChanged(com.example.habittrackerrpg.models.SpecialMission mission) {
                if (mission != null) {
                    service.processExpiredMissionIfNeeded(mission, taskRepository);
                }
                repository.getCurrentMissionLiveData().removeObserver(this);
            }
        };
        repository.getCurrentMissionLiveData().observeForever(observer);
    }

    // LiveData getters
    public LiveData<SpecialMission> getCurrentMission() {
        return currentMission;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Boolean> getMissionUpdated() {
        return missionUpdated;
    }

    public LiveData<Boolean> getMissionCreated() {
        return missionCreated;
    }

    public LiveData<Boolean> getLeaderHasActiveMission() {
        return leaderHasActiveMission;
    }

    public LiveData<MemberProgress> getUserProgress() {
        return userProgress;
    }

    public LiveData<List<MemberProgress>> getAllMembersProgress() {
        return allMembersProgress;
    }

    public void resetValues() {
        repository.resetValues();
    }
}

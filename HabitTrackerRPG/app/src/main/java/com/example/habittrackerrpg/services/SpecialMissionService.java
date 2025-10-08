package com.example.habittrackerrpg.services;

import android.util.Log;

import com.example.habittrackerrpg.models.MemberProgress;
import com.example.habittrackerrpg.models.SpecialMission;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.repositories.SpecialMissionRepository;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class SpecialMissionService {
    private static final String TAG = "SpecialMissionService";
    private final SpecialMissionRepository repository;

    @Inject
    public SpecialMissionService(SpecialMissionRepository repository) {
        this.repository = repository;
    }

    // Process shop purchase
    public void processShopPurchase(String missionId, String userId) {
        repository.getMissionById(missionId);
        repository.getCurrentMissionLiveData().observeForever(mission -> {
            if (mission != null) {
                MemberProgress progress = mission.getMemberProgressById(userId);
                if (progress != null) {
                    int damage = progress.addShopPurchase();
                    if (damage > 0) {
                        repository.updateMemberProgress(missionId, userId, progress);
                        repository.dealDamageToBoss(missionId, damage);
                        Log.d(TAG, "Shop purchase processed: " + damage + " HP dealt");
                    }
                }
            }
        });
    }

    // Process successful boss attack
    public void processBossAttack(String missionId, String userId) {
        repository.getMissionById(missionId);
        repository.getCurrentMissionLiveData().observeForever(mission -> {
            if (mission != null) {
                MemberProgress progress = mission.getMemberProgressById(userId);
                if (progress != null) {
                    int damage = progress.addBossAttack();
                    if (damage > 0) {
                        repository.updateMemberProgress(missionId, userId, progress);
                        repository.dealDamageToBoss(missionId, damage);
                        Log.d(TAG, "Boss attack processed: " + damage + " HP dealt");
                    }
                }
            }
        });
    }

    // Process task completion
    public void processTaskCompletion(String missionId, String userId, Task task) {
        repository.getMissionById(missionId);
        repository.getCurrentMissionLiveData().observeForever(mission -> {
            if (mission != null) {
                MemberProgress progress = mission.getMemberProgressById(userId);
                if (progress != null) {
                    int damage = 0;
                    
                    // Check if task qualifies as "easy" (veoma lak, lak, normalan, važan)
                    if (isEasyTask(task)) {
                        damage = progress.addEasyTask(task.getDifficulty(), task.getPriority());
                    } else {
                        // Hard tasks (težak, ekstremno težak, ekstremno važan, specijalan)
                        damage = progress.addHardTask();
                    }
                    
                    if (damage > 0) {
                        repository.updateMemberProgress(missionId, userId, progress);
                        repository.dealDamageToBoss(missionId, damage);
                        Log.d(TAG, "Task completion processed: " + damage + " HP dealt");
                    }
                }
            }
        });
    }

    // Process message sent (daily tracking)
    public void processMessageSent(String missionId, String userId) {
        repository.getMissionById(missionId);
        repository.getCurrentMissionLiveData().observeForever(mission -> {
            if (mission != null) {
                MemberProgress progress = mission.getMemberProgressById(userId);
                if (progress != null) {
                    String dayKey = getCurrentDayKey();
                    int damage = progress.addMessageDay(dayKey);
                    if (damage > 0) {
                        repository.updateMemberProgress(missionId, userId, progress);
                        repository.dealDamageToBoss(missionId, damage);
                        Log.d(TAG, "Message day processed: " + damage + " HP dealt");
                    }
                }
            }
        });
    }

    // Check and award "no unfinished tasks" bonus
    public void checkNoUnfinishedTasksBonus(String missionId, String userId, boolean hasUnfinishedTasks) {
        if (!hasUnfinishedTasks) {
            repository.getMissionById(missionId);
            repository.getCurrentMissionLiveData().observeForever(mission -> {
                if (mission != null) {
                    MemberProgress progress = mission.getMemberProgressById(userId);
                    if (progress != null && !progress.isNoUnfinishedTasksBonus()) {
                        int damage = progress.addNoUnfinishedTasksBonus();
                        if (damage > 0) {
                            repository.updateMemberProgress(missionId, userId, progress);
                            repository.dealDamageToBoss(missionId, damage);
                            Log.d(TAG, "No unfinished tasks bonus: " + damage + " HP dealt");
                        }
                    }
                }
            });
        }
    }

    // Check if mission is expired and complete it
    public void checkMissionExpiration(SpecialMission mission) {
        if (mission.isExpired() && mission.isActive()) {
            boolean isSuccessful = mission.getCurrentBossHp() <= 0;
            repository.completeMission(mission.getMissionId(), isSuccessful);
            Log.d(TAG, "Mission expired. Success: " + isSuccessful);
        }
    }

    // Helper: Check if task is "easy" (veoma lak, lak, normalan, važan)
    private boolean isEasyTask(Task task) {
        int difficulty = task.getDifficulty();
        int priority = task.getPriority();
        
        // Veoma lak (1), Lak (2)
        boolean isEasyDifficulty = difficulty == 1 || difficulty == 2;
        
        // Normalan (1), Važan (2)
        boolean isEasyPriority = priority == 1 || priority == 2;
        
        return isEasyDifficulty || isEasyPriority;
    }

    // Helper: Get current day key for message tracking
    private String getCurrentDayKey() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return sdf.format(new Date());
    }
}

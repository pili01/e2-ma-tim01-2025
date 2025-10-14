package com.example.habittrackerrpg.services;

import android.util.Log;

import com.example.habittrackerrpg.models.MemberProgress;
import com.example.habittrackerrpg.models.SpecialMission;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.repositories.SpecialMissionRepository;
import com.example.habittrackerrpg.repositories.TaskRepository;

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

    // Process shop purchase - OVERLOADED for automatic mission finding
    public void processShopPurchase(String userId) {
        // First find the active mission for this user
        repository.getActiveMissionForUser(userId);
        
        // Use a single-use observer to avoid infinite loops
        androidx.lifecycle.Observer<SpecialMission> observer = new androidx.lifecycle.Observer<SpecialMission>() {
            @Override
            public void onChanged(SpecialMission mission) {
                if (mission != null) {
                    String missionId = mission.getMissionId();
                    MemberProgress progress = mission.getMemberProgressById(userId);
                    if (progress != null) {
                        int damage = progress.addShopPurchase();
                        if (damage > 0) {
                            repository.updateMemberProgress(missionId, userId, progress);
                            repository.dealDamageToBoss(missionId, damage);
                            Log.d(TAG, "Shop purchase processed: " + damage + " HP dealt for user: " + userId);
                        }
                    }
                }
                // Remove observer after first use to prevent infinite loop
                repository.getCurrentMissionLiveData().removeObserver(this);
            }
        };
        
        repository.getCurrentMissionLiveData().observeForever(observer);
    }

    // Process shop purchase - ORIGINAL method with missionId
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

    // Process successful boss attack - OVERLOADED for automatic mission finding
    public void processBossAttack(String userId) {
        // First find the active mission for this user
        repository.getActiveMissionForUser(userId);
        
        // Use a single-use observer to avoid infinite loops
        androidx.lifecycle.Observer<SpecialMission> observer = new androidx.lifecycle.Observer<SpecialMission>() {
            @Override
            public void onChanged(SpecialMission mission) {
                if (mission != null) {
                    String missionId = mission.getMissionId();
                    MemberProgress progress = mission.getMemberProgressById(userId);
                    if (progress != null) {
                        int damage = progress.addBossAttack();
                        if (damage > 0) {
                            repository.updateMemberProgress(missionId, userId, progress);
                            repository.dealDamageToBoss(missionId, damage);
                            Log.d(TAG, "Boss attack processed: " + damage + " HP dealt for user: " + userId);
                        }
                    }
                }
                // Remove observer after first use to prevent infinite loop
                repository.getCurrentMissionLiveData().removeObserver(this);
            }
        };
        
        repository.getCurrentMissionLiveData().observeForever(observer);
    }

    // Process successful boss attack - ORIGINAL method with missionId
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

    // Process task completion - OVERLOADED for automatic mission finding
    public void processTaskCompletion(String userId, Task task) {
        // First find the active mission for this user
        repository.getActiveMissionForUser(userId);
        
        // Use a single-use observer to avoid infinite loops
        androidx.lifecycle.Observer<SpecialMission> observer = new androidx.lifecycle.Observer<SpecialMission>() {
            @Override
            public void onChanged(SpecialMission mission) {
                if (mission != null) {
                    String missionId = mission.getMissionId();
                    MemberProgress progress = mission.getMemberProgressById(userId);
                    if (progress != null) {
                        // Calculate damage based on BOTH difficulty AND priority separately
                        int difficultyDamage = calculateDifficultyDamage(task.getDifficulty());
                        int priorityDamage = calculatePriorityDamage(task.getPriority());
                        int totalDamage = difficultyDamage + priorityDamage;
                        
                        // Update progress counters based on difficulty and priority
                        progress.addTaskCompletion(task.getDifficulty(), task.getPriority());
                        
                        if (totalDamage > 0) {
                            progress.addTotalDamage(totalDamage);
                            repository.updateMemberProgress(missionId, userId, progress);
                            repository.dealDamageToBoss(missionId, totalDamage);
                            Log.d(TAG, "Task completion processed: " + totalDamage + " HP dealt (difficulty: " + difficultyDamage + ", priority: " + priorityDamage + ") for user: " + userId);
                        }
                    }
                }
                // Remove observer after first use to prevent infinite loop
                repository.getCurrentMissionLiveData().removeObserver(this);
            }
        };
        
        repository.getCurrentMissionLiveData().observeForever(observer);
    }

    // Process task completion - ORIGINAL method with missionId
    public void processTaskCompletion(String missionId, String userId, Task task) {
        repository.getMissionById(missionId);
        
        // Use a single-use observer to avoid infinite loops
        androidx.lifecycle.Observer<SpecialMission> observer = new androidx.lifecycle.Observer<SpecialMission>() {
            @Override
            public void onChanged(SpecialMission mission) {
                if (mission != null) {
                    MemberProgress progress = mission.getMemberProgressById(userId);
                    if (progress != null) {
                        // Calculate damage based on BOTH difficulty AND priority separately
                        int difficultyDamage = calculateDifficultyDamage(task.getDifficulty());
                        int priorityDamage = calculatePriorityDamage(task.getPriority());
                        int totalDamage = difficultyDamage + priorityDamage;
                        
                        // Update progress counters based on difficulty and priority
                        progress.addTaskCompletion(task.getDifficulty(), task.getPriority());
                        
                        if (totalDamage > 0) {
                            progress.addTotalDamage(totalDamage);
                            repository.updateMemberProgress(missionId, userId, progress);
                            repository.dealDamageToBoss(missionId, totalDamage);
                            Log.d(TAG, "Task completion processed: " + totalDamage + " HP dealt (difficulty: " + difficultyDamage + ", priority: " + priorityDamage + ")");
                        }
                    }
                }
                // Remove observer after first use to prevent infinite loop
                repository.getCurrentMissionLiveData().removeObserver(this);
            }
        };
        
        repository.getCurrentMissionLiveData().observeForever(observer);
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

    // Process expired mission if needed (e.g., if mission ended and no unfinished tasks)
    public void processExpiredMissionIfNeeded(SpecialMission mission, com.example.habittrackerrpg.repositories.TaskRepository taskRepository) {
        try {
            if (mission == null) return;
            if (!mission.isActive()) return;
            long now = System.currentTimeMillis();
            if (now < mission.getEndDate()) return; // not expired yet
            if (mission.isCompleted()) return; // already completed

            String missionId = mission.getMissionId();
            for (String memberId : mission.getMemberIds()) {
                MemberProgress progress = mission.getMemberProgressById(memberId);
                if (progress == null) continue;
                if (progress.isNoUnfinishedTasksBonus()) continue; // already applied

                int notCompleted = taskRepository.getNotCompletedTaskCountByUserSync(memberId);
                if (notCompleted == 0) {
                    int damage = progress.addNoUnfinishedTasksBonus(); // sets flag + 10 HP
                    if (damage > 0) {
                        repository.updateMemberProgress(missionId, memberId, progress);
                        repository.dealDamageToBoss(missionId, damage);
                        Log.d(TAG, "Applied no-unfinished-tasks bonus to member " + memberId + ", damage=" + damage);
                    }
                }
            }

            boolean isSuccessful = mission.getCurrentBossHp() <= 0;
            repository.completeMission(missionId, isSuccessful);
            
            // IMPORTANT: After completing mission, reload it so UI can see the completed state
            repository.getMissionById(missionId);
        } catch (Exception e) {
            Log.e(TAG, "Error processing expired mission", e);
        }
    }

    // Helper: Calculate damage based on difficulty
    private int calculateDifficultyDamage(int difficulty) {
        switch (difficulty) {
            case 1: return 1; // Veoma lak
            case 2: return 1; // Lak  
            case 3: return 4; // Težak
            case 4: return 4; // Ekstremno težak
            default: return 0;
        }
    }

    // Helper: Calculate damage based on priority
    private int calculatePriorityDamage(int priority) {
        switch (priority) {
            case 1: return 1; // Normalan
            case 2: return 1; // Važan
            case 3: return 4; // Ekstremno važan
            case 4: return 4; // Specijalan
            default: return 0;
        }
    }

    // Helper: Get current day key for message tracking
    private String getCurrentDayKey() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return sdf.format(new Date());
    }
}

package com.example.habittrackerrpg.services;

import android.util.Log;

import com.example.habittrackerrpg.enums.EquipmentType;
import com.example.habittrackerrpg.models.Boss;
import com.example.habittrackerrpg.models.Equipment;
import com.example.habittrackerrpg.models.MemberProgress;
import com.example.habittrackerrpg.models.SpecialMission;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.repositories.BossRepository;
import com.example.habittrackerrpg.repositories.SpecialMissionRepository;
import com.example.habittrackerrpg.repositories.TaskRepository;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class SpecialMissionService {
    private static final String TAG = "SpecialMissionService";
    private final SpecialMissionRepository repository;
    private final BossRepository bossRepository;

    @Inject
    public SpecialMissionService(SpecialMissionRepository repository, BossRepository bossRepository) {
        this.repository = repository;
        this.bossRepository = bossRepository;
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
                        // IMPORTANT: Update local mission object after dealing damage
                        mission.setCurrentBossHp(mission.getCurrentBossHp() - damage);
                        Log.d(TAG, "Applied no-unfinished-tasks bonus to member " + memberId + ", damage=" + damage + ", new boss HP=" + mission.getCurrentBossHp());
                    }
                }
            }

            boolean isSuccessful = mission.getCurrentBossHp() <= 0;
            repository.completeMission(missionId, isSuccessful);
            
            // Distribute rewards if mission was successful
            if (isSuccessful) {
                distributeRewardsForSuccessfulMission(mission);
            }
            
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

    // ==================== SPECIAL MISSION REWARDS ====================

    // Distribute rewards for successful special mission
    private void distributeRewardsForSuccessfulMission(SpecialMission mission) {
        String missionId = mission.getMissionId();
        List<String> memberIds = mission.getMemberIds();
        Log.d(TAG, "Distributing rewards for successful mission: " + missionId);
        
        for (String memberId : memberIds) {
            try {
                MemberProgress progress = mission.getMemberProgressById(memberId);
                
                // 1. Award badge based on individual contribution
                awardSpecialMissionBadge(memberId, progress);
                
                // 2. Award potion equipment
                awardPotionEquipment(memberId);
                
                // 3. Award clothing equipment
                awardClothingEquipment(memberId);
                
                // 4. Award coins (50% of next boss reward)
                awardCoinsReward(memberId);
                
                Log.d(TAG, "Successfully distributed rewards to member: " + memberId + " (progress: " + (progress != null ? "found" : "null") + ")");
            } catch (Exception e) {
                Log.e(TAG, "Error distributing rewards to member " + memberId, e);
            }
        }
    }

    // Award special mission badge based on individual contribution
    private void awardSpecialMissionBadge(String userId, MemberProgress progress) {
        if (progress == null) {
            Log.d(TAG, "No progress found for user: " + userId + ", no badge awarded");
            return;
        }
        
        // Calculate total completed special tasks
        int totalCompleted = progress.getEasyTasksCompleted() + 
                           progress.getHardTasksCompleted() + 
                           progress.getShopPurchases() + 
                           progress.getSuccessfulBossAttacks() + 
                           (progress.isNoUnfinishedTasksBonus() ? 1 : 0);
        
        Log.d(TAG, "Awarding badge to user: " + userId + " with completed tasks: " + totalCompleted);
        
        // Determine badge type based on completed tasks
        String badgeField;
        if (totalCompleted >= 12) {
            badgeField = "goldBadges";
            Log.d(TAG, "Awarding GOLD badge to user " + userId);
        } else if (totalCompleted >= 8) {
            badgeField = "silverBadges";
            Log.d(TAG, "Awarding SILVER badge to user " + userId);
        } else if (totalCompleted >= 4) {
            badgeField = "bronzeBadges";
            Log.d(TAG, "Awarding BRONZE badge to user " + userId);
        } else {
            Log.d(TAG, "User " + userId + " did not earn any badge (completed tasks: " + totalCompleted + ")");
            return; // No badge earned
        }
        
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("users").document(userId).get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    com.example.habittrackerrpg.models.User user = documentSnapshot.toObject(com.example.habittrackerrpg.models.User.class);
                    if (user != null) {
                        int currentBadges = 0;
                        if ("goldBadges".equals(badgeField)) {
                            currentBadges = user.getGoldBadges();
                        } else if ("silverBadges".equals(badgeField)) {
                            currentBadges = user.getSilverBadges();
                        } else if ("bronzeBadges".equals(badgeField)) {
                            currentBadges = user.getBronzeBadges();
                        }
                        
                        final int finalCurrentBadges = currentBadges;
                        
                        // Update only the specific badge field using update() to avoid overwriting other data
                        db.collection("users").document(userId).update(badgeField, finalCurrentBadges + 1)
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "Awarded " + badgeField + " to user " + userId + ", new count: " + (finalCurrentBadges + 1));
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Error awarding " + badgeField + " to user " + userId, e);
                            });
                    }
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error getting user for badge award " + userId, e);
            });
    }

    // Award potion equipment
    private void awardPotionEquipment(String userId) {
        Log.d(TAG, "Awarding potion to user: " + userId);
        
        // Create a potion equipment
        Equipment potion = new Equipment();
        potion.setName("Specijalni Napitak");
        potion.setType(EquipmentType.POTION);
        potion.setEffect("Nagrada za uspešnu specijalnu misiju");
        potion.setImageUrl("potion3"); // Use existing potion image
        potion.setDuration(-1); // Permanent
        potion.setQuantity(1);
        potion.setActivatedQuantity(0);
        potion.setQuantityOfHalfUsed(0);
        potion.setPrice(0); // Free reward
        potion.setPriceCountingPercentage(100);

        // Check if user already has this equipment and increase quantity if they do
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("users").document(userId).collection("equipment").document(potion.getImageUrl()).get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    // User already has this equipment, increase quantity
                    Equipment existingPotion = documentSnapshot.toObject(Equipment.class);
                    if (existingPotion != null) {
                        existingPotion.setQuantity(existingPotion.getQuantity() + 1);
                        db.collection("users").document(userId).collection("equipment").document(potion.getImageUrl()).set(existingPotion)
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "Increased potion quantity for user " + userId + ", new quantity: " + existingPotion.getQuantity());
                            });
                    }
                } else {
                    // User doesn't have this equipment, add new one
                    db.collection("users").document(userId).collection("equipment").document(potion.getImageUrl()).set(potion)
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "Awarded new potion to user " + userId);
                        });
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error checking existing potion for user " + userId, e);
            });
    }

    // Award clothing equipment
    private void awardClothingEquipment(String userId) {
        Log.d(TAG, "Awarding clothing to user: " + userId);
        
        // Create a clothing equipment
        Equipment clothing = new Equipment();
        clothing.setName("Specijalna Odeća");
        clothing.setType(EquipmentType.CLOTHING);
        clothing.setEffect("Nagrada za uspešnu specijalnu misiju");
        clothing.setImageUrl("boots"); // Use existing clothing image
        clothing.setDuration(-1); // Permanent
        clothing.setQuantity(1);
        clothing.setActivatedQuantity(0);
        clothing.setQuantityOfHalfUsed(0);
        clothing.setPrice(0); // Free reward
        clothing.setPriceCountingPercentage(100);

        // Check if user already has this equipment and increase quantity if they do
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("users").document(userId).collection("equipment").document(clothing.getImageUrl()).get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    // User already has this equipment, increase quantity
                    Equipment existingClothing = documentSnapshot.toObject(Equipment.class);
                    if (existingClothing != null) {
                        existingClothing.setQuantity(existingClothing.getQuantity() + 1);
                        db.collection("users").document(userId).collection("equipment").document(clothing.getImageUrl()).set(existingClothing)
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "Increased clothing quantity for user " + userId + ", new quantity: " + existingClothing.getQuantity());
                            });
                    }
                } else {
                    // User doesn't have this equipment, add new one
                    db.collection("users").document(userId).collection("equipment").document(clothing.getImageUrl()).set(clothing)
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "Awarded new clothing to user " + userId);
                        });
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error checking existing clothing for user " + userId, e);
            });
    }

    // Award coins reward (50% of next boss reward)
    private void awardCoinsReward(String userId) {
        Log.d(TAG, "Awarding coins to user: " + userId);
        
        // Get user's boss to determine level
        bossRepository.getBossByUserId(userId, new BossRepository.RepositoryCallback<Boss>() {
            @Override
            public void onSuccess(Boss boss) {
                if (boss != null) {
                    int currentLevel = boss.getLevel();
                    int nextLevel = currentLevel + 1;
                    
                    // Calculate coins for next level (50% of next boss reward)
                    int nextLevelCoins = calculateCoinsReward(nextLevel);
                    int rewardCoins = nextLevelCoins / 2;
                    
                    // Update user coins directly in Firebase
                    FirebaseFirestore db = FirebaseFirestore.getInstance();
                    db.collection("users").document(userId).get()
                        .addOnSuccessListener(documentSnapshot -> {
                            if (documentSnapshot.exists()) {
                                com.example.habittrackerrpg.models.User user = documentSnapshot.toObject(com.example.habittrackerrpg.models.User.class);
                                if (user != null) {
                                    int currentCoins = user.getCoins();
                                    
                                    // Update only the coins field
                                    db.collection("users").document(userId).update("coins", currentCoins + rewardCoins)
                                        .addOnSuccessListener(aVoid -> {
                                            Log.d(TAG, "Awarded " + rewardCoins + " coins to user " + userId + 
                                                      " (50% of level " + nextLevel + " boss reward: " + nextLevelCoins + ")");
                                        })
                                        .addOnFailureListener(e -> {
                                            Log.e(TAG, "Error updating user coins for " + userId, e);
                                        });
                                }
                            }
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error getting user for coins update " + userId, e);
                        });
                } else {
                    Log.w(TAG, "No boss found for user " + userId + ", cannot calculate coins reward");
                }
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error getting boss for user " + userId, e);
            }
        });
    }

    // Calculate coins reward for a specific level (same logic as BossRepository)
    private int calculateCoinsReward(int level) {
        if (level == 1) {
            return 200;
        }
        // 20% više nego kod prethodnog
        int previousReward = calculateCoinsReward(level - 1);
        return previousReward + (previousReward * 20 / 100);
    }

    // Process alliance message - called when user sends message in alliance chat
    public void processAllianceMessage(String userId) {
        Log.d(TAG, "Processing alliance message for user: " + userId);
        
        // Get current active mission for user
        repository.getActiveMissionForUser(userId);
        
        // Use a single-use observer to avoid infinite loops
        androidx.lifecycle.Observer<SpecialMission> observer = new androidx.lifecycle.Observer<SpecialMission>() {
            @Override
            public void onChanged(SpecialMission mission) {
                if (mission == null) {
                    Log.d(TAG, "No active mission found for user: " + userId + ", message sent without HP damage");
                    return; // No active mission - message sent normally, nothing else happens
                }
                
                Log.d(TAG, "Active mission found for user: " + userId + ", checking message timestamp");
                
                // Get member progress
                MemberProgress progress = mission.getMemberProgressById(userId);
                if (progress == null) {
                    Log.w(TAG, "Member progress not found for user: " + userId);
                    return;
                }
                
                long currentTime = System.currentTimeMillis();
                long lastMessageTime = progress.getLastMessageTimestamp();
                long oneDayInMillis = 24 * 60 * 60 * 1000; // 24 hours in milliseconds
                
                boolean shouldDealDamage = false;
                
                if (lastMessageTime == 0) {
                    // First message ever
                    Log.d(TAG, "User " + userId + " sending first message, will deal 4 HP damage");
                    shouldDealDamage = true;
                } else if ((currentTime - lastMessageTime) >= oneDayInMillis) {
                    // More than 24 hours passed
                    Log.d(TAG, "User " + userId + " sending message after 24+ hours, will deal 4 HP damage");
                    shouldDealDamage = true;
                } else {
                    // Less than 24 hours passed
                    Log.d(TAG, "User " + userId + " sending message within 24 hours, no HP damage");
                }
                
                if (shouldDealDamage) {
                    // Update timestamp
                    progress.setLastMessageTimestamp(currentTime);
                    
                    // Add damage to member's total damage dealt
                    progress.addTotalDamage(4);
                    
                    // Deal 4 HP damage to boss
                    repository.dealDamageToBoss(mission.getMissionId(), 4);
                    
                    // Update member progress in mission
                    repository.updateMemberProgress(mission.getMissionId(), userId, progress);
                    
                    Log.d(TAG, "User " + userId + " dealt 4 HP damage to boss via alliance message, total damage: " + progress.getTotalDamageDealt());
                }
                
                // Remove observer to avoid infinite loops
                repository.getCurrentMissionLiveData().removeObserver(this);
            }
        };
        
        // Add observer to get the mission
        repository.getCurrentMissionLiveData().observeForever(observer);
    }
}

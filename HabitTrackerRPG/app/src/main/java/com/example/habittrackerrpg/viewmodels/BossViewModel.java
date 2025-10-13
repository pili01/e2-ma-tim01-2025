package com.example.habittrackerrpg.viewmodels;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.models.Boss;
import com.example.habittrackerrpg.repositories.BossRepository;
import com.example.habittrackerrpg.repositories.UserRepository;
import com.example.habittrackerrpg.services.BossService;
import com.example.habittrackerrpg.services.SpecialMissionService;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class BossViewModel extends AndroidViewModel {
    private BossService bossService;
    private UserRepository userRepository;
    private SpecialMissionService specialMissionService;
    private MutableLiveData<Boss> currentBoss = new MutableLiveData<>();
    private MutableLiveData<Integer> defeatedBossesCount = new MutableLiveData<>();
    private MutableLiveData<Boolean> isLoading = new MutableLiveData<>();
    private MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private MutableLiveData<Boolean> battleResult = new MutableLiveData<>();
    private MutableLiveData<Integer> coinsReward = new MutableLiveData<>();
    private MutableLiveData<Boolean> attackResult = new MutableLiveData<>();
    private MutableLiveData<Boolean> equipmentReward = new MutableLiveData<>();
    private int playerPowerPoints = 0;
    private double taskSuccessRate = 0.0;

    @Inject
    public BossViewModel(@NonNull Application application, BossService bossService, UserRepository userRepo, SpecialMissionService specialMissionService) {
        super(application);
        this.bossService = bossService;
        this.userRepository = userRepo;
        this.specialMissionService = specialMissionService;
    }

    public LiveData<Boss> getCurrentBoss() {
        return currentBoss;
    }


    public LiveData<Integer> getDefeatedBossesCount() {
        return defeatedBossesCount;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Boolean> getBattleResult() {
        return battleResult;
    }

    public LiveData<Integer> getCoinsReward() {
        return coinsReward;
    }

    public LiveData<Boolean> getEquipmentReward() {
        return equipmentReward;
    }

    public LiveData<Boolean> getAttackResult() {
        return attackResult;
    }

    public int getRemainingAttacks() {
        Boss boss = currentBoss.getValue();
        return boss != null ? boss.getRemainingAttempts() : 0;
    }

    public double getTaskSuccessRate() {
        return taskSuccessRate;
    }

    public void setPlayerPowerPoints(int powerPoints) {
        this.playerPowerPoints = powerPoints;
    }

    public void setTaskSuccessRate(double successRate) {
        this.taskSuccessRate = successRate;
    }


    public void loadCurrentBossForUser(String userId, int userLevel) {
        if (userId == null) {
            errorMessage.postValue("User ID is required");
            return;
        }
        isLoading.postValue(true);
        bossService.getOrCreateBossForUser(userId, userLevel, new BossRepository.RepositoryCallback<Boss>() {
            @Override
            public void onSuccess(Boss boss) {
                currentBoss.postValue(boss);
                isLoading.postValue(false);
            }

            @Override
            public void onError(Exception e) {
                errorMessage.postValue("Failed to load boss: " + e.getMessage());
                isLoading.postValue(false);
            }
        });
    }

    // Metoda je zamenjena sa loadCurrentBossForUser
    public void updateBoss(Boss boss) {
        bossService.updateBoss(boss, new BossRepository.RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                currentBoss.postValue(boss);
            }

            @Override
            public void onError(Exception e) {
                errorMessage.postValue("Failed to update boss: " + e.getMessage());
            }
        });
    }

    public void rewardUser(int rewardCoins, boolean isVictory) {
        userRepository.rewardUserForDefeatingBoss(rewardCoins, isVictory);
    }

    public void attackBoss(String userId) {
        Boss boss = currentBoss.getValue();
        if (boss == null || boss.getRemainingAttempts() <= 0) {
            return;
        }

        // Calculate attack success chance
        double successChance = bossService.calculateAttackSuccessChance(taskSuccessRate);
        boolean isSuccessful = bossService.isAttackSuccessful(successChance);

        boss.setFightStarted(true);

        if (isSuccessful) {
            int damage = bossService.calculateDamage(playerPowerPoints);
            bossService.attackBoss(boss, damage, new BossRepository.RepositoryCallback<Boss>() {
                @Override
                public void onSuccess(Boss updatedBoss) {
                    // Smanji broj pokušaja
                    updatedBoss.setRemainingAttempts(updatedBoss.getRemainingAttempts() - 1);

                    // Ažuriraj boss u bazi sa novim brojem pokušaja
                    bossService.updateBoss(updatedBoss, new BossRepository.RepositoryCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            currentBoss.postValue(updatedBoss);
                            attackResult.postValue(true); // Successful attack
                            
                            // SPECIAL MISSION LOGIC: Process boss attack on main thread
                            processSpecialMissionBossAttack(userId);
                        }

                        @Override
                        public void onError(Exception e) {
                            errorMessage.postValue("Failed to save attack attempts: " + e.getMessage());
                            attackResult.postValue(false);
                        }
                    });

                    // Check if boss is defeated
                    if (bossService.isBossDefeated(updatedBoss)) {
                        finishBattle(true, userId);
                    } else if (updatedBoss.getRemainingAttempts() <= 0) {
                        // Check if boss took 50% damage for half reward (HP <= 50% of max)
                        userRepository.removeUsedEquipmentFromUser();
                        boolean isHalfReward = updatedBoss.getHpPercentage() <= 0.5;
                        finishBattle(false, userId);

                        // Samo ako je boss skinuo 50% HP ili više, daj coins
                        if (isHalfReward) {
                            coinsReward.postValue(bossService.calculateCoinsReward(updatedBoss, isHalfReward));
                            equipmentReward.postValue(bossService.shouldGiveEquipmentReward() && !isHalfReward);
                        }
                    }
                }

                @Override
                public void onError(Exception e) {
                    errorMessage.postValue("Attack failed: " + e.getMessage());
                    attackResult.postValue(false); // Failed attack
                }
            });
        } else {
            // Missed attack - smanji pokušaje
            boss.setRemainingAttempts(boss.getRemainingAttempts() - 1);

            if (boss.getRemainingAttempts() < 1) {
                Log.d("BossViewModel", "User " + userId + " has no remaining attempts on boss, removing equipment.");
                userRepository.removeUsedEquipmentFromUser();
            }

            // ODMAH sačuvaj u bazi preko servisa
            bossService.updateBoss(boss, new BossRepository.RepositoryCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    currentBoss.postValue(boss);
                    attackResult.postValue(false); // Missed attack
                    if (boss.getRemainingAttempts() <= 0) {
                        // Check if boss took 50% damage for half reward (HP <= 50% of max)
                        boolean isHalfReward = boss.getHpPercentage() <= 0.5;
                        finishBattle(false, userId);

                        // Samo ako je boss skinuo 50% HP ili više, daj coins
                        if (isHalfReward) {
                            coinsReward.postValue(bossService.calculateCoinsReward(boss, isHalfReward));
                            equipmentReward.postValue(bossService.shouldGiveEquipmentReward() && !isHalfReward);
                        }
                    }
                }

                @Override
                public void onError(Exception e) {
                    errorMessage.postValue("Failed to save missed attack: " + e.getMessage());
                    attackResult.postValue(false);
                }
            });
        }
    }

    private void finishBattle(boolean victory, String userId) {
        battleResult.postValue(victory);
        if (victory) {
            Boss boss = currentBoss.getValue();
            if (boss != null) {
                coinsReward.postValue(boss.getCoinsReward());
                equipmentReward.postValue(bossService.shouldGiveEquipmentReward());

                // Boss je pobeden - označi ga kao defeated
                // NE edituj ga odmah - to će se desiti kad user pređe novi nivo
                boss.setDefeated(true);
                bossService.updateBoss(boss, new BossRepository.RepositoryCallback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        userRepository.removeUsedEquipmentFromUser();
                        // Boss je označen kao defeated - user neće moći da se bori dok ne pređe nivo
                        currentBoss.postValue(boss);
                    }

                    @Override
                    public void onError(Exception e) {
                        errorMessage.postValue("Failed to mark boss as defeated: " + e.getMessage());
                    }
                });
            }
        }
        // Za poraz - boss ostaje isti, samo se označava da nema pokušaja
    }

    public void resetBattle() {
        // Ne resetujemo pokušaje ovde - oni se čuvaju u bazi
        battleResult.postValue(null);
        coinsReward.postValue(null);
        equipmentReward.postValue(null);
    }


    public void loadDefeatedBossesCountForUser(String userId) {
        bossService.getDefeatedBossesCountForUser(userId, new BossRepository.RepositoryCallback<Integer>() {
            @Override
            public void onSuccess(Integer count) {
                defeatedBossesCount.postValue(count);
            }

            @Override
            public void onError(Exception e) {
                errorMessage.postValue("Failed to load defeated bosses count: " + e.getMessage());
            }
        });
    }

    // Process special mission boss attack on main thread
    private void processSpecialMissionBossAttack(String userId) {
        // Use main thread for LiveData operations
        android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        mainHandler.post(() -> {
            specialMissionService.processBossAttack(userId);
            Log.d("BossViewModel", "Special mission boss attack processed for user: " + userId);
        });
    }
}

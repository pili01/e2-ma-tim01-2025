package com.example.habittrackerrpg.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.models.Boss;
import com.example.habittrackerrpg.repositories.BossRepository;
import com.example.habittrackerrpg.services.BossService;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class BossViewModel extends AndroidViewModel {
    private BossService bossService;
    private MutableLiveData<Boss> currentBoss = new MutableLiveData<>();
    private MutableLiveData<List<Boss>> allBosses = new MutableLiveData<>();
    private MutableLiveData<Integer> defeatedBossesCount = new MutableLiveData<>();
    private MutableLiveData<Boolean> isLoading = new MutableLiveData<>();
    private MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private MutableLiveData<Boolean> battleResult = new MutableLiveData<>();
    private MutableLiveData<Integer> coinsReward = new MutableLiveData<>();
    private MutableLiveData<Boolean> attackResult = new MutableLiveData<>();
    private MutableLiveData<Boolean> equipmentReward = new MutableLiveData<>();
    private int remainingAttacks = 5;
    private int playerPowerPoints = 0;
    private double taskSuccessRate = 0.0;
    
    @Inject
    public BossViewModel(@NonNull Application application, BossService bossService) {
        super(application);
        this.bossService = bossService;
        loadCurrentBoss();
    }
    
    public LiveData<Boss> getCurrentBoss() {
        return currentBoss;
    }
    
    public LiveData<List<Boss>> getAllBosses() {
        return allBosses;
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
        return remainingAttacks;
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
    
    public void loadCurrentBoss() {
        isLoading.postValue(true);
        bossService.getCurrentBoss(new BossRepository.RepositoryCallback<Boss>() {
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
    
    public void createBossForLevel(int level) {
        isLoading.postValue(true);
        bossService.createBossForLevel(level, new BossRepository.RepositoryCallback<Boss>() {
            @Override
            public void onSuccess(Boss boss) {
                currentBoss.postValue(boss);
                isLoading.postValue(false);
            }
            
            @Override
            public void onError(Exception e) {
                errorMessage.postValue("Failed to create boss: " + e.getMessage());
                isLoading.postValue(false);
            }
        });
    }
    
    public void attackBoss() {
        Boss boss = currentBoss.getValue();
        if (boss == null || remainingAttacks <= 0) {
            return;
        }
        
        // Calculate attack success chance
        double successChance = bossService.calculateAttackSuccessChance(taskSuccessRate);
        boolean isSuccessful = bossService.isAttackSuccessful(successChance);
        
        if (isSuccessful) {
            int damage = bossService.calculateDamage(playerPowerPoints);
            bossService.attackBoss(boss, damage, new BossRepository.RepositoryCallback<Boss>() {
                @Override
                public void onSuccess(Boss updatedBoss) {
                    currentBoss.postValue(updatedBoss);
                    remainingAttacks--;
                    attackResult.postValue(true); // Successful attack
                    
                    // Check if boss is defeated
                    if (bossService.isBossDefeated(updatedBoss)) {
                        finishBattle(true);
                    } else if (remainingAttacks <= 0) {
                        // Check if boss took 50% damage for half reward
                        boolean isHalfReward = updatedBoss.getHpPercentage() <= 0.5;
                        finishBattle(false);
                        coinsReward.postValue(bossService.calculateCoinsReward(updatedBoss, isHalfReward));
                        equipmentReward.postValue(bossService.shouldGiveEquipmentReward() && !isHalfReward);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    errorMessage.postValue("Attack failed: " + e.getMessage());
                    attackResult.postValue(false); // Failed attack
                }
            });
        } else {
            remainingAttacks--;
            attackResult.postValue(false); // Missed attack
            if (remainingAttacks <= 0) {
                finishBattle(false);
            }
        }
    }
    
    private void finishBattle(boolean victory) {
        battleResult.postValue(victory);
        if (victory) {
            Boss boss = currentBoss.getValue();
            if (boss != null) {
                coinsReward.postValue(boss.getCoinsReward());
                equipmentReward.postValue(bossService.shouldGiveEquipmentReward());
            }
        }
    }
    
    public void resetBattle() {
        remainingAttacks = 5;
        battleResult.postValue(null);
        coinsReward.postValue(null);
        equipmentReward.postValue(null);
    }
    
    public void loadAllBosses() {
        bossService.getAllBosses(new BossRepository.RepositoryCallback<List<Boss>>() {
            @Override
            public void onSuccess(List<Boss> bosses) {
                allBosses.postValue(bosses);
            }
            
            @Override
            public void onError(Exception e) {
                errorMessage.postValue("Failed to load bosses: " + e.getMessage());
            }
        });
    }
    
    public void loadDefeatedBossesCount() {
        bossService.getDefeatedBossesCount(new BossRepository.RepositoryCallback<Integer>() {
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
}

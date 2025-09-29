package com.example.habittrackerrpg.services;

import com.example.habittrackerrpg.models.Boss;
import com.example.habittrackerrpg.repositories.BossRepository;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class BossService {
    private BossRepository bossRepository;
    
    @Inject
    public BossService(BossRepository bossRepository) {
        this.bossRepository = bossRepository;
    }
    
    public void createBossForLevel(int level, BossRepository.RepositoryCallback<Boss> callback) {
        Boss boss = bossRepository.createBossForLevel(level);
        bossRepository.insertBoss(boss, new BossRepository.RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                callback.onSuccess(boss);
            }
            
            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }
    
    public void getCurrentBoss(BossRepository.RepositoryCallback<Boss> callback) {
        bossRepository.getCurrentBoss(callback);
    }
    
    public void attackBoss(Boss boss, int damage, BossRepository.RepositoryCallback<Boss> callback) {
        boss.takeDamage(damage);
        bossRepository.updateBoss(boss, new BossRepository.RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                callback.onSuccess(boss);
            }
            
            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }
    
    public void resetBoss(Boss boss, BossRepository.RepositoryCallback<Boss> callback) {
        boss.reset();
        bossRepository.updateBoss(boss, new BossRepository.RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                callback.onSuccess(boss);
            }
            
            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }
    
    public void getAllBosses(BossRepository.RepositoryCallback<List<Boss>> callback) {
        bossRepository.getAllBosses(callback);
    }
    
    public void getDefeatedBossesCount(BossRepository.RepositoryCallback<Integer> callback) {
        bossRepository.getDefeatedBossesCount(callback);
    }
    
    // Calculate attack success chance based on task completion rate
    public double calculateAttackSuccessChance(double taskSuccessRate) {
        return Math.min(100.0, Math.max(0.0, taskSuccessRate));
    }
    
    // Check if attack is successful
    public boolean isAttackSuccessful(double successChance) {
        return Math.random() * 100 < successChance;
    }
    
    // Calculate damage dealt to boss
    public int calculateDamage(int playerPowerPoints) {
        return playerPowerPoints;
    }
    
    // Check if boss is defeated
    public boolean isBossDefeated(Boss boss) {
        return boss.getCurrentHp() <= 0;
    }
    
    // Calculate coins reward after boss defeat
    public int calculateCoinsReward(Boss boss, boolean isHalfReward) {
        int baseReward = boss.getCoinsReward();
        return isHalfReward ? baseReward / 2 : baseReward;
    }
    
    // Check if equipment reward is given (20% chance)
    public boolean shouldGiveEquipmentReward() {
        return Math.random() < 0.20;
    }
}

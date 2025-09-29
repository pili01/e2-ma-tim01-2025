package com.example.habittrackerrpg.repositories;

import com.example.habittrackerrpg.dao.BossDao;
import com.example.habittrackerrpg.models.Boss;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class BossRepository {
    private BossDao bossDao;
    private ExecutorService executor;
    
    @Inject
    public BossRepository(BossDao bossDao) {
        this.bossDao = bossDao;
        this.executor = Executors.newSingleThreadExecutor();
    }
    
    public void insertBoss(Boss boss, RepositoryCallback<Void> callback) {
        executor.execute(() -> {
            try {
                bossDao.insertBoss(boss);
                callback.onSuccess(null);
            } catch (Exception e) {
                callback.onError(e);
            }
        });
    }
    
    public void getBossByLevel(int level, RepositoryCallback<Boss> callback) {
        executor.execute(() -> {
            try {
                Boss boss = bossDao.getBossByLevel(level);
                callback.onSuccess(boss);
            } catch (Exception e) {
                callback.onError(e);
            }
        });
    }
    
    public void getCurrentBoss(RepositoryCallback<Boss> callback) {
        executor.execute(() -> {
            try {
                Boss boss = bossDao.getCurrentBoss();
                callback.onSuccess(boss);
            } catch (Exception e) {
                callback.onError(e);
            }
        });
    }
    
    public void getAllBosses(RepositoryCallback<List<Boss>> callback) {
        executor.execute(() -> {
            try {
                List<Boss> bosses = bossDao.getAllBosses();
                callback.onSuccess(bosses);
            } catch (Exception e) {
                callback.onError(e);
            }
        });
    }
    
    public void updateBoss(Boss boss, RepositoryCallback<Void> callback) {
        executor.execute(() -> {
            try {
                bossDao.updateBoss(boss);
                callback.onSuccess(null);
            } catch (Exception e) {
                callback.onError(e);
            }
        });
    }
    
    public void getDefeatedBossesCount(RepositoryCallback<Integer> callback) {
        executor.execute(() -> {
            try {
                int count = bossDao.getDefeatedBossesCount();
                callback.onSuccess(count);
            } catch (Exception e) {
                callback.onError(e);
            }
        });
    }
    
    // Helper method to create boss for specific level
    public Boss createBossForLevel(int level) {
        int maxHp = calculateBossHp(level);
        int coinsReward = calculateCoinsReward(level);
        
        return new Boss(level, maxHp, coinsReward);
    }
    
    private int calculateBossHp(int level) {
        if (level == 1) {
            return 200;
        }
        // HP prethodnog bosa * 2 + HP prethodnog bosa / 2
        int previousHp = calculateBossHp(level - 1);
        return previousHp * 2 + previousHp / 2;
    }
    
    private int calculateCoinsReward(int level) {
        if (level == 1) {
            return 200;
        }
        // 20% više nego kod prethodnog
        int previousReward = calculateCoinsReward(level - 1);
        return previousReward + (previousReward * 20 / 100);
    }
    
    public interface RepositoryCallback<T> {
        void onSuccess(T result);
        void onError(Exception e);
    }
}

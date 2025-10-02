package com.example.habittrackerrpg.services;

import android.util.Log;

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
    
    public void getOrCreateBossForUser(String userId, int userLevel, BossRepository.RepositoryCallback<Boss> callback) {
        // Boss battle je dostupan samo za level 2+
        if (userLevel <= 1) {
            callback.onError(new Exception("Boss battle is only available from level 2 onwards"));
            return;
        }
        
        // Prvo pokušaj da dođeš postojeći boss za usera
        bossRepository.getBossByUserId(userId, new BossRepository.RepositoryCallback<Boss>() {
            @Override
            public void onSuccess(Boss existingBoss) {
                if (existingBoss != null) {
                    // Boss postoji - proveri logiku
                    
                    // VAŽNO: Boss se bori sa bossom nivoa boss.level kada je user level boss.level + 1
                    // Primer: User level 2 → Boss level 1
                    //         User level 3 → Boss level 2 (ako je pobedio level 1)
                    int expectedBossLevel = userLevel - 1;
                    
                    Log.d("BossService", "Boss check: userLevel=" + userLevel +
                                         ", bossLevel=" + existingBoss.getLevel() +
                                         ", expectedBossLevel=" + expectedBossLevel +
                                         ", isDefeated=" + existingBoss.isDefeated() +
                                         ", remainingAttempts=" + existingBoss.getRemainingAttempts());
                    
                    if (existingBoss.isDefeated()) {
                        // Boss je POBEDJEN
                        // Da li je user level-upovao nakon pobede?
                        if (userLevel > existingBoss.getLevel() + 1) {
                            // User je prešao na viši nivo nakon pobede - level-upuj bossa
                            int nextBossLevel = existingBoss.getLevel() + 1;
                            int newMaxHp = calculateBossHp(nextBossLevel);
                            int newCoinsReward = calculateCoinsReward(nextBossLevel);
                            
                            existingBoss.resetForNewLevel(nextBossLevel, newMaxHp, newCoinsReward);
                            
                            // Ažuriraj boss u bazi
                            bossRepository.updateBoss(existingBoss, new BossRepository.RepositoryCallback<Void>() {
                                @Override
                                public void onSuccess(Void result) {
                                    callback.onSuccess(existingBoss);
                                }
                                
                                @Override
                                public void onError(Exception e) {
                                    callback.onError(e);
                                }
                            });
                        } else {
                            // Boss je pobedjen, ali user još nije level-upovao dovoljno
                            callback.onError(new Exception("Boss already defeated! Level up to fight the next boss."));
                        }
                    } else if (existingBoss.getLevel() < expectedBossLevel) {
                        // Boss je IZGUBLJEN i user je level-upovao - resetuj za ISTI NIVO (daj novih 5 pokušaja)
                        int currentBossLevel = existingBoss.getLevel();
                        int originalMaxHp = calculateBossHp(currentBossLevel);
                        int originalCoinsReward = calculateCoinsReward(currentBossLevel);
                        
                        // Resetuj boss na originalni HP za njegov nivo i daj 5 pokušaja
                        existingBoss.setCurrentHp(originalMaxHp);
                        existingBoss.setMaxHp(originalMaxHp);
                        existingBoss.setCoinsReward(originalCoinsReward);
                        existingBoss.setDefeated(false);
                        existingBoss.setRemainingAttempts(5);
                        
                        // Ažuriraj boss u bazi
                        bossRepository.updateBoss(existingBoss, new BossRepository.RepositoryCallback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                callback.onSuccess(existingBoss);
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                callback.onError(e);
                            }
                        });
                    } else if (existingBoss.getLevel() == expectedBossLevel) {
                        // Boss level je tačno kako treba - vrati ga
                        // Može se boriti samo ako nije pobedjen I ima pokušaja
                        if (existingBoss.getRemainingAttempts() > 0) {
                            Log.d("BossService", "Boss available for battle (attempts: " + existingBoss.getRemainingAttempts() + ")");
                            callback.onSuccess(existingBoss);
                        } else {
                            Log.d("BossService", "No attempts remaining! User must level up.");
                            callback.onError(new Exception("No attempts remaining! Level up to get 5 new attempts."));
                        }
                    } else {
                        // existingBoss.getLevel() > expectedBossLevel - ne bi trebalo da se desi
                        callback.onError(new Exception("Boss level mismatch! Please contact support."));
                    }
                } else {
                    // Boss ne postoji - kreiraj prvi boss (level 1)
                    // User level 2 → Boss level 1
                    // User level 3 → Boss level 1 (jer nije bilo bossa pre)
                    Boss newBoss = bossRepository.createBossForUserAndLevel(userId, 1);
                    bossRepository.insertBoss(newBoss, new BossRepository.RepositoryCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            callback.onSuccess(newBoss);
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            callback.onError(e);
                        }
                    });
                }
            }
            
            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }
    
    public void getCurrentBossForUser(String userId, BossRepository.RepositoryCallback<Boss> callback) {
        // Dohvati bossa bez obzira da li je defeated
        bossRepository.getBossByUserId(userId, new BossRepository.RepositoryCallback<Boss>() {
            @Override
            public void onSuccess(Boss boss) {
                if (boss != null && boss.isDefeated()) {
                    // Boss je defeated - user ne može da se bori
                    callback.onSuccess(null);
                } else {
                    callback.onSuccess(boss);
                }
            }
            
            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }
    
    public void updateBoss(Boss boss, BossRepository.RepositoryCallback<Void> callback) {
        bossRepository.updateBoss(boss, callback);
    }
    
    public void updateBossToNextLevel(Boss boss, int nextLevel, BossRepository.RepositoryCallback<Boss> callback) {
        // Edituj postojeći boss za sledeći nivo kad user pobedi trenutnog
        int newMaxHp = calculateBossHp(nextLevel);
        int newCoinsReward = calculateCoinsReward(nextLevel);
        
        // Resetuj boss za novi nivo
        boss.resetForNewLevel(nextLevel, newMaxHp, newCoinsReward);
        
        // Ažuriraj boss u bazi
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
    
    
    public void getDefeatedBossesCountForUser(String userId, BossRepository.RepositoryCallback<Integer> callback) {
        bossRepository.getDefeatedBossesCountForUser(userId, callback);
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
    
    // Helper methods for boss calculations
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
}

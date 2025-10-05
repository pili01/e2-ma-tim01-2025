package com.example.habittrackerrpg.models;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "bosses")
public class Boss {
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    private String userId; // Boss vezan za usera
    private int level;
    private int maxHp;
    private int currentHp;
    private boolean isDefeated;
    private int coinsReward;
    private boolean hasEquipmentReward;
    private int remainingAttempts; // Broj pokušaja koji user ima
    private Boolean isFightStarted = false; // Da li je borba počela
    public Boss() {
    }
    
    public Boss(String userId, int level, int maxHp, int coinsReward) {
        this.userId = userId;
        this.level = level;
        this.maxHp = maxHp;
        this.currentHp = maxHp;
        this.coinsReward = coinsReward;
        this.isDefeated = false;
        this.hasEquipmentReward = false;
        this.remainingAttempts = 5; // Početno 5 pokušaja
        this.isFightStarted = false;
    }
    
    // Getters and Setters
    public int getId() {
        return id;
    }
    
    public void setId(int id) {
        this.id = id;
    }
    
    public int getLevel() {
        return level;
    }
    
    public void setLevel(int level) {
        this.level = level;
    }
    
    public int getMaxHp() {
        return maxHp;
    }
    
    public void setMaxHp(int maxHp) {
        this.maxHp = maxHp;
    }
    
    public int getCurrentHp() {
        return currentHp;
    }
    
    public void setCurrentHp(int currentHp) {
        this.currentHp = currentHp;
    }
    
    public boolean isDefeated() {
        return isDefeated;
    }
    
    public void setDefeated(boolean defeated) {
        isDefeated = defeated;
    }
    
    public int getCoinsReward() {
        return coinsReward;
    }
    
    public void setCoinsReward(int coinsReward) {
        this.coinsReward = coinsReward;
    }
    
    public boolean isHasEquipmentReward() {
        return hasEquipmentReward;
    }
    
    public void setHasEquipmentReward(boolean hasEquipmentReward) {
        this.hasEquipmentReward = hasEquipmentReward;
    }
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public int getRemainingAttempts() {
        return remainingAttempts;
    }
    
    public void setRemainingAttempts(int remainingAttempts) {
        this.remainingAttempts = remainingAttempts;
    }
    
    // Helper methods
    public boolean isAlive() {
        return currentHp > 0;
    }
    
    public void takeDamage(int damage) {
        currentHp = Math.max(0, currentHp - damage);
        if (currentHp <= 0) {
            isDefeated = true;
        }
    }
    
    public void reset() {
        currentHp = maxHp;
        isDefeated = false;
        remainingAttempts = 5; // Resetuj pokušaje
        isFightStarted = false;
    }
    
    // Resetuj boss za novi nivo - novi HP i pokušaji
    public void resetForNewLevel(int newLevel, int newMaxHp, int newCoinsReward) {
        this.level = newLevel;
        this.maxHp = newMaxHp;
        this.currentHp = newMaxHp;
        this.coinsReward = newCoinsReward;
        this.isDefeated = false;
        this.remainingAttempts = 5; // Resetuj pokušaje za novi nivo
        this.isFightStarted = false;
    }
    
    public float getHpPercentage() {
        return (float) currentHp / maxHp;
    }
    public Boolean getFightStarted() {
        return isFightStarted;
    }
    public void setFightStarted(Boolean fightStarted) {
        isFightStarted = fightStarted;
    }
}

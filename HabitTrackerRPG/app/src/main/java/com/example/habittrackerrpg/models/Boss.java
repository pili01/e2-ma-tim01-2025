package com.example.habittrackerrpg.models;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "bosses")
public class Boss {
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    private int level;
    private int maxHp;
    private int currentHp;
    private boolean isDefeated;
    private int coinsReward;
    private boolean hasEquipmentReward;
    
    public Boss() {
    }
    
    public Boss(int level, int maxHp, int coinsReward) {
        this.level = level;
        this.maxHp = maxHp;
        this.currentHp = maxHp;
        this.coinsReward = coinsReward;
        this.isDefeated = false;
        this.hasEquipmentReward = false;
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
    }
    
    public float getHpPercentage() {
        return (float) currentHp / maxHp;
    }
}

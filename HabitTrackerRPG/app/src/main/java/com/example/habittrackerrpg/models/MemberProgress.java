package com.example.habittrackerrpg.models;

import java.util.ArrayList;
import java.util.List;

public class MemberProgress {
    private String userId;
    
    // Brojači za specijalne zadatke
    private int shopPurchases = 0;          // max 5, 2 HP po kupovini
    private int successfulBossAttacks = 0;  // max 10, 2 HP po napadu
    private int easyTasksCompleted = 0;     // max 10, 1 HP (lak i normalan = 2 puta)
    private int hardTasksCompleted = 0;     // max 6, 4 HP po zadatku
    private boolean noUnfinishedTasksBonus = false; // 10 HP (jednokratno)
    private List<String> messageDays = new ArrayList<>(); // 4 HP po danu
    
    // Ukupan damage koji je korisnik naneo
    private int totalDamageDealt = 0;
    
    // Timestamp poslednje poruke koja je skinula HP bossu (0 = nijedna poruka)
    private long lastMessageTimestamp = 0;

    public MemberProgress() {
        this.messageDays = new ArrayList<>();
    }

    public MemberProgress(String userId) {
        this.userId = userId;
        this.messageDays = new ArrayList<>();
    }

    // Getters and Setters
    public String getUserId() { 
        return userId; 
    }
    
    public void setUserId(String userId) { 
        this.userId = userId; 
    }

    public int getShopPurchases() { 
        return shopPurchases; 
    }
    
    public void setShopPurchases(int shopPurchases) { 
        this.shopPurchases = shopPurchases; 
    }

    public int getSuccessfulBossAttacks() { 
        return successfulBossAttacks; 
    }
    
    public void setSuccessfulBossAttacks(int successfulBossAttacks) { 
        this.successfulBossAttacks = successfulBossAttacks; 
    }

    public int getEasyTasksCompleted() { 
        return easyTasksCompleted; 
    }
    
    public void setEasyTasksCompleted(int easyTasksCompleted) { 
        this.easyTasksCompleted = easyTasksCompleted; 
    }

    public int getHardTasksCompleted() { 
        return hardTasksCompleted; 
    }
    
    public void setHardTasksCompleted(int hardTasksCompleted) { 
        this.hardTasksCompleted = hardTasksCompleted; 
    }

    public boolean isNoUnfinishedTasksBonus() { 
        return noUnfinishedTasksBonus; 
    }
    
    public void setNoUnfinishedTasksBonus(boolean noUnfinishedTasksBonus) { 
        this.noUnfinishedTasksBonus = noUnfinishedTasksBonus; 
    }

    public List<String> getMessageDays() { 
        return messageDays; 
    }
    
    public void setMessageDays(List<String> messageDays) { 
        this.messageDays = messageDays; 
    }

    public int getTotalDamageDealt() { 
        return totalDamageDealt; 
    }
    
    public void setTotalDamageDealt(int totalDamageDealt) { 
        this.totalDamageDealt = totalDamageDealt; 
    }

    public long getLastMessageTimestamp() { 
        return lastMessageTimestamp; 
    }
    
    public void setLastMessageTimestamp(long lastMessageTimestamp) { 
        this.lastMessageTimestamp = lastMessageTimestamp; 
    }

    // Helper methods to check limits
    public boolean canAddShopPurchase() {
        return shopPurchases < 5;
    }

    public boolean canAddBossAttack() {
        return successfulBossAttacks < 10;
    }

    public boolean canAddEasyTask() {
        return easyTasksCompleted < 10;
    }

    public boolean canAddHardTask() {
        return hardTasksCompleted < 6;
    }

    // Methods to add progress and return damage dealt
    public int addShopPurchase() {
        if (canAddShopPurchase()) {
            shopPurchases++;
            int damage = 2;
            totalDamageDealt += damage;
            return damage;
        }
        return 0;
    }

    public int addBossAttack() {
        if (canAddBossAttack()) {
            successfulBossAttacks++;
            int damage = 2;
            totalDamageDealt += damage;
            return damage;
        }
        return 0;
    }

    public int addEasyTask(int difficulty, int priority) {
        if (canAddEasyTask()) {
            // Lak (2) i normalan (1) = 2 puta, ostali = 1 put
            int count = (difficulty == 2 && priority == 1) ? 2 : 1;
            easyTasksCompleted += count;
            int damage = 1 * count;
            totalDamageDealt += damage;
            return damage;
        }
        return 0;
    }

    public int addHardTask() {
        if (canAddHardTask()) {
            hardTasksCompleted++;
            int damage = 4;
            totalDamageDealt += damage;
            return damage;
        }
        return 0;
    }

    public int addNoUnfinishedTasksBonus() {
        if (!noUnfinishedTasksBonus) {
            noUnfinishedTasksBonus = true;
            int damage = 10;
            totalDamageDealt += damage;
            return damage;
        }
        return 0;
    }

    public int addMessageDay(String dayKey) {
        if (!messageDays.contains(dayKey)) {
            messageDays.add(dayKey);
            int damage = 4;
            totalDamageDealt += damage;
            return damage;
        }
        return 0;
    }

    public int getMessageDaysCount() {
        return messageDays != null ? messageDays.size() : 0;
    }

    // NEW: Add task completion with separate difficulty and priority handling
    public void addTaskCompletion(int difficulty, int priority) {
        // Calculate how many times this task should count based on difficulty and priority
        int easyCount = 0;
        int hardCount = 0;
        
        // Check difficulty contribution
        if (difficulty <= 2) {
            easyCount++;
        } else if (difficulty >= 3) {
            hardCount++;
        }
        
        // Check priority contribution  
        if (priority <= 2) {
            easyCount++;
        } else if (priority >= 3) {
            hardCount++;
        }
        
        // Update counters with calculated counts
        if (easyCount > 0) {
            easyTasksCompleted = Math.min(easyTasksCompleted + easyCount, 10);
        }
        
        if (hardCount > 0) {
            hardTasksCompleted = Math.min(hardTasksCompleted + hardCount, 6);
        }
    }

    // NEW: Add total damage (called separately from addTaskCompletion)
    public void addTotalDamage(int damage) {
        totalDamageDealt += damage;
    }
}

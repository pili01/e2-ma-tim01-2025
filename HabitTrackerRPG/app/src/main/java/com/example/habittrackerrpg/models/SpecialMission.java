package com.example.habittrackerrpg.models;

import com.google.firebase.firestore.PropertyName;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpecialMission {
    private String missionId;               // Unique ID
    private String allianceId;              // ID saveza (za buduću integraciju sa 7.1)
    private String allianceName;            // Naziv saveza/misije
    private String leaderId;                // Vođa saveza
    private List<String> memberIds;         // Lista članova
    private int totalBossHp;                // 100 * broj članova
    private int currentBossHp;              // Trenutni HP bosa
    private long startDate;                 // Timestamp početka
    private long endDate;                   // Timestamp kraja (2 nedelje)
    private boolean isActive;               // Da li je aktivna
    private boolean isCompleted;            // Da li je završena
    private boolean isSuccessful;           // Da li je uspešno završena (boss pobedjen)
    private Map<String, MemberProgress> memberProgress; // Napredak po članu

    public SpecialMission() {
        this.memberProgress = new HashMap<>();
    }

    public SpecialMission(String missionId, String allianceId, String allianceName, 
                          String leaderId, List<String> memberIds) {
        this.missionId = missionId;
        this.allianceId = allianceId;
        this.allianceName = allianceName;
        this.leaderId = leaderId;
        this.memberIds = memberIds;
        this.totalBossHp = 100 * memberIds.size();
        this.currentBossHp = this.totalBossHp;
        this.startDate = System.currentTimeMillis();
        this.endDate = this.startDate + (3 * 60 * 1000L); // 3 minuta za testiranje
        this.isActive = true;
        this.isCompleted = false;
        this.isSuccessful = false;
        this.memberProgress = new HashMap<>();
        
        // Inicijalizuj napredak za svakog člana
        for (String memberId : memberIds) {
            this.memberProgress.put(memberId, new MemberProgress(memberId));
        }
    }

    // Getters and Setters
    public String getMissionId() { 
        return missionId; 
    }
    
    public void setMissionId(String missionId) { 
        this.missionId = missionId; 
    }

    public String getAllianceId() { 
        return allianceId; 
    }
    
    public void setAllianceId(String allianceId) { 
        this.allianceId = allianceId; 
    }

    public String getAllianceName() { 
        return allianceName; 
    }
    
    public void setAllianceName(String allianceName) { 
        this.allianceName = allianceName; 
    }

    public String getLeaderId() { 
        return leaderId; 
    }
    
    public void setLeaderId(String leaderId) { 
        this.leaderId = leaderId; 
    }

    public List<String> getMemberIds() { 
        return memberIds; 
    }
    
    public void setMemberIds(List<String> memberIds) { 
        this.memberIds = memberIds; 
    }

    public int getTotalBossHp() { 
        return totalBossHp; 
    }
    
    public void setTotalBossHp(int totalBossHp) { 
        this.totalBossHp = totalBossHp; 
    }

    public int getCurrentBossHp() { 
        return currentBossHp; 
    }
    
    public void setCurrentBossHp(int currentBossHp) { 
        this.currentBossHp = currentBossHp; 
    }

    public long getStartDate() { 
        return startDate; 
    }
    
    public void setStartDate(long startDate) { 
        this.startDate = startDate; 
    }

    public long getEndDate() { 
        return endDate; 
    }
    
    public void setEndDate(long endDate) { 
        this.endDate = endDate; 
    }

    @PropertyName("active")
    public boolean isActive() { 
        return isActive; 
    }
    
    @PropertyName("active")
    public void setActive(boolean active) { 
        isActive = active; 
    }

    public boolean isCompleted() { 
        return isCompleted; 
    }
    
    public void setCompleted(boolean completed) { 
        isCompleted = completed; 
    }

    public boolean isSuccessful() { 
        return isSuccessful; 
    }
    
    public void setSuccessful(boolean successful) { 
        isSuccessful = successful; 
    }

    public Map<String, MemberProgress> getMemberProgress() { 
        return memberProgress; 
    }
    
    public void setMemberProgress(Map<String, MemberProgress> memberProgress) { 
        this.memberProgress = memberProgress; 
    }

    // Helper methods
    public float getHpPercentage() {
        if (totalBossHp == 0) return 0;
        return (float) currentBossHp / totalBossHp;
    }

    public long getRemainingTime() {
        return endDate - System.currentTimeMillis();
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > endDate;
    }

    public void dealDamage(int damage) {
        this.currentBossHp = Math.max(0, this.currentBossHp - damage);
        if (this.currentBossHp == 0) {
            this.isSuccessful = true;
        }
    }
    
    public MemberProgress getMemberProgressById(String userId) {
        return memberProgress.get(userId);
    }
}

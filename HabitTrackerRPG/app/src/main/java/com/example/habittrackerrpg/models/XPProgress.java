package com.example.habittrackerrpg.models;

import java.util.Date;

public class XPProgress {
    private String userId;
    private int currentXP;
    private Date dateUpdated;

    public XPProgress() {
        // Default constructor required for calls to DataSnapshot.getValue(XPProgress.class)
    }

    public XPProgress(String userId, int currentXP) {
        this.userId = userId;
        this.currentXP = currentXP;
        this.dateUpdated = new Date();
    }

    public String getUserId() {
        return userId;
    }

    public int getCurrentXP() {
        return currentXP;
    }

    public Date getDateUpdated() {
        return dateUpdated;
    }

    public void setCurrentXP(int currentXP) {
        this.currentXP = currentXP;
        this.dateUpdated = new Date();
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setDateUpdated(Date dateUpdated) {
        this.dateUpdated = dateUpdated;
    }
}

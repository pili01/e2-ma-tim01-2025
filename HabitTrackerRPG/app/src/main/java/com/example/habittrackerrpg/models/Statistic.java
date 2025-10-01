package com.example.habittrackerrpg.models;

import java.util.Date;

public class Statistic {
    private String userId;
    private Date lastTimeAppUsed;
    private Date oldestTimeTaskCompleted;
    private int numberOfActiveDays;
    private int numberOfDaysWithoutTaskMissed;

    public Statistic() {
        // Default constructor required for calls to DataSnapshot.getValue(User.class)
        lastTimeAppUsed = new Date();
        numberOfActiveDays = 0;
        numberOfDaysWithoutTaskMissed = 0;
        oldestTimeTaskCompleted = null;
    }

    public Statistic(String userId) {
        this.userId = userId;
        this.lastTimeAppUsed = new Date();
        this.oldestTimeTaskCompleted = null;
        this.numberOfActiveDays = 0;
        this.numberOfDaysWithoutTaskMissed = 0;
    }

    public String getUserId() {
        return userId;
    }

    public Date getLastTimeAppUsed() {
        return lastTimeAppUsed;
    }

    public Date getOldestTimeTaskCompleted() {
        return oldestTimeTaskCompleted;
    }

    public int getNumberOfActiveDays() {
        return numberOfActiveDays;
    }

    public int getNumberOfDaysWithoutTaskMissed() {
        return numberOfDaysWithoutTaskMissed;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setLastTimeAppUsed(Date lastTimeAppUsed) {
        this.lastTimeAppUsed = lastTimeAppUsed;
    }

    public void setOldestTimeTaskCompleted(Date oldestTimeTaskCompleted) {
        this.oldestTimeTaskCompleted = oldestTimeTaskCompleted;
    }

    public void setNumberOfActiveDays(int numberOfActiveDays) {
        this.numberOfActiveDays = numberOfActiveDays;
    }

    public void setNumberOfDaysWithoutTaskMissed(int numberOfDaysWithoutTaskMissed) {
        this.numberOfDaysWithoutTaskMissed = numberOfDaysWithoutTaskMissed;
    }
}

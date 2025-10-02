package com.example.habittrackerrpg.models;

import android.util.Log;

public class UserProgress {
    private int level;
    private int xp;
    private int pp;
    private String title;

    private static final int[] TITLES_LEVELS = {1, 2, 3};
    private static final String[] TITLES = {"Beginner", "Intermediate", "Advanced"};

    public UserProgress() {
        this.level = 1;
        this.xp = 0;
        this.pp = 0;
        this.title = TITLES[0];
    }

    public UserProgress(int level, int xp, int pp, String title) {
        this.level = level;
        this.xp = xp;
        this.pp = pp;
        updateTitle();
    }

    public int getXpForNextLevel() {
        int xpRequired = 200;
        for (int i = 1; i < level; i++) {
            xpRequired = roundToNextHundred(xpRequired * 2 + xpRequired / 2);
        }
        Log.d("UserProgress", "XP required for next level (" + (level + 1) + "): " + xpRequired);
        return xpRequired;
    }

    public void addXp(int amount) {
        xp += amount;
        while (xp >= getXpForNextLevel()) {
            levelUp();
        }
    }

    public int calculateNewDifficultyForTask(int taskDifficultyXPs) {
        var newXPValue = taskDifficultyXPs;
        for (int i = 1; i < level; i++) {
            newXPValue = (int) Math.round(newXPValue + newXPValue / 2.0);
        }
        Log.d("UserProgress", "Old value: " + taskDifficultyXPs + " vs New XP Value for Difficulty: " + newXPValue + " at level: " + level);
        return newXPValue;
    }

    public int calculateNewPriorityForTask(int taskPriorityXPs) {
        var newXPValue = taskPriorityXPs;
        for (int i = 1; i < level; i++) {
            newXPValue = (int) Math.round(newXPValue + newXPValue / 2.0);
        }
        Log.d("UserProgress", "Old value: " + taskPriorityXPs + " vs New XP Value for Priority: " + newXPValue + " at level: " + level);
        return newXPValue;
    }

    private void levelUp() {
        xp -= getXpForNextLevel();
        level++;
        updateTitle();
        int ppReward = (level == 2) ? 40 : (int) Math.round(pp * 1.75);
        pp += ppReward;
        Log.d("UserProgress", "Leveled up to " + level + "! Earned " + ppReward + " PP. New total PP: " + pp);
    }

    private void updateTitle() {
        if (level <= TITLES.length) {
            title = TITLES[level - 1];
        } else {
            title = "Master";
        }
    }

    private int roundToNextHundred(int value) {
        return ((value + 99) / 100) * 100;
    }

    // Getters for UI
    public int getLevel() {
        return level;
    }

    public int getXp() {
        return xp;
    }

    public int getPp() {
        return pp;
    }

    public String getTitle() {
        return title;
    }

    public int getXpToNextLevel() {
        return getXpForNextLevel() - xp;
    }
}

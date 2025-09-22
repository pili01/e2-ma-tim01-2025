package com.example.habittrackerrpg.utils;

import android.content.Context;
import android.util.Log;

import com.example.habittrackerrpg.enums.TaskStatus;
import com.example.habittrackerrpg.models.Task;

public class XpManager {
    
    private static final String TAG = "XpManager";
    
    // XP and level - simple variables
    private static int totalXp = 0;
    private static int level = 1;
    private static int powerPoints = 40;
    
    // Daily quotas - simple variables
    private static int dailyVeryEasy = 0;
    private static int dailyEasy = 0;
    private static int dailyHard = 0;
    private static int dailyNormal = 0;
    private static int dailyImportant = 0;
    private static int dailyExtremelyImportant = 0;
    
    // Weekly quotas - simple variables
    private static int weeklyExtremelyHard = 0;
    
    // Monthly quotas - simple variables
    private static int monthlySpecial = 0;
    
    // Time tracking - when quotas were last reset
    private static String lastResetDate = "";
    private static String lastResetWeek = "";
    private static String lastResetMonth = "";
    
    /**
     * Award XP for completed task
     */
    public static boolean awardXpForTask(Context context, Task task) {
        if (task == null || task.getStatus() != TaskStatus.COMPLETED) {
            Log.e(TAG, "Task not completed");
            return false;
        }
        
        // Check and reset quotas if needed
        checkAndResetQuotas();
        
        // Check quotas and get XP that can be awarded
        int xpToAward = getAwardableXp(task);
        if (xpToAward <= 0) {
            Log.e(TAG, "Quota exceeded for task: " + task.getName());
            return false;
        }
        
        // Increment quotas
        incrementQuotas(task);
        
        // Award XP
        totalXp = totalXp + xpToAward;
        
        // Check level up
        checkLevelUp();
        
        Log.d(TAG, "Awarded " + xpToAward + " XP for task: " + task.getName());
        return true;
    }
    
    /**
     * Dobija XP koji se može dodeliti
     */
    private static int getAwardableXp(Task task) {
        int difficulty = task.getDifficulty();
        int priority = task.getPriority();
        
        int difficultyXp = 0;
        int priorityXp = 0;
        
        // Proverava težinu
        if (canAwardDifficultyXp(difficulty)) {
            switch (difficulty) {
                case 1: difficultyXp = 1; break;  // Veoma lak
                case 2: difficultyXp = 3; break;  // Lak
                case 3: difficultyXp = 7; break;  // Težak
                case 4: difficultyXp = 20; break; // Ekstremno težak
            }
        }
        
        // Proverava prioritet
        if (canAwardPriorityXp(priority)) {
            switch (priority) {
                case 1: priorityXp = 1; break;   // Normalan
                case 2: priorityXp = 3; break;   // Važan
                case 3: priorityXp = 10; break; // Ekstremno važan
                case 4: priorityXp = 100; break; // Specijalan
            }
        }
        
        return difficultyXp + priorityXp;
    }
    
    /**
     * Proverava da li se može dodeliti XP za težinu
     */
    private static boolean canAwardDifficultyXp(int difficulty) {
        switch (difficulty) {
            case 1: // Very easy: max 5 daily
                return dailyVeryEasy < 5;
            case 2: // Easy: max 5 daily
                return dailyEasy < 5;
            case 3: // Hard: max 2 daily
                return dailyHard < 2;
            case 4: // Extremely hard: max 1 weekly
                return weeklyExtremelyHard < 1;
            default:
                return true;
        }
    }
    
    /**
     * Proverava da li se može dodeliti XP za prioritet
     */
    private static boolean canAwardPriorityXp(int priority) {
        switch (priority) {
            case 1: // Normal: max 5 daily
                return dailyNormal < 5;
            case 2: // Important: max 5 daily
                return dailyImportant < 5;
            case 3: // Extremely important: max 2 daily
                return dailyExtremelyImportant < 2;
            case 4: // Special: max 1 monthly
                return monthlySpecial < 1;
            default:
                return true;
        }
    }
    
    /**
     * Povećava kvote za dodeljene XP komponente
     */
    private static void incrementQuotas(Task task) {
        int difficulty = task.getDifficulty();
        int priority = task.getPriority();
        
        // Increment difficulty quota if XP was awarded
        if (canAwardDifficultyXp(difficulty)) {
            switch (difficulty) {
                case 1: dailyVeryEasy++; break;
                case 2: dailyEasy++; break;
                case 3: dailyHard++; break;
                case 4: weeklyExtremelyHard++; break;
            }
        }
        
        // Increment priority quota if XP was awarded
        if (canAwardPriorityXp(priority)) {
            switch (priority) {
                case 1: dailyNormal++; break;
                case 2: dailyImportant++; break;
                case 3: dailyExtremelyImportant++; break;
                case 4: monthlySpecial++; break;
            }
        }
    }
    
    /**
     * Proverava level up
     */
    private static void checkLevelUp() {
        int newLevel = calculateLevel(totalXp);
        
        if (newLevel > level) {
            level = newLevel;
            int ppGained = calculatePpForLevel(newLevel);
            powerPoints = powerPoints + ppGained;
            
            Log.d(TAG, "Level up! New level: " + newLevel + ", PP gained: " + ppGained);
        }
    }
    
    /**
     * Računa nivo na osnovu ukupnog XP
     */
    private static int calculateLevel(int totalXp) {
        if (totalXp < 200) return 1;
        if (totalXp < 500) return 2;
        if (totalXp < 1250) return 3;
        return 4;
    }
    
    /**
     * Računa PP za nivo
     */
    private static int calculatePpForLevel(int level) {
        switch (level) {
            case 1: return 40;
            case 2: return 70;
            case 3: return 123;
            case 4: return 200;
            default: return 40;
        }
    }
    
    // GETTER METHODS - return variable values
    public static int getTotalXp(Context context) {
        return totalXp;
    }
    
    public static int getLevel(Context context) {
        return level;
    }
    
    public static int getPp(Context context) {
        return powerPoints;
    }
    
    /**
     * Uklanja XP kada se zadatak označi kao neurađen
     */
    public static boolean removeXpForTask(Context context, Task task) {
        if (task == null || task.getStatus() == TaskStatus.COMPLETED) {
            Log.e(TAG, "Ne može se ukloniti XP za urađen zadatak");
            return false;
        }
        
        int xpToRemove = task.getXpValue();
        if (xpToRemove <= 0) {
            Log.e(TAG, "Zadatak nema XP vrednost za uklanjanje");
            return false;
        }
        
        totalXp = Math.max(0, totalXp - xpToRemove);
        level = calculateLevel(totalXp);
        
        Log.d(TAG, "Uklonjeno " + xpToRemove + " XP za zadatak: " + task.getName());
        return true;
    }
    
    /**
     * Dobija XP potreban za sledeći nivo
     */
    public static int getXpNeededForNextLevel(Context context) {
        switch (level) {
            case 1: return 200 - totalXp;
            case 2: return 500 - totalXp;
            case 3: return 1250 - totalXp;
            default: return 0; // Max level
        }
    }
    
    /**
     * Dobija procenat napretka za trenutni nivo
     */
    public static float getLevelProgress(Context context) {
        int levelStartXp, levelEndXp;
        switch (level) {
            case 1:
                levelStartXp = 0;
                levelEndXp = 200;
                break;
            case 2:
                levelStartXp = 200;
                levelEndXp = 500;
                break;
            case 3:
                levelStartXp = 500;
                levelEndXp = 1250;
                break;
            default:
                return 1.0f; // Max level
        }
        
        int levelXp = totalXp - levelStartXp;
        int levelTotalXp = levelEndXp - levelStartXp;
        
        return (float) levelXp / levelTotalXp;
    }
    
    /**
     * Reset daily quotas (called every day)
     */
    public static void resetDailyQuotas() {
        dailyVeryEasy = 0;
        dailyEasy = 0;
        dailyHard = 0;
        dailyNormal = 0;
        dailyImportant = 0;
        dailyExtremelyImportant = 0;
        Log.d(TAG, "Daily quotas reset");
    }
    
    /**
     * Reset weekly quotas (called every week)
     */
    public static void resetWeeklyQuotas() {
        weeklyExtremelyHard = 0;
        Log.d(TAG, "Weekly quotas reset");
    }
    
    /**
     * Reset monthly quotas (called every month)
     */
    public static void resetMonthlyQuotas() {
        monthlySpecial = 0;
        Log.d(TAG, "Monthly quotas reset");
    }
    
    /**
     * Check and reset quotas if needed based on time
     */
    private static void checkAndResetQuotas() {
        String today = getTodayString();
        String thisWeek = getThisWeekString();
        String thisMonth = getThisMonthString();
        
        // Reset daily quotas if new day
        if (!today.equals(lastResetDate)) {
            resetDailyQuotas();
            lastResetDate = today;
            Log.d(TAG, "Daily quotas reset for new day: " + today);
        }
        
        // Reset weekly quotas if new week
        if (!thisWeek.equals(lastResetWeek)) {
            resetWeeklyQuotas();
            lastResetWeek = thisWeek;
            Log.d(TAG, "Weekly quotas reset for new week: " + thisWeek);
        }
        
        // Reset monthly quotas if new month
        if (!thisMonth.equals(lastResetMonth)) {
            resetMonthlyQuotas();
            lastResetMonth = thisMonth;
            Log.d(TAG, "Monthly quotas reset for new month: " + thisMonth);
        }
    }
    
    /**
     * Get today's date as string (yyyy-MM-dd)
     */
    private static String getTodayString() {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
        return sdf.format(new java.util.Date());
    }
    
    /**
     * Get this week's string (yyyy-Www)
     */
    private static String getThisWeekString() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int year = cal.get(java.util.Calendar.YEAR);
        int week = cal.get(java.util.Calendar.WEEK_OF_YEAR);
        return year + "-W" + String.format("%02d", week);
    }
    
    /**
     * Get this month's string (yyyy-MM)
     */
    private static String getThisMonthString() {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.getDefault());
        return sdf.format(new java.util.Date());
    }
}
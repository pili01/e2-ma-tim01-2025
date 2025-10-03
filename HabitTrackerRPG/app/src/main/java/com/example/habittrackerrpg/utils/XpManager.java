package com.example.habittrackerrpg.utils;

import android.content.Context;
import android.util.Log;

import com.example.habittrackerrpg.enums.TaskStatus;
import com.example.habittrackerrpg.models.Task;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class XpManager {
    
    private static final String TAG = "XpManager";
    
    // XP and level - loaded from SharedPreferences
    private static int totalXp = 0;
    private static int level = 1;
    private static int powerPoints = 40;
    
    // Daily quotas - loaded from SharedPreferences
    private static int dailyVeryEasy = 0;
    private static int dailyEasy = 0;
    private static int dailyHard = 0;
    private static int dailyNormal = 0;
    private static int dailyImportant = 0;
    private static int dailyExtremelyImportant = 0;
    
    // Weekly quotas - loaded from SharedPreferences
    private static int weeklyExtremelyHard = 0;
    
    // Monthly quotas - loaded from SharedPreferences
    private static int monthlySpecial = 0;
    
    // Flag to track if data is loaded
    private static boolean dataLoaded = false;
    
    // Time tracking - when quotas were last reset
    private static String lastResetDate = "";
    private static String lastResetWeek = "";
    private static String lastResetMonth = "";
    
    /**
     * Učitava podatke iz SharedPreferences
     */
    private static void loadData(Context context) {
        if (dataLoaded || context == null) return;
        
        android.content.SharedPreferences prefs = context.getSharedPreferences("XpManager", Context.MODE_PRIVATE);
        
        totalXp = prefs.getInt("totalXp", 0);
        level = prefs.getInt("level", 1);
        powerPoints = prefs.getInt("powerPoints", 40);
        
        dailyVeryEasy = prefs.getInt("dailyVeryEasy", 0);
        dailyEasy = prefs.getInt("dailyEasy", 0);
        dailyHard = prefs.getInt("dailyHard", 0);
        dailyNormal = prefs.getInt("dailyNormal", 0);
        dailyImportant = prefs.getInt("dailyImportant", 0);
        dailyExtremelyImportant = prefs.getInt("dailyExtremelyImportant", 0);
        
        weeklyExtremelyHard = prefs.getInt("weeklyExtremelyHard", 0);
        monthlySpecial = prefs.getInt("monthlySpecial", 0);
        
        lastResetDate = prefs.getString("lastResetDate", "");
        lastResetWeek = prefs.getString("lastResetWeek", "");
        lastResetMonth = prefs.getString("lastResetMonth", "");
        
        dataLoaded = true;
        Log.d(TAG, "Data loaded from SharedPreferences");
    }
    
    /**
     * Čuva podatke u SharedPreferences
     */
    private static void saveData(Context context) {
        if (context == null) return;
        
        android.content.SharedPreferences prefs = context.getSharedPreferences("XpManager", Context.MODE_PRIVATE);
        android.content.SharedPreferences.Editor editor = prefs.edit();
        
        editor.putInt("totalXp", totalXp);
        editor.putInt("level", level);
        editor.putInt("powerPoints", powerPoints);
        
        editor.putInt("dailyVeryEasy", dailyVeryEasy);
        editor.putInt("dailyEasy", dailyEasy);
        editor.putInt("dailyHard", dailyHard);
        editor.putInt("dailyNormal", dailyNormal);
        editor.putInt("dailyImportant", dailyImportant);
        editor.putInt("dailyExtremelyImportant", dailyExtremelyImportant);
        
        editor.putInt("weeklyExtremelyHard", weeklyExtremelyHard);
        editor.putInt("monthlySpecial", monthlySpecial);
        
        editor.putString("lastResetDate", lastResetDate);
        editor.putString("lastResetWeek", lastResetWeek);
        editor.putString("lastResetMonth", lastResetMonth);
        
        editor.apply();
        Log.d(TAG, "Data saved to SharedPreferences");
    }
    
    /**
     * Award XP for created task (ACTIVE status)
     */
    public static boolean awardXpForTask(Context context, Task task, List<Task> existingTasks) {
        if (task == null || task.getStatus() != TaskStatus.ACTIVE) {
            Log.e(TAG, "Task not active");
            return false;
        }
        
        // Load data from SharedPreferences
        loadData(context);
        
        // Calculate XP based on existing tasks
        int xpToAward = getPotentialXp(task, existingTasks);
        if (xpToAward <= 0) {
            Log.e(TAG, "Quota exceeded for task: " + task.getName());
            return false;
        }
        
        // Set XP value to task
        task.setXpValue(xpToAward);
        
        // Award XP
        totalXp = totalXp + xpToAward;
        
        // Check level up
        checkLevelUp();
        
        Log.d(TAG, "Awarded " + xpToAward + " XP for task: " + task.getName());
        
        // Save data to SharedPreferences
        saveData(context);
        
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
    public static boolean canAwardDifficultyXp(int difficulty) {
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
    public static boolean canAwardPriorityXp(int priority) {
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
     * Vraća XP koji bi se mogao dodeliti za zadatak na osnovu postojećih zadataka (koristi createdAt - NE KORISTI SE VIŠE)
     * @deprecated Koristi getPotentialXpForCompletedTask za završavanje taskova
     */
    @Deprecated
    public static int getPotentialXp(Task task, List<Task> existingTasks) {
        int difficulty = task.getDifficulty();
        int priority = task.getPriority();
        
        // Brojači za svaki tip zadatka
        int countVeryEasy = 0;      // Veoma lak
        int countEasy = 0;          // Lak
        int countHard = 0;          // Težak
        int countExtremelyHard = 0; // Ekstremno težak
        int countNormal = 0;        // Normalan
        int countImportant = 0;     // Važan
        int countExtremelyImportant = 0; // Ekstremno važan
        int countSpecial = 0;       // Specijalan
        
        long currentTime = System.currentTimeMillis();
        long dayStart = currentTime - (24 * 60 * 60 * 1000L); // Poslednja 24 sata
        long weekStart = currentTime - (7 * 24 * 60 * 60 * 1000L); // Poslednja nedelja
        long monthStart = currentTime - (30 * 24 * 60 * 60 * 1000L); // Poslednji mesec
        
        // Brojimo postojeće zadatke
        for (Task existingTask : existingTasks) {
            long createdAt = existingTask.getCreatedAt();
            
            // Brojimo težinu zadatka
            switch (existingTask.getDifficulty()) {
                case 1: // Veoma lak - dnevna kvota
                    if (createdAt >= dayStart) countVeryEasy++;
                    break;
                case 2: // Lak - dnevna kvota
                    if (createdAt >= dayStart) countEasy++;
                    break;
                case 3: // Težak - dnevna kvota
                    if (createdAt >= dayStart) countHard++;
                    break;
                case 4: // Ekstremno težak - nedeljna kvota
                    if (createdAt >= weekStart) countExtremelyHard++;
                    break;
            }
            
            // Brojimo prioritet zadatka
            switch (existingTask.getPriority()) {
                case 1: // Normalan - dnevna kvota
                    if (createdAt >= dayStart) countNormal++;
                    break;
                case 2: // Važan - dnevna kvota
                    if (createdAt >= dayStart) countImportant++;
                    break;
                case 3: // Ekstremno važan - dnevna kvota
                    if (createdAt >= dayStart) countExtremelyImportant++;
                    break;
                case 4: // Specijalan - mesečna kvota
                    if (createdAt >= monthStart) countSpecial++;
                    break;
            }
        }
        
        int difficultyXp = 0;
        int priorityXp = 0;
        
        // Proverava težinu na osnovu kvota
        switch (difficulty) {
            case 1: // Veoma lak - max 5 dnevno
                if (countVeryEasy < 5) difficultyXp = 1;
                break;
            case 2: // Lak - max 5 dnevno
                if (countEasy < 5) difficultyXp = 3;
                break;
            case 3: // Težak - max 2 dnevno
                if (countHard < 2) difficultyXp = 7;
                break;
            case 4: // Ekstremno težak - max 1 nedeljno
                if (countExtremelyHard < 1) difficultyXp = 20;
                break;
        }
        
        // Proverava prioritet na osnovu kvota
        switch (priority) {
            case 1: // Normalan - max 5 dnevno
                if (countNormal < 5) priorityXp = 1;
                break;
            case 2: // Važan - max 5 dnevno
                if (countImportant < 5) priorityXp = 3;
                break;
            case 3: // Ekstremno važan - max 2 dnevno
                if (countExtremelyImportant < 2) priorityXp = 10;
                break;
            case 4: // Specijalan - max 1 mesečno
                if (countSpecial < 1) priorityXp = 100;
                break;
        }
        
        Log.d(TAG, "getPotentialXp for task: " + task.getName() + 
                   ", difficulty: " + difficulty + 
                   ", priority: " + priority +
                   ", countVeryEasy: " + countVeryEasy +
                   ", countEasy: " + countEasy +
                   ", countHard: " + countHard +
                   ", countExtremelyHard: " + countExtremelyHard +
                   ", countNormal: " + countNormal +
                   ", countImportant: " + countImportant +
                   ", countExtremelyImportant: " + countExtremelyImportant +
                   ", countSpecial: " + countSpecial +
                   ", difficultyXp: " + difficultyXp +
                   ", priorityXp: " + priorityXp +
                   ", result: " + (difficultyXp + priorityXp));
        
        return difficultyXp + priorityXp;
    }
    
    /**
     * Vraća XP vrednosti (difficulty i priority) za završeni task na osnovu kvote ZAVRŠENIH taskova.
     * Broji taskove po completedAt datumu (ne createdAt).
     * Vraća int[] sa [0]=difficultyXp, [1]=priorityXp, [2]=quotaExceeded (1=prekoračena, 0=OK)
     */
    public static int[] getPotentialXpForCompletedTask(Task task, List<Task> completedTasks) {
        int difficulty = task.getDifficulty();
        int priority = task.getPriority();
        
        // Brojači za svaki tip zadatka (samo ZAVRŠENI)
        int countVeryEasy = 0;      // Veoma lak
        int countEasy = 0;          // Lak
        int countHard = 0;          // Težak
        int countExtremelyHard = 0; // Ekstremno težak
        int countNormal = 0;        // Normalan
        int countImportant = 0;     // Važan
        int countExtremelyImportant = 0; // Ekstremno važan
        int countSpecial = 0;       // Specijalan
        
        long currentTime = System.currentTimeMillis();
        long dayStart = currentTime - (24 * 60 * 60 * 1000L); // Poslednja 24 sata
        long weekStart = currentTime - (7 * 24 * 60 * 60 * 1000L); // Poslednja nedelja
        long monthStart = currentTime - (30 * 24 * 60 * 60 * 1000L); // Poslednji mesec
        
        // Brojimo ZAVRŠENE zadatke po completedAt datumu
        for (Task completedTask : completedTasks) {
            // Proveravamo da li je task zaista završen i ima completedAt
            if (completedTask.getStatus() != TaskStatus.COMPLETED || completedTask.getCompletedAt() == 0) {
                continue;
            }
            
            // VAŽNO: Isključujemo trenutni task iz brojanja (ne brojimo ga samog)
            if (completedTask.getId() == task.getId()) {
                continue;
            }
            
            // VAŽNO: Brojimo samo taskove ISTOG korisnika (svaki user ima svoju kvotu!)
            if (completedTask.getUserId() == null || task.getUserId() == null || 
                !completedTask.getUserId().equals(task.getUserId())) {
                Log.d(TAG, "Skipping task from different user: " + completedTask.getName() + 
                           " (userId: " + completedTask.getUserId() + " vs " + task.getUserId() + ")");
                continue;
            }
            
            long completedAt = completedTask.getCompletedAt();
            
            // Brojimo težinu zadatka
            switch (completedTask.getDifficulty()) {
                case 1: // Veoma lak - dnevna kvota
                    if (completedAt >= dayStart) countVeryEasy++;
                    break;
                case 2: // Lak - dnevna kvota
                    if (completedAt >= dayStart) countEasy++;
                    break;
                case 3: // Težak - dnevna kvota
                    if (completedAt >= dayStart) countHard++;
                    break;
                case 4: // Ekstremno težak - nedeljna kvota
                    if (completedAt >= weekStart) countExtremelyHard++;
                    break;
            }
            
            // Brojimo prioritet zadatka
            switch (completedTask.getPriority()) {
                case 1: // Normalan - dnevna kvota
                    if (completedAt >= dayStart) countNormal++;
                    break;
                case 2: // Važan - dnevna kvota
                    if (completedAt >= dayStart) countImportant++;
                    break;
                case 3: // Ekstremno važan - dnevna kvota
                    if (completedAt >= dayStart) countExtremelyImportant++;
                    break;
                case 4: // Specijalan - mesečna kvota
                    if (completedAt >= monthStart) countSpecial++;
                    break;
            }
        }
        
        int difficultyXp = 0;
        int priorityXp = 0;
        
        // Proverava težinu na osnovu kvota
        switch (difficulty) {
            case 1: // Veoma lak - max 5 dnevno
                if (countVeryEasy < 5) difficultyXp = 1;
                break;
            case 2: // Lak - max 5 dnevno
                if (countEasy < 5) difficultyXp = 3;
                break;
            case 3: // Težak - max 2 dnevno
                if (countHard < 2) difficultyXp = 7;
                break;
            case 4: // Ekstremno težak - max 1 nedeljno
                if (countExtremelyHard < 1) difficultyXp = 20;
                break;
        }
        
        // Proverava prioritet na osnovu kvota
        switch (priority) {
            case 1: // Normalan - max 5 dnevno
                if (countNormal < 5) priorityXp = 1;
                break;
            case 2: // Važan - max 5 dnevno
                if (countImportant < 5) priorityXp = 3;
                break;
            case 3: // Ekstremno važan - max 2 dnevno
                if (countExtremelyImportant < 2) priorityXp = 10;
                break;
            case 4: // Specijalan - max 1 mesečno
                if (countSpecial < 1) priorityXp = 100;
                break;
        }
        
        // Provera da li je kvota prekoračena (ako je BAR JEDAN 0, kvota je prekoračena)
        int quotaExceeded = (difficultyXp == 0 || priorityXp == 0) ? 1 : 0;
        
        Log.d(TAG, "getPotentialXpForCompletedTask for task: " + task.getName() + 
                   ", difficulty: " + difficulty + 
                   ", priority: " + priority +
                   ", countVeryEasy: " + countVeryEasy +
                   ", countEasy: " + countEasy +
                   ", countHard: " + countHard +
                   ", countExtremelyHard: " + countExtremelyHard +
                   ", countNormal: " + countNormal +
                   ", countImportant: " + countImportant +
                   ", countExtremelyImportant: " + countExtremelyImportant +
                   ", countSpecial: " + countSpecial +
                   ", difficultyXp: " + difficultyXp +
                   ", priorityXp: " + priorityXp +
                   ", quotaExceeded: " + quotaExceeded);
        
        return new int[]{difficultyXp, priorityXp, quotaExceeded};
    }
    
    /**
     * Vraća XP koji bi se mogao dodeliti za zadatak bez povećavanja kvota (stara metoda)
     */
    public static int getPotentialXp(Task task) {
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
        
        Log.d(TAG, "Quotas updated - VeryEasy: " + dailyVeryEasy + 
                   ", Easy: " + dailyEasy + 
                   ", Hard: " + dailyHard + 
                   ", Normal: " + dailyNormal + 
                   ", Important: " + dailyImportant + 
                   ", ExtremelyImportant: " + dailyExtremelyImportant);
    }
    
    /**
     * Check and reset quotas if needed based on time
     */
    private static void checkAndResetQuotas() {
        Calendar calendar = Calendar.getInstance();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.getTime());
        String thisWeek = new SimpleDateFormat("yyyy-'W'ww", Locale.getDefault()).format(calendar.getTime());
        String thisMonth = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(calendar.getTime());
        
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
     * Reset daily quotas (called every day)
     */
    private static void resetDailyQuotas() {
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
    private static void resetWeeklyQuotas() {
        weeklyExtremelyHard = 0;
        Log.d(TAG, "Weekly quotas reset");
    }
    
    /**
     * Reset monthly quotas (called every month)
     */
    private static void resetMonthlyQuotas() {
        monthlySpecial = 0;
        Log.d(TAG, "Monthly quotas reset");
    }
    
    /**
     * Check for level up
     */
    private static void checkLevelUp() {
        int newLevel = calculateLevel(totalXp);
        if (newLevel > level) {
            level = newLevel;
            powerPoints = level * 40; // Reset power points on level up
            Log.d(TAG, "Level up! New level: " + level + ", Power points: " + powerPoints);
        }
    }
    
    /**
     * Calculate level based on XP
     */
    private static int calculateLevel(int xp) {
        if (xp < 100) return 1;
        if (xp < 300) return 2;
        if (xp < 600) return 3;
        if (xp < 1000) return 4;
        if (xp < 1500) return 5;
        if (xp < 2100) return 6;
        if (xp < 2800) return 7;
        if (xp < 3600) return 8;
        if (xp < 4500) return 9;
        return 10;
    }
    
    // Getters
    public static int getTotalXp() {
        return totalXp;
    }
    
    public static int getLevel() {
        return level;
    }
    
    public static int getPowerPoints() {
        return powerPoints;
    }
    
    // Quota getters for debugging
    public static int getDailyVeryEasy() { return dailyVeryEasy; }
    public static int getDailyEasy() { return dailyEasy; }
    public static int getDailyHard() { return dailyHard; }
    public static int getDailyNormal() { return dailyNormal; }
    public static int getDailyImportant() { return dailyImportant; }
    public static int getDailyExtremelyImportant() { return dailyExtremelyImportant; }
    public static int getWeeklyExtremelyHard() { return weeklyExtremelyHard; }
    public static int getMonthlySpecial() { return monthlySpecial; }
}

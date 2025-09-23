package com.example.habittrackerrpg.utils;

import com.example.habittrackerrpg.enums.TaskStatus;
import com.example.habittrackerrpg.models.Task;

import java.util.Calendar;

public class TaskStatusValidator {
    
    private static final int MAX_DAYS_BACK = 3;
    private static final long MILLIS_PER_DAY = 24 * 60 * 60 * 1000L;
    
    /**
     * Validates if a task can be marked as completed
     */
    public static ValidationResult canMarkAsCompleted(Task task) {
        if (task == null) {
            return new ValidationResult(false, "Zadatak ne postoji");
        }
        
        // Check if task is active
        if (task.getStatus() != TaskStatus.ACTIVE) {
            android.util.Log.d("TaskStatusValidator", "Task " + task.getName() + " not active: " + task.getStatus());
            return new ValidationResult(false, "Samo aktivan zadatak može biti označen kao urađen");
        }
        
        // Check if task has finish date
        if (task.getFinishDate() <= 0) {
            android.util.Log.d("TaskStatusValidator", "Task " + task.getName() + " has no finish date");
            return new ValidationResult(false, "Zadatak mora imati datum završetka da bi bio označen kao urađen");
        }
        
        // Check if current time is within task execution window
        long currentTime = System.currentTimeMillis();
        
        if (!task.isRecurring()) {
            // For one-time tasks: can complete from finishDate to finishDate + 3 days
            // But also consider executionTime - task is active from executionTime on finishDate
            long taskStartTime = getTaskExecutionStartTime(task);
            long taskEndTime = getTaskExecutionEndTime(task);
            
            if (currentTime < taskStartTime) {
                android.util.Log.d("TaskStatusValidator", "One-time task " + task.getName() + " not yet due: " + 
                    taskStartTime + " > " + currentTime);
                return new ValidationResult(false, "Zadatak se može označiti tek kada dođe vreme za izvršenje");
            }
            
            if (currentTime > taskEndTime) {
                android.util.Log.d("TaskStatusValidator", "One-time task " + task.getName() + " too old: " + 
                    currentTime + " > " + taskEndTime);
                return new ValidationResult(false, "Zadatak se može označiti samo do 3 dana nakon isteka");
            }
        } else {
            // For recurring tasks: can complete from startDate to startDate + 3 days
            // But also consider executionTime - task is active from executionTime on startDate
            long taskStartTime = getTaskExecutionStartTime(task);
            long taskEndTime = getTaskExecutionEndTime(task);
            
            if (currentTime < taskStartTime) {
                android.util.Log.d("TaskStatusValidator", "Recurring task " + task.getName() + " not yet started: " + 
                    taskStartTime + " > " + currentTime);
                return new ValidationResult(false, "Zadatak se može označiti tek kada počne");
            }
            
            if (currentTime > taskEndTime) {
                android.util.Log.d("TaskStatusValidator", "Recurring task " + task.getName() + " too old: " + 
                    currentTime + " > " + taskEndTime);
                return new ValidationResult(false, "Zadatak se može označiti samo do 3 dana nakon početka");
            }
        }
        
        android.util.Log.d("TaskStatusValidator", "Task " + task.getName() + " can be completed!");
        return new ValidationResult(true, "Zadatak može biti označen kao urađen");
    }
    
    /**
     * Checks if a task can be edited
     */
    public static ValidationResult canEditTask(Task task) {
        if (task == null) {
            return new ValidationResult(false, "Zadatak ne postoji");
        }
        
        // Cannot edit completed, incomplete, or cancelled tasks
        if (task.getStatus() == TaskStatus.COMPLETED || 
            task.getStatus() == TaskStatus.INCOMPLETE || 
            task.getStatus() == TaskStatus.CANCELLED) {
            return new ValidationResult(false, "Ne mogu se menjati vremenski završeni, neurađeni ili odrađeni zadaci");
        }
        
        // For recurring tasks, only future occurrences can be edited
        if (task.isRecurring()) {
            long currentTime = System.currentTimeMillis();
            long taskStartTime = getTaskExecutionStartTime(task);
            
            if (currentTime > taskStartTime) {
                return new ValidationResult(false, "Samo buduća ponavljanja mogu da se izmene");
            }
        }
        
        return new ValidationResult(true, "Zadatak može biti izmenjen");
    }
    
    /**
     * Gets the actual start time considering executionTime
     */
    public static long getTaskExecutionStartTime(Task task) {
        long baseDate;
        if (!task.isRecurring()) {
            baseDate = task.getFinishDate();
        } else {
            baseDate = task.getStartDate();
        }
        
        // Parse executionTime (format: "HH:MM")
        String executionTime = task.getExecutionTime();
        if (executionTime == null || executionTime.isEmpty()) {
            return baseDate;
        }
        
        try {
            String[] timeParts = executionTime.split(":");
            int hour = Integer.parseInt(timeParts[0]);
            int minute = Integer.parseInt(timeParts[1]);
            
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(baseDate);
            calendar.set(Calendar.HOUR_OF_DAY, hour);
            calendar.set(Calendar.MINUTE, minute);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            
            return calendar.getTimeInMillis();
        } catch (Exception e) {
            android.util.Log.e("TaskStatusValidator", "Error parsing executionTime: " + executionTime, e);
            return baseDate;
        }
    }
    
    /**
     * Gets the actual end time (startTime + 3 days)
     */
    private static long getTaskExecutionEndTime(Task task) {
        long startTime = getTaskExecutionStartTime(task);
        return startTime + (MAX_DAYS_BACK * MILLIS_PER_DAY);
    }
    
    /**
     * Validates if a task can be marked as cancelled
     */
    public static ValidationResult canMarkAsCancelled(Task task) {
        if (task == null) {
            return new ValidationResult(false, "Zadatak ne postoji");
        }
        
        // Check if task is active
        if (task.getStatus() != TaskStatus.ACTIVE) {
            return new ValidationResult(false, "Samo aktivan zadatak može biti označen kao otkazan");
        }
        
        return new ValidationResult(true, "Zadatak može biti označen kao otkazan");
    }
    
    /**
     * Validates if a task can be marked as paused
     */
    public static ValidationResult canMarkAsPaused(Task task) {
        if (task == null) {
            return new ValidationResult(false, "Zadatak ne postoji");
        }
        
        // Check if task is active
        if (task.getStatus() != TaskStatus.ACTIVE) {
            return new ValidationResult(false, "Samo aktivan zadatak može biti označen kao pauziran");
        }
        
        // Check if task is recurring
        if (!task.isRecurring()) {
            android.util.Log.d("TaskStatusValidator", "Task " + task.getName() + " cannot be paused - not recurring");
            return new ValidationResult(false, "Samo ponavljajući zadaci mogu biti pauzirani");
        }
        
        android.util.Log.d("TaskStatusValidator", "Task " + task.getName() + " can be paused - is recurring");
        
        return new ValidationResult(true, "Zadatak može biti označen kao pauziran");
    }
    
    /**
     * Validates if a task can be marked as active
     */
    public static ValidationResult canMarkAsActive(Task task) {
        if (task == null) {
            return new ValidationResult(false, "Zadatak ne postoji");
        }
        
        // Check if task is paused
        if (task.getStatus() != TaskStatus.PAUSED) {
            return new ValidationResult(false, "Samo pauziran zadatak može biti označen kao aktivan");
        }
        
        return new ValidationResult(true, "Zadatak može biti označen kao aktivan");
    }
    
    /**
     * Checks if a task should be automatically marked as incomplete
     */
    public static boolean shouldMarkAsIncomplete(Task task) {
        if (task == null || task.getStatus() != TaskStatus.ACTIVE) {
            return false;
        }
        
        // Check if task has finish date
        if (task.getFinishDate() <= 0) {
            return false;
        }
        
        // Check if more than 3 days have passed
        long currentTime = System.currentTimeMillis();
        long daysDifference = (currentTime - task.getFinishDate()) / MILLIS_PER_DAY;
        
        return daysDifference > MAX_DAYS_BACK;
    }
    
    /**
     * Gets the appropriate status change buttons for a task
     */
    public static StatusChangeOptions getAvailableStatusChanges(Task task) {
        StatusChangeOptions options = new StatusChangeOptions();
        
        if (task == null) {
            return options;
        }
        
        android.util.Log.d("TaskStatusValidator", "Getting status changes for task: " + task.getName() + 
            ", status: " + task.getStatus() + 
            ", isRecurring: " + task.isRecurring());
        
        switch (task.getStatus()) {
            case ACTIVE:
                if (canMarkAsCompleted(task).isValid()) {
                    options.canComplete = true;
                }
                if (canMarkAsCancelled(task).isValid()) {
                    options.canCancel = true;
                }
                // Only recurring tasks can be paused
                if (task.isRecurring() && canMarkAsPaused(task).isValid()) {
                    options.canPause = true;
                    android.util.Log.d("TaskStatusValidator", "Task " + task.getName() + " can be paused (isRecurring: " + task.isRecurring() + ")");
                } else {
                    android.util.Log.d("TaskStatusValidator", "Task " + task.getName() + " cannot be paused (isRecurring: " + task.isRecurring() + ")");
                }
                break;
                
            case PAUSED:
                if (canMarkAsActive(task).isValid()) {
                    options.canActivate = true;
                }
                break;
                
            case COMPLETED:
            case CANCELLED:
            case INCOMPLETE:
                // No status changes available
                break;
        }
        
        android.util.Log.d("TaskStatusValidator", "Status changes for " + task.getName() + ": " +
            "canComplete=" + options.canComplete + 
            ", canCancel=" + options.canCancel + 
            ", canPause=" + options.canPause + 
            ", canActivate=" + options.canActivate);
        
        return options;
    }
    
    /**
     * Validation result class
     */
    public static class ValidationResult {
        private final boolean valid;
        private final String message;
        
        public ValidationResult(boolean valid, String message) {
            this.valid = valid;
            this.message = message;
        }
        
        public boolean isValid() {
            return valid;
        }
        
        public String getMessage() {
            return message;
        }
    }
    
    /**
     * Available status change options
     */
    public static class StatusChangeOptions {
        public boolean canComplete = false;
        public boolean canCancel = false;
        public boolean canPause = false;
        public boolean canActivate = false;
        
        public boolean hasAnyOption() {
            return canComplete || canCancel || canPause || canActivate;
        }
    }
}


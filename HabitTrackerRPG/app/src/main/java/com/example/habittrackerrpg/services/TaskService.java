package com.example.habittrackerrpg.services;

import android.os.Handler;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.models.TaskCategory;
import com.example.habittrackerrpg.enums.TaskStatus;
import com.example.habittrackerrpg.repositories.TaskRepository;
import com.example.habittrackerrpg.repositories.TaskCategoryRepository;
import com.example.habittrackerrpg.utils.TaskStatusValidator;
import com.example.habittrackerrpg.utils.XpManager;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TaskService {
    
    private static final String TAG = "TaskService";
    
    private final TaskRepository taskRepository;
    private final TaskCategoryRepository categoryRepository;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler();
    
    // Runnable for periodic status checks
    private final Runnable statusCheckRunnable = new Runnable() {
        @Override
        public void run() {
            executor.execute(() -> {
                List<Task> activeTasks = taskRepository.getActiveTasks().getValue();
                if (activeTasks != null) {
                    long currentTime = System.currentTimeMillis();
                    for (Task task : activeTasks) {
                        if (task.getFinishDate() < currentTime) {
                            task.setStatus(TaskStatus.CANCELLED);
                            taskRepository.updateTask(task);
                            Log.d(TAG, "Task " + task.getName() + " expired. Status updated to CANCELLED");
                        }
                    }
                }
                // Schedule next check in 60 seconds
                handler.postDelayed(this, 60_000);
            });
        }
    };
    
    @Inject
    public TaskService(TaskRepository taskRepository, TaskCategoryRepository categoryRepository) {
        this.taskRepository = taskRepository;
        this.categoryRepository = categoryRepository;

        // Initialize test categories
        initializeTestCategories();
        
        // Start periodic status checking
        handler.post(statusCheckRunnable);
    }
    
    private void initializeTestCategories() {
        executor.execute(() -> {
            try {
                // Check if categories already exist by counting them
                int categoryCount = categoryRepository.getTotalCategoryCountSync();
                Log.d(TAG, "Broj postojećih kategorija: " + categoryCount);
                if (categoryCount == 0) {
                    
                    // Create test categories
                    TaskCategory healthCategory = new TaskCategory();
                    healthCategory.setName("Zdravlje");
                    healthCategory.setColor("#4CAF50"); // Green
                    
                    TaskCategory learningCategory = new TaskCategory();
                    learningCategory.setName("Učenje");
                    learningCategory.setColor("#2196F3"); // Blue
                    
                    TaskCategory workCategory = new TaskCategory();
                    workCategory.setName("Posao");
                    workCategory.setColor("#FF9800"); // Orange
                    
                    TaskCategory personalCategory = new TaskCategory();
                    personalCategory.setName("Lično");
                    personalCategory.setColor("#9C27B0"); // Purple
                    
                    // Insert categories
                    Log.d(TAG, "Inserting test categories...");
                    categoryRepository.insertCategory(healthCategory);
                    categoryRepository.insertCategory(learningCategory);
                    categoryRepository.insertCategory(workCategory);
                    categoryRepository.insertCategory(personalCategory);
                    
                    Log.d(TAG, "Test categories initialized");
                    
                    // Wait a bit for insertion to complete
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error initializing test categories", e);
            }
        });
    }
    
    // Task creation with validation
    public LiveData<Boolean> createTask(Task task) {
        Log.d(TAG, "createTask() pozvan za: " + task.getName());
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                Log.d(TAG, "Pokretam validaciju zadatka");
                // Validation
                if (!isValidTask(task)) {
                    Log.e(TAG, "Validacija zadatka neuspešna");
                    result.postValue(false);
                    return;
                }
                
                Log.d(TAG, "Proveravam kategoriju ID: " + task.getCategoryId());
                // Check if category exists by getting it directly from DAO
                TaskCategory category = categoryRepository.getCategoryByIdSync(task.getCategoryId());
                if (category == null) {
                    Log.e(TAG, "Category with ID " + task.getCategoryId() + " not found");
                    result.postValue(false);
                    return;
                }
                
                Log.d(TAG, "Kategorija pronađena: " + category.getName());
                
                // Set default values
                task.setCreatedAt(System.currentTimeMillis());
                task.setStatus(TaskStatus.ACTIVE);
                
                // Get existing tasks for XP calculation
                List<Task> existingTasks = taskRepository.getAllTasksSync();
                
                // Award XP with quota checking BEFORE inserting to database
                boolean xpAwarded = XpManager.awardXpForTask(null, task, existingTasks);
                if (xpAwarded) {
                    Log.d(TAG, "XP awarded for task: " + task.getName() + " (XP: " + task.getXpValue() + ")");
                    task.setQuotaExceeded(false); // Task did not exceed quota
                } else {
                    Log.d(TAG, "XP not awarded for task: " + task.getName() + " (quota exceeded)");
                    task.setQuotaExceeded(true); // Task exceeded quota
                }
                
                Log.d(TAG, "Ubacujem zadatak u bazu");
                // Insert task
                long taskId = taskRepository.insertTask(task);
                task.setId((int) taskId); // Set the generated ID
                
                Log.d(TAG, "Task created successfully: " + task.getName() + " with ID: " + taskId);
                result.postValue(true);
                
            } catch (Exception e) {
                Log.e(TAG, "Error creating task", e);
                result.postValue(false);
            }
        });
        
        return result;
    }
    
    // Task completion with XP calculation
    public LiveData<Boolean> completeTask(Task task, int currentUserLevel) {
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                // Validation
                if (task == null) {
                    Log.e(TAG, "Task is null");
                    result.postValue(false);
                    return;
                }
                
                if (task.getStatus() != TaskStatus.ACTIVE) {
                    Log.e(TAG, "Cannot complete task that is not active. Current status: " + task.getStatus());
                    result.postValue(false);
                    return;
                }
                
                // Check if task is within execution window
                long currentTime = System.currentTimeMillis();
                
                if (!task.isRecurring()) {
                    // For one-time tasks: can complete from finishDate+executionTime to finishDate+executionTime + 3 days
                    long taskStartTime = getTaskExecutionStartTime(task);
                    long taskEndTime = taskStartTime + (3 * 24 * 60 * 60 * 1000L);
                    
                    if (currentTime < taskStartTime) {
                        Log.e(TAG, "Cannot complete one-time task that is not yet due. startTime: " + taskStartTime + ", currentTime: " + currentTime);
                        result.postValue(false);
                        return;
                    }
                    
                    if (currentTime > taskEndTime) {
                        Log.e(TAG, "Cannot complete one-time task that is too old. endTime: " + taskEndTime + ", currentTime: " + currentTime);
                        result.postValue(false);
                        return;
                    }
                } else {
                    // For recurring tasks: can complete from startDate+executionTime to startDate+executionTime + 3 days
                    long taskStartTime = getTaskExecutionStartTime(task);
                    long taskEndTime = taskStartTime + (3 * 24 * 60 * 60 * 1000L);
                    
                    if (currentTime < taskStartTime) {
                        Log.e(TAG, "Cannot complete recurring task that hasn't started yet. startTime: " + taskStartTime + ", currentTime: " + currentTime);
                        result.postValue(false);
                        return;
                    }
                    
                    if (currentTime > taskEndTime) {
                        Log.e(TAG, "Cannot complete recurring task that is too old. endTime: " + taskEndTime + ", currentTime: " + currentTime);
                        result.postValue(false);
                        return;
                    }
                }

                //ovde treba da korisniku povecamo xp korisnika za xp resenog zadatka
                // Complete task
                taskRepository.completeTask(task, currentUserLevel);

                Log.d(TAG, "Task completed successfully: " + task.getName());
                result.postValue(true);
                
            } catch (Exception e) {
                Log.e(TAG, "Error completing task", e);
                result.postValue(false);
            }
        });
        
        return result;
    }
    
    // Task cancellation
    public LiveData<Boolean> cancelTask(Task task) {
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                // Validation
                if (task == null) {
                    Log.e(TAG, "Task is null");
                    result.postValue(false);
                    return;
                }
                
                if (task.getStatus() != TaskStatus.ACTIVE) {
                    Log.e(TAG, "Cannot cancel task that is not active. Current status: " + task.getStatus());
                    result.postValue(false);
                    return;
                }
                
                // Cancel task
                taskRepository.cancelTask(task);
                Log.d(TAG, "Task cancelled successfully: " + task.getName());
                result.postValue(true);
                
            } catch (Exception e) {
                Log.e(TAG, "Error cancelling task", e);
                result.postValue(false);
            }
        });
        
        return result;
    }
    
    // Task pausing
    public LiveData<Boolean> pauseTask(Task task, long remainingTime) {
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                // Validation
                if (task == null) {
                    Log.e(TAG, "Task is null");
                    result.postValue(false);
                    return;
                }
                
                if (task.getStatus() != TaskStatus.ACTIVE) {
                    Log.e(TAG, "Cannot pause task that is not active. Current status: " + task.getStatus());
                    result.postValue(false);
                    return;
                }
                
                if (remainingTime <= 0) {
                    Log.e(TAG, "Remaining time must be positive");
                    result.postValue(false);
                    return;
                }
                
                // Pause task
                taskRepository.pauseTask(task, remainingTime);
                Log.d(TAG, "Task paused successfully: " + task.getName());
                result.postValue(true);
                
            } catch (Exception e) {
                Log.e(TAG, "Error pausing task", e);
                result.postValue(false);
            }
        });
        
        return result;
    }
    
    // Task unpausing
    public LiveData<Boolean> unpauseTask(Task task) {
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                // Validation
                if (task == null) {
                    Log.e(TAG, "Task is null");
                    result.postValue(false);
                    return;
                }
                
                if (task.getStatus() != TaskStatus.PAUSED) {
                    Log.e(TAG, "Cannot unpause task that is not paused. Current status: " + task.getStatus());
                    result.postValue(false);
                    return;
                }
                
                // Calculate new finish date
                long newFinishDate = System.currentTimeMillis() + task.getRemainingTime();
                
                Log.d(TAG, "Unpausing task: " + task.getName() + 
                    ", remainingTime: " + task.getRemainingTime() + 
                    ", newFinishDate: " + new java.util.Date(newFinishDate));
                
                // Unpause task
                taskRepository.unpauseTask(task, newFinishDate);
                Log.d(TAG, "Task unpaused successfully: " + task.getName());
                result.postValue(true);
                
            } catch (Exception e) {
                Log.e(TAG, "Error unpausing task", e);
                result.postValue(false);
            }
        });
        
        return result;
    }
    
    // Task update with validation
    public LiveData<Boolean> updateTask(Task task) {
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                // Validation
                if (!isValidTask(task)) {
                    result.postValue(false);
                    return;
                }
                
                // Check if task exists
                Task existingTask = taskRepository.getTaskByIdSync(task.getId());
                if (existingTask == null) {
                    Log.e(TAG, "Task with ID " + task.getId() + " not found");
                    result.postValue(false);
                    return;
                }
                
                // Check if task can be modified
                if (existingTask.getStatus() == TaskStatus.COMPLETED || existingTask.getStatus() == TaskStatus.CANCELLED) {
                    Log.e(TAG, "Cannot update completed or cancelled task");
                    result.postValue(false);
                    return;
                }
                
                // Check if category exists
                TaskCategory category = categoryRepository.getCategoryByIdSync(task.getCategoryId());
                if (category == null) {
                    Log.e(TAG, "Category with ID " + task.getCategoryId() + " not found");
                    result.postValue(false);
                    return;
                }
                
                // Update task
                taskRepository.updateTask(task);
                Log.d(TAG, "Task updated successfully: " + task.getName());
                result.postValue(true);
                
            } catch (Exception e) {
                Log.e(TAG, "Error updating task", e);
                result.postValue(false);
            }
        });
        
        return result;
    }
    
    // Task deletion with validation
    public LiveData<Boolean> deleteTask(Task task) {
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                // Validation
                if (task == null) {
                    Log.e(TAG, "Task is null");
                    result.postValue(false);
                    return;
                }
                
                // Check if task can be deleted
                if (task.getStatus() == TaskStatus.COMPLETED) {
                    Log.e(TAG, "Cannot delete completed task");
                    result.postValue(false);
                    return;
                }
                
                // Delete task
                taskRepository.deleteTask(task);
                Log.d(TAG, "Task deleted successfully: " + task.getName());
                result.postValue(true);
                
            } catch (Exception e) {
                Log.e(TAG, "Error deleting task", e);
                result.postValue(false);
            }
        });
        
        return result;
    }
    
    // Validation methods
    private boolean isValidTask(Task task) {
        if (task == null) {
            Log.e(TAG, "Task is null");
            return false;
        }
        
        if (task.getName() == null || task.getName().trim().isEmpty()) {
            Log.e(TAG, "Task name is empty");
            return false;
        }
        
        if (task.getName().length() > 100) {
            Log.e(TAG, "Task name is too long (max 100 characters)");
            return false;
        }
        
        if (task.getDescription() != null && task.getDescription().length() > 500) {
            Log.e(TAG, "Task description is too long (max 500 characters)");
            return false;
        }
        
        if (task.getCategoryId() <= 0) {
            Log.e(TAG, "Invalid category ID");
            return false;
        }
        
        if (task.getDifficulty() < 1 || task.getDifficulty() > 4) {
            Log.e(TAG, "Invalid difficulty (must be 1-4)");
            return false;
        }
        
        if (task.getPriority() < 1 || task.getPriority() > 4) {
            Log.e(TAG, "Invalid priority (must be 1-4)");
            return false;
        }
        
        if (task.getFinishDate() <= 0) {
            Log.e(TAG, "Invalid finish date");
            return false;
        }
        
        /*if (task.getFinishDate() < System.currentTimeMillis()) {
            Log.e(TAG, "Finish date is in the past");
            return false;
        }*/
        
        return true;
    }
    
    // Get all tasks by user
    public LiveData<List<Task>> getAllTasksByUser(String userId) {
        return taskRepository.getAllTasksByUser(userId);
    }
    
    // Get all tasks
    public LiveData<List<Task>> getAllTasks() {
        return taskRepository.getAllTasks();
    }
    
    // Get tasks by user and status
    public LiveData<List<Task>> getActiveTasksByUser(String userId) {
        return taskRepository.getActiveTasksByUser(userId);
    }
    
    public LiveData<List<Task>> getCompletedTasksByUser(String userId) {
        return taskRepository.getCompletedTasksByUser(userId);
    }
    
    public LiveData<List<Task>> getCancelledTasksByUser(String userId) {
        return taskRepository.getCancelledTasksByUser(userId);
    }
    
    public LiveData<List<Task>> getPausedTasksByUser(String userId) {
        return taskRepository.getPausedTasksByUser(userId);
    }
    
    // Get tasks by type and user
    public LiveData<List<Task>> getRecurringTasksByUser(String userId) {
        return taskRepository.getRecurringTasksByUser(userId);
    }
    
    public LiveData<List<Task>> getOneTimeTasksByUser(String userId) {
        return taskRepository.getOneTimeTasksByUser(userId);
    }
    
    // Get all categories
    public LiveData<List<TaskCategory>> getAllCategories() {
        return categoryRepository.getAllCategories();
    }
    
    public LiveData<List<TaskCategory>> getAllCategoriesByUser(String userId) {
        return categoryRepository.getAllCategoriesByUser(userId);
    }
    
    // Get task by ID
    public LiveData<Task> getTaskById(int taskId) {
        return taskRepository.getTaskById(taskId);
    }
    
    // Get category by ID
    public LiveData<TaskCategory> getCategoryById(int categoryId) {
        return categoryRepository.getCategoryById(categoryId);
    }
    
    // Get tasks with filters
    public LiveData<List<Task>> getTasksByStatus(TaskStatus status) {
        return taskRepository.getTasksByStatus(status);
    }
    
    public LiveData<List<Task>> getTasksByCategory(int categoryId) {
        return taskRepository.getTasksByCategory(categoryId);
    }
    
    public LiveData<List<Task>> searchTasks(String query) {
        if (query == null || query.trim().isEmpty()) {
            return taskRepository.getAllTasks();
        }
        return taskRepository.searchTasks(query.trim());
    }
    
    // Statistics
    public LiveData<Integer> getTotalXpEarned() {
        return taskRepository.getTotalXpEarned();
    }
    
    public LiveData<Integer> getTaskCountByStatus(TaskStatus status) {
        return taskRepository.getTaskCountByStatus(status);
    }
    
    /**
     * Gets the actual start time considering executionTime
     */
    private long getTaskExecutionStartTime(Task task) {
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
            Log.e(TAG, "Error parsing executionTime: " + executionTime, e);
            return baseDate;
        }
    }
    
    // Auto-incomplete tasks that are older than 3 days
    public LiveData<Integer> processAutoIncompleteTasks() {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                // Get all active tasks
                List<Task> activeTasks = taskRepository.getTasksByStatusSync(TaskStatus.ACTIVE);
                int processedCount = 0;
                
                for (Task task : activeTasks) {
                    if (TaskStatusValidator.shouldMarkAsIncomplete(task)) {
                        task.setStatus(TaskStatus.INCOMPLETE);
                        taskRepository.updateTaskSync(task);
                        processedCount++;
                        Log.d(TAG, "Auto-marked task as incomplete: " + task.getName());
                    }
                }
                
                Log.d(TAG, "Processed " + processedCount + " auto-incomplete tasks");
                result.postValue(processedCount);
                
            } catch (Exception e) {
                Log.e(TAG, "Error processing auto-incomplete tasks", e);
                result.postValue(0);
            }
        });
        
        return result;
    }
    
    // Calculate task success rate for a specific level
    public double calculateTaskSuccessRate(String userId, int level) {
        try {
            Log.d(TAG, "=== CALCULATING SUCCESS RATE ===");
            Log.d(TAG, "User ID: " + userId);
            Log.d(TAG, "Level: " + level);
            
            int completedInLevel = taskRepository.getCompletedTasksInLevel(userId, level);
            int createdInLevel = taskRepository.getCreatedTasksInLevel(userId, level);
            int completedFromPrevious = taskRepository.getCompletedInLevelFromPreviousLevels(userId, level);
            
            Log.d(TAG, "Completed in level " + level + ": " + completedInLevel);
            Log.d(TAG, "Created in level " + level + ": " + createdInLevel);
            Log.d(TAG, "Completed from previous levels: " + completedFromPrevious);
            
            int denominator = createdInLevel + completedFromPrevious;
            
            if (denominator == 0) {
                Log.d(TAG, "No tasks found for level " + level + ", returning 0% success rate");
                return 0.0;
            }
            
            double successRate = (double) completedInLevel / denominator * 100.0;
            Log.d(TAG, String.format("SUCCESS RATE FOR LEVEL %d: %d/%d = %.1f%%", 
                level, completedInLevel, denominator, successRate));
            Log.d(TAG, "=== END CALCULATION ===");
            
            return successRate;
        } catch (Exception e) {
            Log.e(TAG, "Error calculating task success rate", e);
            return 0.0;
        }
    }
    
    // Category management methods
    public LiveData<Boolean> createCategory(TaskCategory category) {
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                // Validation
                if (category == null || category.getName() == null || category.getName().trim().isEmpty()) {
                    Log.e(TAG, "Invalid category data");
                    result.postValue(false);
                    return;
                }
                
                // Validate color
                if (category.getColor() == null || category.getColor().trim().isEmpty()) {
                    Log.e(TAG, "Invalid category color");
                    result.postValue(false);
                    return;
                }
                
                // Check if category name already exists
                try {
                    List<TaskCategory> existingCategories = categoryRepository.getAllCategoriesByUserSync(category.getUserId());
                    if (existingCategories != null) {
                        for (TaskCategory existing : existingCategories) {
                            if (existing.getName() != null && existing.getName().equalsIgnoreCase(category.getName().trim())) {
                                Log.e(TAG, "Category name already exists: " + category.getName());
                                result.postValue(false);
                                return;
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error checking existing categories", e);
                    // Continue with creation if we can't check existing categories
                }
                
                // Create category
                categoryRepository.insertCategory(category);
                Log.d(TAG, "Category created successfully: " + category.getName());
                result.postValue(true);
                
            } catch (Exception e) {
                Log.e(TAG, "Error creating category", e);
                result.postValue(false);
            }
        });
        
        return result;
    }
    
    public LiveData<Boolean> updateCategory(TaskCategory category) {
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                // Validation
                if (category == null || category.getName() == null || category.getName().trim().isEmpty()) {
                    Log.e(TAG, "Invalid category data");
                    result.postValue(false);
                    return;
                }
                
                // Check if category exists
                TaskCategory existingCategory = categoryRepository.getCategoryByIdSync(category.getId());
                if (existingCategory == null) {
                    Log.e(TAG, "Category not found: " + category.getId());
                    result.postValue(false);
                    return;
                }
                
                // Update category
                categoryRepository.updateCategory(category);
                Log.d(TAG, "Category updated successfully: " + category.getName());
                result.postValue(true);
                
            } catch (Exception e) {
                Log.e(TAG, "Error updating category", e);
                result.postValue(false);
            }
        });
        
        return result;
    }
    
    public LiveData<Boolean> deleteCategory(TaskCategory category) {
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                // Validation
                if (category == null) {
                    Log.e(TAG, "Category is null");
                    result.postValue(false);
                    return;
                }
                
                // Check if category has active tasks
                List<Task> activeTasks = taskRepository.getTasksByStatusSync(TaskStatus.ACTIVE);
                for (Task task : activeTasks) {
                    if (task.getCategoryId() == category.getId()) {
                        Log.e(TAG, "Cannot delete category with active tasks: " + category.getName());
                        result.postValue(false);
                        return;
                    }
                }
                
                // Delete category
                categoryRepository.deleteCategory(category);
                Log.d(TAG, "Category deleted successfully: " + category.getName());
                result.postValue(true);
                
            } catch (Exception e) {
                Log.e(TAG, "Error deleting category", e);
                result.postValue(false);
            }
        });
        
        return result;
    }
    
    public LiveData<Boolean> hasActiveTasksInCategory(int categoryId) {
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        
        executor.execute(() -> {
            try {
                List<Task> activeTasks = taskRepository.getTasksByStatusSync(TaskStatus.ACTIVE);
                boolean hasActiveTasks = false;
                
                for (Task task : activeTasks) {
                    if (task.getCategoryId() == categoryId) {
                        hasActiveTasks = true;
                        break;
                    }
                }
                
                result.postValue(hasActiveTasks);
                
            } catch (Exception e) {
                Log.e(TAG, "Error checking active tasks in category", e);
                result.postValue(false);
            }
        });
        
        return result;
    }
    
    // Cleanup
    public void cleanup() {
        handler.removeCallbacks(statusCheckRunnable);
    }
}

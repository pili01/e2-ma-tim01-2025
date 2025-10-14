package com.example.habittrackerrpg.repositories;

import static android.content.ContentValues.TAG;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.dao.TaskDao;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.enums.TaskStatus;
import com.example.habittrackerrpg.models.TaskCategory;
import com.example.habittrackerrpg.utils.XpManager;
import com.example.habittrackerrpg.services.SpecialMissionService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TaskRepository {

    private final TaskDao taskDao;
    private final StatisticsRepository statisticsRepository;
    private final UserRepository userRepository;
    private final SpecialMissionService specialMissionService;
    private final MutableLiveData<Map<String, Integer>> taskCountsLiveData;
    private final MutableLiveData<Map<Integer, Integer>> tasksCompletedByCategoryLiveData;
    private final MutableLiveData<Float> averageDifficultyOfCompletedTasks;

    private final Executor executor = Executors.newSingleThreadExecutor();

    @Inject
    public TaskRepository(TaskDao taskDao, UserRepository userRepository, StatisticsRepository statisticsRepository, SpecialMissionService specialMissionService) {
        this.taskDao = taskDao;
        this.userRepository = userRepository;
        this.statisticsRepository = statisticsRepository;
        this.specialMissionService = specialMissionService;
        this.taskCountsLiveData = new MutableLiveData<>();
        this.tasksCompletedByCategoryLiveData = new MutableLiveData<>();
        this.averageDifficultyOfCompletedTasks = new MutableLiveData<>();
    }

    // Basic CRUD operations
    public LiveData<List<Task>> getAllTasksByUser(String userId) {
        return taskDao.getAllTasksByUser(userId);
    }

    public void getTaskCountsByUser(String userId) {
        executor.execute(() -> {
            int total = taskDao.getTotalCreatedTaskCountByUser(userId);
            int completed = taskDao.getCompletedTaskCount(userId);
            int incomplete = taskDao.getIncompleteTaskCount(userId);
            int cancelled = taskDao.getCancelledTaskCount(userId);
            Map<String, Integer> counts = new HashMap<>();
            counts.put("Ukupno ", total);
            counts.put("Urađeni ", completed);
            counts.put("Neurađeni  ", incomplete);
            counts.put("Otkazani ", cancelled);
            taskCountsLiveData.postValue(counts);
        });
    }

    public void getTotalCreatedTaskCountPerCategoryByUser(String userId) {
        executor.execute(() -> {
            Map<Integer, Integer> data = taskDao.getCompletedTaskCountPerCategoryForUser(userId);
            tasksCompletedByCategoryLiveData.postValue(data);
        });
    }

    public void getAverageDifficultyOfCompletedTasks(String userId) {
        executor.execute(() -> {
            float avg = taskDao.getAverageDifficultyOfCompletedTasks(userId);
            averageDifficultyOfCompletedTasks.postValue(avg);
        });
    }

    public List<Task> getAllTasksByUserSync(String userId) {
        return taskDao.getAllTasksByUserSync(userId);
    }

    public LiveData<List<Task>> getAllTasks() {
        return taskDao.getAllTasks();
    }

    public List<Task> getAllTasksSync() {
        return taskDao.getAllTasksSync();
    }

    public LiveData<Task> getTaskById(int id) {
        return taskDao.getTaskById(id);
    }

    public Task getTaskByIdSync(int id) {
        return taskDao.getTaskByIdSync(id);
    }

    public long insertTask(Task task) {
        statisticsRepository.updateUserActivityStatus();
        return taskDao.insertTask(task);
    }

    public void updateTask(Task task) {
        taskUncompletedStopStreak(task.getStatus());
        taskCompletedStartStreak(task.getStatus());
        statisticsRepository.updateUserActivityStatus();
        executor.execute(() -> taskDao.updateTask(task));
    }

    public void updateTaskByExecutor(Task task) {
        taskUncompletedStopStreak(task.getStatus());
        executor.execute(() -> taskDao.updateTask(task));
    }

    public void updateTaskSync(Task task) {
        statisticsRepository.updateUserActivityStatus();
        taskUncompletedStopStreak(task.getStatus());
        taskCompletedStartStreak(task.getStatus());
        taskDao.updateTask(task);
    }

    public void deleteTask(Task task) {
        statisticsRepository.updateUserActivityStatus();
        executor.execute(() -> {
            // If this is a recurring task, delete future occurrences
            if (task.isRecurring()) {
                deleteFutureRecurringTasks(task);
            }
            taskDao.deleteTask(task);
        });
    }

    public void deleteFutureRecurringTasks(Task task) {
        // Delete all future tasks with same parentTaskId
        if (task.getParentTaskId() != null) {
            // This is a child task, delete all future siblings
            taskDao.deleteFutureTasksByParentId(task.getParentTaskId(), task.getStartDate());
        } else {
            // This is a parent task, delete all future children
            taskDao.deleteFutureTasksByParentId(task.getId(), task.getStartDate());
        }
    }

    // Status-based operations
    public LiveData<List<Task>> getTasksByStatus(TaskStatus status) {
        return taskDao.getTasksByStatus(status);
    }

    public List<Task> getTasksByStatusSync(TaskStatus status) {
        return taskDao.getTasksByStatusSync(status);
    }

    public LiveData<List<Task>> getActiveTasksByUser(String userId) {
        return taskDao.getActiveTasksByUser(userId);
    }

    public LiveData<List<Task>> getCompletedTasksByUser(String userId) {
        return taskDao.getCompletedTasksByUser(userId);
    }

    public LiveData<List<Task>> getCancelledTasksByUser(String userId) {
        return taskDao.getCancelledTasksByUser(userId);
    }

    public LiveData<List<Task>> getPausedTasksByUser(String userId) {
        return taskDao.getPausedTasksByUser(userId);
    }

    public LiveData<List<Task>> getActiveTasks() {
        return taskDao.getActiveTasks();
    }

    public LiveData<List<Task>> getCompletedTasks() {
        return taskDao.getCompletedTasks();
    }

    public LiveData<List<Task>> getCancelledTasks() {
        return taskDao.getCancelledTasks();
    }

    public LiveData<List<Task>> getPausedTasks() {
        return taskDao.getPausedTasks();
    }

    // Category-based operations
    public LiveData<List<Task>> getTasksByCategory(int categoryId) {
        return taskDao.getTasksByCategory(categoryId);
    }

    public LiveData<List<Task>> getTasksByCategoryAndStatus(int categoryId, TaskStatus status) {
        return taskDao.getTasksByCategoryAndStatus(categoryId, status);
    }

    // Recurring tasks
    public LiveData<List<Task>> getRecurringTasksByUser(String userId) {
        return taskDao.getRecurringTasksByUser(userId);
    }

    public LiveData<List<Task>> getOneTimeTasksByUser(String userId) {
        return taskDao.getOneTimeTasksByUser(userId);
    }

    public LiveData<List<Task>> getRecurringTasks() {
        return taskDao.getRecurringTasks();
    }

    public LiveData<List<Task>> getOneTimeTasks() {
        return taskDao.getOneTimeTasks();
    }

    // Date-based operations
    public LiveData<List<Task>> getTasksByDateRange(long startDate, long endDate) {
        return taskDao.getTasksByDateRange(startDate, endDate);
    }

    public LiveData<List<Task>> getTasksFromDate(long date) {
        return taskDao.getTasksFromDate(date);
    }

    public LiveData<List<Task>> getTasksUntilDate(long date) {
        return taskDao.getTasksUntilDate(date);
    }

    // Difficulty and Priority operations
    public LiveData<List<Task>> getTasksByDifficulty(int difficulty) {
        return taskDao.getTasksByDifficulty(difficulty);
    }

    public LiveData<List<Task>> getTasksByPriority(int priority) {
        return taskDao.getTasksByPriority(priority);
    }

    public LiveData<List<Task>> getTasksByDifficultyAndPriority(int difficulty, int priority) {
        return taskDao.getTasksByDifficultyAndPriority(difficulty, priority);
    }

    // Search operations
    public LiveData<List<Task>> searchTasks(String searchQuery) {
        return taskDao.searchTasks(searchQuery);
    }

    public LiveData<List<Task>> searchTasksByStatus(String searchQuery, TaskStatus status) {
        return taskDao.searchTasksByStatus(searchQuery, status);
    }

    // Status update operations
    public void updateTaskStatus(int id, TaskStatus status) {
        statisticsRepository.updateUserActivityStatus();
        taskUncompletedStopStreak(status);
        taskCompletedStartStreak(status);
        executor.execute(() -> taskDao.updateTaskStatus(id, status));
    }

    public void markTaskAsCompleted(int id) {
        statisticsRepository.updateUserActivityStatus();
        executor.execute(() -> taskDao.markTaskAsCompleted(id));
    }

    public void markTaskAsCancelled(int id) {
        statisticsRepository.updateUserActivityStatus();
        executor.execute(() -> taskDao.markTaskAsCancelled(id));
    }

    public void pauseTask(int id) {
        statisticsRepository.updateUserActivityStatus();
        executor.execute(() -> taskDao.pauseTask(id));
    }

    public void resumeTask(int id) {
        statisticsRepository.updateUserActivityStatus();
        executor.execute(() -> taskDao.resumeTask(id));
    }

    // Task completion with status update
    public void completeTask(Task task, int currentUserLevel) {
        statisticsRepository.updateUserActivityStatus();
        taskCompletedStartStreak(TaskStatus.COMPLETED);
        
        executor.execute(() -> {
            task.setStatus(TaskStatus.COMPLETED);
            task.setCompletedAt(System.currentTimeMillis()); // Set completion timestamp
            task.setCompletedAtUserLevel(currentUserLevel); // Set level when completed
            taskDao.updateTask(task);
            
            // Dodeljujemo XP na osnovu kvote ZAVRŠENIH taskova
            List<Task> completedTasks = taskDao.getTasksByStatusSync(TaskStatus.COMPLETED);
            int[] xpValues = XpManager.getPotentialXpForCompletedTask(task, completedTasks);
            int difficultyXp = xpValues[0];
            int priorityXp = xpValues[1];
            int quotaExceeded = xpValues[2]; // 1 = prekoračena, 0 = OK
            
            // Postavi quotaExceeded status na osnovu XpManager rezultata
            task.setQuotaExceeded(quotaExceeded == 1);
            
            // Sačuvaj task sa ažuriranim statusom
            taskDao.updateTask(task);
            
            Log.d(TAG, "Completing task: " + task.getName() + 
                       " | Difficulty XP: " + difficultyXp + 
                       " | Priority XP: " + priorityXp +
                       " | Total before scaling: " + (difficultyXp + priorityXp) +
                       " | Quota exceeded: " + (quotaExceeded == 1));
            
            // Prosleđuje stvarne izračunate vrednosti (ne hardkodirane 1, 10)
            userRepository.updateUserXp(difficultyXp, priorityXp);
            Log.d(TAG, "User XP increased for completing task: " + task.getName());
            
            // SPECIAL MISSION LOGIC: Process on main thread
            if (task.getUserId() != null) {
                processSpecialMissionTaskCompletion(task.getUserId(), task);
            }
        });
    }

    // Process special mission task completion on main thread
    private void processSpecialMissionTaskCompletion(String userId, Task task) {
        // Use main thread for LiveData operations
        android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        mainHandler.post(() -> {
            specialMissionService.processTaskCompletion(userId, task);
            Log.d(TAG, "Special mission task completion processed for user: " + userId);
        });
    }

    public void cancelTask(Task task) {
        statisticsRepository.updateUserActivityStatus();
        taskUncompletedStopStreak(TaskStatus.CANCELLED);
        executor.execute(() -> {
            task.setStatus(TaskStatus.CANCELLED);
            taskDao.updateTask(task);
        });
    }

    public void pauseTask(Task task, long remainingTime) {
        statisticsRepository.updateUserActivityStatus();
        executor.execute(() -> {
            task.setStatus(TaskStatus.PAUSED);
            task.setRemainingTime(remainingTime);
            taskDao.updateTask(task);
        });
    }

    public void unpauseTask(Task task, long newFinishDate) {
        statisticsRepository.updateUserActivityStatus();
        executor.execute(() -> {
            task.setStatus(TaskStatus.ACTIVE);
            task.setFinishDate(newFinishDate);
            taskDao.updateTask(task);
        });
    }


    public LiveData<Integer> getTotalXpEarned() {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int xp = taskDao.getTotalXpEarned();
            result.postValue(xp);
        });
        return result;
    }

    public LiveData<Integer> getTaskCountByStatus(TaskStatus status) {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = taskDao.getTaskCountByStatus(status);
            result.postValue(count);
        });
        return result;
    }

    public LiveData<Integer> getTaskCountByCategory(int categoryId) {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = taskDao.getTaskCountByCategory(categoryId);
            result.postValue(count);
        });
        return result;
    }

    public LiveData<Integer> getCompletedTaskCountByCategory(int categoryId) {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = taskDao.getCompletedTaskCountByCategory(categoryId);
            result.postValue(count);
        });
        return result;
    }


    public LiveData<Integer> getTotalTaskCount() {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = taskDao.getTotalTaskCount();
            result.postValue(count);
        });
        return result;
    }

    public LiveData<Integer> getCompletedTaskCount() {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = taskDao.getCompletedTaskCount();
            result.postValue(count);
        });
        return result;
    }

    public LiveData<Integer> getActiveTaskCount() {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = taskDao.getActiveTaskCount();
            result.postValue(count);
        });
        return result;
    }

    public LiveData<Integer> getCancelledTaskCount() {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = taskDao.getCancelledTaskCount();
            result.postValue(count);
        });
        return result;
    }

    public LiveData<Integer> getPausedTaskCount() {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = taskDao.getPausedTaskCount();
            result.postValue(count);
        });
        return result;
    }

    public int getNotCompletedTaskCountByUserSync(String userId) {
        return taskDao.getNotCompletedTaskCountByUser(userId);
    }


    public void deleteCancelledTasks() {
        executor.execute(() -> taskDao.deleteCancelledTasks());
    }

    public void deleteTasksByCategory(int categoryId) {
        executor.execute(() -> taskDao.deleteTasksByCategory(categoryId));
    }

    public void updateTasksStatus(TaskStatus oldStatus, TaskStatus newStatus) {
        taskUncompletedStopStreak(newStatus);
        taskCompletedStartStreak(newStatus);
        statisticsRepository.updateUserActivityStatus();
        executor.execute(() -> taskDao.updateTasksStatus(oldStatus, newStatus));
    }

    // Level-based task counting methods
    public int getCompletedTasksInLevel(String userId, int level) {
        return taskDao.getCompletedTasksInLevel(userId, level);
    }

    public int getCreatedTasksInLevel(String userId, int level) {
        return taskDao.getCreatedTasksInLevel(userId, level);
    }

    public int getCompletedInLevelFromPreviousLevels(String userId, int level) {
        return taskDao.getCompletedInLevelFromPreviousLevels(userId, level);
    }

    public MutableLiveData<Map<String, Integer>> getTaskCountsLiveData() {
        return taskCountsLiveData;
    }

    public MutableLiveData<Map<Integer, Integer>> getTasksCompletedByCategoryLiveData() {
        return tasksCompletedByCategoryLiveData;
    }

    public MutableLiveData<Float> getAverageDifficultyOfCompletedTasks() {
        return averageDifficultyOfCompletedTasks;
    }

    public void taskUncompletedStopStreak(TaskStatus status) {
        if (status == TaskStatus.INCOMPLETE || status == TaskStatus.CANCELLED) {
            statisticsRepository.markTaskAsUncompleted();
        }
    }

    public void taskCompletedStartStreak(TaskStatus status) {
        if (status == TaskStatus.COMPLETED) {
            statisticsRepository.markTaskAsCompleted();
            // NAPOMENA: XP se dodeljuje direktno u completeTask() metodi
            Log.d(TAG, "User XP increased for completing a task.");
        }
    }
}

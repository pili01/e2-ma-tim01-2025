package com.example.habittrackerrpg.repositories;

import static android.content.ContentValues.TAG;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.dao.TaskDao;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.enums.TaskStatus;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TaskRepository {
    
    private final TaskDao taskDao;
    private final Executor executor = Executors.newSingleThreadExecutor();
    
    @Inject
    public TaskRepository(TaskDao taskDao) {
        this.taskDao = taskDao;
    }
    
    // Basic CRUD operations
    public LiveData<List<Task>> getAllTasksByUser(String userId) {
        return taskDao.getAllTasksByUser(userId);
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
        return taskDao.insertTask(task);
    }
    
    public void updateTask(Task task) {
        executor.execute(() -> taskDao.updateTask(task));
    }
    
    public void updateTaskSync(Task task) {
        taskDao.updateTask(task);
    }
    
    public void deleteTask(Task task) {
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
        executor.execute(() -> taskDao.updateTaskStatus(id, status));
    }
    
    public void markTaskAsCompleted(int id) {
        executor.execute(() -> taskDao.markTaskAsCompleted(id));
    }
    
    public void markTaskAsCancelled(int id) {
        executor.execute(() -> taskDao.markTaskAsCancelled(id));
    }
    
    public void pauseTask(int id) {
        executor.execute(() -> taskDao.pauseTask(id));
    }
    
    public void resumeTask(int id) {
        executor.execute(() -> taskDao.resumeTask(id));
    }
    
    // Task completion with status update
    public void completeTask(Task task, int currentUserLevel) {
        executor.execute(() -> {
            task.setStatus(TaskStatus.COMPLETED);
            task.setCompletedAt(System.currentTimeMillis()); // Set completion timestamp
            task.setCompletedAtUserLevel(currentUserLevel); // Set level when completed
            taskDao.updateTask(task);
        });
    }
    
    public void cancelTask(Task task) {
        executor.execute(() -> {
            task.setStatus(TaskStatus.CANCELLED);
            taskDao.updateTask(task);
        });
    }
    
    public void pauseTask(Task task, long remainingTime) {
        executor.execute(() -> {
            task.setStatus(TaskStatus.PAUSED);
            task.setRemainingTime(remainingTime);
            taskDao.updateTask(task);
        });
    }
    
    public void unpauseTask(Task task, long newFinishDate) {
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
    

    public void deleteCancelledTasks() {
        executor.execute(() -> taskDao.deleteCancelledTasks());
    }
    
    public void deleteTasksByCategory(int categoryId) {
        executor.execute(() -> taskDao.deleteTasksByCategory(categoryId));
    }
    
    public void updateTasksStatus(TaskStatus oldStatus, TaskStatus newStatus) {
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
}

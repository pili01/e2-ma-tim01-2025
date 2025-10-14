package com.example.habittrackerrpg.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.MapInfo;
import androidx.room.Query;
import androidx.room.Update;
import androidx.room.OnConflictStrategy;

import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.enums.TaskStatus;

import java.util.List;
import java.util.Map;

@Dao
public interface TaskDao {


    @Query("SELECT * FROM tasks WHERE userId = :userId ORDER BY createdAt DESC")
    LiveData<List<Task>> getAllTasksByUser(String userId);

    @Query("SELECT COUNT(*) FROM tasks WHERE userId = :userId")
    int getTotalCreatedTaskCountByUser(String userId);

    @Query("SELECT COUNT(*) FROM tasks WHERE userId = :userId AND status = 'COMPLETED'")
    int getCompletedTaskCount(String userId);

    @Query("SELECT COUNT(*) FROM tasks WHERE userId = :userId AND status = 'INCOMPLETE'")
    int getIncompleteTaskCount(String userId);

    @Query("SELECT COUNT(*) FROM tasks WHERE userId = :userId AND status = 'CANCELLED'")
    int getCancelledTaskCount(String userId);

    @MapInfo(keyColumn = "categoryId", valueColumn = "completedCount")
    @Query("SELECT categoryId, COUNT(*) as completedCount FROM tasks WHERE userId = :userId AND status = 'COMPLETED' GROUP BY categoryId")
    Map<Integer, Integer> getCompletedTaskCountPerCategoryForUser(String userId);

    @Query("SELECT AVG(difficulty) FROM tasks WHERE userId = :userId AND status = 'COMPLETED'")
    float getAverageDifficultyOfCompletedTasks(String userId);

    @Query("SELECT * FROM tasks WHERE userId = :userId ORDER BY createdAt DESC")
    List<Task> getAllTasksByUserSync(String userId);

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    LiveData<List<Task>> getAllTasks();

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    List<Task> getAllTasksSync();

    @Query("SELECT * FROM tasks WHERE id = :id")
    LiveData<Task> getTaskById(int id);

    @Query("SELECT * FROM tasks WHERE id = :id")
    Task getTaskByIdSync(int id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertTask(Task task);

    @Update
    void updateTask(Task task);

    @Delete
    void deleteTask(Task task);

    @Query("DELETE FROM tasks WHERE parentTaskId = :parentId AND startDate > :currentTime")
    void deleteFutureTasksByParentId(Integer parentId, long currentTime);

    @Query("SELECT * FROM tasks WHERE parentTaskId = :parentId ORDER BY finishDate ASC")
    LiveData<List<Task>> getTasksByParentId(Integer parentId);

    @Query("SELECT * FROM tasks WHERE status = :status ORDER BY createdAt DESC")
    LiveData<List<Task>> getTasksByStatus(TaskStatus status);

    @Query("SELECT * FROM tasks WHERE status = :status ORDER BY createdAt DESC")
    List<Task> getTasksByStatusSync(TaskStatus status);

    @Query("SELECT * FROM tasks WHERE userId = :userId AND status = 'ACTIVE' ORDER BY createdAt DESC")
    LiveData<List<Task>> getActiveTasksByUser(String userId);

    @Query("SELECT * FROM tasks WHERE userId = :userId AND status = 'COMPLETED' ORDER BY createdAt DESC")
    LiveData<List<Task>> getCompletedTasksByUser(String userId);

    @Query("SELECT * FROM tasks WHERE userId = :userId AND status = 'CANCELLED' ORDER BY createdAt DESC")
    LiveData<List<Task>> getCancelledTasksByUser(String userId);

    @Query("SELECT * FROM tasks WHERE userId = :userId AND status = 'PAUSED' ORDER BY createdAt DESC")
    LiveData<List<Task>> getPausedTasksByUser(String userId);

    @Query("SELECT * FROM tasks WHERE status = 'ACTIVE' ORDER BY createdAt DESC")
    LiveData<List<Task>> getActiveTasks();

    @Query("SELECT * FROM tasks WHERE status = 'COMPLETED' ORDER BY createdAt DESC")
    LiveData<List<Task>> getCompletedTasks();

    @Query("SELECT * FROM tasks WHERE status = 'CANCELLED' ORDER BY createdAt DESC")
    LiveData<List<Task>> getCancelledTasks();

    @Query("SELECT * FROM tasks WHERE status = 'PAUSED' ORDER BY createdAt DESC")
    LiveData<List<Task>> getPausedTasks();


    @Query("SELECT * FROM tasks WHERE categoryId = :categoryId ORDER BY createdAt DESC")
    LiveData<List<Task>> getTasksByCategory(int categoryId);

    @Query("SELECT * FROM tasks WHERE categoryId = :categoryId AND status = :status ORDER BY createdAt DESC")
    LiveData<List<Task>> getTasksByCategoryAndStatus(int categoryId, TaskStatus status);


    @Query("SELECT * FROM tasks WHERE userId = :userId AND isRecurring = 1 ORDER BY createdAt DESC")
    LiveData<List<Task>> getRecurringTasksByUser(String userId);

    @Query("SELECT * FROM tasks WHERE userId = :userId AND isRecurring = 0 ORDER BY createdAt DESC")
    LiveData<List<Task>> getOneTimeTasksByUser(String userId);

    @Query("SELECT * FROM tasks WHERE isRecurring = 1 ORDER BY createdAt DESC")
    LiveData<List<Task>> getRecurringTasks();

    @Query("SELECT * FROM tasks WHERE isRecurring = 0 ORDER BY createdAt DESC")
    LiveData<List<Task>> getOneTimeTasks();


    @Query("SELECT * FROM tasks WHERE finishDate BETWEEN :startDate AND :endDate ORDER BY finishDate ASC")
    LiveData<List<Task>> getTasksByDateRange(long startDate, long endDate);

    @Query("SELECT * FROM tasks WHERE finishDate >= :date ORDER BY finishDate ASC")
    LiveData<List<Task>> getTasksFromDate(long date);

    @Query("SELECT * FROM tasks WHERE finishDate <= :date ORDER BY finishDate DESC")
    LiveData<List<Task>> getTasksUntilDate(long date);


    @Query("SELECT * FROM tasks WHERE difficulty = :difficulty ORDER BY createdAt DESC")
    LiveData<List<Task>> getTasksByDifficulty(int difficulty);

    @Query("SELECT * FROM tasks WHERE priority = :priority ORDER BY createdAt DESC")
    LiveData<List<Task>> getTasksByPriority(int priority);

    @Query("SELECT * FROM tasks WHERE difficulty = :difficulty AND priority = :priority ORDER BY createdAt DESC")
    LiveData<List<Task>> getTasksByDifficultyAndPriority(int difficulty, int priority);


    @Query("SELECT SUM(xpValue) FROM tasks WHERE status = 'COMPLETED'")
    int getTotalXpEarned();

    @Query("SELECT COUNT(*) FROM tasks WHERE status = :status")
    int getTaskCountByStatus(TaskStatus status);

    @Query("SELECT COUNT(*) FROM tasks WHERE categoryId = :categoryId")
    int getTaskCountByCategory(int categoryId);

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'COMPLETED' AND categoryId = :categoryId")
    int getCompletedTaskCountByCategory(int categoryId);


    @Query("SELECT * FROM tasks WHERE name LIKE '%' || :searchQuery || '%' OR description LIKE '%' || :searchQuery || '%' ORDER BY createdAt DESC")
    LiveData<List<Task>> searchTasks(String searchQuery);

    @Query("SELECT * FROM tasks WHERE name LIKE '%' || :searchQuery || '%' AND status = :status ORDER BY createdAt DESC")
    LiveData<List<Task>> searchTasksByStatus(String searchQuery, TaskStatus status);


    @Query("UPDATE tasks SET status = :status WHERE id = :id")
    void updateTaskStatus(int id, TaskStatus status);

    @Query("UPDATE tasks SET status = 'COMPLETED' WHERE id = :id")
    void markTaskAsCompleted(int id);

    @Query("UPDATE tasks SET status = 'CANCELLED' WHERE id = :id")
    void markTaskAsCancelled(int id);

    @Query("UPDATE tasks SET status = 'PAUSED' WHERE id = :id")
    void pauseTask(int id);

    @Query("UPDATE tasks SET status = 'ACTIVE' WHERE id = :id")
    void resumeTask(int id);


    @Query("DELETE FROM tasks WHERE status = 'CANCELLED'")
    void deleteCancelledTasks();

    @Query("DELETE FROM tasks WHERE categoryId = :categoryId")
    void deleteTasksByCategory(int categoryId);

    @Query("UPDATE tasks SET status = :newStatus WHERE status = :oldStatus")
    void updateTasksStatus(TaskStatus oldStatus, TaskStatus newStatus);


    @Query("SELECT COUNT(*) FROM tasks")
    int getTotalTaskCount();

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'COMPLETED'")
    int getCompletedTaskCount();

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'ACTIVE'")
    int getActiveTaskCount();

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'CANCELLED'")
    int getCancelledTaskCount();

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'PAUSED'")
    int getPausedTaskCount();

    // New queries for level-based task success rate calculation (excluding quota exceeded tasks)
    @Query("SELECT COUNT(*) FROM tasks WHERE userId = :userId AND completedAtUserLevel = :level AND status = 'COMPLETED' AND quotaExceeded = 0")
    int getCompletedTasksInLevel(String userId, int level);

    @Query("SELECT COUNT(*) FROM tasks WHERE userId = :userId AND createdAtUserLevel = :level AND status IN ('ACTIVE', 'COMPLETED', 'INCOMPLETE') AND quotaExceeded = 0")
    int getCreatedTasksInLevel(String userId, int level);

    @Query("SELECT COUNT(*) FROM tasks WHERE userId = :userId AND completedAtUserLevel = :level AND createdAtUserLevel < :level AND status = 'COMPLETED' AND quotaExceeded = 0")
    int getCompletedInLevelFromPreviousLevels(String userId, int level);

    @Query("SELECT COUNT(*) FROM tasks WHERE userId = :userId AND status != 'COMPLETED'")
    int getNotCompletedTaskCountByUser(String userId);
}

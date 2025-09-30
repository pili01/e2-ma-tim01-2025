package com.example.habittrackerrpg.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.room.OnConflictStrategy;

import com.example.habittrackerrpg.models.TaskCategory;

import java.util.List;

@Dao
public interface TaskCategoryDao {
    
    // Basic CRUD operations
    @Query("SELECT * FROM task_categories ORDER BY name ASC")
    LiveData<List<TaskCategory>> getAllCategories();
    
    @Query("SELECT * FROM task_categories WHERE userId = :userId ORDER BY name ASC")
    LiveData<List<TaskCategory>> getAllCategoriesByUser(String userId);
    
    @Query("SELECT * FROM task_categories WHERE userId = :userId ORDER BY name ASC")
    List<TaskCategory> getAllCategoriesByUserSync(String userId);
    
    @Query("SELECT * FROM task_categories WHERE id = :id")
    LiveData<TaskCategory> getCategoryById(int id);
    
    @Query("SELECT * FROM task_categories WHERE id = :id")
    TaskCategory getCategoryByIdSync(int id);
    
    @Query("SELECT * FROM task_categories ORDER BY name ASC")
    List<TaskCategory> getAllCategoriesSync();
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertCategory(TaskCategory category);
    
    @Update
    void updateCategory(TaskCategory category);
    
    @Delete
    void deleteCategory(TaskCategory category);
    
    // Search operations
    @Query("SELECT * FROM task_categories WHERE name LIKE '%' || :searchQuery || '%' ORDER BY name ASC")
    LiveData<List<TaskCategory>> searchCategories(String searchQuery);
    
    @Query("SELECT * FROM task_categories WHERE name = :name")
    LiveData<TaskCategory> getCategoryByName(String name);
    
    // Color operations
    @Query("SELECT * FROM task_categories WHERE color = :color")
    LiveData<List<TaskCategory>> getCategoriesByColor(String color);
    
    @Query("SELECT COUNT(*) FROM task_categories WHERE color = :color")
    int getCategoryCountByColor(String color);
    
    // Check if category exists
    @Query("SELECT COUNT(*) FROM task_categories WHERE name = :name")
    int getCategoryCountByName(String name);
    
    @Query("SELECT COUNT(*) FROM task_categories WHERE name = :name AND id != :excludeId")
    int getCategoryCountByNameExcludingId(String name, int excludeId);
    
    // Check if category is in use
    @Query("SELECT COUNT(*) FROM tasks WHERE categoryId = :categoryId")
    int getTaskCountForCategory(int categoryId);
    
    // Get categories with task counts
    @Query("SELECT c.*, COUNT(t.id) as taskCount FROM task_categories c LEFT JOIN tasks t ON c.id = t.categoryId GROUP BY c.id ORDER BY c.name ASC")
    LiveData<List<TaskCategoryWithCount>> getCategoriesWithTaskCounts();
    
    // Get most used categories
    @Query("SELECT c.*, COUNT(t.id) as taskCount FROM task_categories c LEFT JOIN tasks t ON c.id = t.categoryId GROUP BY c.id ORDER BY taskCount DESC LIMIT :limit")
    LiveData<List<TaskCategoryWithCount>> getMostUsedCategories(int limit);
    
    // Get categories with completed task counts
    @Query("SELECT c.*, COUNT(t.id) as taskCount FROM task_categories c LEFT JOIN tasks t ON c.id = t.categoryId AND t.status = 'COMPLETED' GROUP BY c.id ORDER BY taskCount DESC")
    LiveData<List<TaskCategoryWithCount>> getCategoriesWithCompletedTaskCounts();
    
    // Delete unused categories
    @Query("DELETE FROM task_categories WHERE id NOT IN (SELECT DISTINCT categoryId FROM tasks WHERE categoryId IS NOT NULL)")
    void deleteUnusedCategories();
    
    // Statistics
    @Query("SELECT COUNT(*) FROM task_categories")
    int getTotalCategoryCount();
    
    // Check if color is available (not used by other categories)
    @Query("SELECT COUNT(*) FROM task_categories WHERE color = :color AND id != :excludeId")
    int isColorAvailable(String color, int excludeId);
    
    // Get all colors in use
    @Query("SELECT DISTINCT color FROM task_categories ORDER BY color ASC")
    LiveData<List<String>> getAllColorsInUse();
    
    // Helper class for queries that return category with count
    class TaskCategoryWithCount {
        public int id;
        public String name;
        public String color;
        public long createdAt;
        public int taskCount;
        
        public TaskCategoryWithCount(int id, String name, String color, long createdAt, int taskCount) {
            this.id = id;
            this.name = name;
            this.color = color;
            this.createdAt = createdAt;
            this.taskCount = taskCount;
        }
    }
}

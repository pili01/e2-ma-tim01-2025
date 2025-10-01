package com.example.habittrackerrpg.repositories;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.dao.TaskCategoryDao;
import com.example.habittrackerrpg.models.TaskCategory;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TaskCategoryRepository {
    
    private final TaskCategoryDao categoryDao;
    private MutableLiveData<List<TaskCategory>> categoriesLiveData;
    private final Executor executor = Executors.newSingleThreadExecutor();
    
    @Inject
    public TaskCategoryRepository(TaskCategoryDao categoryDao) {
        this.categoryDao = categoryDao;
        this.categoriesLiveData = new MutableLiveData<>();
    }
    

    public LiveData<List<TaskCategory>> getAllCategories() {
        return categoryDao.getAllCategories();
    }
    
    public LiveData<List<TaskCategory>> getAllCategoriesByUser(String userId) {
        return categoryDao.getAllCategoriesByUser(userId);
    }

    public void fetchAllCategoriesByUser(String userId) {
        executor.execute(() -> {
            List<TaskCategory> categories = categoryDao.getAllCategoriesByUserSync(userId);
            categoriesLiveData.postValue(categories);
        });
    }
    
    public List<TaskCategory> getAllCategoriesByUserSync(String userId) {
        return categoryDao.getAllCategoriesByUserSync(userId);
    }
    
    public LiveData<TaskCategory> getCategoryById(int id) {
        return categoryDao.getCategoryById(id);
    }
    
    public TaskCategory getCategoryByIdSync(int id) {
        return categoryDao.getCategoryByIdSync(id);
    }
    
    public void insertCategory(TaskCategory category) {
        executor.execute(() -> {
            long id = categoryDao.insertCategory(category);
            Log.d("TaskCategoryRepository", "Inserted category with ID: " + id);
        });
    }
    
    public void updateCategory(TaskCategory category) {
        executor.execute(() -> categoryDao.updateCategory(category));
    }
    
    public void deleteCategory(TaskCategory category) {
        executor.execute(() -> categoryDao.deleteCategory(category));
    }
    

    public LiveData<List<TaskCategory>> searchCategories(String searchQuery) {
        return categoryDao.searchCategories(searchQuery);
    }
    
    public LiveData<TaskCategory> getCategoryByName(String name) {
        return categoryDao.getCategoryByName(name);
    }
    

    public LiveData<List<TaskCategory>> getCategoriesByColor(String color) {
        return categoryDao.getCategoriesByColor(color);
    }
    
    public LiveData<Integer> getCategoryCountByColor(String color) {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = categoryDao.getCategoryCountByColor(color);
            result.postValue(count);
        });
        return result;
    }
    

    public LiveData<Integer> getCategoryCountByName(String name) {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = categoryDao.getCategoryCountByName(name);
            result.postValue(count);
        });
        return result;
    }
    
    public LiveData<Integer> getCategoryCountByNameExcludingId(String name, int excludeId) {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = categoryDao.getCategoryCountByNameExcludingId(name, excludeId);
            result.postValue(count);
        });
        return result;
    }
    
    public LiveData<Integer> getTaskCountForCategory(int categoryId) {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = categoryDao.getTaskCountForCategory(categoryId);
            result.postValue(count);
        });
        return result;
    }
    

    public LiveData<List<TaskCategoryDao.TaskCategoryWithCount>> getCategoriesWithTaskCounts() {
        return categoryDao.getCategoriesWithTaskCounts();
    }
    
    public LiveData<List<TaskCategoryDao.TaskCategoryWithCount>> getMostUsedCategories(int limit) {
        return categoryDao.getMostUsedCategories(limit);
    }
    
    public LiveData<List<TaskCategoryDao.TaskCategoryWithCount>> getCategoriesWithCompletedTaskCounts() {
        return categoryDao.getCategoriesWithCompletedTaskCounts();
    }
    

    public LiveData<Boolean> isColorAvailable(String color, int excludeId) {
        MutableLiveData<Boolean> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = categoryDao.isColorAvailable(color, excludeId);
            result.postValue(count == 0);
        });
        return result;
    }
    
    public LiveData<List<String>> getAllColorsInUse() {
        return categoryDao.getAllColorsInUse();
    }
    

    public LiveData<Integer> getTotalCategoryCount() {
        MutableLiveData<Integer> result = new MutableLiveData<>();
        executor.execute(() -> {
            int count = categoryDao.getTotalCategoryCount();
            result.postValue(count);
        });
        return result;
    }
    
    public int getTotalCategoryCountSync() {
        return categoryDao.getTotalCategoryCount();
    }
    
    public List<TaskCategory> getAllCategoriesSync() {
        return categoryDao.getAllCategoriesSync();
    }
    

    public void deleteUnusedCategories() {
        executor.execute(() -> categoryDao.deleteUnusedCategories());
    }
    

    public boolean isValidCategoryName(String name) {
        return name != null && !name.trim().isEmpty() && name.length() <= 50;
    }
    
    public boolean isValidColor(String color) {
        return color != null && color.matches("^#[0-9A-Fa-f]{6}$");
    }

    public MutableLiveData<List<TaskCategory>> getCategoriesLiveData() {
        return categoriesLiveData;
    }
}

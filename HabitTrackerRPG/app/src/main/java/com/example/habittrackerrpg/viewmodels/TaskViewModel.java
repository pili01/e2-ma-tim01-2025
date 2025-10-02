package com.example.habittrackerrpg.viewmodels;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.habittrackerrpg.enums.TaskStatus;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.models.TaskCategory;
import com.example.habittrackerrpg.services.TaskService;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class TaskViewModel extends ViewModel {
    
    private static final String TAG = "TaskViewModel";
    

    private final TaskService taskService;
    private String currentUserId; // Firebase UID trenutno ulogovanog korisnika

    private MutableLiveData<List<Task>> allTasks;
    private LiveData<List<Task>> currentTasks; // Current task source (all tasks or user-specific)
    private final LiveData<List<TaskCategory>> allCategories;
    private LiveData<List<TaskCategory>> currentCategories; // Current category source (all categories or user-specific)
    

    private final MutableLiveData<Set<String>> selectedCategoryIds = new MutableLiveData<>(new HashSet<>());
    private final MutableLiveData<Set<Integer>> selectedDifficulties = new MutableLiveData<>(new HashSet<>());
    private final MutableLiveData<Set<Integer>> selectedPriorities = new MutableLiveData<>(new HashSet<>());
    private final MutableLiveData<Boolean> isRecurringFilter = new MutableLiveData<>();
    private final MutableLiveData<TaskStatus> statusFilter = new MutableLiveData<>();
    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");
    private final MutableLiveData<Boolean> showOnlyCurrentAndFuture = new MutableLiveData<>(true);
    

    private final MediatorLiveData<List<Task>> filteredTasks = new MediatorLiveData<>();
    
    // Separate filtered results for one-time and recurring tasks
    private final MediatorLiveData<List<Task>> oneTimeTasks = new MediatorLiveData<>();
    private final MediatorLiveData<List<Task>> recurringTasks = new MediatorLiveData<>();
    
    @Inject
    public TaskViewModel(TaskService taskService) {
        this.taskService = taskService;
        
        // Get data from services - will be updated when userId is set
        this.allTasks = new MutableLiveData<>();
        this.currentTasks = allTasks; // Initially use all tasks
        this.allCategories = taskService.getAllCategories();
        this.currentCategories = allCategories; // Initially use all categories
        
        // Set up MediatorLiveData to react to changes in any filter or data source
        filteredTasks.addSource(allTasks, tasks -> applyFilters());
        filteredTasks.addSource(selectedCategoryIds, categories -> applyFilters());
        filteredTasks.addSource(selectedDifficulties, difficulties -> applyFilters());
        filteredTasks.addSource(selectedPriorities, priorities -> applyFilters());
        filteredTasks.addSource(isRecurringFilter, recurring -> applyFilters());
        filteredTasks.addSource(statusFilter, status -> applyFilters());
        filteredTasks.addSource(searchQuery, query -> applyFilters());
        filteredTasks.addSource(showOnlyCurrentAndFuture, dateFilter -> applyFilters());
        
        // Set up separate LiveData for one-time and recurring tasks
        oneTimeTasks.addSource(allTasks, tasks -> applyOneTimeTasksFilter());
        oneTimeTasks.addSource(selectedCategoryIds, categories -> applyOneTimeTasksFilter());
        oneTimeTasks.addSource(selectedDifficulties, difficulties -> applyOneTimeTasksFilter());
        oneTimeTasks.addSource(selectedPriorities, priorities -> applyOneTimeTasksFilter());
        oneTimeTasks.addSource(statusFilter, status -> applyOneTimeTasksFilter());
        oneTimeTasks.addSource(searchQuery, query -> applyOneTimeTasksFilter());
        oneTimeTasks.addSource(showOnlyCurrentAndFuture, dateFilter -> applyOneTimeTasksFilter());
        
        recurringTasks.addSource(allTasks, tasks -> applyRecurringTasksFilter());
        recurringTasks.addSource(selectedCategoryIds, categories -> applyRecurringTasksFilter());
        recurringTasks.addSource(selectedDifficulties, difficulties -> applyRecurringTasksFilter());
        recurringTasks.addSource(selectedPriorities, priorities -> applyRecurringTasksFilter());
        recurringTasks.addSource(statusFilter, status -> applyRecurringTasksFilter());
        recurringTasks.addSource(searchQuery, query -> applyRecurringTasksFilter());
        recurringTasks.addSource(showOnlyCurrentAndFuture, dateFilter -> applyRecurringTasksFilter());
        

        applyFilters();
        applyOneTimeTasksFilter();
        applyRecurringTasksFilter();
    }
    
    public void setCurrentUserId(String userId) {
        Log.d(TAG, "setCurrentUserId called with userId: " + userId);
        this.currentUserId = userId;
        // Update currentTasks and currentCategories to use user-specific data
        if (userId != null) {
            // Remove old sources
            filteredTasks.removeSource(currentTasks);
            oneTimeTasks.removeSource(currentTasks);
            recurringTasks.removeSource(currentTasks);
            
            // Add new sources with user-specific data
            this.currentTasks = taskService.getAllTasksByUser(userId);
            this.currentCategories = taskService.getAllCategoriesByUser(userId);
            Log.d(TAG, "Added user-specific task and category sources for userId: " + userId);
            
            // Set up observer to update allTasks when user tasks change
            taskService.getAllTasksByUser(userId).observeForever(tasks -> {
                if (tasks != null) {
                    allTasks.setValue(tasks);
                }
            });
            
            filteredTasks.addSource(currentTasks, tasks -> applyFilters());
            oneTimeTasks.addSource(currentTasks, tasks -> applyOneTimeTasksFilter());
            recurringTasks.addSource(currentTasks, tasks -> applyRecurringTasksFilter());
        }
    }
    
    public String getCurrentUserId() {
        return currentUserId;
    }
    
    // Core filtering logic
    private void applyFilters() {
        List<Task> tasks = currentTasks.getValue();
        Log.d(TAG, "applyFilters called - currentUserId: " + currentUserId + ", tasks count: " + (tasks != null ? tasks.size() : 0));
        if (tasks == null) {
            filteredTasks.setValue(List.of());
            return;
        }
        
        // Get current filter values
        Set<String> catIds = selectedCategoryIds.getValue();
        Set<Integer> difficulties = selectedDifficulties.getValue();
        Set<Integer> priorities = selectedPriorities.getValue();
        Boolean isRecurring = isRecurringFilter.getValue();
        TaskStatus status = statusFilter.getValue();
        String query = searchQuery.getValue();
        Boolean showOnlyCurrentAndFuture = this.showOnlyCurrentAndFuture.getValue();
        
        // Apply filters using Stream API
        List<Task> filteredList = tasks.stream()
                .filter(task -> {
                    // Category filter
                    boolean categoryMatches = catIds == null || catIds.isEmpty() || 
                            catIds.contains(String.valueOf(task.getCategoryId()));
                    
                    // Difficulty filter
                    boolean difficultyMatches = difficulties == null || difficulties.isEmpty() || 
                            difficulties.contains(task.getDifficulty());
                    
                    // Priority filter
                    boolean priorityMatches = priorities == null || priorities.isEmpty() || 
                            priorities.contains(task.getPriority());
                    
                    // Recurring filter
                    boolean recurringMatches = isRecurring == null || 
                            (isRecurring && task.isRecurring()) || 
                            (!isRecurring && !task.isRecurring());
                    
                    android.util.Log.d("TaskViewModel", "Task: " + task.getName() + 
                        ", isRecurring: " + task.isRecurring() + 
                        ", filter: " + isRecurring + 
                        ", matches: " + recurringMatches);
                    
                    // Status filter
                    boolean statusMatches = status == null || 
                            task.getStatus() == status;
                    
                    // Search query filter
                    boolean searchMatches = query == null || query.trim().isEmpty() || 
                            task.getName().toLowerCase().contains(query.toLowerCase()) ||
                            (task.getDescription() != null && 
                             task.getDescription().toLowerCase().contains(query.toLowerCase()));
                    
                    // Date filter - show only current and future tasks
                    boolean dateMatches = true;
                    if (showOnlyCurrentAndFuture != null && showOnlyCurrentAndFuture) {
                        long currentTime = System.currentTimeMillis();
                        // For non-recurring tasks, check finishDate
                        if (!task.isRecurring()) {
                            dateMatches = task.getFinishDate() >= currentTime;
                        } else {
                            // For recurring tasks, check if endDate is in future
                            dateMatches = task.getEndDate() >= currentTime;
                        }
                    }
                    
                    boolean result = categoryMatches && difficultyMatches && priorityMatches && 
                           recurringMatches && statusMatches && searchMatches && dateMatches;
                    
                    android.util.Log.d("TaskViewModel", "Task: " + task.getName() + 
                        ", final result: " + result);
                    
                    return result;
                })
                .collect(Collectors.toList());
        
        filteredTasks.setValue(filteredList);
        Log.d(TAG, "Applied filters. Filtered " + tasks.size() + " tasks to " + filteredList.size());
    }
    
    // Filter logic for one-time tasks only
    private void applyOneTimeTasksFilter() {
        List<Task> tasks = currentTasks.getValue();
        if (tasks == null) {
            oneTimeTasks.setValue(List.of());
            return;
        }
        
        // Get current filter values (excluding recurring filter)
        Set<String> catIds = selectedCategoryIds.getValue();
        Set<Integer> difficulties = selectedDifficulties.getValue();
        Set<Integer> priorities = selectedPriorities.getValue();
        TaskStatus status = statusFilter.getValue();
        String query = searchQuery.getValue();
        Boolean showOnlyCurrentAndFuture = this.showOnlyCurrentAndFuture.getValue();
        
        // Apply filters using Stream API - ONLY ONE-TIME TASKS
        List<Task> filteredList = tasks.stream()
                .filter(task -> !task.isRecurring()) // Only one-time tasks
                .filter(task -> {
                    // Category filter
                    boolean categoryMatches = catIds == null || catIds.isEmpty() || 
                            catIds.contains(String.valueOf(task.getCategoryId()));
                    
                    // Difficulty filter
                    boolean difficultyMatches = difficulties == null || difficulties.isEmpty() || 
                            difficulties.contains(task.getDifficulty());
                    
                    // Priority filter
                    boolean priorityMatches = priorities == null || priorities.isEmpty() || 
                            priorities.contains(task.getPriority());
                    
                    // Status filter
                    boolean statusMatches = status == null || 
                            task.getStatus() == status;
                    
                    // Search query filter
                    boolean searchMatches = query == null || query.trim().isEmpty() || 
                            task.getName().toLowerCase().contains(query.toLowerCase()) ||
                            (task.getDescription() != null && 
                             task.getDescription().toLowerCase().contains(query.toLowerCase()));
                    
                    // Date filter - show only current and future tasks
                    boolean dateMatches = true;
                    if (showOnlyCurrentAndFuture != null && showOnlyCurrentAndFuture) {
                        long currentTime = System.currentTimeMillis();
                        // For one-time tasks, check finishDate
                        dateMatches = task.getFinishDate() >= currentTime;
                    }
                    
                    return categoryMatches && difficultyMatches && priorityMatches && 
                           statusMatches && searchMatches && dateMatches;
                })
                .collect(Collectors.toList());
        
        oneTimeTasks.setValue(filteredList);
        Log.d(TAG, "Applied one-time tasks filter. Filtered " + tasks.size() + " tasks to " + filteredList.size());
    }
    
    // Filter logic for recurring tasks only
    private void applyRecurringTasksFilter() {
        List<Task> tasks = currentTasks.getValue();
        if (tasks == null) {
            recurringTasks.setValue(List.of());
            return;
        }
        
        // Get current filter values (excluding recurring filter)
        Set<String> catIds = selectedCategoryIds.getValue();
        Set<Integer> difficulties = selectedDifficulties.getValue();
        Set<Integer> priorities = selectedPriorities.getValue();
        TaskStatus status = statusFilter.getValue();
        String query = searchQuery.getValue();
        Boolean showOnlyCurrentAndFuture = this.showOnlyCurrentAndFuture.getValue();
        
        // Apply filters using Stream API - ONLY RECURRING TASKS
        List<Task> filteredList = tasks.stream()
                .filter(task -> task.isRecurring()) // Only recurring tasks
                .filter(task -> {
                    // Category filter
                    boolean categoryMatches = catIds == null || catIds.isEmpty() || 
                            catIds.contains(String.valueOf(task.getCategoryId()));
                    
                    // Difficulty filter
                    boolean difficultyMatches = difficulties == null || difficulties.isEmpty() || 
                            difficulties.contains(task.getDifficulty());
                    
                    // Priority filter
                    boolean priorityMatches = priorities == null || priorities.isEmpty() || 
                            priorities.contains(task.getPriority());
                    
                    // Status filter
                    boolean statusMatches = status == null || 
                            task.getStatus() == status;
                    
                    // Search query filter
                    boolean searchMatches = query == null || query.trim().isEmpty() || 
                            task.getName().toLowerCase().contains(query.toLowerCase()) ||
                            (task.getDescription() != null && 
                             task.getDescription().toLowerCase().contains(query.toLowerCase()));
                    
                    // Date filter - show only current and future tasks
                    boolean dateMatches = true;
                    if (showOnlyCurrentAndFuture != null && showOnlyCurrentAndFuture) {
                        long currentTime = System.currentTimeMillis();
                        // For recurring tasks, check endDate
                        dateMatches = task.getEndDate() >= currentTime;
                    }
                    
                    return categoryMatches && difficultyMatches && priorityMatches && 
                           statusMatches && searchMatches && dateMatches;
                })
                .collect(Collectors.toList());
        
        recurringTasks.setValue(filteredList);
        Log.d(TAG, "Applied recurring tasks filter. Filtered " + tasks.size() + " tasks to " + filteredList.size());
    }
    
    // Filter management methods
    public void addCategoryFilter(String categoryId) {
        Set<String> current = new HashSet<>(selectedCategoryIds.getValue());
        current.add(categoryId);
        selectedCategoryIds.setValue(current);
    }
    
    public void removeCategoryFilter(String categoryId) {
        Set<String> current = new HashSet<>(selectedCategoryIds.getValue());
        current.remove(categoryId);
        selectedCategoryIds.setValue(current);
    }
    
    public void clearCategoryFilters() {
        selectedCategoryIds.setValue(new HashSet<>());
    }
    
    public void addDifficultyFilter(int difficulty) {
        Set<Integer> current = new HashSet<>(selectedDifficulties.getValue());
        current.add(difficulty);
        selectedDifficulties.setValue(current);
    }
    
    public void removeDifficultyFilter(int difficulty) {
        Set<Integer> current = new HashSet<>(selectedDifficulties.getValue());
        current.remove(difficulty);
        selectedDifficulties.setValue(current);
    }
    
    public void clearDifficultyFilters() {
        selectedDifficulties.setValue(new HashSet<>());
    }
    
    public void addPriorityFilter(int priority) {
        Set<Integer> current = new HashSet<>(selectedPriorities.getValue());
        current.add(priority);
        selectedPriorities.setValue(current);
    }
    
    public void removePriorityFilter(int priority) {
        Set<Integer> current = new HashSet<>(selectedPriorities.getValue());
        current.remove(priority);
        selectedPriorities.setValue(current);
    }
    
    public void clearPriorityFilters() {
        selectedPriorities.setValue(new HashSet<>());
    }
    
    public void setRecurringFilter(Boolean isRecurring) {
        android.util.Log.d("TaskViewModel", "Setting recurring filter to: " + isRecurring);
        isRecurringFilter.setValue(isRecurring);
    }
    
    public void setShowOnlyCurrentAndFuture(Boolean showOnlyCurrentAndFuture) {
        this.showOnlyCurrentAndFuture.setValue(showOnlyCurrentAndFuture);
    }
    
    public void setStatusFilter(TaskStatus status) {
        statusFilter.setValue(status);
    }
    
    public void setSearchQuery(String query) {
        searchQuery.setValue(query);
    }
    
    public void clearAllFilters() {
        clearCategoryFilters();
        clearDifficultyFilters();
        clearPriorityFilters();
        setRecurringFilter(null);
        setStatusFilter(null);
        setSearchQuery("");
    }
    
    // Task operations (delegate to services)
    public LiveData<Boolean> createTask(Task task) {
        return taskService.createTask(task);
    }
    
    public LiveData<Boolean> updateTask(Task task) {
        return taskService.updateTask(task);
    }
    
    public LiveData<Boolean> deleteTask(Task task) {
        return taskService.deleteTask(task);
    }
    
    public LiveData<Boolean> completeTask(Task task, int currentUserLevel) {
        return taskService.completeTask(task, currentUserLevel);
    }
    
    public LiveData<Boolean> cancelTask(Task task) {
        return taskService.cancelTask(task);
    }
    
    public LiveData<Boolean> pauseTask(Task task, long remainingTime) {
        return taskService.pauseTask(task, remainingTime);
    }
    
    public LiveData<Boolean> unpauseTask(Task task) {
        return taskService.unpauseTask(task);
    }
    
    public LiveData<Boolean> activateTask(Task task) {
        return taskService.unpauseTask(task);
    }
    
    // Data access methods
    public LiveData<List<Task>> getFilteredTasks() {
        return filteredTasks;
    }
    
    public LiveData<List<Task>> getAllTasksForCalendar() {
        // Return all tasks for current user (without date filter for calendar display)
        return allTasks;
    }
    
    public LiveData<List<Task>> getOneTimeTasks() {
        return oneTimeTasks;
    }
    
    public LiveData<List<Task>> getRecurringTasks() {
        return recurringTasks;
    }
    
    public LiveData<List<Task>> getAllTasks() {
        return allTasks;
    }
    
    public LiveData<List<TaskCategory>> getCategories() {
        return currentCategories;
    }
    
    public LiveData<Task> getTaskById(int taskId) {
        return taskService.getTaskById(taskId);
    }
    
    public LiveData<TaskCategory> getCategoryById(int categoryId) {
        return taskService.getCategoryById(categoryId);
    }
    
    /**
     * Dobavi kategoriju direktno iz baze (synchronous, bez userId filtera)
     * Koristi se za prikaz kategorija koje pripadaju drugim korisnicima
     */
    public TaskCategory getCategoryByIdDirectly(int categoryId) {
        return taskService.getCategoryByIdSync(categoryId);
    }
    
    // Category management methods
    public LiveData<Boolean> createCategory(TaskCategory category) {
        // Set userId for current user
        if (currentUserId != null) {
            category.setUserId(currentUserId);
        }
        return taskService.createCategory(category);
    }
    
    public LiveData<Boolean> updateCategory(TaskCategory category) {
        return taskService.updateCategory(category);
    }
    
    public LiveData<Boolean> deleteCategory(TaskCategory category) {
        return taskService.deleteCategory(category);
    }
    
    public LiveData<Boolean> hasActiveTasksInCategory(int categoryId) {
        return taskService.hasActiveTasksInCategory(categoryId);
    }
    
    // Statistics
    public LiveData<Integer> getTotalXpEarned() {
        return taskService.getTotalXpEarned();
    }
    
    public LiveData<Integer> getTaskCountByStatus(TaskStatus status) {
        return taskService.getTaskCountByStatus(status);
    }
    
    // Filter state getters (for UI to observe current filter states)
    public LiveData<Set<String>> getSelectedCategoryIds() {
        return selectedCategoryIds;
    }
    
    public LiveData<Set<Integer>> getSelectedDifficulties() {
        return selectedDifficulties;
    }
    
    public LiveData<Set<Integer>> getSelectedPriorities() {
        return selectedPriorities;
    }
    
    public LiveData<Boolean> getRecurringFilter() {
        return isRecurringFilter;
    }
    
    public LiveData<TaskStatus> getStatusFilter() {
        return statusFilter;
    }
    
    public LiveData<String> getSearchQuery() {
        return searchQuery;
    }
    
    // Helper methods for UI
    public String getDifficultyText(int difficulty) {
        switch (difficulty) {
            case 1: return "Veoma lak";
            case 2: return "Lak";
            case 3: return "Težak";
            case 4: return "Ekstremno težak";
            default: return "Nepoznato";
        }
    }
    
    public String getPriorityText(int priority) {
        switch (priority) {
            case 1: return "Normalan";
            case 2: return "Važan";
            case 3: return "Ekstremno važan";
            case 4: return "Specijalan";
            default: return "Nepoznato";
        }
    }
    
    public int getDifficultyColor(int difficulty) {
        switch (difficulty) {
            case 1: return android.graphics.Color.GREEN;
            case 2: return android.graphics.Color.YELLOW;
            case 3: return 0xFFFFA500; // Orange color
            case 4: return android.graphics.Color.RED;
            default: return android.graphics.Color.GRAY;
        }
    }
    
    public int getPriorityColor(int priority) {
        switch (priority) {
            case 1: return android.graphics.Color.GRAY;
            case 2: return android.graphics.Color.BLUE;
            case 3: return android.graphics.Color.MAGENTA;
            case 4: return android.graphics.Color.RED;
            default: return android.graphics.Color.GRAY;
        }
    }
    
    // Process auto-incomplete tasks
    public LiveData<Integer> processAutoIncompleteTasks() {
        return taskService.processAutoIncompleteTasks();
    }
    
    @Override
    protected void onCleared() {
        super.onCleared();
        // Cleanup if needed
        taskService.cleanup();
    }
}

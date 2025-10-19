package com.example.habittrackerrpg.viewmodels;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.habittrackerrpg.fragments.LoginFragment;
import com.example.habittrackerrpg.models.Statistic;
import com.example.habittrackerrpg.models.TaskCategory;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.models.XPProgress;
import com.example.habittrackerrpg.repositories.StatisticsRepository;
import com.example.habittrackerrpg.repositories.TaskCategoryRepository;
import com.example.habittrackerrpg.repositories.TaskRepository;
import com.example.habittrackerrpg.repositories.UserRepository;
import com.google.firebase.auth.FirebaseAuth;

import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class StatisticsViewModel extends ViewModel {
    private static final String TAG = "StatisticsViewModel";
    private final LiveData<Statistic> statisticsLiveData;
    private final LiveData<Map<String, Integer>> xpProgressLiveData;
    private final LiveData<String> errorStatisticsLiveData;
    private final StatisticsRepository statisticsRepository;
    private final TaskRepository taskRepository;
    private final TaskCategoryRepository taskCategoryRepository;
    private final LiveData<Map<String, Integer>> taskCountsLiveData;
    private final LiveData<Map<String, Integer>> specialMissionsCountLiveData;
    private final LiveData<Map<Integer,Integer>> tasksCompletedByCategoryLiveData;
    private final LiveData<List<TaskCategory>> categoriesLiveData;
    private final LiveData<Float> averageDifficultyOfCompletedTasks;

    @Inject
    public StatisticsViewModel(TaskRepository taskRepository, TaskCategoryRepository taskCategoryRepository, StatisticsRepository statisticsRepository) {
        this.taskRepository = taskRepository;
        this.taskCategoryRepository = taskCategoryRepository;
        FirebaseAuth auth = FirebaseAuth.getInstance();
        this.statisticsRepository = statisticsRepository;
        this.statisticsLiveData = statisticsRepository.getStatisticsLiveData();
        this.xpProgressLiveData = statisticsRepository.getXpProgressLiveData();
        this.errorStatisticsLiveData = statisticsRepository.getErrorStatisticsLiveData();
        this.taskCountsLiveData = taskRepository.getTaskCountsLiveData();
        this.tasksCompletedByCategoryLiveData = taskRepository.getTasksCompletedByCategoryLiveData();
        this.categoriesLiveData = taskCategoryRepository.getCategoriesLiveData();
        this.specialMissionsCountLiveData = statisticsRepository.getSpecialMissionsCountLiveData();
        this.averageDifficultyOfCompletedTasks = taskRepository.getAverageDifficultyOfCompletedTasks();
    }

    public void fetchTaskCounts(String userId) {
        taskRepository.getTaskCountsByUser(userId);
        taskRepository.getTotalCreatedTaskCountPerCategoryByUser(userId);
        taskRepository.getAverageDifficultyOfCompletedTasks(userId);
    }

    public void fetchCategoryNamesForUser(String userId){
        taskCategoryRepository.fetchAllCategoriesByUser(userId);
    }

    public void fetchStatistics() {
        statisticsRepository.fetchStatisticsData();
        statisticsRepository.fetchXPProgressData();
        statisticsRepository.getSpecialMissionsStatistics();
    }

    public void clearMessages() {
        statisticsRepository.clearMessages();
    }

    public LiveData<Statistic> getStatisticsLiveData() {
        return statisticsLiveData;
    }

    public LiveData<Map<String, Integer>> getXpProgressLiveData() {
        return xpProgressLiveData;
    }

    public LiveData<String> getErrorStatisticsLiveData() {
        return errorStatisticsLiveData;
    }

    public LiveData<Map<String, Integer>> getTaskCountsLiveData() {
        return taskCountsLiveData;
    }

    public LiveData<Map<Integer, Integer>> getTasksCompletedByCategoryLiveData() {
        return tasksCompletedByCategoryLiveData;
    }
    public LiveData<List<TaskCategory>> getCategoriesLiveData() {
        return categoriesLiveData;
    }

    public LiveData<Float> getAverageDifficultyOfCompletedTasks() {
        return averageDifficultyOfCompletedTasks;
    }

    public LiveData<Map<String, Integer>> getSpecialMissionsCountLiveData() {
        return specialMissionsCountLiveData;
    }
}

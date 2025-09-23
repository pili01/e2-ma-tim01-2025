package com.example.habittrackerrpg.db;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import com.example.habittrackerrpg.dao.HabitDao;
import com.example.habittrackerrpg.dao.TaskDao;
import com.example.habittrackerrpg.dao.TaskCategoryDao;
import com.example.habittrackerrpg.models.Habit;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.models.TaskCategory;

@Database(
    entities = {
        Habit.class,
        Task.class,
        TaskCategory.class
    },
    version = 7, // Increased version for parentTaskId column
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    public abstract HabitDao habitDao();
    public abstract TaskDao taskDao();
    public abstract TaskCategoryDao taskCategoryDao();
}

package com.example.habittrackerrpg.db;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import com.example.habittrackerrpg.dao.BossDao;
import com.example.habittrackerrpg.dao.HabitDao;
import com.example.habittrackerrpg.dao.TaskDao;
import com.example.habittrackerrpg.dao.TaskCategoryDao;
import com.example.habittrackerrpg.models.Boss;
import com.example.habittrackerrpg.models.Habit;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.models.TaskCategory;

@Database(
    entities = {
        Habit.class,
        Task.class,
        TaskCategory.class,
        Boss.class
    },
    version = 8, // Increased version for Boss entity
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    public abstract HabitDao habitDao();
    public abstract TaskDao taskDao();
    public abstract TaskCategoryDao taskCategoryDao();
    public abstract BossDao bossDao();
}

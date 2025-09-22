package com.example.habittrackerrpg.db;

import android.app.Application;

import androidx.room.Room;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.habittrackerrpg.dao.HabitDao;
import com.example.habittrackerrpg.dao.TaskDao;
import com.example.habittrackerrpg.dao.TaskCategoryDao;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public class DatabaseModule {


    static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE tasks ADD COLUMN executionTime TEXT NOT NULL DEFAULT '00:00'");
        }
    };
    
    static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE tasks ADD COLUMN completedAt INTEGER NOT NULL DEFAULT 0");
        }
    };

    @Provides
    @Singleton
    public AppDatabase provideDatabase(Application app) {
        return Room.databaseBuilder(app, AppDatabase.class, "habit_tracker.db")
                .addMigrations(MIGRATION_3_4, MIGRATION_5_6)
                .fallbackToDestructiveMigration()  //KAD MIGRACIJA NE USPIJE BRISI BAZU I KRIRAJ NOVU
                .build();
    }

    @Provides
    public HabitDao provideHabitDao(AppDatabase db) {
        return db.habitDao();
    }

    @Provides
    public TaskDao provideTaskDao(AppDatabase db) {
        return db.taskDao();
    }

    @Provides
    public TaskCategoryDao provideTaskCategoryDao(AppDatabase db) {
        return db.taskCategoryDao();
    }
}

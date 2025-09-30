package com.example.habittrackerrpg.db;

import android.app.Application;

import androidx.room.Room;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.habittrackerrpg.dao.BossDao;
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
    
    static final Migration MIGRATION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE tasks ADD COLUMN parentTaskId INTEGER");
        }
    };
    
    static final Migration MIGRATION_8_9 = new Migration(8, 9) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE tasks ADD COLUMN userId TEXT");
            // Delete all existing tasks since they don't have userId
            database.execSQL("DELETE FROM tasks");
        }
    };
    
    static final Migration MIGRATION_9_10 = new Migration(9, 10) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE task_categories ADD COLUMN userId TEXT");
            // Delete all existing categories since they don't have userId
            database.execSQL("DELETE FROM task_categories");
        }
    };
    
    static final Migration MIGRATION_10_11 = new Migration(10, 11) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            // Add createdAtUserLevel column with default value 1 (assuming existing tasks were created at level 1)
            database.execSQL("ALTER TABLE tasks ADD COLUMN createdAtUserLevel INTEGER NOT NULL DEFAULT 1");
            
            // Add completedAtUserLevel column with default value 1 (for completed tasks, assume completed at level 1)
            database.execSQL("ALTER TABLE tasks ADD COLUMN completedAtUserLevel INTEGER NOT NULL DEFAULT 1");
        }
    };
    
    // Migration from version 11 to 12 - add quotaExceeded column to Task table
    static final Migration MIGRATION_11_12 = new Migration(11, 12) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            // Add quotaExceeded column with default value 0 (false)
            database.execSQL("ALTER TABLE tasks ADD COLUMN quotaExceeded INTEGER NOT NULL DEFAULT 0");
        }
    };
    
    // Migration from version 12 to 13 - add userId and remainingAttempts columns to Boss table
    static final Migration MIGRATION_12_13 = new Migration(12, 13) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            // Add userId column to bosses table
            database.execSQL("ALTER TABLE bosses ADD COLUMN userId TEXT");
            
            // Add remainingAttempts column with default value 5
            database.execSQL("ALTER TABLE bosses ADD COLUMN remainingAttempts INTEGER NOT NULL DEFAULT 5");
            
            // Delete all existing bosses since they don't have userId
            database.execSQL("DELETE FROM bosses");
        }
    };

    @Provides
    @Singleton
    public AppDatabase provideDatabase(Application app) {
        return Room.databaseBuilder(app, AppDatabase.class, "habit_tracker_v2.db")
                .addMigrations(MIGRATION_3_4, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13)
                .fallbackToDestructiveMigration()  //KAD MIGRACIJA NE USPIJE BRISI BAZU I KRIRAJ NOVU
                .allowMainThreadQueries() // Za debug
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
    
    @Provides
    public BossDao provideBossDao(AppDatabase db) {
        return db.bossDao();
    }
}

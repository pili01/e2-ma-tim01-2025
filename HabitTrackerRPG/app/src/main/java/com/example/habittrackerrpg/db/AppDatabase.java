package com.example.habittrackerrpg.db;

import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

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
    version = 13, // Increased version for boss userId and remainingAttempts fields
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    
    // Migration from version 8 to 9 - add userId column to Task table
    static final Migration MIGRATION_8_9 = new Migration(8, 9) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE tasks ADD COLUMN userId TEXT");
            // Delete all existing tasks since they don't have userId
            database.execSQL("DELETE FROM tasks");
        }
    };
    
    // Migration from version 9 to 10 - add userId column to TaskCategory table
    static final Migration MIGRATION_9_10 = new Migration(9, 10) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE task_categories ADD COLUMN userId TEXT");
            // Delete all existing categories since they don't have userId
            database.execSQL("DELETE FROM task_categories");
        }
    };
    
    // Migration from version 10 to 11 - add level tracking fields to Task table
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
    
    public abstract HabitDao habitDao();
    public abstract TaskDao taskDao();
    public abstract TaskCategoryDao taskCategoryDao();
    public abstract BossDao bossDao();
}

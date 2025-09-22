package com.example.habittrackerrpg.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.habittrackerrpg.models.Habit;

import java.util.List;

@Dao
public interface HabitDao {
    
    @Query("SELECT * FROM habits")
    List<Habit> getAllHabits();
    
    @Query("SELECT * FROM habits WHERE id = :id")
    Habit getHabitById(int id);
    
    @Insert
    void insertHabit(Habit habit);
    
    @Update
    void updateHabit(Habit habit);
    
    @Delete
    void deleteHabit(Habit habit);
}

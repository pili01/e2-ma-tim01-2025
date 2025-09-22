package com.example.habittrackerrpg.models;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "habits")
public class Habit {
    
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    private String name;
    private String description;
    private int streak;
    private int level;
    private int experience;
    private boolean isCompleted;
    
    public Habit() {}
    
    public Habit(String name, String description) {
        this.name = name;
        this.description = description;
        this.streak = 0;
        this.level = 1;
        this.experience = 0;
        this.isCompleted = false;
    }
    
    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public int getStreak() { return streak; }
    public void setStreak(int streak) { this.streak = streak; }
    
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    
    public int getExperience() { return experience; }
    public void setExperience(int experience) { this.experience = experience; }
    
    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }
}

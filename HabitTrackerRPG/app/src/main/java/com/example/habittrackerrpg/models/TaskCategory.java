package com.example.habittrackerrpg.models;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "task_categories")
public class TaskCategory {
    
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    private String name;
    private String color; // hex boja
    private long createdAt;
    private String userId; // Firebase UID korisnika koji je kreirao kategoriju
    

    public TaskCategory() {
        this.createdAt = System.currentTimeMillis();
    }
    

    public TaskCategory(String name, String color) {
        this();
        this.name = name;
        this.color = color;
    }
    

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    

    public boolean isValidColor() {
        return color != null && color.matches("^#[0-9A-Fa-f]{6}$");
    }
    
    public int getColorInt() {
        if (isValidColor()) {
            return android.graphics.Color.parseColor(color);
        }
        return android.graphics.Color.BLACK;
    }
    
    @Override
    public String toString() {
        return name;
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        TaskCategory that = (TaskCategory) obj;
        return id == that.id;
    }
    
    @Override
    public int hashCode() {
        return id;
    }
}

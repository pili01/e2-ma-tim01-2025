package com.example.habittrackerrpg.models;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.annotation.Nullable;
import com.example.habittrackerrpg.enums.TaskStatus;

@Entity(
    tableName = "tasks",
    foreignKeys = @ForeignKey(
        entity = TaskCategory.class,
        parentColumns = "id",
        childColumns = "categoryId",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index("categoryId")}
)
public class Task {
    
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    private String name;
    private String description;
    private int categoryId;
    private int difficulty; // 1-4 (veoma lak, lak, težak, ekstremno težak)
    private int priority;   // 1-4 (normalan, važan, ekstremno važan, specijalan)
    private TaskStatus status;
    private long createdAt;
    private long finishDate;
    private boolean isRecurring;
    private int recurrenceInterval; // 1, 2, 3
    private String recurrenceUnit;  // "dan", "nedelja"
    private long startDate;
    private long endDate;
    private int xpValue; //  difficulty + priority
    private long remainingTime; // PREOSTALO VRIJEME ZA PAUZIRANE TASKOVE
    @Nullable
    private String executionTime;
    private long completedAt;
    private Integer parentTaskId; // null za jednokratne i prvo ponavljanje, ID parent taska za ostala ponavljanja
    private String userId; // Firebase UID trenutno ulogovanog korisnika
    private int createdAtUserLevel; // Nivo korisnika kada je task kreiran
    private int completedAtUserLevel; // Nivo korisnika kada je task završen
    private boolean quotaExceeded; // Da li je task prešao kvotu (ne računa se u procenat uspešnosti)
    
    public Task() {
        this.status = TaskStatus.ACTIVE;
        this.createdAt = System.currentTimeMillis();
        this.isRecurring = false;
        this.recurrenceInterval = 1;
        this.recurrenceUnit = "dan";
        this.xpValue = 0;
        this.remainingTime = 0;
        this.executionTime = "00:00";
    }
    

    public Task(String name, String description, int categoryId, int difficulty, int priority) {
        this();
        this.name = name;
        this.description = description;
        this.categoryId = categoryId;
        this.difficulty = difficulty;
        this.priority = priority;
        this.calculateXpValue();
    }
    

    public Task(String name, String description, int categoryId, int difficulty, int priority, 
                boolean isRecurring, int recurrenceInterval, String recurrenceUnit, 
                long startDate, long endDate) {
        this(name, description, categoryId, difficulty, priority);
        this.isRecurring = isRecurring;
        this.recurrenceInterval = recurrenceInterval;
        this.recurrenceUnit = recurrenceUnit;
        this.startDate = startDate;
        this.endDate = endDate;
        this.executionTime = "00:00";
    }
    

    public void calculateXpValue() {
        int difficultyXp = 0;
        int priorityXp = 0;
        

        switch (difficulty) {
            case 1: difficultyXp = 1; break;
            case 2: difficultyXp = 3; break;
            case 3: difficultyXp = 7; break;
            case 4: difficultyXp = 20; break;
        }
        

        switch (priority) {
            case 1: priorityXp = 1; break;
            case 2: priorityXp = 3; break;
            case 3: priorityXp = 10; break;
            case 4: priorityXp = 100; break;
        }
        
        this.xpValue = difficultyXp + priorityXp;
    }
    
    /**
     * Vraća stvarni XP koji je već postavljen prilikom kreiranja zadatka
     */
    public int getActualXpValue() {
        return this.xpValue; // Vraća XP koji je već postavljen prilikom kreiranja
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }
    
    public int getDifficulty() { return difficulty; }
    public void setDifficulty(int difficulty) { 
        this.difficulty = difficulty; 
        this.calculateXpValue();
    }
    
    public int getPriority() { return priority; }
    public void setPriority(int priority) { 
        this.priority = priority; 
        this.calculateXpValue();
    }
    
    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }
    
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    
    public long getFinishDate() { return finishDate; }
    public void setFinishDate(long finishDate) { this.finishDate = finishDate; }
    
    public boolean isRecurring() { return isRecurring; }
    public void setRecurring(boolean recurring) { isRecurring = recurring; }
    
    public int getRecurrenceInterval() { return recurrenceInterval; }
    public void setRecurrenceInterval(int recurrenceInterval) { this.recurrenceInterval = recurrenceInterval; }
    
    public String getRecurrenceUnit() { return recurrenceUnit; }
    public void setRecurrenceUnit(String recurrenceUnit) { this.recurrenceUnit = recurrenceUnit; }
    
    public long getStartDate() { return startDate; }
    public void setStartDate(long startDate) { this.startDate = startDate; }
    
    public long getEndDate() { return endDate; }
    public void setEndDate(long endDate) { this.endDate = endDate; }
    
    public int getXpValue() { return xpValue; }
    public void setXpValue(int xpValue) { this.xpValue = xpValue; }
    
    public long getRemainingTime() { return remainingTime; }
    public void setRemainingTime(long remainingTime) { this.remainingTime = remainingTime; }
    
    // Helper methods
    public boolean isCompleted() {
        return status == TaskStatus.COMPLETED;
    }

    public boolean isActive() {
        return status == TaskStatus.ACTIVE;
    }

    
    public String getDifficultyText() {
        switch (difficulty) {
            case 1: return "Veoma lak";
            case 2: return "Lak";
            case 3: return "Težak";
            case 4: return "Ekstremno težak";
            default: return "Nepoznato";
        }
    }
    
    public String getPriorityText() {
        switch (priority) {
            case 1: return "Normalan";
            case 2: return "Važan";
            case 3: return "Ekstremno važan";
            case 4: return "Specijalan";
            default: return "Nepoznato";
        }
    }

    public String getExecutionTime() {
        return executionTime;
    }

    public void setExecutionTime(String executionTime) {
        this.executionTime = executionTime;
    }
    
    public long getCompletedAt() {
        return completedAt;
    }
    
    public void setCompletedAt(long completedAt) {
        this.completedAt = completedAt;
    }
    
    public Integer getParentTaskId() {
        return parentTaskId;
    }
    
    public void setParentTaskId(Integer parentTaskId) {
        this.parentTaskId = parentTaskId;
    }
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public int getCreatedAtUserLevel() {
        return createdAtUserLevel;
    }
    
    public void setCreatedAtUserLevel(int createdAtUserLevel) {
        this.createdAtUserLevel = createdAtUserLevel;
    }
    
    public int getCompletedAtUserLevel() {
        return completedAtUserLevel;
    }
    
    public void setCompletedAtUserLevel(int completedAtUserLevel) {
        this.completedAtUserLevel = completedAtUserLevel;
    }
    
    public boolean isQuotaExceeded() {
        return quotaExceeded;
    }
    
    public void setQuotaExceeded(boolean quotaExceeded) {
        this.quotaExceeded = quotaExceeded;
    }
}

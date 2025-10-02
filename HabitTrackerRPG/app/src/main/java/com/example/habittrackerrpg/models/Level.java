package com.example.habittrackerrpg.models;

// Level.java
public class Level {
    public String label;
    public boolean completed;
    public boolean current;

    public Level(String label, boolean completed, boolean current) {
        this.label = label;
        this.completed = completed;
        this.current = current;
    }
}

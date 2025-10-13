package com.example.habittrackerrpg.models;

public class Alliance {
    private String id;
    private String name;
    private String leaderId;
    private Boolean isActive = true;

    public Alliance() {
        // Default constructor
    }

    public Alliance(String id, String name, String leaderId, Boolean isActive) {
        this.id = id;
        this.name = name;
        this.leaderId = leaderId;
        this.isActive = isActive;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLeaderId() {
        return leaderId;
    }

    public void setLeaderId(String leaderId) {
        this.leaderId = leaderId;
    }

    public Boolean getActive() {
        return isActive;
    }

    public void setActive(Boolean active) {
        isActive = active;
    }
}

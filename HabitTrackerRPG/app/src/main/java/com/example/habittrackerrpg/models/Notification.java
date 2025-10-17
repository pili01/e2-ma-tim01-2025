package com.example.habittrackerrpg.models;

import com.example.habittrackerrpg.enums.NotificationType;

import java.util.Date;
import java.util.Map;

public class Notification {
    private String id;
    private String fromUserId;
    private String fromUsername;
    private String toUserId;
    private String message;
    private NotificationType type;
    private Date timestamp;
    private boolean read;
    private Map<String, Object> customData;

    public Notification() {
    }

    public Notification(String id, String fromUserId, String fromUsername, String toUserId, String message, NotificationType type, Date timestamp, boolean read) {
        this.id = id;
        this.fromUserId = fromUserId;
        this.fromUsername = fromUsername;
        this.toUserId = toUserId;
        this.message = message;
        this.type = type;
        this.timestamp = timestamp;
        this.read = read;
    }

    public Notification(String id, String fromUserId, String fromUsername, String toUserId, String message, NotificationType type, Date timestamp, boolean read, Map<String, Object> customData) {
        this.id = id;
        this.fromUserId = fromUserId;
        this.fromUsername = fromUsername;
        this.toUserId = toUserId;
        this.message = message;
        this.type = type;
        this.timestamp = timestamp;
        this.read = read;
        this.customData = customData;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFromUserId() {
        return fromUserId;
    }

    public void setFromUserId(String fromUserId) {
        this.fromUserId = fromUserId;
    }

    public String getToUserId() {
        return toUserId;
    }

    public void setToUserId(String toUserId) {
        this.toUserId = toUserId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Date timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public String getFromUsername() {
        return fromUsername;
    }

    public void setFromUsername(String fromUsername) {
        this.fromUsername = fromUsername;
    }

    public Map<String, Object> getCustomData() {
        return customData;
    }

    public void setCustomData(Map<String, Object> customData) {
        this.customData = customData;
    }
}

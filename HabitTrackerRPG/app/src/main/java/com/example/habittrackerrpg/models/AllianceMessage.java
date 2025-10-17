package com.example.habittrackerrpg.models;

import com.google.firebase.Timestamp;

public class AllianceMessage {
    private String id;
    private String allianceId;
    private String senderId;
    private String senderUsername;
    private String text;
    private Timestamp timestamp;

    public AllianceMessage() {
        // Default constructor for Firestore
    }

    public AllianceMessage(String id, String allianceId, String senderId, String senderUsername, String text, Timestamp timestamp) {
        this.id = id;
        this.allianceId = allianceId;
        this.senderId = senderId;
        this.senderUsername = senderUsername;
        this.text = text;
        this.timestamp = timestamp;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAllianceId() {
        return allianceId;
    }

    public void setAllianceId(String allianceId) {
        this.allianceId = allianceId;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getSenderUsername() {
        return senderUsername;
    }

    public void setSenderUsername(String senderUsername) {
        this.senderUsername = senderUsername;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public Timestamp getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Timestamp timestamp) {
        this.timestamp = timestamp;
    }
}



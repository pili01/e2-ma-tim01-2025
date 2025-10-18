package com.example.habittrackerrpg.models;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class User {
    private String uid;
    private String username;
    private String email;
    private String title;
    private int level;
    private int XP;
    private int PP;
    private int coins;
    private String avatar;
    private Date createdAt;
    private int specialMissionBadges = 0;   // Broj uspešno završenih misija
    private int bronzeBadges = 0;           // Broj bronzanih badge-ova
    private int silverBadges = 0;           // Broj srebrnih badge-ova  
    private int goldBadges = 0;             // Broj zlatnih badge-ova
    private List<String> friends;          // Lista UID prijatelja
    private String allianceId;              // ID alijanse kojoj korisnik pripada
    private List<String> fcmTokens;        // FCM tokeni za push notifikacije

    public User() {
        // Default constructor required for calls to DataSnapshot.getValue(User.class)
    }

    public void CreateEmptyUser() {
        this.uid = "dusko";
        this.username = "";
        this.email = "";
        this.title = "Beginner";
        this.level = 1;
        this.XP = 0;
        this.PP = 0;
        this.coins = 0;
        this.avatar = "avatar_1"; // Default avatar index
        this.createdAt = new Date();
        this.friends = new ArrayList<>();
    }

    public User(String username, String email, String avatar) {
        // uid will be set separately
        this.username = username;
        this.email = email;
        this.title = "Beginner";
        this.level = 1;
        this.XP = 0;
        this.PP = 0;
        this.coins = 0;
        this.avatar = avatar; // Default avatar index
        this.createdAt = new Date();
        this.friends = new ArrayList<>();
    }

    public String getUid() {
        return uid;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getTitle() {
        return title;
    }

    public int getLevel() {
        return level;
    }

    public int getXP() {
        return XP;
    }

    public int getPP() {
        return PP;
    }

    public int getCoins() {
        return coins;
    }

    public String getAvatar() {
        return avatar;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public void setXP(int XP) {
        this.XP = XP;
    }

    public void setPP(int PP) {
        this.PP = PP;
    }

    public void setCoins(int coins) {
        this.coins = coins;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public String getAllianceId() {
        return allianceId;
    }

    public void setAllianceId(String allianceId) {
        this.allianceId = allianceId;
    }

    public int getSpecialMissionBadges() {
        return specialMissionBadges;
    }

    public void setSpecialMissionBadges(int specialMissionBadges) {
        this.specialMissionBadges = specialMissionBadges;
    }

    public int getBronzeBadges() {
        return bronzeBadges;
    }

    public void setBronzeBadges(int bronzeBadges) {
        this.bronzeBadges = bronzeBadges;
    }

    public int getSilverBadges() {
        return silverBadges;
    }

    public void setSilverBadges(int silverBadges) {
        this.silverBadges = silverBadges;
    }

    public int getGoldBadges() {
        return goldBadges;
    }

    public void setGoldBadges(int goldBadges) {
        this.goldBadges = goldBadges;
    }

    public List<String> getFriends() {
        return friends;
    }

    public void setFriends(List<String> friends) {
        this.friends = friends;
    }

    public List<String> getFcmTokens() {
        return fcmTokens;
    }

    public void setFcmTokens(List<String> fcmTokens) {
        this.fcmTokens = fcmTokens;
    }

}

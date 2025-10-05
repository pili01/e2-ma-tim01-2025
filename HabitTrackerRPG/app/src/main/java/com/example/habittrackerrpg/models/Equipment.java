package com.example.habittrackerrpg.models;

import android.util.Log;

import com.example.habittrackerrpg.enums.EquipmentType;

import java.util.List;

public class Equipment {
    private int id;
    private String name;
    private EquipmentType type;
    private int price;
    private int priceCountingPercentage; // Procenat cijene koji se koristi za izračunavanje cijene u zlatu
    private String effect;
    private String imageUrl;
    private int duration; // ako traje više borbi ( -1 ako traje zauvijek, 0 ako nije aktivirano, >0 ako je aktivirano i traje još toliko borbi)
    private int quantity;      // koliko komada korisnik ima
    private int activatedQuantity; // koliko komada je aktivirano
    private int quantityOfHalfUsed;  // koliko komada je polu-iskorišteno (npr. napola popijena napitka) - kod oruzja oznacava koliko puta je unaprijedjeno

    public Equipment() {
        // Default constructor required for calls to DataSnapshot.getValue(Equipment.class)
    }

    public Equipment(int id, String name, EquipmentType type, int priceCountingPercentage, String effect, String imageUrl, int duration) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.price = 0;
        this.priceCountingPercentage = priceCountingPercentage;
        this.effect = effect;
        this.imageUrl = imageUrl;
        this.duration = duration;
        this.quantity = 0;
        this.activatedQuantity = 0;
        this.quantityOfHalfUsed = 0;
    }

    public void countPriceBasedOnLevel(int level) {
        if (level < 2) {
            this.price = -1;
            return;
        }
        int price = 200;
        for (int i = 2; i < level - 1; i++) {
            price += (int) (price * 0.2); // povećava cijenu za 20% za svaki nivo iznad 1
        }
        this.price = (int) (price * priceCountingPercentage / 100.0);
        Log.d("Equipment", "Price for level " + level + ": " + this.price);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public EquipmentType getType() {
        return type;
    }

    public int getPrice() {
        return price;
    }

    public int getPriceCountingPercentage() {
        return priceCountingPercentage;
    }

    public String getEffect() {
        return effect;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public int getDuration() {
        return duration;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getActivatedQuantity() {
        return activatedQuantity;
    }

    public int getQuantityOfHalfUsed() {
        return quantityOfHalfUsed;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setType(EquipmentType type) {
        this.type = type;
    }

    public void setPrice(int price) {
        this.price = price;
    }

    public void setPriceCountingPercentage(int priceCountingPercentage) {
        this.priceCountingPercentage = priceCountingPercentage;
    }

    public void setEffect(String effect) {
        this.effect = effect;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void setActivatedQuantity(int activatedQuantity) {
        this.activatedQuantity = activatedQuantity;
    }

    public void setQuantityOfHalfUsed(int quantityOfHalfUsed) {
        this.quantityOfHalfUsed = quantityOfHalfUsed;
    }
}

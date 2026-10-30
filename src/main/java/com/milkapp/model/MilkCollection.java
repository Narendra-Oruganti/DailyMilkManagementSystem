package com.milkapp.model;

import java.time.LocalDate;

public class MilkCollection {
    private int collectionId;
    private int customerId;
    private LocalDate entryDate;
    private String shift; // MORNING or EVENING
    private double milkQty;
    private double fat;
    private double rate;
    private double amount;

    public int getCollectionId() { return collectionId; }
    public void setCollectionId(int collectionId) { this.collectionId = collectionId; }

    public int getCustomerId() { return customerId; }
    public void setCustomerId(int customerId) { this.customerId = customerId; }

    public LocalDate getEntryDate() { return entryDate; }
    public void setEntryDate(LocalDate entryDate) { this.entryDate = entryDate; }

    public String getShift() { return shift; }
    public void setShift(String shift) { this.shift = shift; }

    public double getMilkQty() { return milkQty; }
    public void setMilkQty(double milkQty) { this.milkQty = milkQty; }

    public double getFat() { return fat; }
    public void setFat(double fat) { this.fat = fat; }

    public double getRate() { return rate; }
    public void setRate(double rate) { this.rate = rate; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
}

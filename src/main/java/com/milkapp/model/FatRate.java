package com.milkapp.model;

public class FatRate {
    private double fat;
    private double rate;

    public FatRate() {}

    public FatRate(double fat, double rate) {
        this.fat = fat;
        this.rate = rate;
    }

    public double getFat() { return fat; }
    public void setFat(double fat) { this.fat = fat; }

    public double getRate() { return rate; }
    public void setRate(double rate) { this.rate = rate; }
}

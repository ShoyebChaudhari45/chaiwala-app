package com.example.chaiwalaapp.models;

public class Prices {
    private double chaiPrice;
    private double coffeePrice;
    private long updatedAt;
    private String updatedBy;

    public Prices() {}

    public Prices(double chaiPrice, double coffeePrice, String updatedBy) {
        this.chaiPrice = chaiPrice;
        this.coffeePrice = coffeePrice;
        this.updatedBy = updatedBy;
        this.updatedAt = System.currentTimeMillis();
    }

    public double getChaiPrice() { return chaiPrice; }
    public void setChaiPrice(double chaiPrice) { this.chaiPrice = chaiPrice; }

    public double getCoffeePrice() { return coffeePrice; }
    public void setCoffeePrice(double coffeePrice) { this.coffeePrice = coffeePrice; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
}
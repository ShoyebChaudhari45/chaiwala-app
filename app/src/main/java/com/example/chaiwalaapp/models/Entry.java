package com.example.chaiwalaapp.models;

import com.google.firebase.Timestamp;

public class Entry {
    private String id;
    private String date;         // "2026-04-15"
    private int chaiCount;
    private int coffeeCount;
    private double totalAmount;
    private String notes;
    private String createdBy;    // user uid
    private String createdByName;
    private Timestamp timestamp;

    public Entry() {}

    public Entry(String date, int chaiCount, int coffeeCount,
                 double totalAmount, String notes,
                 String createdBy, String createdByName) {
        this.date = date;
        this.chaiCount = chaiCount;
        this.coffeeCount = coffeeCount;
        this.totalAmount = totalAmount;
        this.notes = notes;
        this.createdBy = createdBy;
        this.createdByName = createdByName;
        this.timestamp = Timestamp.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public int getChaiCount() { return chaiCount; }
    public void setChaiCount(int chaiCount) { this.chaiCount = chaiCount; }

    public int getCoffeeCount() { return coffeeCount; }
    public void setCoffeeCount(int coffeeCount) { this.coffeeCount = coffeeCount; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getCreatedByName() { return createdByName; }
    public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }
}
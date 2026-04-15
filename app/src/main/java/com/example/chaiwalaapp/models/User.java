package com.example.chaiwalaapp.models;

public class User {
    private String uid;
    private String email;
    private String name;
    private String role; // "admin", "office_boy", "vendor"
    private long createdAt;

    public User() {}

    public User(String uid, String email, String name, String role) {
        this.uid = uid;
        this.email = email;
        this.name = name;
        this.role = role;
        this.createdAt = System.currentTimeMillis();
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public boolean isAdmin() { return "admin".equals(role); }
    public boolean isOfficeBoy() { return "office_boy".equals(role); }
    public boolean isVendor() { return "vendor".equals(role); }
}
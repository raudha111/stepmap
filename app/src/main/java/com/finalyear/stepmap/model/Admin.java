package com.finalyear.stepmap.model;

public class Admin {
    public String adminId;
    public String adminUsername;
    public String adminPassword; // Stores password hash

    public Admin(String adminId, String adminUsername, String adminPassword) {
        this.adminId = adminId;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    public String getAdminId() { return adminId; }
    public String getAdminUsername() { return adminUsername; }
    public String getAdminPassword() { return adminPassword; }
}
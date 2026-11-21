package com.finalyear.stepmap.model;

/** Stores administrator identity and credentials used by map records. */
public class Admin {

    // =====================================
    // Fields
    // =====================================

    public String adminId;
    public String adminUsername;
    public String adminPassword;

    // =====================================
    // Constructors
    // =====================================

    public Admin(String adminId, String adminUsername, String adminPassword) {
        this.adminId = adminId;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    // =====================================
    // Getters
    // =====================================

    public String getAdminId() {
        return adminId;
    }

    public String getAdminUsername() {
        return adminUsername;
    }

    public String getAdminPassword() {
        return adminPassword;
    }
}

package com.pharmio.model;

/**
 * Holds the currently logged-in user's session details for UI display and auditing.
 */
public class UserSession {
    private static UserSession instance;

    private final int staffId;
    private final String username;
    private final String fullName;
    private final String role;

    private UserSession(int staffId, String username, String fullName, String role) {
        this.staffId = staffId;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
    }

    public static void startSession(String username, String fullName, String role) {
        instance = new UserSession(0, username, fullName, role);
    }

    public static void startSession(int staffId, String username, String fullName, String role) {
        instance = new UserSession(staffId, username, fullName, role);
    }

    public static UserSession getInstance() {
        return instance;
    }

    public static void clear() {
        instance = null;
    }

    public int getStaffId() {
        return staffId;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }
}

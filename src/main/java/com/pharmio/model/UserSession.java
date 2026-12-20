package com.pharmio.model;

/**
 * Holds the currently logged-in user's mock session details for UI display.
 */
public class UserSession {
    private static UserSession instance;

    private final String username;
    private final String fullName;
    private final String role;

    private UserSession(String username, String fullName, String role) {
        this.username = username;
        this.fullName = fullName;
        this.role = role;
    }

    public static void startSession(String username, String fullName, String role) {
        instance = new UserSession(username, fullName, role);
    }

    public static UserSession getInstance() {
        return instance;
    }

    public static void clear() {
        instance = null;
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

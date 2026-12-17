package com.sarbondhu.app.session;

import com.sarbondhu.app.data.repository.AuthRepository.Role;

/** Who is logged in. In memory only: closing the app logs everyone out. */
public final class Session {

    private static final Session INSTANCE = new Session();

    private Role role;
    private String userId;
    private String displayName = "";
    private String token;

    private Session() {
    }

    public static Session get() {
        return INSTANCE;
    }

    public synchronized void login(Role role, String userId, String displayName) {
        login(role, userId, displayName, null);
    }

    public synchronized void login(Role role, String userId, String displayName, String token) {
        this.role = role;
        this.userId = userId;
        this.displayName = displayName;
        this.token = token;
    }

    public synchronized void logout() {
        role = null;
        userId = null;
        displayName = "";
        token = null;
    }

    public synchronized boolean isLoggedIn() {
        return role != null;
    }

    public synchronized boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public synchronized boolean isDealer() {
        return role == Role.DEALER;
    }

    public synchronized String getUserId() {
        return userId;
    }

    /** JWT from the server, or null when logged out. */
    public synchronized String getToken() {
        return token;
    }

    public synchronized String getDisplayName() {
        return displayName;
    }
}

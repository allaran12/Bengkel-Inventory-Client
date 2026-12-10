package com.bengkel.inventory.desktop.session;

public class UserSession {

    private volatile String token;
    private volatile String username;
    private volatile String role;

    public void start(String token, String username, String role) {
        this.token = token;
        this.username = username;
        this.role = role;
    }

    public void clear() {
        token = null;
        username = null;
        role = null;
    }

    public String token() {
        return token;
    }

    public String username() {
        return username;
    }

    public String role() {
        return role;
    }

    public boolean isAuthenticated() {
        return token != null && !token.isBlank();
    }
}

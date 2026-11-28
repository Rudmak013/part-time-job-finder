package com.jobfinder.security;

/** The logged-in user, taken from a verified token. */
public record AuthUser(String id, String email, String role) {
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}

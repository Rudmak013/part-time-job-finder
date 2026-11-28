package com.jobfinder.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.jobfinder.exception.UnauthorizedException;

/** Helpers to read the logged-in user in controllers. */
public final class CurrentUser {

    private CurrentUser() {
    }

    /** The user, or null for anonymous requests. */
    public static AuthUser orNull() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getPrincipal() instanceof AuthUser u ? u : null;
    }

    public static AuthUser required() {
        AuthUser u = orNull();
        if (u == null) {
            throw new UnauthorizedException("Please log in");
        }
        return u;
    }

    public static String idOrNull() {
        AuthUser u = orNull();
        return u == null ? null : u.id();
    }
}

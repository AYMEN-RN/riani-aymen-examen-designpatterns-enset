package com.logistique.aspect;

import java.util.Locale;

public final class SecurityContext {

    private static final SecurityContext INSTANCE = new SecurityContext();

    private final ThreadLocal<String> currentUser = new ThreadLocal<>();
    private final ThreadLocal<String> currentRole = new ThreadLocal<>();

    private SecurityContext() {
    }

    public static SecurityContext getInstance() {
        return INSTANCE;
    }

    public void login(String user, String role) {
        if (user == null || user.isBlank()) {
            throw new IllegalArgumentException("Le nom d'utilisateur ne peut pas etre vide");
        }
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Le role ne peut pas etre vide");
        }
        currentUser.set(user.trim());
        currentRole.set(role.trim().toUpperCase(Locale.ROOT));
    }

    public void logout() {
        currentUser.remove();
        currentRole.remove();
    }

    public String getCurrentRole() {
        return currentRole.get();
    }

    public String getCurrentUser() {
        return currentUser.get();
    }
}

package com.flashcards;

import java.util.function.UnaryOperator;

/**
 * Well-known demo accounts so reviewers can sign in immediately. Their passwords are public, so they are
 * only created where nothing is persisted, or when explicitly requested with STUDYCARD_DEMO_ACCOUNTS=true.
 */
final class DemoAccounts {
    static final String ENABLE_VARIABLE = "STUDYCARD_DEMO_ACCOUNTS";

    private DemoAccounts() {
    }

    static boolean shouldSeed(boolean persistent, UnaryOperator<String> env) {
        return !persistent || "true".equalsIgnoreCase(env.apply(ENABLE_VARIABLE));
    }

    static void seedIfEnabled(AuthService authService, boolean persistent, UnaryOperator<String> env) {
        if (!shouldSeed(persistent, env)) {
            return;
        }
        seed(authService, "admin", "admin1234", Role.ADMIN);
        seed(authService, "teacher", "teacher123", Role.TEACHER);
        seed(authService, "student", "student123", Role.STUDENT);
    }

    private static void seed(AuthService authService, String username, String password, Role role) {
        if (authService.findByUsername(username).isEmpty()) {
            authService.register(username, password.toCharArray(), role);
        }
    }
}

package com.flashcards;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserTest {
    private static User userWithRole(Role role) {
        return new User("someone", "hash", "salt", role);
    }

    @Test
    void onlyAdminsAreAdmins() {
        assertTrue(userWithRole(Role.ADMIN).isAdmin());
        assertFalse(userWithRole(Role.TEACHER).isAdmin());
        assertFalse(userWithRole(Role.STUDENT).isAdmin());
    }

    @Test
    void teachersAndAdminsCanManageContent() {
        assertTrue(userWithRole(Role.ADMIN).canManageContent());
        assertTrue(userWithRole(Role.TEACHER).canManageContent());
        assertFalse(userWithRole(Role.STUDENT).canManageContent());
    }

    @Test
    void rejectsMissingOrBlankFields() {
        assertThrows(NullPointerException.class, () -> new User(null, "hash", "salt", Role.STUDENT));
        assertThrows(NullPointerException.class, () -> new User("someone", null, "salt", Role.STUDENT));
        assertThrows(NullPointerException.class, () -> new User("someone", "hash", null, Role.STUDENT));
        assertThrows(NullPointerException.class, () -> new User("someone", "hash", "salt", null));
        assertThrows(IllegalArgumentException.class, () -> new User("  ", "hash", "salt", Role.STUDENT));
    }
}

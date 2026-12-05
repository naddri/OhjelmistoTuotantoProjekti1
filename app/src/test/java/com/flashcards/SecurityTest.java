package com.flashcards;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Abuse-case tests: injection, credential handling, brute force, hostile input and unsafe configuration. */
@Tag("security")
class SecurityTest {
    private static final char[] PASSWORD = "password123".toCharArray();
    private static final String INVALID = "Invalid username or password";

    /** A clock the tests can move forward to exercise lockout expiry without sleeping. */
    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    // ------------------------------------------------------------ injection

    @Test
    void sqlInjectionInUsernameCannotRegisterOrBypassLogin() {
        Database database = TestDatabase.create();
        AuthService service = new AuthService(database);
        service.register("victim", PASSWORD, Role.STUDENT);

        assertThrows(IllegalArgumentException.class,
                () -> service.register("x'; DROP TABLE users;--", PASSWORD, Role.ADMIN));
        assertThrows(SecurityException.class, () -> service.login("victim' OR '1'='1", PASSWORD));
        assertThrows(SecurityException.class, () -> service.login("victim", "' OR '1'='1".toCharArray()));
        assertThrows(SecurityException.class, () -> service.login("' OR 1=1 --", "' OR 1=1 --".toCharArray()));

        assertEquals(1, TestDatabase.count(database, "users"));
    }

    @Test
    void sqlInjectionInDeckAndCardTextIsStoredAsPlainData() {
        Database database = TestDatabase.createWithOwner();
        DeckRepository decks = new DeckRepository(database, List.of());
        CardBank cards = new CardBank(database);
        String payload = "Robert'); DROP TABLE cards;--";

        Deck deck = decks.addDeck(payload, "Subject'); DROP TABLE decks;--", 1);
        cards.addCard(deck, payload, "1' OR '1'='1");

        assertEquals(2, TestDatabase.count(database, "cards"));
        assertEquals(1, TestDatabase.count(database, "decks"));
        DeckRepository reloaded = new DeckRepository(database, List.of());
        assertEquals(payload, reloaded.all().get(0).name());
        assertEquals(payload, new CardBank(database).cardsFor(deck).get(1).front());
    }

    @Test
    void searchTextIsMatchedLiterallyNotInterpreted() {
        DeckRepository repository = new DeckRepository(List.of(new Deck("Biology", "Science", 3)));

        assertTrue(repository.search("' OR '1'='1", "All", DeckSortOption.NAME_ASC).isEmpty());
        assertTrue(repository.search("%", "All", DeckSortOption.NAME_ASC).isEmpty());
        assertTrue(repository.search(".*", "All", DeckSortOption.NAME_ASC).isEmpty());
    }

    // ------------------------------------------------------- credential storage

    @Test
    void databaseNeverContainsPlaintextPasswordsAndSaltsAreUnique() throws SQLException {
        Database database = TestDatabase.create();
        AuthService service = new AuthService(database);
        service.register("first", PASSWORD, Role.STUDENT);
        service.register("second", PASSWORD, Role.STUDENT);

        try (Connection conn = database.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT password_hash FROM users ORDER BY id")) {
            rs.next();
            String firstStored = rs.getString(1);
            rs.next();
            String secondStored = rs.getString(1);

            assertFalse(firstStored.contains("password123"));
            assertTrue(firstStored.contains(":"));
            assertNotEquals(firstStored, secondStored);
        }
    }

    @Test
    void userStringRepresentationRedactsHashAndSalt() {
        User user = new AuthService().register("student1", PASSWORD, Role.STUDENT);

        String text = user.toString();

        assertFalse(text.contains(user.passwordHash()));
        assertFalse(text.contains(user.salt()));
        assertTrue(text.contains("student1"));
    }

    @Test
    void failedLoginsRevealNothingAboutWhetherTheUsernameExists() {
        AuthService service = new AuthService();
        service.register("student1", PASSWORD, Role.STUDENT);

        SecurityException wrongPassword = assertThrows(SecurityException.class,
                () -> service.login("student1", "wrong-password".toCharArray()));
        SecurityException unknownUser = assertThrows(SecurityException.class,
                () -> service.login("ghost", "wrong-password".toCharArray()));

        assertEquals(INVALID, wrongPassword.getMessage());
        assertEquals(wrongPassword.getMessage(), unknownUser.getMessage());
    }

    // -------------------------------------------------------- brute force

    @Test
    void locksAccountAfterRepeatedFailuresEvenForTheCorrectPassword() {
        MutableClock clock = new MutableClock();
        AuthService service = new AuthService(null, clock);
        service.register("student1", PASSWORD, Role.STUDENT);

        for (int i = 0; i < AuthService.MAX_FAILED_ATTEMPTS; i++) {
            assertEquals(INVALID, assertThrows(SecurityException.class,
                    () -> service.login("student1", "wrong-password".toCharArray())).getMessage());
        }

        SecurityException locked = assertThrows(SecurityException.class, () -> service.login("student1", PASSWORD));
        assertEquals(AuthService.LOCKED_OUT_MESSAGE, locked.getMessage());
    }

    @Test
    void lockoutEndsAfterTheLockoutPeriod() {
        MutableClock clock = new MutableClock();
        AuthService service = new AuthService(null, clock);
        service.register("student1", PASSWORD, Role.STUDENT);
        failLogins(service, "student1", AuthService.MAX_FAILED_ATTEMPTS);

        clock.advance(AuthService.LOCKOUT_DURATION.plusSeconds(1));

        assertEquals("student1", service.login("student1", PASSWORD).username());
    }

    @Test
    void successfulLoginResetsTheFailureCounter() {
        AuthService service = new AuthService(null, new MutableClock());
        service.register("student1", PASSWORD, Role.STUDENT);

        failLogins(service, "student1", AuthService.MAX_FAILED_ATTEMPTS - 1);
        service.login("student1", PASSWORD);
        failLogins(service, "student1", AuthService.MAX_FAILED_ATTEMPTS - 1);

        assertDoesNotThrow(() -> service.login("student1", PASSWORD));
    }

    @Test
    void oldFailuresDoNotAccumulateIntoALockout() {
        MutableClock clock = new MutableClock();
        AuthService service = new AuthService(null, clock);
        service.register("student1", PASSWORD, Role.STUDENT);
        failLogins(service, "student1", AuthService.MAX_FAILED_ATTEMPTS - 1);

        clock.advance(AuthService.LOCKOUT_DURATION.plusSeconds(1));
        failLogins(service, "student1", 1);

        assertDoesNotThrow(() -> service.login("student1", PASSWORD));
    }

    @Test
    void lockoutIsCaseInsensitiveAndAlsoAppliesToUnknownUsernames() {
        AuthService service = new AuthService(null, new MutableClock());
        service.register("student1", PASSWORD, Role.STUDENT);

        for (int i = 0; i < AuthService.MAX_FAILED_ATTEMPTS; i++) {
            failLogins(service, i % 2 == 0 ? "STUDENT1" : "student1", 1);
            failLogins(service, "ghost", 1);
        }

        assertEquals(AuthService.LOCKED_OUT_MESSAGE,
                assertThrows(SecurityException.class, () -> service.login("Student1", PASSWORD)).getMessage());
        assertEquals(AuthService.LOCKED_OUT_MESSAGE,
                assertThrows(SecurityException.class, () -> service.login("ghost", PASSWORD)).getMessage());
    }

    @Test
    void lockingOneAccountDoesNotAffectOthers() {
        AuthService service = new AuthService(null, new MutableClock());
        service.register("student1", PASSWORD, Role.STUDENT);
        service.register("student2", PASSWORD, Role.STUDENT);

        failLogins(service, "student1", AuthService.MAX_FAILED_ATTEMPTS);

        assertDoesNotThrow(() -> service.login("student2", PASSWORD));
    }

    @Test
    void floodOfRandomUsernamesCannotGrowTrackingWithoutBound() {
        AuthService service = new AuthService(null, new MutableClock());

        for (int i = 0; i < 12_000; i++) {
            String username = "flood" + i;
            assertThrows(SecurityException.class, () -> service.login(username, new char[0]));
        }

        assertTrue(service.trackedFailureCount() <= 10_000);
    }

    // -------------------------------------------------- hostile / oversized input

    @Test
    void oversizedAndMissingPasswordsAreRejectedWithoutExpensiveHashing() {
        AuthService service = new AuthService(null, new MutableClock());
        service.register("student1", PASSWORD, Role.STUDENT);
        char[] huge = new char[5_000_000];
        java.util.Arrays.fill(huge, 'a');

        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            assertThrows(SecurityException.class, () -> service.login("student1", huge));
            assertThrows(SecurityException.class, () -> service.login("ghost", huge));
            assertThrows(SecurityException.class, () -> service.login("student1", null));
        });
        assertThrows(IllegalArgumentException.class, () -> service.register("another", huge, Role.STUDENT));
    }

    @Test
    void hugeTextInputIsCappedQuickly() {
        String huge = "a".repeat(5_000_000);

        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            assertEquals(120, InputSanitizer.sanitize(huge).length());
            assertEquals(1000, InputSanitizer.sanitizeText(huge).length());
        });
    }

    @Test
    void truncationNeverSplitsASurrogatePair() {
        String text = "a".repeat(119) + "\uD83D\uDE00";

        String result = InputSanitizer.sanitize(text);

        assertEquals("a".repeat(119), result);
        assertFalse(Character.isHighSurrogate(result.charAt(result.length() - 1)));
    }

    @Test
    void controlAndDirectionOverrideCharactersCannotSpoofNamesOrCards() {
        AuthService service = new AuthService();
        CardBank cards = new CardBank();
        Deck deck = new Deck("Cell Biology", "Biology", 10);

        User user = service.register("bad\u0000na\u202Eme", PASSWORD, Role.STUDENT);
        Card card = cards.addCard(deck, "What\u0000 is\u202E this?", "\u0007An\nswer");

        assertEquals("badname", user.username());
        assertEquals("What is this?", card.front());
        assertEquals("Answer", card.back());
    }

    @Test
    void cardTextIsSanitizedBeforeItIsStored() {
        CardBank cards = new CardBank();
        Deck deck = new Deck("Cell Biology", "Biology", 10);

        Card card = cards.addCard(deck, "q".repeat(5000), "  padded  ");

        assertEquals(1000, card.front().length());
        assertEquals("padded", card.back());
    }

    // -------------------------------------------------- unsafe configuration

    @Test
    void refusesEmptyDatabasePasswordForNonLocalHosts() {
        for (String url : List.of(
                "jdbc:mariadb://db.example.com:3306/quizcard_app",
                "jdbc:mariadb://10.0.0.5/quizcard_app",
                "jdbc:mariadb://localhost.evil.example/quizcard_app")) {
            assertThrows(IllegalStateException.class, () -> Database.fromEnvironment(env(Map.of("DB_URL", url))), url);
        }
    }

    @Test
    void allowsRemoteDatabaseWithAPasswordAndLocalDatabaseWithoutOne() {
        assertDoesNotThrow(() -> Database.fromEnvironment(env(Map.of(
                "DB_URL", "jdbc:mariadb://db.example.com/quizcard_app", "DB_PASSWORD", "s3cret"))));
        assertDoesNotThrow(() -> Database.fromEnvironment(env(Map.of())));
        assertDoesNotThrow(() -> Database.fromEnvironment(env(Map.of("DB_URL", "jdbc:mariadb://127.0.0.1:3306/x"))));
        assertDoesNotThrow(() -> Database.fromEnvironment(env(Map.of("DB_URL", "jdbc:mariadb://[::1]:3306/x"))));
        assertDoesNotThrow(() -> Database.fromEnvironment(env(Map.of(
                "DB_URL", "jdbc:mariadb://LOCALHOST/x", "DB_PASSWORD", "  "))));
    }

    @Test
    void demoAccountsAreOnlySeededWhereNothingIsPersistedOrWhenExplicitlyEnabled() {
        AuthService inMemory = new AuthService();
        DemoAccounts.seedIfEnabled(inMemory, false, env(Map.of()));
        assertEquals(3, inMemory.userCount());

        AuthService persistent = new AuthService(TestDatabase.create());
        DemoAccounts.seedIfEnabled(persistent, true, env(Map.of()));
        DemoAccounts.seedIfEnabled(persistent, true, env(Map.of("STUDYCARD_DEMO_ACCOUNTS", "false")));
        assertEquals(0, persistent.userCount());

        DemoAccounts.seedIfEnabled(persistent, true, env(Map.of("STUDYCARD_DEMO_ACCOUNTS", "TRUE")));
        DemoAccounts.seedIfEnabled(persistent, true, env(Map.of("STUDYCARD_DEMO_ACCOUNTS", "true")));
        assertEquals(3, persistent.userCount());
    }

    private static java.util.function.UnaryOperator<String> env(Map<String, String> values) {
        return values::get;
    }

    private static void failLogins(AuthService service, String username, int times) {
        for (int i = 0; i < times; i++) {
            assertThrows(SecurityException.class, () -> service.login(username, "wrong-password".toCharArray()));
        }
    }
}

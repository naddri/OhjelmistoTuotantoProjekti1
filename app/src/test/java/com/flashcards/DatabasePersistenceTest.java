package com.flashcards;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabasePersistenceTest {
    private static final List<Deck> SEEDS = List.of(
            new Deck("Cell Biology", "Biology", 10),
            new Deck("Calculus", "Mathematics", 10));

    // ------------------------------------------------------------- Database

    @Test
    void reportsAvailabilityOfReachableAndUnreachableDatabases() {
        assertTrue(TestDatabase.create().isAvailable());
        assertFalse(new Database("jdbc:h2:tcp://127.0.0.1:1/missing", "sa", "").isAvailable());
    }

    @Test
    void fromEnvironmentBuildsADatabaseFromSettingsOrDefaults() {
        assertNotNull(Database.fromEnvironment());
    }

    // ---------------------------------------------------------- AuthService

    @Test
    void registeredUsersArePersistedAndReloadedWithTheirRole() {
        Database database = TestDatabase.create();
        new AuthService(database).register("Teacher1", "password123".toCharArray(), Role.TEACHER);

        AuthService reloaded = new AuthService(database);

        User user = reloaded.login("teacher1", "password123".toCharArray());
        assertEquals("Teacher1", user.username());
        assertEquals(Role.TEACHER, user.role());
        assertEquals(1, reloaded.userCount());
    }

    @Test
    void rejectsUsernameTakenByAnotherInstanceViaDatabaseConstraint() {
        Database database = TestDatabase.create();
        AuthService first = new AuthService(database);
        AuthService second = new AuthService(database);
        first.register("shared", "password123".toCharArray(), Role.STUDENT);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> second.register("shared", "password123".toCharArray(), Role.STUDENT));

        assertEquals("Username is already taken", error.getMessage());
        assertEquals(0, second.userCount());
    }

    @Test
    void skipsUserRowsWithMalformedHashOrUnknownRole() throws SQLException {
        Database database = TestDatabase.create();
        insertRawUser(database, "nocolon", "not-a-salted-hash", "student");
        insertRawUser(database, "badrole", "salt:hash", "superuser");
        insertRawUser(database, "good", "salt:hash", "admin");

        AuthService service = new AuthService(database);

        assertEquals(1, service.userCount());
        assertEquals(Role.ADMIN, service.findByUsername("good").orElseThrow().role());
    }

    @Test
    void failsClearlyWhenUsersCannotBeLoaded() {
        Database broken = new Database("jdbc:h2:mem:" + java.util.UUID.randomUUID() + ";MODE=MySQL", "sa", "");

        assertThrows(IllegalStateException.class, () -> new AuthService(broken));
    }

    // ------------------------------------------------------- DeckRepository

    @Test
    void seedsMissingDecksOnlyOnceAndHidesDecksWithoutCards() {
        Database database = TestDatabase.createWithOwner();

        DeckRepository repository = new DeckRepository(database, SEEDS);
        assertEquals(2, TestDatabase.count(database, "decks"));
        assertTrue(repository.all().isEmpty());

        new DeckRepository(database, SEEDS);
        assertEquals(2, TestDatabase.count(database, "decks"));
    }

    @Test
    void seedingFailsWhenNoUserCanOwnTheDecks() {
        Database database = TestDatabase.create();

        assertThrows(IllegalStateException.class, () -> new DeckRepository(database, SEEDS));
    }

    @Test
    void addedDecksAreSavedWithPlaceholderCardsAndSurviveReload() {
        Database database = TestDatabase.createWithOwner();
        DeckRepository repository = new DeckRepository(database, List.of());

        repository.addDeck("Chemistry 101", "Chemistry", 3);
        DeckRepository reloaded = new DeckRepository(database, List.of());

        assertEquals(3, TestDatabase.count(database, "cards"));
        assertEquals(List.of(new Deck("Chemistry 101", "Chemistry", 3)), reloaded.all());
    }

    @Test
    void reusesExistingCategoryForDecksOfTheSameSubject() {
        Database database = TestDatabase.createWithOwner();
        DeckRepository repository = new DeckRepository(database, List.of());

        repository.addDeck("Deck A", "Chemistry", 1);
        repository.addDeck("Deck B", "Chemistry", 1);

        assertEquals(1, TestDatabase.count(database, "categories"));
        assertEquals(2, TestDatabase.count(database, "decks"));
    }

    @Test
    void failedDeckInsertRollsBackAndLeavesRepositoryUnchanged() {
        Database database = TestDatabase.create();
        DeckRepository repository = new DeckRepository(database, List.of());

        assertThrows(IllegalStateException.class, () -> repository.addDeck("Orphan", "Chemistry", 2));

        assertEquals(0, TestDatabase.count(database, "decks"));
        assertEquals(0, TestDatabase.count(database, "cards"));
        assertTrue(repository.all().isEmpty());
    }

    @Test
    void reloadRefreshesDecksAndVersionFromTheDatabase() {
        Database database = TestDatabase.createWithOwner();
        DeckRepository repository = new DeckRepository(database, List.of());
        int versionBefore = repository.version();

        new DeckRepository(database, List.of()).addDeck("Added elsewhere", "Physics", 2);
        repository.reload();

        assertEquals(List.of("Added elsewhere"), repository.all().stream().map(Deck::name).toList());
        assertTrue(repository.version() > versionBefore);
    }

    // ------------------------------------------------------------- CardBank

    @Test
    void seedCardsAreInsertedOnceForSeedDecksAndServedFromTheDatabase() {
        Database database = TestDatabase.createWithOwner();
        new DeckRepository(database, SEEDS);

        CardBank bank = new CardBank(database);
        int seeded = TestDatabase.count(database, "cards");
        new CardBank(database);

        assertEquals(20, seeded);
        assertEquals(seeded, TestDatabase.count(database, "cards"));
        List<Card> cards = bank.cardsFor(new Deck("Cell Biology", "Biology", 10));
        assertEquals(10, cards.size());
        assertEquals("What is the powerhouse of the cell?", cards.get(0).front());
    }

    @Test
    void addedCardsArePersistedInOrder() {
        Database database = TestDatabase.createWithOwner();
        DeckRepository repository = new DeckRepository(database, SEEDS);
        CardBank bank = new CardBank(database);
        Deck deck = new Deck("Calculus", "Mathematics", 10);

        bank.addCard(deck, "What is e^0?", "1");
        List<Card> reloaded = new CardBank(database).cardsFor(deck);

        assertEquals(11, reloaded.size());
        assertEquals(new Card("What is e^0?", "1"), reloaded.get(10));
        repository.reload();
        assertEquals(11, repository.search("calculus", "All", DeckSortOption.NAME_ASC).get(0).cardCount());
    }

    @Test
    void addCardRejectsDecksMissingFromTheDatabase() {
        CardBank bank = new CardBank(TestDatabase.createWithOwner());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> bank.addCard(new Deck("Not Stored", "Nowhere", 1), "Q", "A"));

        assertEquals("Deck not found: Not Stored", error.getMessage());
    }

    @Test
    void decksUnknownToTheDatabaseFallBackToPlaceholders() {
        CardBank bank = new CardBank(TestDatabase.createWithOwner());

        List<Card> cards = bank.cardsFor(new Deck("Not Stored", "Nowhere", 2));

        assertEquals(2, cards.size());
        assertEquals("Nowhere term 1", cards.get(0).front());
    }

    @Test
    void cardsAreLoadedFromTheDatabaseForUserCreatedDecks() {
        Database database = TestDatabase.createWithOwner();
        new DeckRepository(database, List.of()).addDeck("Chemistry 101", "Chemistry", 3);

        List<Card> cards = new CardBank(database).cardsFor(new Deck("chemistry 101", "Chemistry", 3));

        assertEquals(3, cards.size());
        assertEquals("Chemistry definition 3", cards.get(2).back());
    }

    @Test
    void failsClearlyWhenCardsCannotBeSeeded() {
        Database broken = new Database("jdbc:h2:mem:" + java.util.UUID.randomUUID() + ";MODE=MySQL", "sa", "");

        assertThrows(IllegalStateException.class, () -> new CardBank(broken));
    }

    private static void insertRawUser(Database database, String username, String passwordHash, String role)
            throws SQLException {
        try (Connection conn = database.connect();
             PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO users (username, email, password_hash, first_name, last_name, role) "
                             + "VALUES (?, ?, ?, ?, ?, ?)")) {
            stmt.setString(1, username);
            stmt.setString(2, username + "@test.local");
            stmt.setString(3, passwordHash);
            stmt.setString(4, username);
            stmt.setString(5, username);
            stmt.setString(6, role);
            stmt.executeUpdate();
        }
    }
}

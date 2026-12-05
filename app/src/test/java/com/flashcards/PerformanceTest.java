package com.flashcards;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Responsiveness and stability under load. Budgets are deliberately generous (several times what a normal
 * machine needs) so they catch algorithmic regressions without being flaky on a busy CI server. Measured
 * timings are printed as "[perf]" lines in the test output. Database tests use an in-memory H2 database, so they
 * measure the application's own overhead (connections, queries issued, object mapping), not network latency.
 */
@Tag("performance")
class PerformanceTest {
    private static final int LARGE_DECK_COUNT = 10_000;

    // ------------------------------------------------------ in-memory scale

    @Test
    void searchAndSortStayResponsiveWithTenThousandDecks() {
        DeckRepository repository = new DeckRepository(manyDecks(LARGE_DECK_COUNT));

        for (DeckSortOption option : DeckSortOption.values()) {
            long millis = timed("search+sort " + option + " over " + LARGE_DECK_COUNT + " decks", () -> {
                List<Deck> results = repository.search("deck 9", "All", option);
                assertEquals(1111, results.size());
            });
            assertTrue(millis < 1_000, option + " took " + millis + " ms");
        }
    }

    @Test
    void typingInTheSearchBoxIsFastEnoughForLiveFiltering() {
        DeckRepository repository = new DeckRepository(manyDecks(LARGE_DECK_COUNT));
        String typed = "deck 1234";

        long millis = timed("20 incremental searches over " + LARGE_DECK_COUNT + " decks", () -> {
            for (int length = 1; length <= typed.length(); length++) {
                repository.search(typed.substring(0, length), "All", DeckSortOption.NAME_ASC);
            }
            for (int i = 0; i < 11; i++) {
                repository.search(typed, "Subject 3", DeckSortOption.SUBJECT_ASC);
            }
        });

        assertTrue(millis < 5_000, "took " + millis + " ms");
    }

    @Test
    void addingTenThousandDecksInMemoryIsLinearAndFast() {
        DeckRepository repository = new DeckRepository(List.of());

        long millis = timed("add " + LARGE_DECK_COUNT + " decks (in memory)", () -> {
            for (int i = 0; i < LARGE_DECK_COUNT; i++) {
                repository.addDeck("Deck " + i, "Subject " + (i % 10), 5);
            }
        });

        assertEquals(LARGE_DECK_COUNT, repository.all().size());
        assertTrue(millis < 3_000, "took " + millis + " ms");
    }

    @Test
    void dashboardReportScalesAndCachingMakesRepeatsNearlyFree() {
        DeckRepository repository = new DeckRepository(manyDecks(50_000));
        ReportService reports = new ReportService(repository, new AuthService());

        long first = timed("dashboard report over 50,000 decks", reports::generate);
        long cached = timed("100,000 cached dashboard reads", () -> {
            for (int i = 0; i < 100_000; i++) {
                reports.generate();
            }
        });

        assertTrue(first < 1_500, "first report took " + first + " ms");
        assertTrue(cached < 1_000, "cached reads took " + cached + " ms");
    }

    @Test
    void placeholderCardGenerationHandlesLargeDecks() {
        long millis = timed("generate 200,000 placeholder cards", () ->
                assertEquals(200_000, CardBank.placeholders("Subject", 200_000).size()));

        assertTrue(millis < 2_000, "took " + millis + " ms");
    }

    // ------------------------------------------------------------- hashing

    @Test
    void passwordHashingCostIsBoundedAndPredictable() {
        String salt = PasswordHasher.generateSalt();
        PasswordHasher.hash("warm-up-password".toCharArray(), salt);

        long millis = timed("5 PBKDF2 hashes (120,000 iterations)", () -> {
            for (int i = 0; i < 5; i++) {
                PasswordHasher.hash("correct horse battery".toCharArray(), salt);
            }
        });

        assertTrue(millis / 5 < 1_000, "average hash took " + millis / 5 + " ms");
    }

    // ------------------------------------------------------------ database

    @Test
    void databaseBackedOperationsScaleWithDeckAndCardCounts() {
        Database database = TestDatabase.createWithOwner();
        DeckRepository repository = new DeckRepository(database, List.of());
        CardBank cardBank = new CardBank(database);

        long addDecks = timed("persist 200 decks x 10 cards (transactional)", () -> {
            for (int i = 0; i < 200; i++) {
                repository.addDeck("Deck " + i, "Subject " + (i % 10), 10);
            }
        });
        long reload = timed("reload 200 decks with 2,000 cards", repository::reload);
        Deck target = repository.all().get(0);
        long addCards = timed("persist 300 added cards to one deck", () -> {
            for (int i = 0; i < 300; i++) {
                cardBank.addCard(target, "Question " + i, "Answer " + i);
            }
        });
        long load = timed("load 310 cards from a fresh CardBank", () ->
                assertEquals(310, new CardBank(database).cardsFor(target).size()));

        assertEquals(200, repository.all().size());
        assertEquals(2_300, TestDatabase.count(database, "cards"));
        assertTrue(addDecks < 20_000, "addDeck took " + addDecks + " ms");
        assertTrue(reload < 3_000, "reload took " + reload + " ms");
        assertTrue(addCards < 20_000, "addCard took " + addCards + " ms");
        assertTrue(load < 3_000, "load took " + load + " ms");
    }

    @Test
    void startupSeedingWithLargeExistingDataIsQuick() {
        Database database = TestDatabase.createWithOwner();
        DeckRepository existing = new DeckRepository(database, List.of());
        for (int i = 0; i < 300; i++) {
            existing.addDeck("Deck " + i, "Subject " + (i % 10), 10);
        }

        long millis = timed("startup seeding against 300 existing decks", () -> {
            DeckRepository restarted = new DeckRepository(database, List.of(
                    new Deck("Cell Biology", "Biology", 10), new Deck("Calculus", "Mathematics", 10)));
            new CardBank(database);
            restarted.reload();
            assertEquals(302, restarted.all().size());
        });

        assertTrue(millis < 5_000, "took " + millis + " ms");
    }

    // --------------------------------------------------------- concurrency

    @Test
    void concurrentLoginsAllSucceedAndStayCorrect() throws Exception {
        AuthService service = new AuthService();
        for (int i = 0; i < 8; i++) {
            service.register("user" + i, "password123".toCharArray(), Role.STUDENT);
        }

        long millis = timed("8 threads x 3 concurrent logins", () ->
                runConcurrently(8, worker -> {
                    for (int i = 0; i < 3; i++) {
                        assertEquals("user" + worker, service.login("user" + worker, "password123".toCharArray()).username());
                    }
                    return null;
                }));

        assertTrue(millis < 30_000, "took " + millis + " ms");
    }

    @Test
    void concurrentFailedLoginsLockTheAccountWithoutCorruptingState() throws Exception {
        AuthService service = new AuthService();
        service.register("target", "password123".toCharArray(), Role.STUDENT);

        timed("16 threads x 10 failed logins against one account", () ->
                runConcurrently(16, worker -> {
                    for (int i = 0; i < 10; i++) {
                        try {
                            service.login("target", "wrong-password".toCharArray());
                        } catch (SecurityException expected) {
                            // wrong password or locked out: both are correct outcomes
                        }
                    }
                    return null;
                }));

        SecurityException locked = org.junit.jupiter.api.Assertions.assertThrows(SecurityException.class,
                () -> service.login("target", "password123".toCharArray()));
        assertEquals(AuthService.LOCKED_OUT_MESSAGE, locked.getMessage());
        assertEquals(1, service.trackedFailureCount());
    }

    @Test
    void concurrentReadersOfSearchAndReportsSeeConsistentResults() throws Exception {
        DeckRepository repository = new DeckRepository(manyDecks(5_000));
        ReportService reports = new ReportService(repository, new AuthService());

        long millis = timed("16 threads x 200 searches and reports", () ->
                runConcurrently(16, worker -> {
                    for (int i = 0; i < 200; i++) {
                        assertEquals(5_000, repository.search("", "All", DeckSortOption.CARD_COUNT_DESC).size());
                        assertEquals(5_000, reports.generate().totalDecks());
                        assertEquals(500, repository.search("", "Subject " + (i % 10), DeckSortOption.NAME_ASC).size());
                    }
                    return null;
                }));

        assertTrue(millis < 30_000, "took " + millis + " ms");
    }

    // -------------------------------------------------------------- helpers

    private static List<Deck> manyDecks(int count) {
        List<Deck> decks = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            decks.add(new Deck("Deck " + i, "Subject " + (i % 10), 1 + i % 25));
        }
        return decks;
    }

    private static long timed(String label, Runnable work) {
        long start = System.nanoTime();
        work.run();
        long millis = (System.nanoTime() - start) / 1_000_000;
        System.out.printf("[perf] %-58s %6d ms%n", label, millis);
        return millis;
    }

    private static void runConcurrently(int threads, WorkerTask task) {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (int worker = 0; worker < threads; worker++) {
                int id = worker;
                futures.add(pool.submit(() -> task.run(id)));
            }
            for (Future<Void> future : futures) {
                future.get(60, TimeUnit.SECONDS);
            }
        } catch (Exception e) {
            throw new AssertionError("Concurrent run failed", e);
        } finally {
            pool.shutdownNow();
        }
    }

    @FunctionalInterface
    private interface WorkerTask {
        Void run(int worker) throws Exception;
    }
}

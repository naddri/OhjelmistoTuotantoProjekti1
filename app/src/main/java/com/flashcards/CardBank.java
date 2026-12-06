package com.flashcards;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Supplies the question/answer cards studied for each deck. Seeded decks ship with real content
 * (seed-cards.txt); decks created later get placeholder cards generated on first study session so
 * "start studying" always has something to show. With a database the cards live in the cards table,
 * otherwise in memory only.
 */
public final class CardBank {
    private static final String SEED_RESOURCE = "seed-cards.txt";

    private final Map<String, List<Card>> cardsByDeckName = new ConcurrentHashMap<>();

    private final Database database;

    public CardBank() {
        this(null);
    }

    /** With a database, built-in cards are inserted for seed decks that have none, then served from the cards table. */
    public CardBank(Database database) {
        this.database = database;
        Map<String, List<Card>> seeds = loadSeedCards();
        if (database == null) {
            cardsByDeckName.putAll(seeds);
        } else {
            persistSeedCards(seeds);
        }
    }

    /** Reads the built-in cards from seed-cards.txt, keyed by lower-cased deck name. */
    private static Map<String, List<Card>> loadSeedCards() {
        Map<String, List<Card>> seeds = new LinkedHashMap<>();
        try (InputStream in = CardBank.class.getResourceAsStream(SEED_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing resource " + SEED_RESOURCE);
            }
            List<Card> current = null;
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                String text = line.strip();
                if (text.isEmpty() || text.startsWith("#")) {
                    continue;
                }
                if (text.startsWith("[") && text.endsWith("]")) {
                    current = new ArrayList<>();
                    seeds.put(text.substring(1, text.length() - 1).toLowerCase(), current);
                    continue;
                }
                int separator = text.indexOf(" | ");
                if (current == null || separator < 0) {
                    throw new IllegalStateException("Invalid line in " + SEED_RESOURCE + ": " + text);
                }
                current.add(new Card(text.substring(0, separator), text.substring(separator + 3)));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read " + SEED_RESOURCE, e);
        }
        return seeds;
    }

    private void persistSeedCards(Map<String, List<Card>> seeds) {
        try (Connection conn = database.connect()) {
            for (var entry : seeds.entrySet()) {
                long deckId = DeckRepository.findDeckId(conn, entry.getKey());
                if (deckId >= 0 && loadCards(conn, deckId).isEmpty()) {
                    for (Card card : entry.getValue()) {
                        insertCard(conn, deckId, card);
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to seed cards", e);
        }
    }

    private static List<Card> loadCards(Connection conn, long deckId) throws SQLException {
        List<Card> cards = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT question, answer FROM cards WHERE deck_id = ? ORDER BY position, id")) {
            stmt.setLong(1, deckId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    cards.add(new Card(rs.getString(1), rs.getString(2)));
                }
            }
        }
        return cards;
    }

    private static void insertCard(Connection conn, long deckId, Card card) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO cards (deck_id, question, answer, position) "
                        + "SELECT ?, ?, ?, COALESCE(MAX(position) + 1, 0) FROM cards WHERE deck_id = ?")) {
            stmt.setLong(1, deckId);
            stmt.setString(2, card.front());
            stmt.setString(3, card.back());
            stmt.setLong(4, deckId);
            stmt.executeUpdate();
        }
    }

    /** Returns the deck's cards, generating placeholder content on first request if none exists yet. */
    public List<Card> cardsFor(Deck deck) {
        String key = deck.name().toLowerCase();
        return cardsByDeckName.computeIfAbsent(key, name -> {
            List<Card> stored = database == null ? List.of() : loadStored(deck);
            return stored.isEmpty() ? new ArrayList<>(placeholders(deck.subject(), deck.cardCount())) : stored;
        });
    }

    private List<Card> loadStored(Deck deck) {
        try (Connection conn = database.connect()) {
            long deckId = DeckRepository.findDeckId(conn, deck.name());
            return deckId < 0 ? new ArrayList<>() : loadCards(conn, deckId);
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load cards", e);
        }
    }

    /** Appends a real card to the deck, creating its card list if none exists yet. */
    public Card addCard(Deck deck, String front, String back) {
        Card card = new Card(InputSanitizer.sanitizeText(front), InputSanitizer.sanitizeText(back));
        List<Card> cards = cardsFor(deck);
        if (database != null) {
            try (Connection conn = database.connect()) {
                long deckId = DeckRepository.findDeckId(conn, deck.name());
                if (deckId < 0) {
                    throw new IllegalArgumentException("Deck not found: " + deck.name());
                }
                insertCard(conn, deckId, card);
            } catch (SQLException e) {
                throw new IllegalStateException("Unable to save card", e);
            }
        }
        cards.add(card);
        return card;
    }

    static List<Card> placeholders(String subject, int count) {
        List<Card> placeholders = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            placeholders.add(new Card(subject + " term " + i, subject + " definition " + i));
        }
        return placeholders;
    }
}

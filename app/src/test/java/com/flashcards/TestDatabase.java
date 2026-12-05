package com.flashcards;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/** Creates an isolated in-memory H2 database (MySQL mode) with the subset of the quizcard_app schema the app uses. */
public final class TestDatabase {
    private TestDatabase() {
    }

    static Database create() {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        Database database = new Database(url, "sa", "");
        try (Connection conn = database.connect(); Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE ALIAS FIELD FOR \"com.flashcards.TestDatabase.field\"");
            stmt.execute("CREATE TABLE users (id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                    + "username VARCHAR(50) NOT NULL UNIQUE, email VARCHAR(255) NOT NULL, "
                    + "password_hash VARCHAR(255) NOT NULL, first_name VARCHAR(100) NOT NULL, "
                    + "last_name VARCHAR(100) NOT NULL, role VARCHAR(20) NOT NULL DEFAULT 'student')");
            stmt.execute("CREATE TABLE categories (id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                    + "name VARCHAR(100) NOT NULL UNIQUE)");
            stmt.execute("CREATE TABLE decks (id BIGINT AUTO_INCREMENT PRIMARY KEY, owner_id BIGINT NOT NULL, "
                    + "category_id BIGINT, title VARCHAR(200) NOT NULL)");
            stmt.execute("CREATE TABLE cards (id BIGINT AUTO_INCREMENT PRIMARY KEY, deck_id BIGINT NOT NULL, "
                    + "question VARCHAR(2000) NOT NULL, answer VARCHAR(2000) NOT NULL, "
                    + "position INT NOT NULL DEFAULT 0)");
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return database;
    }

    /** Database with one registered admin, which decks need as their owner. */
    static Database createWithOwner() {
        Database database = create();
        new AuthService(database).register("owner", "password123".toCharArray(), Role.ADMIN);
        return database;
    }

    /** MySQL's FIELD(value, a, b, c): 1-based index of value among the candidates, 0 when absent. */
    public static int field(String value, String... candidates) {
        for (int i = 0; i < candidates.length; i++) {
            if (candidates[i].equals(value)) {
                return i + 1;
            }
        }
        return 0;
    }

    static int count(Database database, String table) {
        try (Connection conn = database.connect();
             Statement stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}

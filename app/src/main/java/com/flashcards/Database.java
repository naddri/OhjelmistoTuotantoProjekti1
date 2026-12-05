package com.flashcards;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * JDBC connection settings for the quizcard_app MariaDB/MySQL database.
 * Configured through DB_URL, DB_USER and DB_PASSWORD environment variables.
 */
public final class Database {
    private static final Logger LOGGER = Logger.getLogger(Database.class.getName());
    private static final Pattern LOCAL_URL = Pattern.compile(
            "^jdbc:[a-z0-9]+://(localhost|127\\.0\\.0\\.1|\\[::1\\])([:/?]|$)", Pattern.CASE_INSENSITIVE);
    private static final String DEFAULT_URL =
            "jdbc:mariadb://localhost:3306/quizcard_app?useUnicode=true&characterEncoding=utf8";

    private final String url;
    private final String user;
    private final String password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static Database fromEnvironment() {
        return fromEnvironment(System::getenv);
    }

    /** Fails closed: an empty password is only tolerated for a database on the local machine. */
    static Database fromEnvironment(UnaryOperator<String> env) {
        String url = env(env, "DB_URL", DEFAULT_URL);
        String user = env(env, "DB_USER", "root");
        String password = env(env, "DB_PASSWORD", "");
        if (password.isEmpty()) {
            if (!LOCAL_URL.matcher(url).find()) {
                throw new IllegalStateException(
                        "Refusing to connect to a non-local database with an empty password; set DB_PASSWORD");
            }
            LOGGER.warning("Using an empty database password; set DB_USER and DB_PASSWORD outside local development");
        }
        return new Database(url, user, password);
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public boolean isAvailable() {
        try (Connection ignored = connect()) {
            return true;
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Database unavailable: {0}", e.getMessage());
            return false;
        }
    }

    private static String env(UnaryOperator<String> env, String name, String fallback) {
        String value = env.apply(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}

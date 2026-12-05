package com.flashcards;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Authentication and authorization module, optionally persisted in the users table.
 * Validates and sanitizes credentials and never stores plaintext passwords. Repeated failed logins
 * for a username temporarily lock further attempts, which limits online password guessing.
 */
public final class AuthService {
    public static final String LOCKED_OUT_MESSAGE = "Too many failed login attempts. Try again later.";
    static final int MAX_FAILED_ATTEMPTS = 5;
    static final Duration LOCKOUT_DURATION = Duration.ofMinutes(5);
    private static final int MAX_TRACKED_USERNAMES = 10_000;
    private static final String DUMMY_SALT = PasswordHasher.generateSalt();

    private final Map<String, User> usersByUsername = new LinkedHashMap<>();
    private final ConcurrentMap<String, FailedLogins> failedLogins = new ConcurrentHashMap<>();
    private final Database database;
    private final Clock clock;

    public AuthService() {
        this(null);
    }

    public AuthService(Database database) {
        this(database, Clock.systemUTC());
    }

    AuthService(Database database, Clock clock) {
        this.database = database;
        this.clock = clock;
        if (database != null) {
            loadUsers();
        }
    }

    /** Rows are stored as password_hash = "salt:hash"; rows in any other format or with an unknown role are skipped. */
    private void loadUsers() {
        String sql = "SELECT username, password_hash, role FROM users ORDER BY id";
        try (Connection conn = database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String[] parts = rs.getString("password_hash").split(":", 2);
                Optional<Role> role = parseRole(rs.getString("role"));
                if (parts.length != 2 || role.isEmpty()) {
                    continue;
                }
                String username = rs.getString("username");
                usersByUsername.put(username.toLowerCase(), new User(username, parts[1], parts[0], role.get()));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load users", e);
        }
    }

    private static Optional<Role> parseRole(String value) {
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(Role.valueOf(value.toUpperCase()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private void insertUser(User user) {
        String sql = "INSERT INTO users (username, email, password_hash, first_name, last_name, role) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, user.username());
            stmt.setString(2, user.username().toLowerCase() + "@studycard.local");
            stmt.setString(3, user.salt() + ":" + user.passwordHash());
            stmt.setString(4, user.username());
            stmt.setString(5, user.username());
            stmt.setString(6, user.role().name().toLowerCase());
            stmt.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException("Username is already taken", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to save user", e);
        }
    }

    public User register(String username, char[] password, Role role) {
        String cleanUsername = InputSanitizer.sanitize(username);
        if (!InputSanitizer.isValidUsername(cleanUsername)) {
            throw new IllegalArgumentException(
                    "Username must be 3-32 characters (letters, digits, '.', '_' or '-')");
        }
        if (!InputSanitizer.isValidPassword(password)) {
            throw new IllegalArgumentException("Password must be 8-128 characters");
        }
        if (usersByUsername.containsKey(cleanUsername.toLowerCase())) {
            throw new IllegalStateException("Username is already taken");
        }
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash(password, salt);
        User user = new User(cleanUsername, hash, salt, role);
        if (database != null) {
            insertUser(user);
        }
        usersByUsername.put(cleanUsername.toLowerCase(), user);
        return user;
    }

    public User login(String username, char[] password) {
        String key = InputSanitizer.sanitize(username).toLowerCase();
        if (isLockedOut(key)) {
            throw new SecurityException(LOCKED_OUT_MESSAGE);
        }
        User user = usersByUsername.get(key);
        boolean usablePassword = password != null
                && password.length > 0
                && password.length <= InputSanitizer.MAX_PASSWORD_LENGTH;
        boolean authenticated = false;
        if (usablePassword) {
            if (user == null) {
                // Spend the same hashing time as a real check so response time doesn't reveal which usernames exist.
                PasswordHasher.hash(password, DUMMY_SALT);
            } else {
                authenticated = PasswordHasher.matches(password, user.salt(), user.passwordHash());
            }
        }
        if (!authenticated) {
            recordFailure(key);
            throw new SecurityException("Invalid username or password");
        }
        failedLogins.remove(key);
        return user;
    }

    private boolean isLockedOut(String key) {
        FailedLogins state = failedLogins.get(key);
        return state != null
                && state.count() >= MAX_FAILED_ATTEMPTS
                && clock.instant().isBefore(state.lastFailure().plus(LOCKOUT_DURATION));
    }

    private void recordFailure(String key) {
        Instant now = clock.instant();
        if (failedLogins.size() >= MAX_TRACKED_USERNAMES && !failedLogins.containsKey(key)) {
            failedLogins.values().removeIf(state -> !now.isBefore(state.lastFailure().plus(LOCKOUT_DURATION)));
            if (failedLogins.size() >= MAX_TRACKED_USERNAMES) {
                return;
            }
        }
        failedLogins.merge(key, new FailedLogins(1, now), (previous, ignored) -> {
            boolean expired = !now.isBefore(previous.lastFailure().plus(LOCKOUT_DURATION));
            return new FailedLogins(expired ? 1 : previous.count() + 1, now);
        });
    }

    /** Number of usernames currently tracked for failed logins; bounded so a flood of random names can't exhaust memory. */
    int trackedFailureCount() {
        return failedLogins.size();
    }

    private record FailedLogins(int count, Instant lastFailure) {
    }

    public Optional<User> findByUsername(String username) {
        return Optional.ofNullable(usersByUsername.get(InputSanitizer.sanitize(username).toLowerCase()));
    }

    public boolean isAuthorized(User user, Role required) {
        if (user == null) {
            return false;
        }
        return switch (required) {
            case STUDENT -> true;
            case TEACHER -> user.role() == Role.TEACHER || user.role() == Role.ADMIN;
            case ADMIN -> user.role() == Role.ADMIN;
        };
    }

    public int userCount() {
        return usersByUsername.size();
    }
}

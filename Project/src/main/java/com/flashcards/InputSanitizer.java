package com.flashcards;

import java.util.regex.Pattern;

/**
 * Validates and sanitizes untrusted, user-supplied text before it is stored or
 * displayed (OWASP A03). SQL injection is prevented by parameterized queries and the UI renders
 * text as plain JavaFX labels, so markup characters such as {@code <} and {@code >} are legitimate
 * content and are kept; control and bidirectional-override characters are removed because they can
 * corrupt or visually spoof what is displayed.
 */
public final class InputSanitizer {
    public static final int MAX_PASSWORD_LENGTH = 128;
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_LENGTH = 120;
    private static final int MAX_TEXT_LENGTH = 1000;
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{3,32}$");
    private static final Pattern UNSAFE_CHARS = Pattern.compile("[\\p{Cntrl}\\u202A-\\u202E\\u2066-\\u2069]");

    private InputSanitizer() {
    }

    /** For short single-line values such as names and subjects: strips unsafe characters, trims, caps at 120. */
    public static String sanitize(String raw) {
        return clean(raw, MAX_LENGTH);
    }

    /** For card questions and answers, which may be longer: same cleaning, capped at 1000 characters. */
    public static String sanitizeText(String raw) {
        return clean(raw, MAX_TEXT_LENGTH);
    }

    private static String clean(String raw, int maxLength) {
        if (raw == null) {
            return "";
        }
        String trimmed = UNSAFE_CHARS.matcher(raw).replaceAll("").strip();
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }
        int end = maxLength;
        if (Character.isHighSurrogate(trimmed.charAt(end - 1))) {
            end--;
        }
        return trimmed.substring(0, end);
    }

    public static boolean isValidUsername(String username) {
        return username != null && USERNAME_PATTERN.matcher(username).matches();
    }

    /** Bounded above as well, because hashing very long passwords is an easy way to burn CPU. */
    public static boolean isValidPassword(char[] password) {
        return password != null
                && password.length >= MIN_PASSWORD_LENGTH
                && password.length <= MAX_PASSWORD_LENGTH;
    }
}

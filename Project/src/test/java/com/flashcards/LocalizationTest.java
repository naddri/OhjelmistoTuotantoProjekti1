package com.flashcards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class LocalizationTest {
    @Test
    void loadsTranslationsAndAppliesRightToLeftOrientationForArabic() {
        Localization localization = new Localization();

        localization.setLanguage("ja");
        assertEquals("言語", localization.text("language.label"));
        assertFalse(localization.isRightToLeft());

        localization.setLanguage("ar");
        assertEquals("اللغة", localization.text("language.label"));
        assertTrue(localization.isRightToLeft());
    }

    @Test
    void formatsNumbersAndDatesUsingSelectedLocale() {
        Localization localization = new Localization();
        String englishNumber = localization.number(12345);
        String englishDate = localization.dateTime(Instant.parse("2024-01-02T03:04:05Z"));
        assertEquals("12,345", englishNumber);

        localization.setLanguage("ja");
        assertNotEquals(englishDate, localization.dateTime(Instant.parse("2024-01-02T03:04:05Z")));
    }

    @Test
    void formatsMessageArgumentsAndDecimals() {
        Localization localization = new Localization();

        assertEquals("Biology · 10 cards", localization.text("decks.cardSummary", "Biology", 10, "cards"));
        assertEquals("2.5", localization.decimal(2.5));
    }

    @Test
    void everyLanguageDefinesAllEnglishKeys() {
        java.util.Set<String> englishKeys = java.util.ResourceBundle
                .getBundle("com.flashcards.messages", java.util.Locale.ENGLISH).keySet();

        for (String language : java.util.List.of("ja", "ru", "ar")) {
            java.util.ResourceBundle bundle = java.util.ResourceBundle
                    .getBundle("com.flashcards.messages", java.util.Locale.forLanguageTag(language));
            assertTrue(bundle.keySet().containsAll(englishKeys), "Missing keys in " + language);
        }
    }

    @Test
    void rejectsUnsupportedLanguages() {
        Localization localization = new Localization();

        assertThrows(IllegalArgumentException.class, () -> localization.setLanguage("fr"));
        assertEquals("en", localization.locale().getLanguage());
    }
}

package com.flashcards;

import javafx.event.ActionEvent;
import javafx.geometry.NodeOrientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Drives the real JavaFX screens headlessly (Monocle) against the in-memory fallback storage. */
@ExtendWith(ApplicationExtension.class)
class FlashcardAppTest {
    private Stage stage;

    @Start
    void start(Stage primaryStage) {
        stage = primaryStage;
        new FlashcardApp().start(primaryStage);
    }

    // ---------------------------------------------------------------- login

    @Test
    void showsLoginScreenWithEnglishTextByDefault(FxRobot robot) {
        assertTrue(hasLabel("Welcome back"));
        assertTrue(hasLabel("Sign in to continue studying"));
        assertEquals("Studycard", stage.getTitle());
        assertNotNull(textField("Username"));
        assertNotNull(textField("Password"));
    }

    @Test
    void rejectsWrongPasswordWithLocalizedError(FxRobot robot) {
        login(robot, "student", "wrong-password");

        assertTrue(hasVisibleLabel("Invalid username or password"));
        assertTrue(hasLabel("Welcome back"));
    }

    @Test
    void locksSignInAfterRepeatedFailedAttempts(FxRobot robot) {
        for (int i = 0; i < AuthService.MAX_FAILED_ATTEMPTS; i++) {
            login(robot, "student", "wrong-password");
        }

        login(robot, "student", "student123");

        assertTrue(hasVisibleLabel("Too many failed login attempts. Try again in a few minutes."));
        assertTrue(hasLabel("Welcome back"));
    }

    @Test
    void signsInDemoStudentAndShowsDecksWithoutManagementTools(FxRobot robot) {
        login(robot, "student", "student123");

        assertTrue(hasLabel("Hi, student (Student)"));
        assertTrue(hasLabel("Ready to study?"));
        assertTrue(hasLabel("36 cards across 4 decks"));
        assertTrue(hasLabel("Cell Biology"));
        assertNull(textField("Deck name"));
        assertNull(button("Dashboard"));
    }

    @Test
    void logoutReturnsToLoginScreen(FxRobot robot) {
        login(robot, "student", "student123");

        press(robot, button("Log out"));

        assertTrue(hasLabel("Welcome back"));
    }

    // ------------------------------------------------------------- register

    @Test
    void registersNewStudentAndSignsThemIn(FxRobot robot) {
        press(robot, hyperlink("New here? Create an account"));
        assertTrue(hasLabel("Create an account"));
        assertTrue(hasLabel("Choose a username and password"));

        login(robot, "newlearner", "password123", "Create account");

        assertTrue(hasLabel("Hi, newlearner (Student)"));
    }

    @Test
    void registrationShowsValidationAndDuplicateErrors(FxRobot robot) {
        press(robot, hyperlink("New here? Create an account"));

        login(robot, "ab", "password123", "Create account");
        assertTrue(hasVisibleLabel("Username must be 3-32 characters (letters, digits, '.', '_' or '-')"));

        login(robot, "validname", "short", "Create account");
        assertTrue(hasVisibleLabel("Password must be 8-128 characters"));

        login(robot, "student", "password123", "Create account");
        assertTrue(hasVisibleLabel("Username is already taken"));
    }

    @Test
    void togglingBackToSignInHidesPreviousError(FxRobot robot) {
        press(robot, hyperlink("New here? Create an account"));
        login(robot, "ab", "password123", "Create account");
        assertTrue(hasVisibleLabel("Username must be 3-32 characters (letters, digits, '.', '_' or '-')"));

        press(robot, hyperlink("Already have an account? Sign in"));

        assertTrue(hasLabel("Welcome back"));
        assertFalse(hasVisibleLabel("Username must be 3-32 characters (letters, digits, '.', '_' or '-')"));
    }

    // ------------------------------------------------------------ deck list

    @Test
    void searchFiltersDecksAndShowsEmptyState(FxRobot robot) {
        login(robot, "student", "student123");

        setText(robot, textField("Search decks or subjects"), "calc");
        assertTrue(hasLabel("Calculus"));
        assertFalse(hasLabel("Cell Biology"));

        setText(robot, textField("Search decks or subjects"), "zzz");
        assertTrue(hasLabel("No decks match your search."));
    }

    @Test
    void subjectFilterAndSortOptionsReorderTheList(FxRobot robot) {
        login(robot, "student", "student123");

        selectValue(robot, comboWithItem("Name (A-Z)"), "Subject (A-Z)");
        assertEquals(List.of("Cell Biology", "Literary Devices", "20th Century History", "Calculus"), deckOrder());

        selectValue(robot, comboWithItem("Name (A-Z)"), "Most cards first");
        assertEquals(List.of("Cell Biology", "Calculus", "20th Century History", "Literary Devices"), deckOrder());

        selectValue(robot, comboWithItem("Most cards first"), "Name (A-Z)");
        assertEquals(List.of("20th Century History", "Calculus", "Cell Biology", "Literary Devices"), deckOrder());

        selectValue(robot, comboWithItem("All"), "History");
        assertEquals(List.of("20th Century History"), deckOrder());

        selectValue(robot, comboWithItem("All"), "All");
        assertEquals(4, deckOrder().size());
    }

    // ---------------------------------------------------------- deck editing

    @Test
    void teacherAddsDeckAndSeesItListed(FxRobot robot) {
        login(robot, "teacher", "teacher123");

        fillDeckForm(robot, "Physics", "Science", "5");
        press(robot, button("Add deck"));

        assertTrue(hasLabel("Physics"));
        assertTrue(hasLabel("41 cards across 5 decks"));
        assertNotNull(comboWithItem("Science"));
        assertEquals("", textField("Deck name").getText());
    }

    @Test
    void deckFormShowsLocalizedValidationErrors(FxRobot robot) {
        login(robot, "teacher", "teacher123");

        fillDeckForm(robot, "Physics", "Science", "abc");
        press(robot, button("Add deck"));
        assertTrue(hasVisibleLabel("Card count must be a whole number"));

        fillDeckForm(robot, "Physics", "Science", "0");
        press(robot, button("Add deck"));
        assertTrue(hasVisibleLabel("A deck needs at least one card"));

        fillDeckForm(robot, "  ", "Science", "3");
        press(robot, button("Add deck"));
        assertTrue(hasVisibleLabel("Deck name cannot be blank"));

        fillDeckForm(robot, "Physics", "  ", "3");
        press(robot, button("Add deck"));
        assertTrue(hasVisibleLabel("Deck subject cannot be blank"));
    }

    // ---------------------------------------------------------------- study

    @Test
    void studentStudiesCardsFlipsAndNavigates(FxRobot robot) {
        login(robot, "student", "student123");
        openDeck(robot, "Cell Biology");

        assertTrue(hasLabel("Card 1 of 10"));
        assertTrue(hasLabel("What is the powerhouse of the cell?"));
        assertTrue(button("‹ Previous").isDisabled());
        assertNull(textField("QUESTION"));

        press(robot, button("Flip card"));
        assertTrue(hasLabel("The mitochondrion"));
        assertTrue(hasLabel("ANSWER"));

        press(robot, button("Next ›"));
        assertTrue(hasLabel("Card 2 of 10"));
        assertTrue(hasLabel("QUESTION"));
        assertFalse(button("‹ Previous").isDisabled());

        press(robot, button("‹ Previous"));
        assertTrue(hasLabel("Card 1 of 10"));
    }

    @Test
    void clickingTheCardFlipsIt(FxRobot robot) {
        login(robot, "student", "student123");
        openDeck(robot, "Calculus");

        robot.clickOn(label("What is the derivative of x^2?"));

        assertTrue(hasLabel("2x"));
    }

    @Test
    void studyProgressIsKeptWhenReopeningTheSameDeck(FxRobot robot) {
        login(robot, "student", "student123");
        openDeck(robot, "Cell Biology");
        press(robot, button("Next ›"));
        press(robot, button("Next ›"));

        press(robot, button("‹ Back to decks"));
        openDeck(robot, "Cell Biology");

        assertTrue(hasLabel("Card 3 of 10"));

        press(robot, button("‹ Back to decks"));
        openDeck(robot, "Calculus");
        assertTrue(hasLabel("Card 1 of 10"));
    }

    @Test
    void lastCardDisablesNext(FxRobot robot) {
        login(robot, "student", "student123");
        openDeck(robot, "20th Century History");

        for (int i = 0; i < 7; i++) {
            press(robot, button("Next ›"));
        }

        assertTrue(hasLabel("Card 8 of 8"));
        assertTrue(button("Next ›").isDisabled());
    }

    @Test
    void teacherCanAddSeveralCardsInARowWithoutErrors(FxRobot robot) {
        login(robot, "teacher", "teacher123");
        openDeck(robot, "Calculus");

        addCard(robot, "What is e^0?", "1");
        addCard(robot, "What is ln(1)?", "0");

        assertTrue(hasLabel("Card 12 of 12"));
        assertTrue(hasLabel("What is ln(1)?"));
        assertFalse(hasVisibleLabel("Deck not found: Calculus"));

        press(robot, button("‹ Back to decks"));
        assertTrue(hasLabel("Mathematics · 12 cards"));
    }

    @Test
    void cardFormShowsErrorsForBlankText(FxRobot robot) {
        login(robot, "teacher", "teacher123");
        openDeck(robot, "Calculus");

        addCard(robot, " ", "answer");
        assertTrue(hasVisibleLabel("Card front cannot be blank"));

        addCard(robot, "question", " ");
        assertTrue(hasVisibleLabel("Card back cannot be blank"));
        assertTrue(hasLabel("Card 1 of 10"));
    }

    @Test
    void newDeckGetsPlaceholderCardsToStudy(FxRobot robot) {
        login(robot, "teacher", "teacher123");
        fillDeckForm(robot, "Physics", "Science", "2");
        press(robot, button("Add deck"));

        openDeck(robot, "Physics");

        assertTrue(hasLabel("Card 1 of 2"));
        assertTrue(hasLabel("Science term 1"));
    }

    // ------------------------------------------------------------ dashboard

    @Test
    void adminSeesDashboardAndCanNavigateBack(FxRobot robot) {
        login(robot, "admin", "admin1234");

        press(robot, button("Dashboard"));

        assertTrue(hasLabel("Analytics dashboard"));
        assertTrue(hasLabel("Total decks"));
        assertTrue(hasLabel("Total cards"));
        assertTrue(hasLabel("Avg cards/deck"));
        assertTrue(hasLabel("Registered users"));
        assertTrue(hasLabel("Decks per subject"));
        assertTrue(hasLabel("Mathematics"));
        assertTrue(hasLabel("4"));
        assertTrue(hasLabel("36"));
        assertTrue(hasLabel("9.0"));
        assertTrue(hasLabel("3"));

        press(robot, button("Back"));
        assertTrue(hasLabel("Ready to study?"));

        press(robot, button("Dashboard"));
        press(robot, button("Log out"));
        assertTrue(hasLabel("Welcome back"));
    }

    // ------------------------------------------------------------- language

    @Test
    void switchingLanguageKeepsEnteredCredentialsOnLogin(FxRobot robot) {
        setText(robot, textField("Username"), "student");
        setText(robot, passwordField("Password"), "student123");

        selectValue(robot, comboWithItem("English"), "Русский");

        assertFalse(hasLabel("Welcome back"));
        assertEquals("student", firstTextField().getText());
        assertEquals("student123", firstPasswordField().getText());
    }

    @Test
    void arabicSwitchesToRightToLeftLayoutAndEnglishRestoresIt(FxRobot robot) {
        selectValue(robot, comboWithItem("English"), "العربية");
        assertEquals(NodeOrientation.RIGHT_TO_LEFT, stage.getScene().getRoot().getNodeOrientation());

        selectValue(robot, comboWithItem("English"), "English");
        assertEquals(NodeOrientation.LEFT_TO_RIGHT, stage.getScene().getRoot().getNodeOrientation());
        assertTrue(hasLabel("Welcome back"));
    }

    @Test
    void languageCanBeSwitchedOnEveryScreen(FxRobot robot) {
        login(robot, "admin", "admin1234");

        selectValue(robot, comboWithItem("English"), "日本語");
        assertFalse(hasLabel("Ready to study?"));
        assertEquals("日本語", comboWithItem("日本語").getValue());

        selectValue(robot, comboWithItem("日本語"), "English");
        openDeck(robot, "Cell Biology");
        selectValue(robot, comboWithItem("English"), "Русский");
        assertFalse(hasLabel("Card 1 of 10"));

        selectValue(robot, comboWithItem("Русский"), "English");
        press(robot, button("‹ Back to decks"));
        press(robot, button("Dashboard"));
        selectValue(robot, comboWithItem("English"), "العربية");
        assertFalse(hasLabel("Analytics dashboard"));
        assertEquals(NodeOrientation.RIGHT_TO_LEFT, stage.getScene().getRoot().getNodeOrientation());
    }

    @Test
    void errorsAreShownInTheSelectedLanguage(FxRobot robot) {
        selectValue(robot, comboWithItem("English"), "Русский");
        Localization russian = new Localization();
        russian.setLanguage("ru");

        login(robot, "student", "wrong-password", firstButtonText());

        assertTrue(hasVisibleLabel(russian.text("error.invalidCredentials")));
        assertFalse(hasVisibleLabel("Invalid username or password"));
    }

    // -------------------------------------------------------------- helpers

    private void login(FxRobot robot, String username, String password) {
        login(robot, username, password, "Sign in");
    }

    private void login(FxRobot robot, String username, String password, String primaryButtonText) {
        setText(robot, firstTextField(), username);
        setText(robot, firstPasswordField(), password);
        press(robot, button(primaryButtonText));
    }

    private void fillDeckForm(FxRobot robot, String name, String subject, String cardCount) {
        setText(robot, textField("Deck name"), name);
        setText(robot, textField("Subject"), subject);
        setText(robot, textField("Card count"), cardCount);
    }

    private void addCard(FxRobot robot, String question, String answer) {
        setText(robot, textField("QUESTION"), question);
        setText(robot, textField("ANSWER"), answer);
        press(robot, button("Add card"));
    }

    private void openDeck(FxRobot robot, String deckName) {
        Node node = label(deckName);
        while (node != null && !(node instanceof Button)) {
            node = node.getParent();
        }
        press(robot, (Button) node);
    }

    private void press(FxRobot robot, ButtonBase button) {
        assertNotNull(button, "button not found");
        robot.interact(button::fire);
    }

    private void setText(FxRobot robot, TextField field, String value) {
        assertNotNull(field, "text field not found");
        robot.interact(() -> field.setText(value));
    }

    private void selectValue(FxRobot robot, ComboBox<String> combo, String value) {
        robot.interact(() -> {
            combo.setValue(value);
            // Fire explicitly so the result doesn't depend on when ComboBox raises its own action event.
            if (combo.getOnAction() != null) {
                combo.getOnAction().handle(new ActionEvent());
            }
        });
    }

    private List<Node> allNodes() {
        List<Node> nodes = new ArrayList<>();
        collect(stage.getScene().getRoot(), nodes);
        return nodes;
    }

    private static void collect(Node node, List<Node> into) {
        into.add(node);
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                collect(child, into);
            }
        }
        if (node instanceof Button button && button.getGraphic() != null && !into.contains(button.getGraphic())) {
            collect(button.getGraphic(), into);
        }
    }

    private <T extends Node> List<T> nodes(Class<T> type, Predicate<T> filter) {
        return allNodes().stream().filter(type::isInstance).map(type::cast).filter(filter).distinct().toList();
    }

    private Label label(String text) {
        return nodes(Label.class, l -> text.equals(l.getText())).stream().findFirst().orElse(null);
    }

    private boolean hasLabel(String text) {
        return label(text) != null;
    }

    private boolean hasVisibleLabel(String text) {
        return nodes(Label.class, l -> text.equals(l.getText()) && l.isVisible() && l.isManaged()).size() > 0;
    }

    private Button button(String text) {
        return nodes(Button.class, b -> text.equals(b.getText())).stream().findFirst().orElse(null);
    }

    private javafx.scene.control.Hyperlink hyperlink(String text) {
        return nodes(javafx.scene.control.Hyperlink.class, h -> text.equals(h.getText())).stream().findFirst().orElse(null);
    }

    private String firstButtonText() {
        return nodes(Button.class, b -> b.getText() != null && !b.getText().isBlank()).get(0).getText();
    }

    private TextField textField(String prompt) {
        return nodes(TextField.class, f -> prompt.equals(f.getPromptText())).stream().findFirst().orElse(null);
    }

    private TextField firstTextField() {
        return nodes(TextField.class, f -> !(f instanceof PasswordField)).get(0);
    }

    private PasswordField firstPasswordField() {
        return nodes(PasswordField.class, f -> true).get(0);
    }

    private PasswordField passwordField(String prompt) {
        return nodes(PasswordField.class, f -> prompt.equals(f.getPromptText())).stream().findFirst().orElse(null);
    }

    @SuppressWarnings("unchecked")
    private ComboBox<String> comboWithItem(String item) {
        return nodes(ComboBox.class, c -> c.getItems().contains(item)).stream()
                .map(c -> (ComboBox<String>) c)
                .findFirst()
                .orElseThrow(() -> new AssertionError("No combo box containing " + item));
    }

    private List<String> deckOrder() {
        List<String> known = List.of("Cell Biology", "20th Century History", "Calculus", "Literary Devices");
        return nodes(Label.class, l -> known.contains(l.getText())).stream().map(Label::getText).toList();
    }

    private static void assertNull(Object value) {
        org.junit.jupiter.api.Assertions.assertNull(value);
    }
}

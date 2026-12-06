package com.flashcards;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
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

    // ---------------------------------------------------------- deck editing

    @Test
    void teacherAddsDeckAndSeesItListed(FxRobot robot) {
        login(robot, "teacher", "teacher123");

        fillDeckForm(robot, "Physics", "Science", "5");
        press(robot, button("Add deck"));

        assertTrue(hasLabel("Physics"));
        assertTrue(hasLabel("41 cards across 5 decks"));
        assertEquals("", textField("Deck name").getText());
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

    private TextField textField(String prompt) {
        return nodes(TextField.class, f -> prompt.equals(f.getPromptText())).stream().findFirst().orElse(null);
    }

    private TextField firstTextField() {
        return nodes(TextField.class, f -> !(f instanceof PasswordField)).get(0);
    }

    private PasswordField firstPasswordField() {
        return nodes(PasswordField.class, f -> true).get(0);
    }

    private static void assertNull(Object value) {
        org.junit.jupiter.api.Assertions.assertNull(value);
    }
}

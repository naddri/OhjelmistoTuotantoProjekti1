# Studycard User Guide

## Starting the app
Follow "How to Run the Project" in the [README](../README.md). The quickest way is `docker compose up --build`
(with an X server running on Windows), or `mvn javafx:run` inside the `app` folder for a version that keeps data
in memory only.

## Signing in and registering
- On the first screen enter your username and password and press **Sign in**.
- New users click **New here? Create an account**, choose a username (3-32 letters, digits, `.`, `_` or `-`) and a
  password (8-128 characters), and press **Create account**. New accounts are students.
- Demo accounts (when enabled): `admin` / `admin1234`, `teacher` / `teacher123`, `student` / `student123`.
- **Log out** returns to the sign-in screen.

## Choosing a language
Use the language drop-down on any screen: English, Japanese, Russian or Arabic. Arabic switches the layout to
right-to-left. The screen you are on is redrawn in the new language.

## Browsing decks (all users)
- The deck list shows each deck with its subject and number of cards.
- Type in the search box to filter by deck name or subject.
- Use the subject drop-down to show one subject, and the sort drop-down to order by name, subject or most cards.
- Click a deck to start studying it.

## Studying a deck (all users)
- The card shows the **question**. Press **Flip card** (or click the card) to see the **answer**.
- **Previous** and **Next** move between cards; the counter shows "Card x of y".
- **Back to decks** returns to the list. Reopening the same deck continues where you stopped.

## Creating content (teachers and admins)
- **Add a deck:** on the deck list, enter a deck name, subject and number of cards, then press **Add deck**. New
  decks start with placeholder cards.
- **Add a card:** open a deck, enter a question and an answer in the form below the card, then press **Add card**.
- Blank names, subjects, questions or answers and non-numeric card counts are rejected with a message.

## Analytics dashboard (admins)
Press **Dashboard** on the deck list to see total decks, total cards, average cards per deck, registered users and
the number of decks per subject. **Back** returns to the deck list.

## Data storage
With a database (Docker Compose, or `DB_URL`, `DB_USER`, `DB_PASSWORD` set) everything is saved permanently. Without
one the app uses in-memory storage and everything added is lost when the app closes.

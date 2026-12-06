# Use Case Diagram

Actors and use cases of Studycard. Roles inherit from each other: a teacher can do everything a student can,
and an administrator can do everything a teacher can. GitHub renders the Mermaid diagram below directly.

```mermaid
flowchart LR
    Student([Student])
    Teacher([Teacher])
    Admin([Administrator])

    Teacher -. "also acts as" .-> Student
    Admin -. "also acts as" .-> Teacher

    subgraph Studycard
        UC1(Register an account)
        UC2(Sign in / sign out)
        UC3(Choose interface language)
        UC4(Search, filter and sort decks)
        UC5(Study a deck: flip, previous, next)
        UC6(Create a deck)
        UC7(Add cards to a deck)
        UC8(View analytics dashboard)
    end

    Student --- UC1
    Student --- UC2
    Student --- UC3
    Student --- UC4
    Student --- UC5
    Teacher --- UC6
    Teacher --- UC7
    Admin --- UC8
```

| Use case | Who | Notes |
|---|---|---|
| Register an account | Anyone | Creates a student account; username and password are validated |
| Sign in / sign out | All roles | Failed sign-ins show a generic error that does not reveal which part was wrong |
| Choose interface language | All roles | English, Japanese, Russian, Arabic (Arabic switches to right-to-left layout) |
| Search, filter and sort decks | All roles | Search by name or subject, filter by subject, sort by name, subject or card count |
| Study a deck | All roles | Flip the card, move to the previous or next card; progress in the deck is kept while the app runs |
| Create a deck | Teacher, admin | Name, subject and number of cards |
| Add cards to a deck | Teacher, admin | Question and answer, added from the study screen |
| View analytics dashboard | Admin | Total decks and cards, average cards per deck, registered users, decks per subject |

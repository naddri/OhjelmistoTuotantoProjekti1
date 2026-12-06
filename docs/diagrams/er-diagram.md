# ER Diagram

Entity-relationship diagram of the MariaDB schema in [`database/quizcard_app.sql`](../../database/quizcard_app.sql).
GitHub renders the Mermaid diagram below directly.

```mermaid
erDiagram
    USERS ||--o{ DECKS : owns
    CATEGORIES |o--o{ DECKS : groups
    DECKS ||--o{ CARDS : contains
    USERS ||--o{ STUDY_PROGRESS : studies
    CARDS ||--o{ STUDY_PROGRESS : "is tracked in"

    USERS {
        bigint id PK
        varchar username UK
        varchar email UK
        varchar password_hash "salt:hash (PBKDF2)"
        varchar first_name
        varchar last_name
        enum role "student, teacher, admin"
        timestamp created_at
        timestamp updated_at
    }
    CATEGORIES {
        bigint id PK
        varchar name UK "used as the deck subject"
        text description
        timestamp created_at
    }
    DECKS {
        bigint id PK
        bigint owner_id FK
        bigint category_id FK
        varchar title
        text description
        enum visibility "private, public"
        timestamp created_at
        timestamp updated_at
    }
    CARDS {
        bigint id PK
        bigint deck_id FK
        text question
        text answer
        text explanation
        enum difficulty "easy, medium, hard"
        int position "order inside the deck"
        timestamp created_at
        timestamp updated_at
    }
    STUDY_PROGRESS {
        bigint student_id PK, FK
        bigint card_id PK, FK
        int times_seen
        int times_correct
        int times_incorrect
        tinyint confidence
        timestamp last_seen_at
        timestamp next_review_at
    }
```

**Notes**
- Deleting a user deletes their decks; deleting a deck deletes its cards; deleting a category keeps the decks (the category becomes empty, shown as "General").
- The application currently uses `users`, `categories`, `decks` and `cards`. `study_progress`, and the columns `description`, `visibility`, `explanation` and `difficulty`, are part of the schema for planned progress-tracking features and are not used by the UI yet.
- User-written decks and cards are stored as `utf8mb4` text, so they can contain any language.

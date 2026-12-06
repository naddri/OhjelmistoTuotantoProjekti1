# System Architecture

Final architecture of Studycard. GitHub renders the Mermaid diagrams below directly.

## Application components

The application is a single JavaFX desktop program. `FlashcardApp` contains the screens and wires the services
together; the services talk to MariaDB through JDBC, or keep data in memory when no database is reachable.

```mermaid
flowchart TB
    User([User])

    subgraph App["Java 21 / JavaFX application (package com.flashcards)"]
        UI["FlashcardApp<br/>login, deck list, study, dashboard"]
        Auth["AuthService<br/>register, login, roles"]
        Decks["DeckRepository<br/>decks, search, sort"]
        Cards["CardBank<br/>cards per deck"]
        Report["ReportService<br/>dashboard figures"]
        I18n["Localization<br/>ResourceBundle messages_*.properties"]
        Util["InputSanitizer, PasswordHasher, DemoAccounts"]
        DB["Database<br/>JDBC settings from DB_URL, DB_USER, DB_PASSWORD"]
    end

    Maria[("MariaDB<br/>quizcard_app")]
    Memory[("In-memory storage<br/>fallback, no database")]

    User --> UI
    UI --> Auth
    UI --> Decks
    UI --> Cards
    UI --> Report
    UI --> I18n
    Auth --> Util
    Decks --> Util
    Cards --> Util
    Report --> Auth
    Report --> Decks
    Auth --> DB
    Decks --> DB
    Cards --> DB
    DB --> Maria
    Auth -.-> Memory
    Decks -.-> Memory
    Cards -.-> Memory
```

## Build and deployment

```mermaid
flowchart LR
    Dev([Developer]) -->|git push| GitHub[(GitHub)]
    GitHub --> Jenkins
    subgraph Jenkins["Jenkins pipeline"]
        direction TB
        B["Build and test<br/>mvn clean verify + JaCoCo"] --> S["SonarQube analysis"] --> D["Docker image build"] --> P["Docker Hub push (optional)"]
    end
    S --> Sonar[(SonarQube)]
    P --> Hub[(Docker Hub)]

    subgraph Compose["docker compose up"]
        AppC["app container<br/>JRE 21 + JavaFX"] -->|JDBC| DbC["db container<br/>MariaDB + quizcard_app.sql"]
    end
    D -. same Dockerfile .-> AppC
```

| Part | Technology | Where |
|---|---|---|
| UI | JavaFX 21 | `app/src/main/java/com/flashcards/FlashcardApp.java` |
| Business logic | Plain Java services | `AuthService`, `DeckRepository`, `CardBank`, `ReportService` |
| Persistence | MariaDB via JDBC, schema in `database/quizcard_app.sql` | [ER diagram](er-diagram.md) |
| Localization | `ResourceBundle` files | `app/src/main/resources/com/flashcards/` |
| Tests | JUnit 5, TestFX, H2 | `app/src/test/java/com/flashcards/` |
| CI | Jenkins, JaCoCo, SonarQube | `Jenkinsfile` |
| Containers | Docker, Docker Compose | `docker/Dockerfile`, `docker-compose.yml` |

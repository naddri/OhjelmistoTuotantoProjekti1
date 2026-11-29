# Studycard - Online Flashcard System

A JavaFX desktop application for studying with flashcards. Students browse decks and study cards, teachers create decks and cards, and administrators view an analytics dashboard.

## Table of Contents

1. [Project Overview & Objectives](#1-project-overview--objectives)
2. [Technology Stack & Dependencies](#2-technology-stack--dependencies)
3. [Design & Development Methodology](#3-design--development-methodology)
4. [Functional Testing](#4-functional-testing)
5. [Setup & Execution Instructions](#5-setup--execution-instructions)
6. [Team](#team)

---

## 1. Project Overview & Objectives

**Problem domain.** Learners often study from scattered notes, and teachers have no simple way to share structured study material with a class. Studycard is a focused flashcard tool that addresses both.

**Intended users**

| Role | Capabilities |
|------|--------------|
| Student | Register and sign in, browse and search decks, filter by subject, study cards (flip, previous, next) |
| Teacher | Everything a student can do, plus create decks and add cards to a deck |
| Administrator | Everything a teacher can do, plus view the analytics dashboard |

**Core functionality**

- Authentication (register / login) with role-based authorization (`STUDENT`, `TEACHER`, `ADMIN`)
- Deck list with free-text search (deck name or subject) and subject filter
- Study mode: flip a card between question and answer, move through the deck
- Content management for teachers and admins: add decks and add cards
- Administrator dashboard: total decks, total cards, average cards per deck, registered users, decks per subject

**Goals**

- Business: make studying easier and more engaging, and let teachers share material with students.
- Technical: a clean layered design, secure handling of credentials and user input (OWASP-aware), automated unit testing with coverage reporting, a CI pipeline, and a containerised runtime.

**Current scope.** The application stores its data (users, decks, cards) in a **MariaDB/MySQL database** (`quizcard_app`, schema in `quizcard_app.sql`), so accounts, decks and cards persist between runs. If no database is reachable at start-up, the application logs a warning and falls back to an in-memory mode that is reset when it closes; this mode is used by the Docker image and the automated UI tests and seeds three demo accounts (see [Setup](#5-setup--execution-instructions)).

---

## 2. Technology Stack & Dependencies

| Area | Technology | Version |
|------|------------|---------|
| Language / runtime | Java (JDK) | 21 (`maven.compiler.release=21`) |
| UI framework | JavaFX (`javafx-controls`) | 21.0.4 |
| Database | MariaDB / MySQL, accessed through JDBC (`mariadb-java-client`) | driver 3.4.1; schema in `quizcard_app.sql` |
| Build tool | Apache Maven | 3.9+ |
| Unit testing | JUnit Jupiter (JUnit 5) | 5.11.0 |
| Database and UI testing | H2 (in-memory, MySQL mode); TestFX with Monocle (headless JavaFX) | 2.2.224; 4.0.18 |
| Test runner | maven-surefire-plugin | 3.5.0 |
| Code coverage | JaCoCo (`jacoco-maven-plugin`) | 0.8.12 |
| JavaFX run plugin | `javafx-maven-plugin` | 0.0.8 |
| Continuous integration | Jenkins (`Jenkinsfile`) | Maven tool, JUnit and JaCoCo publishers |
| Containerisation | Docker, base image `eclipse-temurin:21-jdk` | JavaFX SDK 21.0.4 (Linux) downloaded in the image |
| Source control | Git / GitHub | - |

**Runtime and platform notes**

- Runtime dependencies are JavaFX and the MariaDB JDBC driver. Password hashing uses the JDK's built-in PBKDF2 (`javax.crypto`), so no third-party security library is needed.
- The JavaFX native classifier defaults to Windows (`javafx.platform=win` in `Project/pom.xml`). Override it with `-Djavafx.platform=linux` for Linux builds.
- **Database:** user accounts, decks, categories and cards are stored in MariaDB/MySQL (see the [database schema](#er-design-database-schema) and [Section 5](#4-run-locally) for setup). Connection settings come from the `DB_URL`, `DB_USER` and `DB_PASSWORD` environment variables. If the database cannot be reached, the application falls back to in-memory storage.
- **Localization:** the UI uses Java's built-in `ResourceBundle` with UTF-8 `.properties` files. English, Japanese, Russian, and Arabic are included; locale-aware number and date formatting uses the JDK's `NumberFormat` and `DateTimeFormatter`.
- The Docker image renders the JavaFX window over X11, so running it on Windows needs an X server (for example Xming or VcXsrv). It installs Noto CJK fonts so Japanese UI text renders in the container.

### Localization framework and translation resources

Select a language from the **Language** menu on the login, deck, study, or dashboard screen. The current screen, deck progress, and deck search/filter/sort selection are retained when the language changes. The UI supports English (default), Japanese (`ja`), Russian (`ru`), and Arabic (`ar`). Arabic switches JavaFX node orientation to right-to-left; the other languages use left-to-right layout.

Localization is implemented without third-party dependencies:

- `Project/src/main/resources/com/flashcards/messages.properties` is the English source bundle.
- `messages_ja.properties`, `messages_ru.properties`, and `messages_ar.properties` contain the translated strings. Add another language by adding a matching `messages_<language-tag>.properties` file and registering it in `FlashcardApp`.
- Dynamic counts and dashboard values use locale-sensitive number formatting. The dashboard's generated-at timestamp uses the selected locale's date/time format. The dashboard subject breakdown is rendered as localized rows rather than a JavaFX `TableView`.
- All interface copy, including field prompts, buttons, headings, sorting/filter options, progress text, empty states, and validation errors, is represented by bundle keys. Full translation key inventory:

  - App/login/common: `app.title`, `language.label`, `login.title`, `login.subtitle`, `login.registerTitle`, `login.registerSubtitle`, `login.username`, `login.password`, `login.signIn`, `login.createAccount`, `login.newAccount`, `login.existingAccount`, `common.back`, `common.logout`
  - Decks/sorting: `decks.welcome`, `decks.dashboard`, `decks.search`, `decks.allSubjects`, `decks.title`, `decks.summary`, `decks.cardSummary`, `decks.card.one`, `decks.card.many`, `decks.empty`, `sort.name`, `sort.subject`, `sort.cards`
  - Forms/study: `deckForm.title`, `deckForm.name`, `deckForm.subject`, `deckForm.cardCount`, `deckForm.add`, `cardForm.title`, `cardForm.add`, `study.backToDecks`, `study.hint`, `study.previous`, `study.flip`, `study.next`, `study.answer`, `study.question`, `study.progress`
  - Dashboard/roles/errors: `dashboard.title`, `dashboard.totalDecks`, `dashboard.totalCards`, `dashboard.averageCards`, `dashboard.registeredUsers`, `dashboard.subjectBreakdown`, `dashboard.generatedAt`, `role.student`, `role.teacher`, `role.admin`, `error.invalidCredentials`, `error.usernameTaken`, `error.usernameRule`, `error.passwordRule`, `error.tooManyAttempts`, `error.deckName`, `error.deckSubject`, `error.deckCardCount`, `error.cardQuestion`, `error.cardAnswer`, `error.wholeNumber`, `error.deckNotFound`, `error.userSave`, `error.deckSave`, `error.cardSave`, `error.passwordHash`, `error.unknown`

Essential localization resources are the property files and native/professional translators who can review terminology and right-to-left rendering. Contributors can edit the UTF-8 files directly; no localization CMS or third-party library is required. Keep every key present in every language bundle and run `mvn test` from `Project` after changing translations.

---

## 3. Design & Development Methodology

### Architectural pattern

The application follows a **layered architecture** with a clear split between the presentation layer and the domain/service layer. The domain and service classes have no dependency on JavaFX, which is why they can be unit tested without a UI.

```mermaid
flowchart TD
    UI["Presentation layer<br/>FlashcardApp (JavaFX scenes: login, main, study, dashboard)"]
    SVC["Service layer<br/>AuthService, ReportService, CardBank"]
    REPO["Repository layer<br/>DeckRepository"]
    DOM["Domain model<br/>User, Role, Deck, Card, DeckSortOption"]
    SEC["Security utilities<br/>PasswordHasher, InputSanitizer"]
    DBC["Database access<br/>Database (JDBC connection)"]
    DB[("MariaDB / MySQL<br/>quizcard_app")]

    UI --> SVC
    UI --> REPO
    SVC --> REPO
    SVC --> DOM
    REPO --> DOM
    SVC --> SEC
    REPO --> SEC
    SVC --> DBC
    REPO --> DBC
    DBC --> DB
```

| Layer | Classes | Responsibility |
|-------|---------|----------------|
| Presentation | `FlashcardApp` | Builds and switches the JavaFX scenes, handles user events, shows validation errors |
| Service | `AuthService`, `ReportService`, `CardBank` | Registration/login/authorization (users stored in the `users` table), dashboard analytics (cached), card content per deck (stored in the `cards` table) |
| Repository | `DeckRepository` | Stores decks (and their categories) in the database, and provides validated insert, search, subject filtering and sorting |
| Database access | `Database` | Reads the connection settings from the environment and opens JDBC connections; all SQL uses parameterised statements |
| Domain | `User`, `Role`, `Deck`, `Card`, `DeckSortOption` | Immutable records/enums with validation in their constructors |
| Security utilities | `PasswordHasher`, `InputSanitizer` | Salted PBKDF2 hashing, input validation and sanitisation |

**Data storage.** `AuthService`, `DeckRepository` and `CardBank` each take an optional `Database`. With one, they read from and write to MariaDB (a new deck and its cards are saved in one transaction, and a failed save is rolled back); without one, they keep the same data in memory. On start-up the four built-in decks and their cards are inserted if they are missing. A user's password is stored as `salt:hash` in `users.password_hash`, and decks without cards are not listed.

### UML class diagram

```mermaid
classDiagram
    class FlashcardApp {
        +start(Stage)
        -showLoginScene()
        -showMainScene()
        -showStudyScene(Deck)
        -showDashboardScene()
    }
    class AuthService {
        +register(String, char[], Role) User
        +login(String, char[]) User
        +isAuthorized(User, Role) boolean
        +userCount() int
    }
    class ReportService {
        +generate() DashboardReport
    }
    class DeckRepository {
        +addDeck(String, String, int) Deck
        +updateCardCount(Deck, int) Deck
        +search(String, String, DeckSortOption) List~Deck~
        +subjects() Set~String~
        +version() int
    }
    class CardBank {
        +cardsFor(Deck) List~Card~
        +addCard(Deck, String, String) Card
    }
    class PasswordHasher {
        +generateSalt() String
        +hash(char[], String) String
        +matches(char[], String, String) boolean
    }
    class InputSanitizer {
        +sanitize(String) String
        +isValidUsername(String) boolean
        +isValidPassword(char[]) boolean
    }
    class User {
        <<record>>
        username
        passwordHash
        salt
        role
    }
    class Deck {
        <<record>>
        name
        subject
        cardCount
    }
    class Card {
        <<record>>
        front
        back
    }
    class Role {
        <<enumeration>>
        STUDENT
        TEACHER
        ADMIN
    }
    class DeckSortOption {
        <<enumeration>>
        NAME_ASC
        SUBJECT_ASC
        CARD_COUNT_DESC
    }

    FlashcardApp --> AuthService
    FlashcardApp --> DeckRepository
    FlashcardApp --> ReportService
    FlashcardApp --> CardBank
    ReportService --> DeckRepository
    ReportService --> AuthService
    AuthService --> PasswordHasher
    AuthService --> InputSanitizer
    AuthService --> User
    DeckRepository --> Deck
    DeckRepository --> InputSanitizer
    CardBank --> Deck
    CardBank --> Card
    User --> Role
```

### ER design (database schema)

The application uses the MariaDB/MySQL schema in `quizcard_app.sql`. `users`, `categories`, `decks` and `cards` are used by the application today. A deck's subject is stored as its category. `study_progress` is part of the schema for future progress tracking and is not used yet.

```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar username UK
        varchar email UK
        varchar password_hash "salt:hash"
        varchar first_name
        varchar last_name
        enum role "student, teacher, admin"
    }
    CATEGORIES {
        bigint id PK
        varchar name UK
    }
    DECKS {
        bigint id PK
        bigint owner_id FK
        bigint category_id FK
        varchar title
        enum visibility "private, public"
    }
    CARDS {
        bigint id PK
        bigint deck_id FK
        text question
        text answer
        int position
        enum difficulty "easy, medium, hard"
    }
    STUDY_PROGRESS {
        bigint student_id PK, FK
        bigint card_id PK, FK
        int times_seen
        int times_correct
        int times_incorrect
        timestamp next_review_at
    }
    USERS ||--o{ DECKS : owns
    CATEGORIES |o--o{ DECKS : groups
    DECKS ||--o{ CARDS : contains
    USERS ||--o{ STUDY_PROGRESS : studies
    CARDS ||--o{ STUDY_PROGRESS : tracked_in
```

### Security-oriented design decisions

- **Password storage (OWASP A02):** passwords are never stored in plain text. `PasswordHasher` uses PBKDF2WithHmacSHA256 with a random 16-byte salt per user, 120,000 iterations and a 256-bit key, and compares hashes in constant time.
- **Input handling (OWASP A03):** all SQL uses parameterised statements, so user text can never change a query. `InputSanitizer` removes control characters and Unicode bidirectional-override characters (which can visually spoof text), trims, and caps names/subjects at 120 characters and card text at 1,000 (without splitting emoji). `<` and `>` are deliberately kept: the UI renders plain JavaFX labels that never interpret markup, and stripping them corrupted legitimate content such as `x < y`. Usernames must match `[A-Za-z0-9._-]{3,32}` and passwords must be 8-128 characters (the upper bound stops very long passwords being used to burn CPU in the hash function).
- **Brute-force protection (OWASP A07):** after 5 failed logins for a username, further attempts are rejected for 5 minutes without hashing anything. The counter resets after a successful login or once the lockout period has passed, applies identically to unknown usernames (so it reveals nothing), is case-insensitive, and tracks at most 10,000 usernames so a flood of random names cannot exhaust memory.
- **Authorization:** `AuthService.isAuthorized` implements a role hierarchy (`ADMIN` > `TEACHER` > `STUDENT`). The UI only shows content-management controls to teachers/admins and the dashboard to admins.
- **Generic login errors:** a failed login always returns "Invalid username or password", and unknown usernames cost the same hashing time as real ones, so neither the message nor the response time reveals whether a username exists.
- **Secure configuration (OWASP A05):** the database is configured only through `DB_URL`, `DB_USER` and `DB_PASSWORD`. An empty database password is accepted only for a database on the local machine (with a warning); the application refuses to start against a non-local host without one. The publicly documented demo accounts are created only in in-memory mode, or in database mode when `STUDYCARD_DEMO_ACCOUNTS=true` is set explicitly.
- **No credential leakage:** `User.toString()` is redacted so the password hash and salt cannot end up in logs.
- **Performance:** `ReportService` caches the dashboard report and recomputes it only when the deck collection or the user count changes.

### Development process

- **Iterative, sprint-based (Scrum-style) development** by a team of three. Sprint planning and review documents are in [docs/](docs/): the product vision report, the project plan, and the Sprint 1 and Sprint 2 review reports.
- **Version control:** Git with a shared GitHub repository.
- **Test-supported development:** domain and service logic is covered by JUnit tests that run on every build.
- **Continuous integration:** the `Jenkinsfile` defines a pipeline with the stages Checkout, Build (`mvn clean install`), Test (`mvn test`), Code Coverage (`mvn jacoco:report`), Publish Test Results (JUnit XML) and Publish Coverage Report (JaCoCo).
- **Containerisation:** the `Project/Dockerfile` packages the built jar together with the Linux JavaFX SDK so the app runs the same way on any machine with Docker.

---

## 4. Functional Testing

### Methodology

1. **Automated unit tests (JUnit 5).** Every domain, service, repository and security class has a test class under `Project/src/test/java/com/flashcards/`. Tests run with `mvn test` and as part of every `mvn package`/`mvn verify`, and the same command is run by the Jenkins pipeline.
2. **Database tests (H2).** The JDBC code paths (users, decks, cards, transactions, seeding) run against an in-memory H2 database in MySQL mode, so no MariaDB server is needed to run them.
3. **Headless UI tests (TestFX + Monocle).** `FlashcardAppTest` drives the real JavaFX screens without a display: login, registration, search/filter/sort, deck and card management, studying, the dashboard and language switching. This approach also found real defects: adding a second card to a deck failed with "Deck not found" because the study screen held a stale immutable `Deck`, and the deck summary did not refresh after a deck was added. Both are fixed and covered by regression tests.
4. **Coverage measurement (JaCoCo).** `mvn verify` writes an HTML/CSV report to `Project/target/site/jacoco/`.
5. **Security and performance tests.** See the two sections below.
6. **Manual functional testing of the UI.** The scenarios in the table below can still be run by hand through the Docker image or `mvn javafx:run`.

### Automated test results

Last run: `mvn clean verify` on JDK 21 - **130 tests, 0 failures, 0 errors, 0 skipped** (BUILD SUCCESS).

| Test class | Tests | Area verified |
|------------|------:|---------------|
| `AuthServiceTest` | 9 | Register/login, wrong password, unknown user, case-insensitive duplicate usernames, weak credentials, role hierarchy, user lookup, hashed storage |
| `PasswordHasherTest` | 4 | Same salt gives same hash, different salts give different hashes, match check, empty password rejected |
| `InputSanitizerTest` | 5 | Control/bidi-character stripping, markup kept, trimming and length caps, null input, username and password validation |
| `UserTest` | 3 | Role helpers, required fields |
| `DeckTest` | 3 | Card summary text, singular wording, rejection of empty details |
| `DeckRepositoryTest` | 12 | Search, subject filter, all sort orders, defaults, sanitised insert, version counter, card-count updates (including stale deck records) |
| `CardTest` | 2 | Text trimming, rejection of blank sides |
| `CardBankTest` | 7 | Seeded cards, case-insensitive lookup, placeholders that stay cached, adding cards |
| `ReportServiceTest` | 6 | Totals, per-subject breakdown and order, empty repository, cache invalidation on deck and user changes |
| `LocalizationTest` | 5 | Translations, right-to-left, number/date formats, message arguments, unsupported languages, all languages define all keys |
| `DatabasePersistenceTest` | 18 | Users, decks and cards persisted and reloaded, constraints, rollback, seeding, error handling |
| `FlashcardAppTest` | 24 | End-to-end UI scenarios (see above), including sign-in lockout |
| `SecurityTest` | 21 | Injection, credential storage, brute force, hostile input, unsafe configuration |
| `PerformanceTest` | 11 | Scale, hashing cost, database operations, concurrency |
| **Total** | **130** | |

### Code coverage (JaCoCo, `mvn verify`)

| Scope | Line coverage | Instruction coverage |
|-------|--------------:|---------------------:|
| Whole project including the JavaFX class `FlashcardApp` | 926 of 954 lines (97.1%) | 5,018 of 5,152 (97.4%) |

Before the database and UI tests were added the whole-project figure was about 22%, because the JavaFX class and all database code were untested. The remaining misses are mostly defensive error-handling branches. The full report can be regenerated at any time with `mvn verify`.

### Security testing

`SecurityTest` (tagged `security`) runs abuse cases against the real code and, for SQL, against an H2 database. Run it alone with `mvn test -Dgroups=security`.

| Area | What is tested |
|------|----------------|
| SQL injection | Payloads such as `' OR '1'='1` and `'); DROP TABLE ...` in usernames, passwords, deck names, subjects and card text. They cannot register, log in or alter the schema, and are stored and returned as plain text |
| Credential storage | The database holds only `salt:hash`; two users with the same password get different hashes; `User.toString()` leaks neither hash nor salt |
| User enumeration | Wrong password and unknown user return identical errors |
| Brute force | Lockout after 5 failures (even for the correct password), expiry, reset on success, expiry of old failures, case-insensitivity, no effect on other accounts, bounded tracking under a 12,000-name flood |
| Hostile input | 5,000,000-character passwords and text are rejected or capped in well under a second; control and bidi-override characters are removed; truncation never splits a surrogate pair |
| Configuration | Empty database password refused for non-local hosts (including look-alike hosts such as `localhost.evil.example`); demo accounts only seeded when safe |

**Findings fixed during this work**

| Finding | Risk | Fix |
|---------|------|-----|
| No limit on login attempts | Online password guessing (OWASP A07) | Per-username lockout (5 attempts, 5 minutes) with bounded memory; localised message in all four languages |
| Unbounded password length | CPU exhaustion through the hash function | Passwords must be 8-128 characters; oversized or missing passwords are rejected before hashing |
| Hard-coded demo accounts (`admin/admin1234`) created even in the real database | Well-known administrator credentials | Seeded only in in-memory mode or with `STUDYCARD_DEMO_ACCOUNTS=true` |
| Database defaults of user `root` with an empty password, used silently | Unauthenticated database access | Warning for local use; start-up refused for non-local hosts without `DB_PASSWORD` |
| Sanitiser stripped `<` `>` but let through control and bidi-override characters; card text was not sanitised at all | Corrupted data and visual spoofing | Control and bidi characters removed, markup kept (it is inert in JavaFX labels and all SQL is parameterised), card text sanitised and capped, surrogate-safe truncation |
| `User.toString()` included hash and salt | Credential leakage into logs | Redacted |

**Known limitations (not fixed)**

- `AuthService.register` accepts any role. The UI only ever registers students, but any future API must not expose the role parameter to users.
- Domain classes other than the login path are written for the single JavaFX thread and are not synchronised.
- Lockout is held in memory per running instance and resets on restart. It also lets someone deliberately lock another user's account for 5 minutes, which is the usual trade-off.
- No dependency-vulnerability scan (for example OWASP Dependency-Check) is part of the build yet.

### Performance and stability testing

`PerformanceTest` (tagged `performance`) measures responsiveness under load and prints `[perf]` timing lines. Run it alone with `mvn test -Dgroups=performance`. The time budgets in the assertions are generous so that they catch algorithmic regressions without being flaky on a busy build server. The database tests use in-memory H2, so they measure the application's own overhead, not network latency to a real server.

Measured on the development machine (JDK 21):

| Scenario | Result | Budget |
|----------|-------:|-------:|
| Search and sort over 10,000 decks (each of 3 sort orders) | 1-10 ms | 1,000 ms |
| 20 incremental searches (typing) over 10,000 decks | 36 ms | 5,000 ms |
| Add 10,000 decks in memory | 11 ms | 3,000 ms |
| Dashboard report over 50,000 decks | 6 ms | 1,500 ms |
| 100,000 cached dashboard reads | 3 ms | 1,000 ms |
| Generate 200,000 placeholder cards | 181 ms | 2,000 ms |
| One PBKDF2 hash (120,000 iterations) | about 32 ms | 1,000 ms |
| Persist 200 decks x 10 cards (transactional, H2) | 210 ms | 20,000 ms |
| Reload 200 decks / 2,000 cards | 62 ms | 3,000 ms |
| Persist 300 added cards | 265 ms | 20,000 ms |
| Start-up seeding with 300 existing decks | 404 ms | 5,000 ms |
| 8 threads x 3 concurrent logins | 136 ms | 30,000 ms |
| 16 threads x 10 failed logins on one account | 131-298 ms | - |
| 16 threads x 200 searches and reports (consistent results) | about 1.3 s | 30,000 ms |

**Conclusions.** No bottleneck was found at 10-50 times the expected data volume. Search and sort are linear scans that stay far below perceptible delay, report caching makes repeated dashboard views essentially free, and concurrent logins, failed-login lockout and concurrent read-only access stay correct. Possible future improvements, none needed at current scale: run password hashing off the JavaFX thread (about 30 ms today), add an index for the case-insensitive deck-title lookup used by the database layer, and reuse database connections through a pool.

### Manual functional test scenarios

These scenarios use the demo accounts, which exist in in-memory mode or when the database mode is started with `STUDYCARD_DEMO_ACCOUNTS=true`.

| # | Scenario | Steps | Expected result |
|---|----------|-------|-----------------|
| 1 | Login with a demo account | Sign in as `student` / `student123` | Deck list ("Browse decks") is shown with the greeting `Hi, student (STUDENT)` |
| 2 | Invalid login | Enter a wrong password | Error "Invalid username or password" is shown; no screen change |
| 3 | Registration validation | Register with a 2-character username, or a 5-character password | Error message describing the username/password rule |
| 4 | Duplicate username | Register `student` again | Error "Username is already taken" |
| 5 | Register a new account | Register a valid new user | User is signed in as a `STUDENT` |
| 6 | Search decks | Type `cell` in the search box | Only matching decks (e.g. Cell Biology) are listed |
| 7 | Filter by subject | Choose a subject in the subject drop-down | Only decks of that subject are listed |
| 8 | Study a deck | Open a deck; use Flip card, Next and Previous | Card flips between QUESTION and ANSWER; progress shows "Card X of N"; Previous/Next are disabled at the ends |
| 9 | Role restriction (student) | Sign in as `student` | No "Add a new deck", "Add a card" or "Dashboard" controls are visible |
| 10 | Add a deck (teacher) | Sign in as `teacher`, add a deck with a name, subject and card count | Deck appears in the list; invalid or non-numeric card count shows an error |
| 11 | Add cards (teacher) | Open a deck, add several cards in a row | Each card is added, the card count increases, and no error is shown |
| 12 | Dashboard (admin) | Sign in as `admin` / `admin1234`, open Dashboard | Totals, average cards per deck, user count and decks-per-subject bars are shown |

---

## 5. Setup & Execution Instructions

### Prerequisites

- JDK 21
- Apache Maven 3.9 or newer
- Git
- MariaDB 10.x (or MySQL 8) to run the application with persistent storage. It is not needed to build or run the tests, and without it the application runs in in-memory mode
- Optional: Docker (and an X server such as Xming or VcXsrv on Windows) to run the containerised version

Verify the toolchain:

```bash
java -version
mvn -version
```

### 1. Get the source

```bash
git clone https://github.com/naddri/OhjelmistoTuotantoProjekti1
cd OhjelmistoTuotantoProjekti1/Project
```

All Maven commands below are run from the `Project` directory.

### 2. Build

```bash
mvn clean package
```

This compiles the code, runs the tests and creates `target/flashcard-app-1.0-SNAPSHOT.jar`. Add `-DskipTests` to skip the tests.

### 3. Test and coverage

```bash
mvn test                          # run all tests
mvn verify                        # run tests and generate the JaCoCo report
mvn test -Dgroups=security        # only the security tests
mvn test -Dgroups=performance     # only the performance and stress tests
```

Test reports are written to `target/surefire-reports/` and the coverage report to `target/site/jacoco/index.html`. Build and test with JDK 21 (the project's target release): JaCoCo 0.8.12 cannot instrument classes from newer JDKs. The UI tests run headlessly, so no display is needed, and they never touch a real database.

### 4. Run locally

#### Set up the database

1. Create the database and load the schema (from the repository root, where `quizcard_app.sql` is):

   ```bash
   mysql -u root -p -e "CREATE DATABASE quizcard_app CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
   mysql -u root -p quizcard_app < quizcard_app.sql
   ```

2. Tell the application how to connect with environment variables (PowerShell syntax shown; use `export` on Linux/macOS):

   ```powershell
   $env:DB_URL = "jdbc:mariadb://localhost:3306/quizcard_app?useUnicode=true&characterEncoding=utf8"   # default
   $env:DB_USER = "your_user"                                                                             # default: root
   $env:DB_PASSWORD = "your_password"                                                                     # default: empty
   ```

   An empty password is accepted only for a database on the local machine (with a warning); the application refuses to start against any other host without a password. Use a dedicated database user rather than `root` outside local development.

3. Optional: set `STUDYCARD_DEMO_ACCOUNTS=true` to also create the three demo accounts listed below in the database. Without it, register a student account in the application. There is no screen for promoting users, so to make a teacher or administrator update the role in the database, for example `UPDATE users SET role = 'teacher' WHERE username = 'alice';`. The two sample rows in `quizcard_app.sql` have placeholder passwords and cannot sign in.

On first start the application inserts the four built-in decks and their cards into the database if they are missing.

#### Start the application

```bash
mvn javafx:run
```

If the database cannot be reached, the application prints a warning and runs in in-memory mode instead, where nothing is saved and the demo accounts are always created. Check the console output at start-up to see which mode you are in.

Choose a language from the **Language** menu to run the interface in that language, then sign in with a demo account, or register a new student account. After 5 failed sign-ins for a username, sign-in is blocked for that username for 5 minutes.

| Username | Password | Role | Available |
|----------|----------|------|-----------|
| `student` | `student123` | Student | in-memory mode, or with `STUDYCARD_DEMO_ACCOUNTS=true` |
| `teacher` | `teacher123` | Teacher | in-memory mode, or with `STUDYCARD_DEMO_ACCOUNTS=true` |
| `admin` | `admin1234` | Administrator | in-memory mode, or with `STUDYCARD_DEMO_ACCOUNTS=true` |

### 5. Run with Docker (optional)

The image contains the Linux JavaFX SDK and Noto CJK fonts, and displays the window through an X server. The jar the image runs does not bundle the MariaDB driver, so the container always runs in **in-memory mode** (demo accounts, nothing saved). Use `mvn javafx:run` as described above to run against the database.

1. Start an X server on the host (for example Xming or VcXsrv, with access control disabled).
2. Build the jar and the image:

   ```bash
   mvn clean package
   docker build -t flashcard-app .
   ```

3. Run the container:

   ```bash
   docker run --rm -e DISPLAY=host.docker.internal:0.0 flashcard-app
   ```

Rebuild the jar before every `docker build`, because the Dockerfile copies `target/flashcard-app-1.0-SNAPSHOT.jar`.

### 6. Continuous integration (Jenkins)

The repository root contains a `Jenkinsfile`. Create a Jenkins pipeline job from SCM that points to the repository, and configure a Maven tool named `Maven` plus the JUnit and JaCoCo plugins. The pipeline checks out the code, builds, runs the tests, produces the coverage report and publishes both results.

---

## Team

- Artturi Maanoja
- Rafi Nadri
- Frans Huhta-Koivisto

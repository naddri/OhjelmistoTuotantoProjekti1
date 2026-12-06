# Studycard – Online Flashcard System

## 1. Project Title & Overview
Studycard is a JavaFX-based flashcard learning system developed during Ohjelmistotuotantoprojekti 1-2 Spring 2026.  
The project solves the problem of scattered learning materials and limited teacher tooling for structured revision content.  
Target users are students (study), teachers (create decks/cards), and administrators (monitor usage).  
The system provides authentication, role-based access, deck browsing, study mode, and basic analytics.  
Main technologies are Java 21, JavaFX, Maven, MariaDB/MySQL, JUnit 5, JaCoCo, Jenkins, and Docker.  
Development was completed in 8 sprints, each 2 weeks (total 16 weeks).  

## 2. Product Vision
**Vision statement:** Provide a focused, reliable, and multilingual learning tool where educators can publish flashcards and students can study efficiently.

**Main goals**
- Improve learning flow with structured deck-based study.
- Enable educators to create and maintain learning content.
- Ensure maintainability through testing, CI, and documented architecture.
- Support multilingual UI for broader accessibility.

**Key features**
- User registration/login with roles (`STUDENT`, `TEACHER`, `ADMIN`)
- Deck search/filter and study mode (flip/next/previous)
- Deck/card creation for teacher/admin roles
- Admin dashboard for summary metrics
- Localized UI (English, Japanese, Russian, Arabic)

**Definition of success**
- Core features implemented and usable end-to-end.
- Data persistence through MariaDB/MySQL schema.
- Automated tests and coverage integrated into CI.
- Project documentation and sprint artifacts completed.

## 3. Project Plan & Sprint Structure
- **Methodology:** Agile / Scrum-style iterative development
- **Sprint length:** 2 weeks
- **Total sprints:** 8

### Sprint goals overview
| Sprint | Goal |
|---|---|
| Sprint 1 | Project vision, scope, risks, initial backlog |
| Sprint 2 | Requirements analysis and database design/implementation |
| Sprint 3 | UI implementation and CI pipeline setup |
| Sprint 4 | Docker containerization for reproducible runtime |
| Sprint 5 | UI localization and Kubernetes planning/application |
| Sprint 6 | Database localization and schema/data adjustments |
| Sprint 7 | Quality assurance, code quality metrics, performance tests |
| Sprint 8 | Final documentation, architecture finalization, delivery |

Planning and review documents used in every sprint section below:
- Sprint planning: [Project plan](docs/planning/FlashCardsPlanRyhmä8.pdf)
- Sprint reviews: [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf), plus the separate [Sprint 1](docs/sprint-reports/Sprint_1_Review_Report_Frans_Artturi_Rafi.pdf) and [Sprint 2](docs/sprint-reports/Team%208%20-%20Sprint%202%20Review%20Report.pdf) review reports
- Project management board: [Trello board](https://trello.com/b/W8nkAuF3/studycard-software-development-project-1)

## 4. Sprint 1 – Project Planning & Vision
**Summary**
- Project plan and initial scope defined.
- Product backlog created and prioritized.
- Vision validated against course goals and user roles.
- Risks and boundaries documented.

**Planning documents**
- [Project plan (FlashCardsPlanRyhmä8.pdf)](docs/planning/FlashCardsPlanRyhmä8.pdf)
- [Product vision report (Week1-Product_Vision report Ryhmä8.pdf)](docs/planning/Week1-Product_Vision%20report%20Ryhmä8.pdf)

**Sprint review**
- [Sprint 1 Review Report](docs/sprint-reports/Sprint_1_Review_Report_Frans_Artturi_Rafi.pdf)

## 5. Sprint 2 – Requirements & Database
**Summary**
- Functional requirements refined from backlog items: registration and sign-in with roles, deck browsing with search/filter/sort, study mode, content creation for teachers/admins, and an admin dashboard.
- Core data entities and relationships defined: users, categories, decks, cards and study progress.
- Database technology: MariaDB/MySQL, schema implemented in `database/quizcard_app.sql` (UTF-8 `utf8mb4`).
- Implementation: the application accesses the database through plain JDBC with parameterized queries (`Database`, `AuthService`, `DeckRepository`, `CardBank`).
- Unit testing strategy: JUnit 5 with Maven Surefire, coverage with JaCoCo, an in-memory H2 database to test the JDBC code without a real server, and TestFX for headless UI tests.

**Diagrams**
- [Use case diagram](docs/diagrams/use-case-diagram.md)
- [ER diagram](docs/diagrams/er-diagram.md)

**Artifacts**
- Sprint planning: [Project plan](docs/planning/FlashCardsPlanRyhmä8.pdf)
- Sprint review: [Sprint 2 Review Report](docs/sprint-reports/Team%208%20-%20Sprint%202%20Review%20Report.pdf)
- [Database schema file (quizcard_app.sql)](database/quizcard_app.sql)

## 6. Sprint 3 – UI Implementation & CI
**Summary**
- UI framework: JavaFX 21, with the screens built in code (no FXML) and a consistent warm, minimal visual style.
- Screens implemented: login/registration, deck list (search, subject filter, sorting, add-deck form), study mode (flip, previous/next, add-card form) and the admin analytics dashboard. The role decides which controls are shown.
- CI automation implemented with Jenkins.
- Code coverage goal: about 80%, measured with JaCoCo (Maven) and published to SonarQube.

**Jenkins pipeline**
- Build: `mvn clean verify` compiles the application.
- Test: JUnit tests run and the reports are published in Jenkins.
- Coverage: JaCoCo generates the report (`app/target/site/jacoco`), which is archived and sent to SonarQube.
- Further stages: SonarQube analysis, Docker image build, optional Docker Hub push (tick `PUSH_IMAGE` in "Build with Parameters"); images are tagged `latest` and with the build number.

**Sprint artifacts**
- Sprint planning: [Project plan](docs/planning/FlashCardsPlanRyhmä8.pdf)
- Sprint review: [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)

## 7. Sprint 4 – Docker Containerization
**Summary**
- Purpose: the same runtime everywhere, so the app, its Java/JavaFX dependencies and the database run identically on any machine without manual installs.
- Services containerized: the application (Java 21 + JavaFX) and MariaDB.
- Multi-stage Dockerfile: Maven builds the app and collects the Linux JavaFX and MariaDB driver jars, then a slim JRE image runs it.
- `docker-compose.yml` starts MariaDB (schema loaded automatically from `database/quizcard_app.sql`) together with the app, which waits for the database to be healthy.

**Containerization artifacts**
- [Application Dockerfile](docker/Dockerfile)
- [Docker Compose file](docker-compose.yml)

**Development/testing usage**
- `docker compose up --build` runs the full stack; `docker compose up -d db` starts only the database for local development; see "How to Run the Project".
- Unit tests do not need Docker (they use an in-memory H2 database).

**Sprint artifacts**
- Sprint planning: [Project plan](docs/planning/FlashCardsPlanRyhmä8.pdf)
- Sprint review: [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)

## 8. Sprint 5 – UI Localization & Kubernetes
**Summary**
- Supported UI languages: English (default), Japanese, Russian and Arabic (right-to-left layout).
- Localization approach: Java `ResourceBundle` files `messages*.properties` in `app/src/main/resources/com/flashcards/`; screens request texts by key through the `Localization` class, which also formats numbers and dates per language. Switching language redraws the current screen. A test checks that every language defines all English keys.

**Kubernetes**
- Kubernetes deployment was evaluated as part of the sprint scope but not applied: the app is a desktop JavaFX program, so there is no server workload to scale.
- No Kubernetes manifests are included, so there is no deployment strategy or service/scaling configuration to document.

**Sprint artifacts**
- Sprint planning: [Project plan](docs/planning/FlashCardsPlanRyhmä8.pdf)
- Sprint review: [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)

## 9. Sprint 6 – Database Localization
**Summary**
- Language-specific data handling: user-written content (deck names, subjects, questions and answers) is stored as UTF-8 (`utf8mb4`), and the JDBC connection uses UTF-8, so text in any supported language is stored and shown correctly. Fixed UI text is not stored in the database; it comes from the resource files.
- Schema/migration changes: the schema file sets `utf8mb4`; the database setup commands in this README create the database with `utf8mb4_unicode_ci`. There are no per-language tables or migration scripts.
- Validation approach: `InputSanitizer` removes control and text-direction override characters but keeps all other Unicode text; automated tests cover injection and hostile input, and the language files are checked for completeness by `LocalizationTest`.

**Sprint artifacts**
- Sprint planning: [Project plan](docs/planning/FlashCardsPlanRyhmä8.pdf)
- Sprint review: [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)

## 10. Sprint 7 – Quality Assurance
**Summary**
- SonarQube analyzes the code in every Jenkins run (project key `Studycard`) and reports bugs, vulnerabilities, code smells and coverage.
- Code quality goals: about 80% test coverage (currently about 81% in JaCoCo/SonarQube) and readable, maintainable code as measured by SonarQube.
- JMeter was not used; load and responsiveness are covered by automated performance tests.

**Functional testing**
- Unit and integration tests with JUnit 5 for authentication, decks, cards, reports, input handling and database persistence (H2).
- Headless UI tests with TestFX for sign-in, registration, deck search, deck creation and study mode.
- [User acceptance test cases](docs/testing/Studycard_UAT_10_Separate_Tests.xlsx) and a [heuristic usability evaluation](docs/evaluation/StudycardHeuristinenArviointi.pdf).

**Non-functional testing**
- Security tests (`SecurityTest`): SQL injection, plaintext password storage, hostile and oversized input, unsafe database configuration.
- Performance tests (`PerformanceTest`): search and sort over thousands of decks, dashboard report caching, password hashing cost, database operations and concurrent access.

**Sprint artifacts**
- Sprint planning: [Project plan](docs/planning/FlashCardsPlanRyhmä8.pdf)
- Sprint review: [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)

## 11. Sprint 8 – Documentation & Finalization
**Summary**
- Technical documentation: this README, the [architecture document](docs/diagrams/architecture.md), the [ER diagram](docs/diagrams/er-diagram.md) and the [use case diagram](docs/diagrams/use-case-diagram.md).
- User documentation: [User guide](docs/user-guide.md).
- API documentation: not applicable; Studycard is a desktop application and exposes no REST or other API.
- Final system architecture diagram: [docs/diagrams/architecture.md](docs/diagrams/architecture.md).
- Final sprint review and project closure completed.

**Finalization artifacts**
- Sprint planning: [Project plan](docs/planning/FlashCardsPlanRyhmä8.pdf)
- Sprint review: [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)
- [Heuristic evaluation document](docs/evaluation/StudycardHeuristinenArviointi.pdf)

## 12. How to Run the Project
### Prerequisites
- JDK 21 and Maven 3.9+ (only for building/running outside Docker)
- Docker (optional; runs MariaDB, and optionally the app)
- On Windows, an X server (Xming/VcXsrv) when running the app inside Docker, so the JavaFX window can be shown

The app stores data in MariaDB. If no database is reachable it automatically falls back to in-memory storage with demo accounts (`admin`/`admin1234`, `teacher`/`teacher123`, `student`/`student123`); data is then lost when the app closes.

### Option A: Docker Compose (app + MariaDB)
From repository root:
1. Start an X server (Windows: Xming/VcXsrv with default settings).
2. `docker compose up --build`

This builds the app image, starts MariaDB with `database/quizcard_app.sql`, and launches the app connected to it. Demo accounts are created because compose sets `STUDYCARD_DEMO_ACCOUNTS=true`.

Settings (optional environment variables or a `.env` file): `DB_PASSWORD` (default `example`) and `DISPLAY_SERVER` (default `host.docker.internal:0.0`, suited to Windows/macOS with an X server on the host).
Stop with `docker compose down` (add `-v` to also delete the database volume).

### Option B: Run locally (in-memory, no database)
From [app/](app):
- `mvn javafx:run`

### Option C: Run locally with the database in Docker
From repository root, start only the database:
- `docker compose up -d db`

Then run the app from [app/](app) (PowerShell):
- `$env:DB_PASSWORD="example"; $env:STUDYCARD_DEMO_ACCOUNTS="true"; mvn javafx:run`

The defaults match the compose database (`DB_URL=jdbc:mariadb://localhost:3306/quizcard_app`, `DB_USER=root`). To use your own MariaDB/MySQL instead, create the database and load the schema, then set `DB_URL`, `DB_USER` and `DB_PASSWORD`:
- `mysql -u root -p -e "CREATE DATABASE quizcard_app CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"`
- `mysql -u root -p quizcard_app < database/quizcard_app.sql`

Build the jar with `mvn clean package` (inside `app`).

### Standalone Docker image (in-memory data)
From repository root:
- `docker build -f docker/Dockerfile -t flashcard-app app`
- `docker run --rm -e DISPLAY=host.docker.internal:0.0 flashcard-app`

The image compiles the app itself; running `mvn package` first is not required.

### Kubernetes commands
- Not applicable in this repository (no Kubernetes manifests included).

### How to access the application
The application is a desktop window, not a web page. With Docker Compose or `mvn javafx:run` the Studycard window opens on your screen; when running in Docker on Windows it appears through the X server (Xming/VcXsrv). Sign in with a demo account (`student` / `student123`, `teacher` / `teacher123`, `admin` / `admin1234`) or register a new one. See the [user guide](docs/user-guide.md) for the screens.

## 13. Testing Instructions
Run from [app/](app). Database tests use an in-memory H2 database, so no MariaDB is needed:
- Unit/integration tests: `mvn test`
- Full verification + coverage: `mvn verify`
- Security-focused tests: `mvn test -Dgroups=security`
- Performance-focused tests: `mvn test -Dgroups=performance`

Coverage report:
- `app/target/site/jacoco/index.html`

Coverage target (about 80%, currently ~81% in JaCoCo/SonarQube):
- Covered: authentication and registration, deck/card/report logic, input sanitizing, password hashing, localization bundles, database persistence (H2), security and performance tests, and the main UI journeys (login, register, logout, deck search, adding a deck, study mode flip/next/previous).
- Intentionally not covered by automated tests: UI language switching on every screen and RTL layout, deck sorting/subject filter controls, deck/card form validation messages, adding cards from the study screen, the admin analytics dashboard screen, and rare database failure paths (malformed user rows, unreachable database during seeding/loading). These are verified manually through the UAT cases in `docs/testing/`.

Performance testing:
- Implemented via automated performance test scenarios in `PerformanceTest`.

## 14. Repository Structure
```
.
├── app/            Java/JavaFX application (Maven project)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/flashcards/        Core application code
│       ├── main/resources/com/flashcards/   Localization files and built-in cards (seed-cards.txt)
│       └── test/java/com/flashcards/        Automated tests
├── database/       Database schema (quizcard_app.sql)
├── docker/         Multi-stage Dockerfile (build context is app/)
├── docker-compose.yml  MariaDB + app stack
├── docs/
│   ├── planning/       Project plan and product vision
│   ├── sprint-reports/ Sprint review reports
│   ├── diagrams/       Use case, ER and architecture diagrams
│   ├── evaluation/     Heuristic usability evaluation
│   ├── testing/        User acceptance test cases
│   └── user-guide.md   End-user documentation
├── Jenkinsfile     CI pipeline definition (must stay in the repository root)
└── README.md
```

- [app/](app) – Main Java application, Maven config, source code, tests
- [database/](database) – MariaDB/MySQL schema
- [docker/](docker) – Container build definition
- [docker-compose.yml](docker-compose.yml) – Runs MariaDB and the app together
- [docs/](docs) – Planning, sprint review, diagrams, evaluation, testing and user documents
- [Jenkinsfile](Jenkinsfile) – CI pipeline definition (runs Maven in `app/`)
- `frontend`, `backend`, `k8s` – not used: the JavaFX UI and logic live in one application, and no Kubernetes manifests exist
- `tests` – automated tests live in `app/src/test/java/com/flashcards/` (Maven standard layout)

**Application code layout** (`app/src/main/java/com/flashcards/`)
- UI: `FlashcardApp` contains the JavaFX screens (login/register, deck list, study mode, admin dashboard) and wires the services together
- Services/model: `AuthService`, `DeckRepository`, `CardBank`, `ReportService`, `Database`, `Deck`, `Card`, `User`, `Role`
- Utilities: `Localization`, `InputSanitizer`, `PasswordHasher`, `DemoAccounts`

## 15. Authors
### Team members
- Artturi Maanoja
- Rafi Nadri

### Course
- Ohjelmistotuotantoprojekti 1-2/2026 Spring

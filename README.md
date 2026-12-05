# Studycard – Online Flashcard System

## 1. Project Title & Overview
Studycard is a JavaFX-based flashcard learning system developed during Ohjelmistotuotentoprojekti 1-2 Spring 2026.  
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
- Functional requirements refined from backlog items.
- Core data entities and relationships defined.
- MariaDB/MySQL schema implemented in `database/quizcard_app.sql`.
- Unit testing approach set to JUnit 5 + Maven + JaCoCo.

**Artifacts**
- [Sprint 2 Review Report](docs/sprint-reports/Team%208%20-%20Sprint%202%20Review%20Report.pdf)
- [Database schema file (quizcard_app.sql)](database/quizcard_app.sql)

**Notes**
- Use Case and ER diagrams are documented in sprint/report material and project design documentation.

## 6. Sprint 3 – UI Implementation & CI
**Summary**
- JavaFX UI screens implemented for login, deck browsing, study flow, and role-based actions.
- CI automation implemented with Jenkins.
- Coverage goals enforced through Maven + JaCoCo.

**Jenkins pipeline scope**
- Build (`mvn clean verify`)
- Test (JUnit reports)
- Coverage (JaCoCo report)
- SonarQube analysis
- Docker build/push stages

**Sprint artifacts**
- [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)

## 7. Sprint 4 – Docker Containerization
**Summary**
- Docker introduced for consistent packaging and execution.
- Application service containerized with Java 21 + JavaFX runtime dependencies.
- Dockerfile configured to run packaged app JAR.

**Containerization artifacts**
- [Application Dockerfile](docker/Dockerfile)
- [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)

**Development/testing usage**
- Build JAR with Maven, then build/run container for reproducible runtime checks.

## 8. Sprint 5 – UI Localization & Kubernetes
**Summary**
- UI localization implemented using Java `ResourceBundle`.
- Supported languages: English, Japanese, Russian, Arabic.
- Locale files maintained in `app/src/main/resources/com/flashcards/`.

**Kubernetes**
- Kubernetes deployment was evaluated as part of sprint scope.
- No production Kubernetes manifests are currently included in this repository.

**Sprint artifacts**
- [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)

## 9. Sprint 6 – Database Localization
**Summary**
- Database and application behavior validated for multilingual content handling (UTF-8 usage in app/database workflow).
- Schema and data handling reviewed for language-safe input/output.
- Localization-related validation included in test workflow.

**Sprint artifacts**
- [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)

## 10. Sprint 7 – Quality Assurance
**Summary**
- Code quality tracked with SonarQube in Jenkins pipeline.
- Functional and non-functional testing expanded.
- Security and performance-oriented tests maintained in test suite.

**Quality and testing scope**
- SonarQube static analysis
- Unit/integration-level tests with JUnit
- Coverage via JaCoCo
- Performance scenarios via `PerformanceTest` (JMeter not used in this repository)

**Sprint artifacts**
- [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)
- [User acceptance test cases](docs/testing/Studycard_UAT_10_Separate_Tests.xlsx)

## 11. Sprint 8 – Documentation & Finalization
**Summary**
- Technical documentation consolidated in repository README and sprint artifacts.
- User-facing run and test instructions finalized.
- Architecture and testing outcomes documented for final handover.
- Final sprint review and project closure completed.

**Finalization artifacts**
- [Sprint Reviews Compilation](docs/sprint-reports/StudycardSprintReviews.pdf)
- [Heuristic evaluation document](docs/evaluation/StudycardHeuristinenArviointi.pdf)

## 12. How to Run the Project
### Prerequisites
- JDK 21
- Maven 3.9+
- MariaDB/MySQL (for persistent mode)
- Docker (optional)

### Environment setup
1. Clone repository.
2. Open terminal in [app/](app).
3. Build:
   - `mvn clean package`

### Database setup (persistent mode)
From repository root:
- `mysql -u root -p -e "CREATE DATABASE quizcard_app CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"`
- `mysql -u root -p quizcard_app < database/quizcard_app.sql`

Set environment variables:
- `DB_URL`
- `DB_USER`
- `DB_PASSWORD`

### Run application
- Local run: `mvn javafx:run` (inside `app`)

### Docker commands
From repository root:
- `cd app && mvn clean package && cd ..`
- `docker build -f docker/Dockerfile -t flashcard-app app`
- `docker run --rm -e DISPLAY=host.docker.internal:0.0 flashcard-app`

### Kubernetes commands
- Not applicable in this repository (no Kubernetes manifests included).

## 13. Testing Instructions
Run from [app/](app):
- Unit/integration tests: `mvn test`
- Full verification + coverage: `mvn verify`
- Security-focused tests: `mvn test -Dgroups=security`
- Performance-focused tests: `mvn test -Dgroups=performance`

Coverage report:
- `app/target/site/jacoco/index.html`

Performance testing:
- Implemented via automated performance test scenarios in `PerformanceTest`.

## 14. Repository Structure
```
.
├── app/            Java/JavaFX application (Maven project)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/flashcards/        Core application code
│       ├── main/resources/com/flashcards/   Localization resource files
│       └── test/java/com/flashcards/        Automated tests
├── database/       Database schema (quizcard_app.sql)
├── docker/         Dockerfile (build context is app/)
├── docs/
│   ├── planning/       Project plan and product vision
│   ├── sprint-reports/ Sprint review reports
│   ├── evaluation/     Heuristic usability evaluation
│   └── testing/        User acceptance test cases
├── Jenkinsfile     CI pipeline definition (must stay in the repository root)
└── README.md
```

- [app/](app) – Main Java application, Maven config, source code, tests
- [database/](database) – MariaDB/MySQL schema
- [docker/](docker) – Container build definition
- [docs/](docs) – Planning, sprint review, evaluation and testing documents
- [Jenkinsfile](Jenkinsfile) – CI pipeline definition (runs Maven in `app/`)
- `frontend`, `backend`, `k8s` – not used: the JavaFX UI and logic live in one application, and no Kubernetes manifests exist
- `tests` – automated tests live in `app/src/test/java/com/flashcards/` (Maven standard layout)

## 15. Authors
### Team members
- Artturi Maanoja
- Rafi Nadri

### Course
- Ohjelmistotuotantoprojekti 1-2/2026 Spring

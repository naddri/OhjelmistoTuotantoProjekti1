# Multi-stage build: compiles the app with Maven, then runs it on a slim JRE.
# Build context is app/:  docker build -f docker/Dockerfile -t flashcard-app app

# ---- Stage 1: build the app jar and collect its runtime dependencies (Linux JavaFX + MariaDB driver)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline -Djavafx.platform=linux
COPY src ./src
RUN mvn -B -q package -DskipTests -Djavafx.platform=linux \
    && mvn -B -q dependency:copy-dependencies -Djavafx.platform=linux \
       -DincludeScope=runtime -DincludeGroupIds=org.openjfx -DoutputDirectory=target/javafx \
    && mvn -B -q dependency:copy-dependencies -Djavafx.platform=linux \
       -DincludeScope=runtime -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/lib

# ---- Stage 2: runtime image
FROM eclipse-temurin:21-jre

# GUI libraries (render the JavaFX window over X11) and CJK fonts for Japanese text
RUN apt-get update && apt-get install -y --no-install-recommends \
    libx11-6 libxext6 libxrender1 libxtst6 libxi6 libgtk-3-0 mesa-utils \
    fontconfig fonts-noto-cjk \
    && fc-cache -f \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY --from=build /build/target/flashcard-app-*.jar app.jar
COPY --from=build /build/target/javafx ./javafx
COPY --from=build /build/target/lib ./lib

# Default display for Windows + Xming/VcXsrv; override with -e DISPLAY=...
ENV DISPLAY=host.docker.internal:0.0

CMD ["java", \
     "--module-path", "/app/javafx", \
     "--add-modules", "javafx.controls", \
     "-Dprism.order=sw", \
     "-cp", "/app/app.jar:/app/lib/*", \
     "com.flashcards.FlashcardApp"]

# Standalone (in-memory data):
#   docker build -f docker/Dockerfile -t flashcard-app app
#   docker run --rm -e DISPLAY=host.docker.internal:0.0 flashcard-app
# With MariaDB: run `docker compose up --build` from the repository root.

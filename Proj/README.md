# Football Training Planner

Independent Spring Boot application in `Proj/`. The project scope and planned design
patterns are described in the preserved `description.txt`. The initial domain model
and Composite pattern are implemented in plain Java. Persistence mappings and API
endpoints are not implemented yet.

## Requirements

- JDK 17 (set `JAVA_HOME` to its installation directory).
- A running PostgreSQL instance and an existing database for running the application.
- Network access on the first Gradle run to download the distribution and dependencies.

The build uses Spring Boot 4.1.1, Gradle 9.7.1 with the Groovy DSL, and a Java 17
toolchain. It includes Spring Web MVC, Spring Data JPA, Validation, and the PostgreSQL
JDBC driver. All wrapper files are included; a global Gradle installation is unnecessary.

## Build and verify

Run these commands from this `Proj/` directory, using its own wrapper:

```sh
./gradlew --version
./gradlew clean build
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

The context smoke test uses the `test` profile and a test-only H2 in-memory database.
It requires no PostgreSQL server or credentials. H2 is excluded from the application
runtime and executable jar.

## Domain model and Composite

The domain classes live in `com.example.footballtrainingplanner.model`:

- `Exercise` stores an immutable library definition, including category, intensity,
  and recommended duration.
- `SessionExercise` references an `Exercise` and stores its own positive duration.
  Changing that duration does not modify the library definition or other occurrences.
- `TrainingComponent` is the Composite interface, implemented by the leaf
  `SessionExercise` and the composite `TrainingBlock`.
- `TrainingBlock` contains components, including nested blocks. Its duration is
  calculated from its children each time it is requested. Cycles are rejected.
- `TrainingSession` has a name, scheduled date and time, objective, and training
  blocks. Its duration is the sum of its blocks; an empty session or block lasts zero
  minutes.
- `TrainingPlan` contains numbered `TrainingWeek` objects, which contain sessions.
  Week numbers are relative to the plan, rather than calendar week numbers.

All durations use whole minutes. Required text must not be blank, and exercise
durations and week numbers must be positive. Collections are exposed as unmodifiable
snapshots; additions go through the owning object's methods.

These are in-memory objects without JPA annotations. Visitor statistics, CSV import,
diagram access, and SSE publishing remain for later stages.

To run only the domain unit tests:

```sh
./gradlew test --tests 'com.example.footballtrainingplanner.model.*'
```

## Run with PostgreSQL

Set these environment variables in your shell or IDE run configuration:

| Variable | Value |
| --- | --- |
| `DB_URL` | PostgreSQL JDBC URL, for example `jdbc:postgresql://localhost:5432/football_training_planner` |
| `DB_USERNAME` | Your PostgreSQL username |
| `DB_PASSWORD` | Your PostgreSQL password |

Then run:

```sh
./gradlew bootRun
```

Alternatively, run the packaged application:

```sh
java -jar build/libs/football-training-planner-0.0.1-SNAPSHOT.jar
```

Database settings are required at application startup. No PostgreSQL credentials are
stored in the project. Hibernate schema changes are disabled (`ddl-auto=none`);
database schema and persistence mappings are deferred. The server uses port 8080 by default
and has no application endpoints yet.

Import this directory's `settings.gradle` as a separate Gradle project in your IDE.
It does not include or depend on the parent Book project.

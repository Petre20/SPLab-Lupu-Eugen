# Football Training Planner

Independent Spring Boot scaffold in `Proj/`. The project scope and planned design
patterns are described in the preserved `description.txt`. No domain model, API
endpoints, or design patterns are implemented yet.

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
schema and domain implementation are deferred. The server uses port 8080 by default
and has no application endpoints yet.

Import this directory's `settings.gradle` as a separate Gradle project in your IDE.
It does not include or depend on the parent Book project.

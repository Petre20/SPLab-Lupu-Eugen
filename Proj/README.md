# Football Training Planner

Independent Spring Boot application in `Proj/`. The project scope and planned design
patterns are described in the preserved `description.txt`. The initial domain model
and Composite pattern are implemented. Both the exercise library and training plans,
weeks, sessions, and components have JPA persistence and REST APIs.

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

Integration tests use the `test` profile and a test-only H2 in-memory database in
PostgreSQL compatibility mode. They execute the same SQL schema supplied for local
PostgreSQL, then validate the JPA mapping against it. API tests start a real HTTP
server on a random port and exercise the complete controller/service/repository flow.
The tests require no PostgreSQL server or credentials. H2 is excluded from the
application runtime and executable jar. These tests do not replace verification
against a running PostgreSQL server.

## Domain model and Composite

The domain classes live in `com.example.footballtrainingplanner.model`:

- `Exercise` is a JPA entity with a generated ID, category, intensity, and recommended
  duration. Its constructor and `updateDetails` method validate the definition;
  category and intensity are stored as text rather than numeric enum positions.
- `SessionExercise` references an `Exercise` and stores its own positive duration.
  Changing that duration does not modify the library definition or other occurrences.
- `TrainingComponent` is the abstract JPA base of the Composite hierarchy, extended
  by the leaf `SessionExercise` and the composite `TrainingBlock`. A discriminator
  distinguishes the two types in the `training_components` table.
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

Updating an exercise's recommended duration does not overwrite durations already
chosen for `SessionExercise` occurrences. Each week, session, and component has one
parent. Weeks are ordered by number; sessions and components preserve insertion
order, including mixed sub-blocks and exercise occurrences. Deleting a parent removes
its subtree and preserves library exercises. Referenced library exercises cannot be
deleted until their occurrences are removed. Statistics are available for sessions,
weeks, and plans. Exercises can have an optional diagram. Training sessions start
as drafts and can be published through the API.

See [Training management](docs/training-management.md) for all endpoints, request
bodies, database setup, and a complete example.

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

Before the first run, create the tables:

1. In pgAdmin, connect to the local server using the application database role
   (`DB_USERNAME`), which should own `football_training_planner`.
2. Select the `football_training_planner` database and open its Query Tool.
3. Execute `SELECT current_database(), current_user;` and confirm the database and
   role match the application's `DB_URL` and `DB_USERNAME`.
4. Open `src/main/resources/db/exercises.sql` and execute the entire script.
5. After `exercises.sql`, execute `training.sql`, `diagrams.sql`, then
   `session-publishing.sql` from the same directory.
6. Refresh `Schemas > public > Tables` and confirm that `exercises`, `training_plans`,
   `training_weeks`, `training_sessions`, and `training_components` exist.

Execute the scripts as the application role so that it owns the tables and identity
sequences. For an existing installation, run any scripts you have yet to apply.
`session-publishing.sql` adds a status column and sets existing sessions to
`DRAFT`. The application leaves schema changes to these manual steps.

With the environment variables set in your current terminal, run:

```sh
./gradlew bootRun
```

Alternatively, run the packaged application:

```sh
java -jar build/libs/football-training-planner-0.0.1-SNAPSHOT.jar
```

Database settings are required at application startup. No PostgreSQL credentials are
stored in the project. Hibernate schema changes are disabled (`ddl-auto=none`), and
automatic SQL initialization is disabled for normal runs. The server uses port 8080
by default. Merely starting the server does not verify that the table exists; use
`GET /api/exercises` after creating it. A new database should return `[]`.

## Exercise API

| Method | Path | Success |
| --- | --- | --- |
| POST | `/api/exercises` | `201 Created`, exercise body, and `Location` header |
| GET | `/api/exercises` | `200 OK`, list ordered by ID |
| GET | `/api/exercises/{id}` | `200 OK`, exercise body |
| PUT | `/api/exercises/{id}` | `200 OK`, updated exercise body |
| DELETE | `/api/exercises/{id}` | `204 No Content` |

POST and PUT require all five fields. Names must contain non-whitespace characters
and be at most 255 characters long; descriptions must not be blank. Durations must
be positive whole minutes. Enum values are case-sensitive strings:

- Category: `TECHNICAL`, `TACTICAL`, `PHYSICAL`, `RECOVERY`.
- Intensity: `LOW`, `MEDIUM`, `HIGH`.

Invalid requests return `400 Bad Request`; unknown exercise IDs return `404 Not
Found` for GET, PUT, and DELETE. Errors use JSON Problem Details, with an `errors`
map for field validation failures. PUT updates an existing exercise and does not
create one when the ID is unknown. Deleting an exercise used in a training block
returns `409 Conflict` and preserves the exercise.

Create an exercise:

```sh
curl -i -X POST http://localhost:8080/api/exercises \
  -H 'Content-Type: application/json' \
  -d '{"name":"Passing","description":"Passing in pairs","category":"TECHNICAL","recommendedDurationMinutes":10,"intensity":"MEDIUM"}'
```

List exercises:

```sh
curl -i http://localhost:8080/api/exercises
```

The following examples use ID `1`; replace it with the ID returned by POST:

```sh
curl -i http://localhost:8080/api/exercises/1

curl -i -X PUT http://localhost:8080/api/exercises/1 \
  -H 'Content-Type: application/json' \
  -d '{"name":"Passing","description":"Passing in groups","category":"TECHNICAL","recommendedDurationMinutes":15,"intensity":"HIGH"}'

curl -i -X DELETE http://localhost:8080/api/exercises/1
```

Import this directory's `settings.gradle` as a separate Gradle project in your IDE.
It does not include or depend on the parent Book project.

## Import exercises from CSV

Save the following as a UTF-8 file named `exercises.csv`. The header is required,
and columns must be in the order shown. Use commas as separators and quote fields
that contain commas, line breaks, or double quotes. Escape a quote as `""`.

```csv
name,description,category,recommendedDurationMinutes,intensity
Passing,"Pass in pairs, then switch sides",TECHNICAL,10,MEDIUM
Cool down,Stretch after training,RECOVERY,5,LOW
```

Upload it as multipart form data in the `file` field:

```sh
curl -i http://localhost:8080/api/exercises/import -F 'file=@exercises.csv'
```

A processed file returns `200 OK` with `importedCount` and an `errors` array.
Each error has a `row` number and a `messages` array. The header counts as
row 1, and a quoted value spanning several lines stays in the same CSV record.
Rows that pass validation are created as new exercises. Invalid rows are skipped.
A malformed CSV or incorrect header returns `400 Bad Request` before any
exercises are saved.

## Exercise diagrams

Each exercise can have one PNG or JPEG diagram. Uploads are limited to 1 MiB and
4 million pixels. The server validates the image contents and chooses the response
media type from the image.

Use an existing exercise ID in these commands:

```sh
curl -i -X PUT http://localhost:8080/api/exercises/1/diagram -F 'file=@diagram.png'
curl -o downloaded-diagram.png http://localhost:8080/api/exercises/1/diagram
curl -i -X DELETE http://localhost:8080/api/exercises/1/diagram
```

PUT uploads or replaces the diagram and returns `204`. GET returns the image
bytes, and DELETE removes the diagram and returns `204`. GET and DELETE return
`404` if there is no diagram. Invalid image content returns `400`. Use a matching
extension when saving a downloaded JPEG.

Set `DIAGRAM_DIRECTORY` to choose a writable storage directory. The default is
`var/diagrams` relative to the application working directory. PostgreSQL stores
the file reference. Keep the directory together with the database when backing up
or moving the application.

The storage Proxy keeps the 16 most recently read images in memory in each application
instance. Replacing or deleting diagrams clears the old entries and cleans up old
files after the database commits. Deleting the exercise through the API also removes
its diagram.

## Exercise library web page

Open [Exercises](http://localhost:8080/) after starting the application. Use the
page to add, edit, search, filter, or delete exercises, import a CSV, and manage
exercise diagrams. The CSV import dialog includes a downloadable template and
shows skipped rows with their validation errors.

## Training plans web page

Open [Training Plans](http://localhost:8080/training-plans.html) from the navigation.
Create a plan, add weeks and scheduled sessions, and build each session with blocks,
sub-blocks, and exercises from the library. Adjust exercise durations and use
**Publish** when a session is ready.

## Training statistics web page

Open [Statistics](http://localhost:8080/statistics.html) from the navigation.
Choose a plan to view its totals, then select a week or session for a more specific
report. Each report shows total minutes, exercise uses, and time by category.

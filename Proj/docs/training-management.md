# Training management

This feature persists the existing Composite domain model and exposes CRUD APIs for
plans, weeks, scheduled sessions, blocks, and exercise occurrences. It uses the
existing Java 17, JPA, Validation, and Web dependencies.

## Local PostgreSQL setup

The exercise library must already be configured. In pgAdmin, connect to
`football_training_planner` as the application role specified by `DB_USERNAME`.
Verify the connection with:

```sql
SELECT current_database(), current_user;
```

Execute `src/main/resources/db/exercises.sql` if the exercise table is absent, then
execute `src/main/resources/db/training.sql` and `src/main/resources/db/session-publishing.sql`
in that order. Keep the tables owned
by the application role. Creating a table as an administrator does not automatically
give the application role access to that table.

The new script creates `training_plans`, `training_weeks`, `training_sessions`, and
`training_components`, with foreign keys, positive-value checks, and unique week
numbers within each plan. It does not modify existing exercises or grant privileges
to other roles. Hibernate remains configured with `ddl-auto=none`, and automatic SQL
initialization remains disabled for normal runs. No credentials belong in these files.

Start the application from `Proj/`, in a terminal configured with Java 17 and
`DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`:

```sh
./gradlew bootRun
```

Check `GET /api/training-plans`: it should return `200 OK` and initially `[]`.
Application startup alone does not check the existence or privileges of every table.

## API

All paths below start with `/api`. POST creates a resource and returns `201 Created`,
its body, and a `Location` header pointing to its GET endpoint. PUT requires the
complete request body and updates an existing resource. DELETE returns `204 No
Content`. GET and PUT return `200 OK`.

| Resource | POST and collection GET | Individual GET, PUT, DELETE |
| --- | --- | --- |
| Plan | `/training-plans` | `/training-plans/{id}` |
| Week | `/training-plans/{planId}/weeks` | `/training-weeks/{id}` |
| Session | `/training-weeks/{weekId}/sessions` | `/training-sessions/{id}` |
| Root block | `/training-sessions/{sessionId}/blocks` | `/training-blocks/{id}` |
| Sub-block | POST `/training-blocks/{blockId}/blocks` | `/training-blocks/{id}` |
| Exercise occurrence | POST `/training-blocks/{blockId}/exercises` | `/session-exercises/{id}` |

Sub-blocks and exercise occurrences are listed in their parent block's `components`
array. Plan responses include weeks, sessions, root blocks, and the complete component
tree. Session responses include `status` and the computed `durationMinutes`. Every component has
`id`, `type` (`BLOCK` or `EXERCISE`), `name`, `durationMinutes`, `exerciseId`, and
`components`. For a block, `exerciseId` is null; for an occurrence, `components` is
empty. An occurrence's ID is different from the library exercise ID it references.

Request bodies:

| Resource | JSON example |
| --- | --- |
| Plan | `{"name":"Preseason"}` |
| Week | `{"weekNumber":1}` |
| Session | `{"name":"Passing session","scheduledAt":"2026-12-15T18:00:00","objective":"Improve accuracy"}` |
| Block or sub-block | `{"name":"Technical drills"}` |
| Exercise occurrence | `{"exerciseId":1,"durationMinutes":12}` |

Week numbers are positive and relative to their plan. Session dates and times use
local ISO date-time values without a timezone. Required text cannot be blank; plan,
session, and block names have a 255-character maximum. Durations are positive whole
minutes. Only blocks can contain children; new children are appended to their parent.

Errors use JSON Problem Details:

- `400 Bad Request`: invalid or incomplete data, malformed dates or IDs.
- `404 Not Found`: missing resource, missing parent or library exercise, or use of
  an occurrence ID as a block ID (or the reverse).
- `409 Conflict`: duplicate week number within a plan, deletion of a referenced
  library exercise, or another database integrity conflict.

## Session publishing

New and existing sessions start as `DRAFT` after the publishing schema is applied.
To publish a session, send a POST request with its ID and an empty body.

```sh
curl -i -X POST http://localhost:8080/api/training-sessions/1/publish
```

The endpoint returns `200 OK` with the session and its `PUBLISHED` status. Repeating
the request keeps the session published. A missing session returns `404 Not Found`.
Published sessions can still be edited, and editing does not reset their status.

## Training statistics

Use any of these endpoints to calculate statistics from the saved training tree.

| Scope | Endpoint |
| --- | --- |
| Session | `GET /api/training-sessions/{id}/statistics` |
| Week | `GET /api/training-weeks/{id}/statistics` |
| Plan | `GET /api/training-plans/{id}/statistics` |

```json
{
  "totalDurationMinutes": 20,
  "exerciseCount": 2,
  "durationMinutesByCategory": {
    "TECHNICAL": 12,
    "TACTICAL": 0,
    "PHYSICAL": 0,
    "RECOVERY": 8
  }
}
```

The Visitor traverses plans, weeks, sessions, and nested blocks through their
`accept` methods. Each exercise occurrence contributes its chosen duration and
the current category of its library exercise. Reusing an exercise counts each
occurrence separately. Empty structures return zeros for all fields and categories.
A missing plan, week, or session returns `404 Not Found`.

## Example

Create a plan:

```sh
curl -i -X POST http://localhost:8080/api/training-plans \
  -H 'Content-Type: application/json' -d '{"name":"Preseason"}'
```

Use the returned plan ID instead of `1` below:

```sh
curl -i -X POST http://localhost:8080/api/training-plans/1/weeks \
  -H 'Content-Type: application/json' -d '{"weekNumber":1}'
```

Use the returned week ID for the session:

```sh
curl -i -X POST http://localhost:8080/api/training-weeks/1/sessions \
  -H 'Content-Type: application/json' \
  -d '{"name":"Passing session","scheduledAt":"2026-12-15T18:00:00","objective":"Improve accuracy"}'
```

Use the returned session ID to create a root block:

```sh
curl -i -X POST http://localhost:8080/api/training-sessions/1/blocks \
  -H 'Content-Type: application/json' -d '{"name":"Technical drills"}'
```

Use the returned block ID and an existing library exercise ID:

```sh
curl -i -X POST http://localhost:8080/api/training-blocks/1/exercises \
  -H 'Content-Type: application/json' -d '{"exerciseId":1,"durationMinutes":12}'
```

Add a sub-block using `POST /api/training-blocks/{blockId}/blocks`, then add its
exercises in the same way. Read the session or plan again to see the nested structure
and calculated duration. Replace every example ID with the actual returned ID.

## Design and verification

`TrainingComponent` is now an abstract JPA entity rather than an interface. The
Composite operations remain `getName()` and `getDurationMinutes()`. Single-table
inheritance stores `TrainingBlock` and `SessionExercise` rows together, allowing a
block to preserve a mixed list of both child types through one relationship.

Relations have one parent, and domain methods reject shared ownership and cycles.
Weeks are sorted by number. An internal position field preserves insertion order for
sessions, root blocks, and mixed components; removals update the remaining positions.
Relationships use orphan removal and cascading inside the training hierarchy.
References to library exercises do not cascade: deleting a plan preserves exercises.
Changing a recommendation does not overwrite the duration of an existing occurrence.

Responses are built from DTOs inside service transactions. Parent relationships and
Hibernate proxies are not serialized, and Open EntityManager in View stays disabled.

Run the full build from `Proj/`:

```sh
./gradlew clean build
```

Tests execute the SQL scripts in H2 PostgreSQL mode, validate JPA mappings, reload
the Composite tree from storage, and call the real HTTP API on a random port. They
cover CRUD, independent durations, stable ordering, cascading removal, missing
resources, invalid inputs, duplicate weeks, and protection of referenced exercises.
H2 verification does not replace checking the supplied scripts on local PostgreSQL.

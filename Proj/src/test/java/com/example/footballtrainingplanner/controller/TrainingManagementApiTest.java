package com.example.footballtrainingplanner.controller;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Stream;

import com.example.footballtrainingplanner.repository.ExerciseRepository;
import com.example.footballtrainingplanner.repository.TrainingPlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:trainingapi;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class TrainingManagementApiTest {

    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static final String MISSING_ID = "9223372036854775807";

    @Value("${local.server.port}") private int port;
    @Autowired private ObjectMapper json;
    @Autowired private TrainingPlanRepository plans;
    @Autowired private ExerciseRepository exercises;
    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        plans.deleteAll();
        exercises.deleteAll();
    }

    @Test
    void createsReloadsAndEditsTheEntireTrainingHierarchy() throws Exception {
        Fixture f = fixture();
        long first = post("/training-blocks/" + f.block() + "/exercises", occurrence(f.exercise(), 7));
        long nested = post("/training-blocks/" + f.block() + "/blocks", Map.of("name", "Nested"));
        post("/training-blocks/" + nested + "/exercises", occurrence(f.exercise(), 12));
        long last = post("/training-blocks/" + f.block() + "/exercises", occurrence(f.exercise(), 5));

        JsonNode block = get("/training-blocks/" + f.block());
        assertEquals(24, block.get("durationMinutes").asInt());
        assertEquals(first, block.get("components").get(0).get("id").asLong());
        assertEquals(nested, block.get("components").get(1).get("id").asLong());
        assertEquals(last, block.get("components").get(2).get("id").asLong());
        assertEquals("EXERCISE", get("/session-exercises/" + first).get("type").asString());

        assertEquals(200, send("PUT", "/session-exercises/" + first, occurrence(f.exercise(), 9)).statusCode());
        assertEquals(200, send("PUT", "/training-blocks/" + nested, Map.of("name", "Technical drills")).statusCode());
        assertEquals(200, send("PUT", "/training-sessions/" + f.session(), sessionRequest("Evening session")).statusCode());
        assertEquals(200, send("PUT", "/training-weeks/" + f.week(), Map.of("weekNumber", 2)).statusCode());
        assertEquals(200, send("PUT", "/training-weeks/" + f.week(), Map.of("weekNumber", 2)).statusCode());
        assertEquals(200, send("PUT", "/training-plans/" + f.plan(), Map.of("name", "Updated plan")).statusCode());

        JsonNode plan = get("/training-plans/" + f.plan());
        assertEquals("Updated plan", plan.get("name").asString());
        JsonNode week = plan.get("weeks").get(0);
        assertEquals(2, week.get("weekNumber").asInt());
        assertEquals(f.plan(), week.get("planId").asLong());
        JsonNode session = week.get("sessions").get(0);
        assertEquals("Evening session", session.get("name").asString());
        assertEquals("2026-12-15T18:00:00", session.get("scheduledAt").asString());
        assertEquals("Improve accuracy", session.get("objective").asString());
        assertEquals(26, session.get("durationMinutes").asInt());
        assertEquals("Technical drills", session.get("blocks").get(0).get("components").get(1).get("name").asString());
        assertEquals(1, get("/training-plans").size());
        assertEquals(1, get("/training-plans/" + f.plan() + "/weeks").size());
        assertEquals(1, get("/training-weeks/" + f.week() + "/sessions").size());
        assertEquals(1, get("/training-sessions/" + f.session() + "/blocks").size());
        assertEquals(10, get("/exercises/" + f.exercise()).get("recommendedDurationMinutes").asInt());
    }

    @ParameterizedTest
    @ValueSource(strings = {"plan", "week", "session", "block", "sub-block", "occurrence"})
    void deletesOnlyTheRequestedSubtreeAndKeepsTheLibrary(String target) throws Exception {
        Fixture f = fixture();
        long nested = post("/training-blocks/" + f.block() + "/blocks", Map.of("name", "Nested"));
        long leaf = post("/training-blocks/" + nested + "/exercises", occurrence(f.exercise(), 7));
        post("/training-blocks/" + f.block() + "/exercises", occurrence(f.exercise(), 4));
        String path = switch (target) {
            case "plan" -> "/training-plans/" + f.plan();
            case "week" -> "/training-weeks/" + f.week();
            case "session" -> "/training-sessions/" + f.session();
            case "block" -> "/training-blocks/" + f.block();
            case "sub-block" -> "/training-blocks/" + nested;
            default -> "/session-exercises/" + leaf;
        };

        HttpResponse<String> deleted = send("DELETE", path, null);
        assertEquals(204, deleted.statusCode());
        assertTrue(deleted.body().isEmpty());
        assertEquals(404, send("GET", path, null).statusCode());
        assertEquals(200, send("GET", "/exercises/" + f.exercise(), null).statusCode());
        int remaining = switch (target) {
            case "sub-block" -> 2;
            case "occurrence" -> 3;
            default -> 0;
        };
        assertEquals(remaining, jdbc.queryForObject("SELECT COUNT(*) FROM training_components", Integer.class));
        if (target.equals("sub-block") || target.equals("occurrence")) {
            assertEquals(4, get("/training-sessions/" + f.session()).get("durationMinutes").asInt());
        }
        if (!target.equals("plan")) {
            assertEquals(200, send("GET", "/training-plans/" + f.plan(), null).statusCode());
        }
    }

    @Test
    void rejectsDeletingAReferencedLibraryExerciseAndAllowsItAfterDetaching() throws Exception {
        Fixture f = fixture();
        long occurrence = post("/training-blocks/" + f.block() + "/exercises", occurrence(f.exercise(), 8));

        assertEquals(409, send("DELETE", "/exercises/" + f.exercise(), null).statusCode());
        assertEquals(200, send("GET", "/exercises/" + f.exercise(), null).statusCode());
        assertEquals(204, send("DELETE", "/session-exercises/" + occurrence, null).statusCode());
        assertEquals(204, send("DELETE", "/exercises/" + f.exercise(), null).statusCode());
        assertEquals(0, get("/training-sessions/" + f.session()).get("durationMinutes").asInt());
    }

    @Test
    void rejectsDuplicateWeeksWithinAPlanButAllowsTheNumberInAnotherPlan() throws Exception {
        Fixture f = fixture();
        assertEquals(409, send("POST", "/training-plans/" + f.plan() + "/weeks", Map.of("weekNumber", 1)).statusCode());
        long second = post("/training-plans/" + f.plan() + "/weeks", Map.of("weekNumber", 2));
        assertEquals(409, send("PUT", "/training-weeks/" + second, Map.of("weekNumber", 1)).statusCode());
        assertEquals(2, get("/training-weeks/" + second).get("weekNumber").asInt());
        long otherPlan = post("/training-plans", Map.of("name", "Other"));
        post("/training-plans/" + otherPlan + "/weeks", Map.of("weekNumber", 1));
        assertEquals(2, get("/training-plans/" + f.plan() + "/weeks").size());
    }

    @Test
    void missingExerciseReferencesAndWrongComponentTypesReturnNotFound() throws Exception {
        Fixture f = fixture();
        String path = "/training-blocks/" + f.block() + "/exercises";
        assertEquals(404, send("POST", path, occurrence(Long.MAX_VALUE, 8)).statusCode());
        long leaf = post(path, occurrence(f.exercise(), 8));
        JsonNode original = get("/session-exercises/" + leaf);
        assertEquals(404, send("PUT", "/session-exercises/" + leaf, occurrence(Long.MAX_VALUE, 9)).statusCode());
        assertEquals(original, get("/session-exercises/" + leaf));
        assertEquals(404, send("GET", "/training-blocks/" + leaf, null).statusCode());
        assertEquals(404, send("GET", "/session-exercises/" + f.block(), null).statusCode());
        assertEquals(404, send("POST", "/training-blocks/" + leaf + "/blocks", Map.of("name", "Invalid parent")).statusCode());
    }

    @Test
    void preservesOrderAfterRemovingAndAddingRootBlocksAndSessions() throws Exception {
        Fixture f = fixture();
        long nextBlock = post("/training-sessions/" + f.session() + "/blocks", Map.of("name", "Recovery"));
        assertEquals(204, send("DELETE", "/training-blocks/" + f.block(), null).statusCode());
        long lastBlock = post("/training-sessions/" + f.session() + "/blocks", Map.of("name", "Finishing"));
        JsonNode blocks = get("/training-sessions/" + f.session() + "/blocks");
        assertEquals(nextBlock, blocks.get(0).get("id").asLong());
        assertEquals(lastBlock, blocks.get(1).get("id").asLong());

        long nextSession = post("/training-weeks/" + f.week() + "/sessions", sessionRequest("Recovery"));
        assertEquals(204, send("DELETE", "/training-sessions/" + f.session(), null).statusCode());
        long lastSession = post("/training-weeks/" + f.week() + "/sessions", sessionRequest("Finishing"));
        JsonNode sessions = get("/training-weeks/" + f.week() + "/sessions");
        assertEquals(nextSession, sessions.get(0).get("id").asLong());
        assertEquals(lastSession, sessions.get(1).get("id").asLong());
    }

    @ParameterizedTest
    @ValueSource(strings = {"training-plans", "training-weeks", "training-sessions", "training-blocks", "session-exercises"})
    void returnsNotFoundForUnknownResources(String resource) throws Exception {
        String path = "/" + resource + "/" + MISSING_ID;
        Object body = switch (resource) {
            case "training-weeks" -> Map.of("weekNumber", 1);
            case "training-sessions" -> sessionRequest("Passing");
            case "session-exercises" -> occurrence(1, 10);
            default -> Map.of("name", "Name");
        };
        assertEquals(404, send("GET", path, null).statusCode());
        assertEquals(404, send("PUT", path, body).statusCode());
        assertEquals(404, send("DELETE", path, null).statusCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"week", "session", "block", "sub-block", "occurrence"})
    void creationRequiresAnExistingParent(String resource) throws Exception {
        String path = switch (resource) {
            case "week" -> "/training-plans/" + MISSING_ID + "/weeks";
            case "session" -> "/training-weeks/" + MISSING_ID + "/sessions";
            case "block" -> "/training-sessions/" + MISSING_ID + "/blocks";
            case "sub-block" -> "/training-blocks/" + MISSING_ID + "/blocks";
            default -> "/training-blocks/" + MISSING_ID + "/exercises";
        };
        Object body = switch (resource) {
            case "week" -> Map.of("weekNumber", 1);
            case "session" -> sessionRequest("Passing");
            case "occurrence" -> occurrence(1, 10);
            default -> Map.of("name", "Name");
        };
        assertEquals(404, send("POST", path, body).statusCode());
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void invalidInputDoesNotChangeTheExistingPlan(String resource, Object request) throws Exception {
        Fixture f = fixture();
        JsonNode before = get("/training-plans/" + f.plan());
        String path = switch (resource) {
            case "plan" -> "/training-plans";
            case "week" -> "/training-plans/" + f.plan() + "/weeks";
            case "session" -> "/training-weeks/" + f.week() + "/sessions";
            case "block" -> "/training-sessions/" + f.session() + "/blocks";
            default -> "/training-blocks/" + f.block() + "/exercises";
        };

        HttpResponse<String> response = send("POST", path, request);
        assertEquals(400, response.statusCode());
        assertEquals(400, json.readTree(response.body()).get("status").asInt());
        assertEquals(before, get("/training-plans/" + f.plan()));
    }

    @Test
    void invalidUpdateDoesNotPartiallyEditASession() throws Exception {
        Fixture f = fixture();
        JsonNode before = get("/training-sessions/" + f.session());
        assertEquals(400, send("PUT", "/training-sessions/" + f.session(),
                Map.of("name", "Changed", "scheduledAt", "2026-12-16T18:00:00", "objective", " ")).statusCode());
        assertEquals(before, get("/training-sessions/" + f.session()));
    }

    @Test
    void calculatesStatisticsForEachScopeUsingNestedOccurrencesAndTheirOwnDurations() throws Exception {
        Fixture f = fixture();
        String rootBlock = "/training-blocks/" + f.block();
        post(rootBlock + "/exercises", occurrence(f.exercise(), 7));
        long nested = post(rootBlock + "/blocks", Map.of("name", "Nested"));
        long repeated = post("/training-blocks/" + nested + "/exercises", occurrence(f.exercise(), 12));
        long recovery = post("/exercises", Map.of("name", "Stretching", "description", "Cool down",
                "category", "RECOVERY", "recommendedDurationMinutes", 10, "intensity", "LOW"));
        post(rootBlock + "/exercises", occurrence(recovery, 5));

        long otherSession = post("/training-weeks/" + f.week() + "/sessions", sessionRequest("Extra practice"));
        long otherBlock = post("/training-sessions/" + otherSession + "/blocks", Map.of("name", "Passing"));
        post("/training-blocks/" + otherBlock + "/exercises", occurrence(f.exercise(), 3));

        long otherWeek = post("/training-plans/" + f.plan() + "/weeks", Map.of("weekNumber", 2));
        long recoverySession = post("/training-weeks/" + otherWeek + "/sessions", sessionRequest("Recovery"));
        long recoveryBlock = post("/training-sessions/" + recoverySession + "/blocks", Map.of("name", "Recovery"));
        post("/training-blocks/" + recoveryBlock + "/exercises", occurrence(recovery, 9));

        String sessionStats = "/training-sessions/" + f.session() + "/statistics";
        assertStatistics(get(sessionStats), 24, 3, 19, 5);
        assertStatistics(get("/training-weeks/" + f.week() + "/statistics"), 27, 4, 22, 5);
        assertStatistics(get("/training-plans/" + f.plan() + "/statistics"), 36, 5, 22, 14);

        assertEquals(200, send("PUT", "/session-exercises/" + repeated, occurrence(f.exercise(), 15)).statusCode());
        assertStatistics(get(sessionStats), 27, 3, 22, 5);
    }

    @Test
    void returnsZeroStatisticsAtEachLevelOfAnEmptyHierarchy() throws Exception {
        long plan = post("/training-plans", Map.of("name", "Empty"));
        long week = post("/training-plans/" + plan + "/weeks", Map.of("weekNumber", 1));
        long session = post("/training-weeks/" + week + "/sessions", sessionRequest("Empty practice"));

        assertStatistics(get("/training-plans/" + plan + "/statistics"), 0, 0, 0, 0);
        assertStatistics(get("/training-weeks/" + week + "/statistics"), 0, 0, 0, 0);
        assertStatistics(get("/training-sessions/" + session + "/statistics"), 0, 0, 0, 0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"training-plans", "training-weeks", "training-sessions"})
    void returnsNotFoundForStatisticsOfAnUnknownResource(String resource) throws Exception {
        var response = send("GET", "/" + resource + "/" + MISSING_ID + "/statistics", null);
        assertEquals(404, response.statusCode());
        assertEquals(404, json.readTree(response.body()).get("status").asInt());
    }

    private void assertStatistics(JsonNode actual, int total, int count, int technical, int recovery) {
        assertEquals(total, actual.get("totalDurationMinutes").asLong());
        assertEquals(count, actual.get("exerciseCount").asLong());
        assertEquals(json.valueToTree(Map.of("TECHNICAL", technical, "TACTICAL", 0,
                        "PHYSICAL", 0, "RECOVERY", recovery)),
                actual.get("durationMinutesByCategory"));
    }

    @Test
    void publishesADraftAndPreservesItsStatusAfterRepeatCallsAndEdits() throws Exception {
        Fixture f = fixture();
        String path = "/training-sessions/" + f.session();
        assertEquals("DRAFT", get(path).get("status").asString());

        var first = send("POST", path + "/publish", null);
        assertEquals(200, first.statusCode(), first.body());
        JsonNode published = json.readTree(first.body());
        assertEquals(f.session(), published.get("id").asLong());
        assertEquals("PUBLISHED", published.get("status").asString());
        assertEquals(1, published.get("blocks").size());
        assertEquals(published, get(path));

        var repeated = send("POST", path + "/publish", null);
        assertEquals(200, repeated.statusCode());
        assertEquals(published, json.readTree(repeated.body()));

        var edit = send("PUT", path, sessionRequest("Updated practice"));
        assertEquals(200, edit.statusCode());
        JsonNode stored = get(path);
        assertEquals("Updated practice", stored.get("name").asString());
        assertEquals("PUBLISHED", stored.get("status").asString());
        assertEquals(stored, get("/training-weeks/" + f.week() + "/sessions").get(0));
    }

    @Test
    void publishingAnUnknownSessionReturnsNotFound() throws Exception {
        var response = send("POST", "/training-sessions/" + MISSING_ID + "/publish", null);
        assertEquals(404, response.statusCode());
        assertEquals(404, json.readTree(response.body()).get("status").asInt());
    }

    private Fixture fixture() throws Exception {
        long exercise = post("/exercises", Map.of("name", "Passing", "description", "Pairs", "category", "TECHNICAL",
                "recommendedDurationMinutes", 10, "intensity", "MEDIUM"));
        long plan = post("/training-plans", Map.of("name", "Preseason"));
        long week = post("/training-plans/" + plan + "/weeks", Map.of("weekNumber", 1));
        long session = post("/training-weeks/" + week + "/sessions", sessionRequest("Passing"));
        long block = post("/training-sessions/" + session + "/blocks", Map.of("name", "Main"));
        return new Fixture(exercise, plan, week, session, block);
    }

    private long post(String path, Object body) throws Exception {
        HttpResponse<String> response = send("POST", path, body);
        assertEquals(201, response.statusCode(), response.body());
        String location = response.headers().firstValue("Location").orElseThrow();
        assertTrue(location.startsWith("/api/"));
        assertEquals(200, send("GET", location.substring(4), null).statusCode());
        return json.readTree(response.body()).get("id").asLong();
    }

    private JsonNode get(String path) throws Exception {
        HttpResponse<String> response = send("GET", path, null);
        assertEquals(200, response.statusCode(), response.body());
        return json.readTree(response.body());
    }

    private HttpResponse<String> send(String method, String path, Object body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api" + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static Map<String, Object> sessionRequest(String name) {
        return Map.of("name", name, "scheduledAt", "2026-12-15T18:00:00", "objective", "Improve accuracy");
    }

    private static Map<String, Object> occurrence(long exerciseId, int duration) {
        return Map.of("exerciseId", exerciseId, "durationMinutes", duration);
    }

    private static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("plan", Map.of("name", " ")),
                Arguments.of("plan", Map.of("name", "x".repeat(256))),
                Arguments.of("week", Map.of("weekNumber", 0)),
                Arguments.of("week", Map.of("weekNumber", -1)),
                Arguments.of("week", Map.of()),
                Arguments.of("session", Map.of()),
                Arguments.of("session", Map.of("name", "Passing", "scheduledAt", "invalid", "objective", "Accuracy")),
                Arguments.of("session", Map.of("name", "Passing", "scheduledAt", "2026-12-15T18:00:00", "objective", " ")),
                Arguments.of("block", Map.of("name", " ")),
                Arguments.of("block", Map.of("name", "x".repeat(256))),
                Arguments.of("occurrence", occurrence(1, 0)),
                Arguments.of("occurrence", occurrence(1, -1)),
                Arguments.of("occurrence", occurrence(0, 10)),
                Arguments.of("occurrence", Map.of("exerciseId", 1)),
                Arguments.of("occurrence", Map.of("durationMinutes", 10))
        );
    }

    private record Fixture(long exercise, long plan, long week, long session, long block) {
    }
}

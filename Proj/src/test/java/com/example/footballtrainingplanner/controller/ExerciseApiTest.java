package com.example.footballtrainingplanner.controller;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import com.example.footballtrainingplanner.repository.ExerciseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.diagrams.directory=build/test-diagrams")
@ActiveProfiles("test")
class ExerciseApiTest {

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private ExerciseRepository repository;

    @BeforeEach
    void clearExercises() {
        // HTTP requests commit on the server thread, so clean up explicitly.
        repository.deleteAll();
    }

    @Test
    void createsListsReadsUpdatesAndDeletesAnExercise() throws Exception {
        HttpResponse<String> emptyList = send("GET", "", null);
        assertEquals(200, emptyList.statusCode());
        assertEquals(0, json.readTree(emptyList.body()).size());

        HttpResponse<String> created = send("POST", "", json.writeValueAsString(validRequest()));
        assertEquals(201, created.statusCode());
        JsonNode body = json.readTree(created.body());
        long id = body.get("id").asLong();
        assertTrue(id > 0);
        assertEquals("/api/exercises/" + id, created.headers().firstValue("Location").orElseThrow());
        assertEquals("TECHNICAL", body.get("category").asString());

        HttpResponse<String> read = send("GET", "/" + id, null);
        assertEquals(200, read.statusCode());
        assertEquals(body, json.readTree(read.body()));

        HttpResponse<String> list = send("GET", "", null);
        assertEquals(200, list.statusCode());
        assertEquals(1, json.readTree(list.body()).size());
        assertEquals(body, json.readTree(list.body()).get(0));

        Map<String, Object> replacement = new LinkedHashMap<>();
        replacement.put("name", "Recovery");
        replacement.put("description", "Stretching after training");
        replacement.put("category", "RECOVERY");
        replacement.put("recommendedDurationMinutes", 5);
        replacement.put("intensity", "LOW");
        HttpResponse<String> updated = send("PUT", "/" + id, json.writeValueAsString(replacement));
        assertEquals(200, updated.statusCode());
        JsonNode updatedBody = json.readTree(updated.body());
        assertEquals(id, updatedBody.get("id").asLong());
        assertEquals("Recovery", updatedBody.get("name").asString());
        assertEquals("Stretching after training", updatedBody.get("description").asString());
        assertEquals("RECOVERY", updatedBody.get("category").asString());
        assertEquals(5, updatedBody.get("recommendedDurationMinutes").asInt());
        assertEquals("LOW", updatedBody.get("intensity").asString());
        assertEquals(updatedBody, json.readTree(send("GET", "/" + id, null).body()));
        assertEquals(1, repository.count());

        HttpResponse<String> deleted = send("DELETE", "/" + id, null);
        assertEquals(204, deleted.statusCode());
        assertTrue(deleted.body().isEmpty());
        assertEquals(404, send("GET", "/" + id, null).statusCode());
        assertEquals(0, json.readTree(send("GET", "", null).body()).size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "PUT", "DELETE"})
    void returnsNotFoundForAnUnknownExercise(String method) throws Exception {
        String request = method.equals("PUT") ? json.writeValueAsString(validRequest()) : null;
        HttpResponse<String> response = send(method, "/9223372036854775807", request);

        assertEquals(404, response.statusCode());
        assertEquals(404, json.readTree(response.body()).get("status").asInt());
        assertTrue(json.readTree(response.body()).get("detail").asString().contains("was not found"));
    }

    @ParameterizedTest(name = "{0} = {1}")
    @MethodSource("invalidFields")
    void rejectsInvalidFieldsWithoutPersistingAnExercise(String field, Object value) throws Exception {
        Map<String, Object> request = validRequest();
        request.put(field, value);

        HttpResponse<String> response = send("POST", "", json.writeValueAsString(request));

        assertEquals(400, response.statusCode());
        assertEquals(400, json.readTree(response.body()).get("status").asInt());
        assertEquals(0, repository.count());
    }

    @Test
    void reportsAllMissingRequiredFields() throws Exception {
        HttpResponse<String> response = send("POST", "", "{}");

        assertEquals(400, response.statusCode());
        JsonNode errors = json.readTree(response.body()).get("errors");
        assertTrue(errors.has("name"));
        assertTrue(errors.has("description"));
        assertTrue(errors.has("category"));
        assertTrue(errors.has("recommendedDurationMinutes"));
        assertTrue(errors.has("intensity"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{invalid", ""})
    void rejectsMalformedOrMissingJson(String body) throws Exception {
        assertEquals(400, send("POST", "", body).statusCode());
    }

    @Test
    void rejectsNonNumericIds() throws Exception {
        assertEquals(400, send("GET", "/abc", null).statusCode());
    }

    @Test
    void invalidUpdateLeavesTheStoredExerciseUnchanged() throws Exception {
        HttpResponse<String> created = send("POST", "", json.writeValueAsString(validRequest()));
        JsonNode original = json.readTree(created.body());
        long id = original.get("id").asLong();
        Map<String, Object> invalid = validRequest();
        invalid.put("name", "Changed name");
        invalid.put("recommendedDurationMinutes", 0);

        assertEquals(400, send("PUT", "/" + id, json.writeValueAsString(invalid)).statusCode());
        assertEquals(original, json.readTree(send("GET", "/" + id, null).body()));
        assertEquals(1, repository.count());
    }

    private static final String CSV_HEADER =
            "name,description,category,recommendedDurationMinutes,intensity\r\n";

    @Test
    void importsUtf8CsvWithQuotedCommasQuotesAndLineBreaks() throws Exception {
        String csv = "\uFEFF" + CSV_HEADER
                + "Pasă,\"Pairs, then \"\"switch\"\"\r\nRepeat\",TECHNICAL,10,MEDIUM\r\n";
        var response = uploadCsv(csv);

        assertEquals(200, response.statusCode(), response.body());
        assertEquals(1, json.readTree(response.body()).get("importedCount").asInt());
        assertEquals(0, json.readTree(response.body()).get("errors").size());
        var saved = repository.findAll().get(0);
        assertEquals("Pasă", saved.getName());
        assertEquals("Pairs, then \"switch\"\r\nRepeat", saved.getDescription());
    }

    @Test
    void importsValidRowsAndReportsInvalidRecordsInOrder() throws Exception {
        var response = uploadCsv(CSV_HEADER
                + "Passing,Pairs,TECHNICAL,7,LOW\r\n"
                + ",Missing name,TECHNICAL,0,MEDIUM\r\n"
                + "Recovery,Stretching,RECOVERY,5,LOW\r\n"
                + "Unknown,Description,OTHER,8,HIGH\r\n"
                + "Incomplete,Description,TACTICAL,6\r\n");
        assertEquals(200, response.statusCode(), response.body());
        var result = json.readTree(response.body());
        assertEquals(2, result.get("importedCount").asInt());
        var errors = result.get("errors");
        assertEquals(3, errors.size());
        assertEquals(3, errors.get(0).get("row").asLong());
        assertEquals(2, errors.get(0).get("messages").size());
        assertEquals(5, errors.get(1).get("row").asLong());
        assertEquals(6, errors.get(2).get("row").asLong());
        assertEquals(2, repository.count());
    }

    @Test
    void rejectsWrongHeaderWithoutWritingAnything() throws Exception {
        var response = uploadCsv("name,description,type,recommendedDurationMinutes,intensity\r\n"
                + "Passing,Pairs,TECHNICAL,7,LOW\r\n");
        assertEquals(400, response.statusCode(), response.body());
        assertEquals(0, repository.count());
    }

    @Test
    void rejectsMalformedCsvEvenAfterAValidRecord() throws Exception {
        var response = uploadCsv(CSV_HEADER
                + "Passing,Pairs,TECHNICAL,7,LOW\r\n"
                + "Broken,\"Unterminated description,RECOVERY,5,LOW");
        assertEquals(400, response.statusCode(), response.body());
        assertEquals(0, repository.count());
    }

    private HttpResponse<String> uploadCsv(String csv) throws Exception {
        String boundary = "ExerciseImportTestBoundary";
        String multipart = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"exercises.csv\"\r\n"
                + "Content-Type: text/csv\r\n\r\n"
                + csv + "\r\n--" + boundary + "--\r\n";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/exercises/import"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofString(multipart))
                .build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void uploadsReplacesAndDeletesADiagram() throws Exception {
        long id = createExerciseForDiagram();
        String path = "/" + id + "/diagram";
        byte[] png = imageBytes("png", 0x223344);
        byte[] jpeg = imageBytes("jpeg", 0xff0000);

        assertEquals(404, send("GET", path, null).statusCode());
        assertEquals(204, uploadDiagram(path, png).statusCode());
        var firstFile = diagramFile(id);
        assertTrue(Files.exists(firstFile));
        var read = readDiagram(path);
        assertEquals(200, read.statusCode());
        assertEquals("image/png", read.headers().firstValue("Content-Type").orElseThrow());
        assertArrayEquals(png, read.body());

        assertEquals(400, uploadDiagram(path, "not an image".getBytes(StandardCharsets.UTF_8)).statusCode());
        assertArrayEquals(png, readDiagram(path).body());
        assertEquals(204, uploadDiagram(path, jpeg).statusCode());
        assertFalse(Files.exists(firstFile));
        var secondFile = diagramFile(id);
        read = readDiagram(path);
        assertEquals("image/jpeg", read.headers().firstValue("Content-Type").orElseThrow());
        assertArrayEquals(jpeg, read.body());

        assertEquals(204, send("DELETE", path, null).statusCode());
        assertFalse(Files.exists(secondFile));
        assertEquals(404, send("GET", path, null).statusCode());
        assertEquals(404, send("DELETE", path, null).statusCode());
    }

    @Test
    void deletingAnExerciseAlsoRemovesItsDiagramFile() throws Exception {
        long id = createExerciseForDiagram();
        assertEquals(204, uploadDiagram("/" + id + "/diagram", imageBytes("png", 0)).statusCode());
        var file = diagramFile(id);

        assertEquals(204, send("DELETE", "/" + id, null).statusCode());
        assertFalse(Files.exists(file));
        assertEquals(404, send("GET", "/" + id + "/diagram", null).statusCode());
    }

    @Test
    void rejectsDiagramsExceedingThePixelLimitAndUploadsForMissingExercises() throws Exception {
        long id = createExerciseForDiagram();
        var oversized = new BufferedImage(2001, 2000, BufferedImage.TYPE_INT_RGB);
        var output = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(oversized, "png", output));
        assertEquals(400, uploadDiagram("/" + id + "/diagram", output.toByteArray()).statusCode());
        assertEquals(404, send("GET", "/" + id + "/diagram", null).statusCode());
        assertEquals(404, uploadDiagram("/9223372036854775807/diagram", imageBytes("png", 0)).statusCode());
    }

    private long createExerciseForDiagram() throws Exception {
        var response = send("POST", "", json.writeValueAsString(validRequest()));
        assertEquals(201, response.statusCode());
        return json.readTree(response.body()).get("id").asLong();
    }

    private Path diagramFile(long id) {
        return Path.of("build/test-diagrams", repository.findById(id).orElseThrow().getDiagramKey().toString());
    }

    private byte[] imageBytes(String format, int rgb) throws Exception {
        var image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, rgb);
        var output = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(image, format, output));
        return output.toByteArray();
    }

    private HttpResponse<byte[]> readDiagram(String path) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/exercises" + path))
                .timeout(Duration.ofSeconds(10)).build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofByteArray());
    }

    private HttpResponse<String> uploadDiagram(String path, byte[] bytes) throws Exception {
        String boundary = "ExerciseDiagramBoundary";
        String start = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"diagram.png\"\r\n"
                + "Content-Type: application/octet-stream\r\n\r\n";
        var body = HttpRequest.BodyPublishers.concat(HttpRequest.BodyPublishers.ofString(start),
                HttpRequest.BodyPublishers.ofByteArray(bytes),
                HttpRequest.BodyPublishers.ofString("\r\n--" + boundary + "--\r\n"));
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/exercises" + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .PUT(body)
                .build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/exercises" + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        return CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static Map<String, Object> validRequest() {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("name", "Passing");
        request.put("description", "Passing in pairs");
        request.put("category", "TECHNICAL");
        request.put("recommendedDurationMinutes", 10);
        request.put("intensity", "MEDIUM");
        return request;
    }

    private static Stream<Arguments> invalidFields() {
        return Stream.of(
                Arguments.of("name", null),
                Arguments.of("name", ""),
                Arguments.of("name", " \t\n"),
                Arguments.of("name", "x".repeat(256)),
                Arguments.of("description", null),
                Arguments.of("description", ""),
                Arguments.of("description", " \t\n"),
                Arguments.of("category", null),
                Arguments.of("category", "UNKNOWN"),
                Arguments.of("category", 0),
                Arguments.of("recommendedDurationMinutes", null),
                Arguments.of("recommendedDurationMinutes", 0),
                Arguments.of("recommendedDurationMinutes", -1),
                Arguments.of("recommendedDurationMinutes", 1.5),
                Arguments.of("intensity", null),
                Arguments.of("intensity", "UNKNOWN"),
                Arguments.of("intensity", 0)
        );
    }
}

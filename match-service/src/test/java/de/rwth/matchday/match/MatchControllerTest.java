/**package de.rwth.matchday.match;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-End-Tests: komplette Anwendung, echter Server auf zufaelligem Port,
 * keine Mocks. Alle Aufrufe laufen ueber HTTP.
 */
/**@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MatchControllerTest {

    private static final String TEAM_ID = "11111111-1111-1111-1111-111111111111";
    private static final Pattern UUID_PATTERN = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final Pattern ID_FIELD = Pattern.compile("\"id\"\\s*:\\s*\"(" + UUID_PATTERN.pattern() + ")\"");

    // Stub des Player-Service: echter HTTP-Server, den PlayerClient wirklich anspricht
    private static HttpServer playerService;
    private static int playerServicePort;

    @BeforeAll
    static void startPlayerService() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                byte[] body = "[{\"id\":1,\"name\":\"Alice\",\"active\":true},{\"id\":3,\"name\":\"Carol\",\"active\":true}]"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                try (var out = exchange.getResponseBody()) {
                    out.write(body);
                }
            });
            server.start();
            playerService = server;
            playerServicePort = server.getAddress().getPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void playerServiceUrl(DynamicPropertyRegistry registry) {
        // Wert wird erst beim Start des Kontexts ausgelesen, wenn @BeforeAll gelaufen ist
        registry.add("player.service.url", () -> "http://127.0.0.1:" + playerServicePort);
    }

    @AfterAll
    static void stopPlayerService() {
        if (playerService != null) {
            playerService.stop(0);
        }
    }

    @Value("${local.server.port}")
    int port;

    // Ein Client, HTTP/1.1, mit Wiederverwendung der Verbindung
    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    // ---------- Helfer ----------

    private HttpResponse<String> http(String method, String path, String json) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (json == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json));
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String q(String s) {
        return s == null ? "null" : "\"" + s + "\"";
    }

    private static String createJson(String opponent, String date, String teamId, String venue, String format) {
        return "{\"opponent\":%s,\"date\":%s,\"teamId\":%s,\"venue\":%s,\"format\":%s}"
                .formatted(q(opponent), q(date), q(teamId), q(venue), q(format));
    }

    private static String validCreateJson() {
        return createJson("TTC Aachen", "2026-11-12", TEAM_ID, "HOME", "SIX_PLAYER");
    }


    private String createMatch() throws Exception {
        var response = http("POST", "/matches", validCreateJson());
        assertEquals(201, response.statusCode(), response.body());
        return firstId(response.body());
    }

    private String addIndividualMatch(String matchId) throws Exception {
        var response = http("POST", "/matches/" + matchId + "/addIndividualMatch",
                "{\"type\":\"SINGLE\",\"ownPlayers\":[\"" + UUID.randomUUID() + "\"],"
                        + "\"OpponentPlayers\":[\"Max Mustermann\"],\"setScores\":[]}");
        assertEquals(200, response.statusCode(), response.body());
        return firstId(response.body());
    }

    private static String firstId(String body) {
        Matcher m = ID_FIELD.matcher(body);
        assertTrue(m.find(), "Keine id in: " + body);
        return m.group(1);
    }

    private void assertCreateRejected(String json) throws Exception {
        assertEquals(400, http("POST", "/matches", json).statusCode());
    }

    // ---------- Create ----------

    @Test
    void createReturnsCreatedMatch() throws Exception {
        var response = http("POST", "/matches", validCreateJson());

        assertEquals(201, response.statusCode(), response.body()); // braucht @ResponseStatus(CREATED)
        assertTrue(response.body().contains("\"opponent\":\"TTC Aachen\""));
        assertTrue(response.body().contains("\"venue\":\"HOME\""));
        assertTrue(response.body().contains(TEAM_ID));
        assertTrue(response.body().contains("2026-11-12"));
    }

    @Test
    void createWithBlankOpponentIsRejected() throws Exception {
        assertCreateRejected(createJson("", "2026-11-12", TEAM_ID, "HOME", "SIX_PLAYER"));
    }

    @Test
    void createWithMissingDateIsRejected() throws Exception {
        assertCreateRejected(createJson("TTC Aachen", null, TEAM_ID, "HOME", "SIX_PLAYER"));
    }

    @Test
    void createWithMissingTeamIdIsRejected() throws Exception {
        assertCreateRejected(createJson("TTC Aachen", "2026-11-12", null, "HOME", "SIX_PLAYER"));
    }

    @Test
    void createWithInvalidVenueIsRejected() throws Exception {
        assertCreateRejected(createJson("TTC Aachen", "2026-11-12", TEAM_ID, "NEUTRAL", "SIX_PLAYER"));
    }

    @Test
    void createWithInvalidFormatIsRejected() throws Exception {
        assertCreateRejected(createJson("TTC Aachen", "2026-11-12", TEAM_ID, "HOME", "FIVE_PLAYER"));
    }

    @Test
    void createWithInvalidUuidIsRejected() throws Exception {
        assertCreateRejected(createJson("TTC Aachen", "2026-11-12", "not-a-uuid", "HOME", "SIX_PLAYER"));
    }

    @Test
    void createWithMalformedJsonIsRejected() throws Exception {
        assertCreateRejected("{not json");
    }

    // ---------- Get / Delete ----------

    @Test
    void createdMatchCanBeRetrieved() throws Exception {
        String id = createMatch();

        var response = http("GET", "/matches/" + id, null);

        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.body().contains(id));
        assertTrue(response.body().contains("\"opponent\":\"TTC Aachen\""));
    }

    @Test
    void getWithInvalidIdIsRejected() throws Exception {
        assertEquals(400, http("GET", "/matches/abc", null).statusCode());
    }

    @Test
    void getUnknownMatchReturnsNotFound() throws Exception {
        // braucht @RestControllerAdvice, das die "nicht gefunden"-Exception auf 404 abbildet
        assertEquals(404, http("GET", "/matches/" + UUID.randomUUID(), null).statusCode());
    }

    @Test
    void deletedMatchIsGone() throws Exception {
        String id = createMatch();

        var deleted = http("DELETE", "/matches/" + id, null);
        assertEquals(200, deleted.statusCode(), deleted.body());
        assertTrue(deleted.body().contains(id));

        assertEquals(404, http("GET", "/matches/" + id, null).statusCode());
    }

    // ---------- Update ----------

    @Test
    void updateChangesOpponentAndVenue() throws Exception {
        String id = createMatch();

        var updated = http("PUT", "/matches/" + id,
                "{\"opponent\":\"TTC Koeln\",\"venue\":\"AWAY\",\"matches\":[]}");
        assertEquals(200, updated.statusCode(), updated.body());

        var retrieved = http("GET", "/matches/" + id, null);
        assertTrue(retrieved.body().contains("\"opponent\":\"TTC Koeln\""));
        assertTrue(retrieved.body().contains("\"venue\":\"AWAY\""));
    }

    @Test
    void updateWithoutMatchesListWorks() throws Exception {
        String id = createMatch();

        // schlaegt ohne Null-Check im Record (kompakter Konstruktor) fehl
        var response = http("PUT", "/matches/" + id, "{\"opponent\":\"TTC Koeln\"}");

        assertEquals(200, response.statusCode(), response.body());
    }

    @Test
    void updateWithInvalidStatusIsRejected() throws Exception {
        String id = createMatch();
        assertEquals(400, http("PUT", "/matches/" + id,
                "{\"matchStatus\":\"RUNNING\",\"matches\":[]}").statusCode());
    }

    @Test
    void updateWithEmptyOpponentIsRejected() throws Exception {
        String id = createMatch();
        assertEquals(400, http("PUT", "/matches/" + id,
                "{\"opponent\":\"\",\"matches\":[]}").statusCode());
    }

    @Test
    void updateUnknownMatchReturnsNotFound() throws Exception {
        assertEquals(404, http("PUT", "/matches/" + UUID.randomUUID(),
                "{\"opponent\":\"TTC Koeln\",\"matches\":[]}").statusCode());
    }

    // ---------- Cancel / Walkover ----------

    @Test
    void cancelMarksMatchAsCancelled() throws Exception {
        String id = createMatch();

        var cancelled = http("PUT", "/matches/" + id + "/cancel", null);

        assertEquals(200, cancelled.statusCode(), cancelled.body());
        assertTrue(cancelled.body().contains("CANCELLED"), cancelled.body());
        assertTrue(http("GET", "/matches/" + id, null).body().contains("CANCELLED"));
    }

    @Test
    void walkoverSetsResult() throws Exception {
        String id = createMatch();

        var response = http("PUT", "/matches/" + id + "/walkover/OWN_WIN", null);

        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.body().contains("OWN_WIN"), response.body());
        assertTrue(response.body().contains("WALKOVER"), response.body());
    }

    @Test
    void walkoverWithUnknownResultIsRejected() throws Exception {
        String id = createMatch();
        assertEquals(400, http("PUT", "/matches/" + id + "/walkover/BANANA", null).statusCode());
    }

    // ---------- Einzelspiele ----------

    @Test
    void individualMatchCanBeAddedAndAppearsInMatch() throws Exception {
        String matchId = createMatch();
        String individualId = addIndividualMatch(matchId);

        var retrieved = http("GET", "/matches/" + matchId, null);

        assertEquals(200, retrieved.statusCode());
        assertTrue(retrieved.body().contains(individualId), retrieved.body());
        assertTrue(retrieved.body().contains("Max Mustermann"));
    }

    @Test
    void addIndividualMatchWithInvalidTypeIsRejected() throws Exception {
        String matchId = createMatch();
        assertEquals(400, http("POST", "/matches/" + matchId + "/addIndividualMatch",
                "{\"type\":\"TRIPLE\",\"ownPlayers\":[\"" + UUID.randomUUID() + "\"]}").statusCode());
    }

    @Test
    void addIndividualMatchWithoutOwnPlayersIsRejected() throws Exception {
        String matchId = createMatch();
        assertEquals(400, http("POST", "/matches/" + matchId + "/addIndividualMatch",
                "{\"type\":\"SINGLE\"}").statusCode());
    }

    @Test
    void addIndividualMatchToUnknownMatchReturnsNotFound() throws Exception {
        assertEquals(404, http("POST", "/matches/" + UUID.randomUUID() + "/addIndividualMatch",
                "{\"type\":\"SINGLE\",\"ownPlayers\":[\"" + UUID.randomUUID() + "\"]}").statusCode());
    }

    @Test
    void setScoresAreStoredOnIndividualMatch() throws Exception {
        String matchId = createMatch();
        String individualId = addIndividualMatch(matchId);

        var response = http("PUT", "/matches/" + matchId + "/setScore/" + individualId,
                "{\"setScores\":[\"11:5\",\"11:7\",\"11:9\"]}"); // Format "11:5" anpassen, falls SetScore.parse anders erwartet

        assertEquals(200, response.statusCode(), response.body());
        assertTrue(http("GET", "/matches/" + matchId, null).body().contains("11:5"));
    }

    @Test
    void setScoresWithEmptyListIsRejected() throws Exception {
        String matchId = createMatch();
        String individualId = addIndividualMatch(matchId);

        assertEquals(400, http("PUT", "/matches/" + matchId + "/setScore/" + individualId,
                "{\"setScores\":[]}").statusCode());
    }
}
**/
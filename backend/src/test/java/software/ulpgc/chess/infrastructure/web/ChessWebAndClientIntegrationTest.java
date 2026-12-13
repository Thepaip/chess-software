package software.ulpgc.chess.infrastructure.web;

import com.google.gson.Gson;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.application.dto.JoinRoomResult;
import software.ulpgc.chess.application.service.ChessApplicationService;
import software.ulpgc.chess.domain.service.MoveValidator;
import software.ulpgc.chess.infrastructure.client.ChessHttpClient;
import software.ulpgc.chess.infrastructure.io.GameSummaryExporter;
import software.ulpgc.chess.infrastructure.persistence.InMemoryRoomRepository;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class ChessWebAndClientIntegrationTest {
    private Javalin app;
    private String baseUrl;
    private final Gson gson = GsonFactory.create();

    @TempDir
    Path tempDir;

    @BeforeEach
    void startServer() {
        WebSocketRoomEventPublisher publisher = new WebSocketRoomEventPublisher(gson);
        ChessApplicationService service = new ChessApplicationService(
                new InMemoryRoomRepository(), publisher, new MoveValidator()
        );
        JavalinChessController controller = new JavalinChessController(
                service, service, publisher, new GameSummaryExporter(), gson, "test-node-1"
        );
        app = controller.createApp().start(0);
        baseUrl = "http://localhost:" + app.port();
    }

    @AfterEach
    void stopServer() {
        if (app != null) {
            app.stop();
        }
    }

    @Test
    void shouldHandleRestEndpointsErrorsAndHttpClientSummary() throws Exception {
        HttpClient rawClient = HttpClient.newHttpClient();

        // 1. Crear sala (HTTP 201)
        HttpResponse<String> createResp = rawClient.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/rooms"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("{\"roomName\":\"Copa IS2\",\"creatorName\":\"Ana\",\"preferredColor\":\"WHITE\"}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(201, createResp.statusCode());
        assertEquals("test-node-1", createResp.headers().firstValue("X-Node").orElse(""));
        String roomId = gson.fromJson(createResp.body(), JoinRoomResult.class).room().roomId();

        // 2. Consulta de sala inexistente -> HTTP 404
        HttpResponse<String> notFoundResp = rawClient.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/rooms/NOEXISTE")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(404, notFoundResp.statusCode());

        // 3. Cliente HTTP Kata 3: consulta /api/rooms y guarda resumen UTF-8 con Gson
        Path summaryFile = tempDir.resolve("rooms-summary.json");
        ChessHttpClient chessClient = new ChessHttpClient(Duration.ofSeconds(3));
        ChessHttpClient.RoomsSummary summary = chessClient.fetchRoomsAndSaveSummary(baseUrl, summaryFile);

        assertEquals(1, summary.totalRooms());
        assertTrue(summary.roomIds().contains(roomId));
        assertEquals("test-node-1", summary.handledByNode());
        assertTrue(Files.readString(summaryFile, StandardCharsets.UTF_8).contains(roomId));
    }
}
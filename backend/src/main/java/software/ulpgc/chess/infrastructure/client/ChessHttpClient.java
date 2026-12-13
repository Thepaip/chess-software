package software.ulpgc.chess.infrastructure.client;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import software.ulpgc.chess.application.dto.RoomSnapshot;
import software.ulpgc.chess.infrastructure.web.GsonFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

public class ChessHttpClient {
    private final HttpClient httpClient;
    private final Gson gson;
    private final Duration timeout;

    public ChessHttpClient(Duration timeout) {
        this.timeout = timeout;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .build();
        this.gson = GsonFactory.create();
    }

    public record RoomsSummary(int totalRooms, List<String> roomIds, String handledByNode) {}

    public RoomsSummary fetchRoomsAndSaveSummary(String baseUrl, Path outputJsonPath) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/rooms"))
                .timeout(timeout)
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw new IllegalStateException("Tiempo de espera agotado al consultar " + baseUrl, e);
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            throw new IllegalStateException("Error de conexión con el servidor en " + baseUrl, e);
        }

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("Error HTTP " + response.statusCode() + ": " + response.body());
        }

        List<RoomSnapshot> rooms;
        try {
            Type listType = new TypeToken<List<RoomSnapshot>>() {}.getType();
            rooms = gson.fromJson(response.body(), listType);
        } catch (JsonSyntaxException e) {
            throw new IllegalStateException("Respuesta JSON inválida recibida del servidor", e);
        }

        String node = response.headers().firstValue("X-Node").orElse("desconocido");
        List<String> ids = rooms.stream().map(RoomSnapshot::roomId).toList();
        RoomsSummary summary = new RoomsSummary(rooms.size(), ids, node);

        try {
            Files.writeString(outputJsonPath, gson.toJson(summary), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo escribir el resumen JSON en " + outputJsonPath, e);
        }

        return summary;
    }
}
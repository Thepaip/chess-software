package software.ulpgc.chess.infrastructure.web;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.application.dto.*;
import software.ulpgc.chess.application.port.in.GameCommandUseCase;
import software.ulpgc.chess.application.port.in.GameQueryUseCase;
import software.ulpgc.chess.domain.service.DomainException;
import software.ulpgc.chess.infrastructure.io.GameSummaryExporter;
import software.ulpgc.chess.infrastructure.persistence.PersistenceException;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class JavalinChessController {
    private final GameCommandUseCase commandUseCase;
    private final GameQueryUseCase queryUseCase;
    private final WebSocketRoomEventPublisher wsPublisher;
    private final GameSummaryExporter summaryExporter;
    private final Gson gson;
    private final String nodeName;

    public JavalinChessController(
            GameCommandUseCase commandUseCase,
            GameQueryUseCase queryUseCase,
            WebSocketRoomEventPublisher wsPublisher,
            GameSummaryExporter summaryExporter,
            Gson gson,
            String nodeName
    ) {
        this.commandUseCase = commandUseCase;
        this.queryUseCase = queryUseCase;
        this.wsPublisher = wsPublisher;
        this.summaryExporter = summaryExporter;
        this.gson = gson;
        this.nodeName = nodeName;
    }

    public Javalin createApp() {
        Javalin app = Javalin.create(config ->
                config.bundledPlugins.enableCors(cors -> cors.addRule(it -> it.anyHost()))
        );

        app.before(ctx -> ctx.header("X-Node", nodeName));

        app.get("/health", ctx -> sendJson(ctx, 200, Map.of(
                "status", "UP",
                "node", nodeName
        )));

        app.get("/api/rooms", ctx -> sendJson(ctx, 200, queryUseCase.listRooms()));

        app.post("/api/rooms", ctx -> {
            CreateRoomBody body = parseBody(ctx, CreateRoomBody.class);
            JoinRoomResult result = commandUseCase.createRoom(
                    new CreateRoomCommand(body.roomName(), body.creatorName(), body.preferredColor())
            );
            sendJson(ctx, 201, result);
        });

        app.get("/api/rooms/{id}", ctx -> sendJson(ctx, 200, queryUseCase.getRoom(ctx.pathParam("id"))));

        app.post("/api/rooms/{id}/join", ctx -> {
            JoinRoomBody body = parseBody(ctx, JoinRoomBody.class);
            JoinRoomResult result = commandUseCase.joinRoom(new JoinRoomCommand(ctx.pathParam("id"), body.playerName()));
            sendJson(ctx, 200, result);
        });

        app.post("/api/rooms/{id}/moves", ctx -> {
            MoveBody body = parseBody(ctx, MoveBody.class);
            RoomSnapshot updated = commandUseCase.makeMove(
                    new MakeMoveCommand(ctx.pathParam("id"), body.playerName(), body.from(), body.to(), body.promotion())
            );
            sendJson(ctx, 200, updated);
        });

        app.post("/api/rooms/{id}/chat", ctx -> {
            ChatBody body = parseBody(ctx, ChatBody.class);
            ChatMessage chat = commandUseCase.sendChatMessage(
                    new SendChatCommand(ctx.pathParam("id"), body.sender(), body.message())
            );
            sendJson(ctx, 201, chat);
        });

        app.get("/api/rooms/{id}/export", ctx -> {
            RoomSnapshot snapshot = queryUseCase.getRoom(ctx.pathParam("id"));
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            summaryExporter.exportToStream(snapshot, buffer);
            ctx.status(200)
                    .contentType("text/plain; charset=utf-8")
                    .result(buffer.toString(StandardCharsets.UTF_8));
        });

        app.ws("/ws/rooms/{id}", ws -> {
            ws.onConnect(ctx -> {
                String roomId = ctx.pathParam("id");
                wsPublisher.subscribe(roomId, ctx);
                ctx.send(gson.toJson(Map.of("type", "ROOM_UPDATED", "payload", queryUseCase.getRoom(roomId))));
            });
            ws.onClose(ctx -> wsPublisher.unsubscribe(ctx.pathParam("id"), ctx));
            ws.onError(ctx -> wsPublisher.unsubscribe(ctx.pathParam("id"), ctx));
        });

        app.exception(JsonSyntaxException.class, (e, ctx) ->
                sendJson(ctx, 400, Map.of("error", "Cuerpo JSON mal formado: " + e.getMessage())));

        app.exception(DomainException.class, (e, ctx) -> {
            int status = e.getMessage() != null && e.getMessage().toLowerCase().contains("no encontrada") ? 404 : 400;
            sendJson(ctx, status, Map.of("error", e.getMessage()));
        });

        app.exception(PersistenceException.class, (e, ctx) ->
                sendJson(ctx, 500, Map.of("error", "Error de persistencia: " + e.getMessage())));

        return app;
    }

    private <T> T parseBody(Context ctx, Class<T> clazz) {
        String raw = ctx.body();
        if (raw == null || raw.isBlank()) {
            throw new DomainException("El cuerpo de la petición JSON no puede estar vacío");
        }
        T parsed = gson.fromJson(raw, clazz);
        if (parsed == null) {
            throw new DomainException("No se pudo interpretar el JSON recibido");
        }
        return parsed;
    }

    private void sendJson(Context ctx, int status, Object payload) {
        ctx.status(status)
                .contentType("application/json")
                .result(gson.toJson(payload));
    }

    private record CreateRoomBody(String roomName, String creatorName, String preferredColor) {}
    private record JoinRoomBody(String playerName) {}
    private record MoveBody(String playerName, String from, String to, String promotion) {}
    private record ChatBody(String sender, String message) {}
}
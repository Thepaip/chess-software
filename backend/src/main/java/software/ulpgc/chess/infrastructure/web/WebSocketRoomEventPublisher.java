package software.ulpgc.chess.infrastructure.web;

import com.google.gson.Gson;
import io.javalin.websocket.WsContext;
import software.ulpgc.chess.application.dto.ChatMessage;
import software.ulpgc.chess.application.dto.RoomSnapshot;
import software.ulpgc.chess.application.port.out.RoomEventPublisher;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class WebSocketRoomEventPublisher implements RoomEventPublisher {
    private final Map<String, Set<WsContext>> roomSubscribers = new ConcurrentHashMap<>();
    private final Gson gson;

    public WebSocketRoomEventPublisher(Gson gson) {
        this.gson = gson;
    }

    public void subscribe(String roomId, WsContext ctx) {
        roomSubscribers.computeIfAbsent(roomId.toUpperCase(), k -> ConcurrentHashMap.newKeySet()).add(ctx);
    }

    public void unsubscribe(String roomId, WsContext ctx) {
        Set<WsContext> subscribers = roomSubscribers.get(roomId.toUpperCase());
        if (subscribers != null) {
            subscribers.remove(ctx);
        }
    }

    @Override
    public void publishRoomUpdated(RoomSnapshot snapshot) {
        broadcast(snapshot.roomId(), Map.of("type", "ROOM_UPDATED", "payload", snapshot));
    }

    @Override
    public void publishChatMessage(ChatMessage chatMessage) {
        broadcast(chatMessage.roomId(), Map.of("type", "CHAT_MESSAGE", "payload", chatMessage));
    }

    private void broadcast(String roomId, Object envelope) {
        Set<WsContext> subscribers = roomSubscribers.get(roomId.toUpperCase());
        if (subscribers == null || subscribers.isEmpty()) {
            return;
        }
        String json = gson.toJson(envelope);
        subscribers.removeIf(ctx -> !ctx.session.isOpen());
        for (WsContext ctx : subscribers) {
            ctx.send(json);
        }
    }
}
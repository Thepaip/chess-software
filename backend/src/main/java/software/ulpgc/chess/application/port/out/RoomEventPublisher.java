package software.ulpgc.chess.application.port.out;

import software.ulpgc.chess.application.dto.ChatMessage;
import software.ulpgc.chess.application.dto.RoomSnapshot;

public interface RoomEventPublisher {
    void publishRoomUpdated(RoomSnapshot snapshot);
    void publishChatMessage(ChatMessage chatMessage);
}
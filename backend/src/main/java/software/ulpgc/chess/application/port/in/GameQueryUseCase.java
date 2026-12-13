package software.ulpgc.chess.application.port.in;

import software.ulpgc.chess.application.dto.RoomSnapshot;

import java.util.List;

public interface GameQueryUseCase {
    RoomSnapshot getRoom(String roomId);
    List<RoomSnapshot> listRooms();
}
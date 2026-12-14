package software.ulpgc.chess.application.port.out;

import software.ulpgc.chess.domain.model.Move;
import software.ulpgc.chess.domain.model.Room;

import java.util.List;
import java.util.Optional;

public interface RoomRepository {
    void save(Room room);
    Optional<Room> findById(String roomId);
    List<Room> findAll();
    void saveMove(String roomId, int moveNumber, Move move, String fenAfter);
}
package software.ulpgc.chess.infrastructure.persistence;

import software.ulpgc.chess.application.port.out.RoomRepository;
import software.ulpgc.chess.domain.model.Move;
import software.ulpgc.chess.domain.model.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryRoomRepository implements RoomRepository {
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();

    @Override
    public void save(Room room) {
        rooms.put(room.getId(), room);
    }

    @Override
    public Optional<Room> findById(String roomId) {
        return Optional.ofNullable(rooms.get(roomId));
    }

    @Override
    public List<Room> findAll() {
        return new ArrayList<>(rooms.values());
    }

    @Override
    public void saveMove(String roomId, int moveNumber, Move move, String fenAfter) {
        // En memoria el historial completo ya se mantiene dentro del agregado Room
    }
}
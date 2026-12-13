package software.ulpgc.chess.infrastructure.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.chess.application.port.out.RoomRepository;
import software.ulpgc.chess.domain.model.Move;
import software.ulpgc.chess.domain.model.Room;

import java.util.List;
import java.util.Optional;

public class LoggingRoomRepositoryDecorator implements RoomRepository {
    private static final Logger log = LoggerFactory.getLogger(LoggingRoomRepositoryDecorator.class);
    private final RoomRepository wrapped;

    public LoggingRoomRepositoryDecorator(RoomRepository wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public void save(Room room) {
        log.info("[Repo] Guardando sala {} (estado={})", room.getId(), room.getGame().getStatus());
        wrapped.save(room);
    }

    @Override
    public Optional<Room> findById(String roomId) {
        return wrapped.findById(roomId);
    }

    @Override
    public List<Room> findAll() {
        return wrapped.findAll();
    }

    @Override
    public void saveMove(String roomId, int moveNumber, Move move, String fenAfter) {
        log.info("[Repo] Persistiendo jugada #{} ({}) en sala {}", moveNumber, move.notation(), roomId);
        wrapped.saveMove(roomId, moveNumber, move, fenAfter);
    }
}
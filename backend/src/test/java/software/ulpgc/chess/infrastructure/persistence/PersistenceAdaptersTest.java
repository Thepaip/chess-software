package software.ulpgc.chess.infrastructure.persistence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.application.dto.CreateRoomCommand;
import software.ulpgc.chess.application.dto.JoinRoomCommand;
import software.ulpgc.chess.application.dto.MakeMoveCommand;
import software.ulpgc.chess.application.dto.RoomSnapshot;
import software.ulpgc.chess.application.port.out.RoomEventPublisher;
import software.ulpgc.chess.application.port.out.RoomRepository;
import software.ulpgc.chess.application.service.ChessApplicationService;
import software.ulpgc.chess.domain.service.MoveValidator;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PersistenceAdaptersTest {

    @TempDir
    Path tempDir;

    private ChessApplicationService buildService(RoomRepository repository) {
        RoomEventPublisher noopPublisher = new RoomEventPublisher() {
            @Override public void publishRoomUpdated(RoomSnapshot snapshot) {}
            @Override public void publishChatMessage(software.ulpgc.chess.application.dto.ChatMessage msg) {}
        };
        return new ChessApplicationService(
                new LoggingRoomRepositoryDecorator(repository),
                noopPublisher,
                new MoveValidator()
        );
    }

    @Test
    void shouldPersistAndCompareSqliteWithInMemoryAdapter() {
        Path dbFile = tempDir.resolve("chess-kata6.db");
        JdbcRoomRepository sqliteRepo = new JdbcRoomRepository("jdbc:sqlite:" + dbFile.toAbsolutePath(), null, null);
        sqliteRepo.initializeSchema();

        ChessApplicationService sqliteService = buildService(sqliteRepo);
        ChessApplicationService memoryService = buildService(new InMemoryRoomRepository());

        String sqliteRoomId = sqliteService.createRoom(new CreateRoomCommand("Partida SQLite", "Ana", "WHITE")).room().roomId();
        sqliteService.joinRoom(new JoinRoomCommand(sqliteRoomId, "Luis"));
        sqliteService.makeMove(new MakeMoveCommand(sqliteRoomId, "Ana", "e2", "e4", null));

        String memRoomId = memoryService.createRoom(new CreateRoomCommand("Partida Memoria", "Ana", "WHITE")).room().roomId();
        memoryService.joinRoom(new JoinRoomCommand(memRoomId, "Luis"));
        memoryService.makeMove(new MakeMoveCommand(memRoomId, "Ana", "e2", "e4", null));

        RoomSnapshot fromSqlite = sqliteService.getRoom(sqliteRoomId);
        RoomSnapshot fromMemory = memoryService.getRoom(memRoomId);

        assertEquals(fromMemory.fen(), fromSqlite.fen());
        assertEquals(fromMemory.currentTurn(), fromSqlite.currentTurn());
        assertEquals(1, fromSqlite.moves().size());
        assertEquals("e2-e4", fromSqlite.moves().getFirst().notation());
    }

    @Test
    void shouldThrowPersistenceExceptionWhenDatabaseSchemaIsMissing() {
        Path emptyDb = tempDir.resolve("uninitialized.db");
        JdbcRoomRepository brokenRepo = new JdbcRoomRepository("jdbc:sqlite:" + emptyDb.toAbsolutePath(), null, null);

        assertThrows(PersistenceException.class, brokenRepo::findAll);
    }
}
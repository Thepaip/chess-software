package software.ulpgc.chess.infrastructure.io;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.application.dto.MakeMoveCommand;
import software.ulpgc.chess.application.dto.MoveView;
import software.ulpgc.chess.application.dto.RoomSnapshot;
import software.ulpgc.chess.domain.service.DomainException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameStreamIoTest {

    @Test
    void shouldImportValidMovesFromInputStream() {
        String script = """
                # Apertura italiana
                e2;e4
                e7;e5
                g1;f3
                """;
        ByteArrayInputStream input = new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8));

        List<MakeMoveCommand> commands = new GameMovesStreamImporter()
                .importCommands("ROOM01", "Ana", "Luis", input);

        assertEquals(3, commands.size());
        assertEquals("Ana", commands.get(0).playerName());
        assertEquals("Luis", commands.get(1).playerName());
        assertEquals("f3", commands.get(2).to());
    }

    @Test
    void shouldThrowDomainExceptionOnMalformedOrEmptyStream() {
        ByteArrayInputStream malformed = new ByteArrayInputStream("e2-e4-sin-punto-y-coma".getBytes(StandardCharsets.UTF_8));
        assertThrows(DomainException.class, () ->
                new GameMovesStreamImporter().importCommands("ROOM01", "Ana", "Luis", malformed));

        ByteArrayInputStream empty = new ByteArrayInputStream("   \n# solo comentario".getBytes(StandardCharsets.UTF_8));
        assertThrows(DomainException.class, () ->
                new GameMovesStreamImporter().importCommands("ROOM01", "Ana", "Luis", empty));
    }

    @Test
    void shouldExportSummaryToOutputStream() {
        RoomSnapshot snapshot = new RoomSnapshot(
                "ROOM01", "Torneo ULPGC", "Ana", "Luis",
                "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2",
                "WHITE", "IN_PROGRESS", null,
                List.of(
                        new MoveView(1, "e2", "e4", null, "e2-e4", Instant.now()),
                        new MoveView(2, "e7", "e5", null, "e7-e5", Instant.now())
                )
        );

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        new GameSummaryExporter().exportToStream(snapshot, output);

        String text = output.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Torneo ULPGC [ROOM01]"));
        assertTrue(text.contains("1. e2-e4  2. e7-e5"));
    }
}
package software.ulpgc.chess.infrastructure.io;

import software.ulpgc.chess.application.dto.RoomSnapshot;

import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

public class GameSummaryExporter {

    public void exportToStream(RoomSnapshot room, OutputStream outputStream) {
        if (room == null) {
            throw new IllegalArgumentException("La instantánea de la sala no puede ser nula");
        }
        if (outputStream == null) {
            throw new IllegalArgumentException("El flujo de salida no puede ser nulo");
        }
        PrintWriter writer = new PrintWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8), true);

        long checkMoves = room.moves().stream()
                .filter(m -> m.notation().endsWith("+") || m.notation().endsWith("#"))
                .count();

        String movesSequence = room.moves().stream()
                .map(m -> m.moveNumber() + ". " + m.notation())
                .collect(Collectors.joining("  "));

        writer.println("=== RESUMEN DE PARTIDA DE AJEDREZ ===");
        writer.println("Sala: " + room.roomName() + " [" + room.roomId() + "]");
        writer.println("Blancas: " + (room.whitePlayer() != null ? room.whitePlayer() : "(esperando)"));
        writer.println("Negras:  " + (room.blackPlayer() != null ? room.blackPlayer() : "(esperando)"));
        writer.println("Estado:  " + room.status() + (room.winner() != null ? " | Ganador: " + room.winner() : ""));
        writer.println("Total jugadas: " + room.moves().size() + " | Jaques/Mates: " + checkMoves);
        writer.println("FEN actual: " + room.fen());
        writer.println("Historial: " + (movesSequence.isEmpty() ? "(sin movimientos)" : movesSequence));
        writer.flush();
    }
}
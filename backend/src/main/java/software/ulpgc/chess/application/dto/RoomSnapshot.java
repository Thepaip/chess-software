// RoomSnapshot.java
package software.ulpgc.chess.application.dto;

import java.util.List;

public record RoomSnapshot(
        String roomId,
        String roomName,
        String whitePlayer,
        String blackPlayer,
        String fen,
        String currentTurn,
        String status,
        String winner,
        List<MoveView> moves
) {}
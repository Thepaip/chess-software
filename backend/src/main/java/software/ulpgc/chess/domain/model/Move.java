package software.ulpgc.chess.domain.model;

import java.time.Instant;

public record Move(
        Position from,
        Position to,
        PieceType promotion,
        String notation,
        Instant timestamp
) {
    public static Move of(String fromSquare, String toSquare, PieceType promotion) {
        Position fromPos = Position.fromAlgebraic(fromSquare);
        Position toPos = Position.fromAlgebraic(toSquare);
        String promoSuffix = promotion != null ? "=" + Character.toUpperCase(promotion.toFenChar(PieceColor.WHITE)) : "";
        return new Move(
                fromPos,
                toPos,
                promotion,
                fromPos.toAlgebraic() + "-" + toPos.toAlgebraic() + promoSuffix,
                Instant.now()
        );
    }
}
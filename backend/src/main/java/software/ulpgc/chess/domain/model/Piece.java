package software.ulpgc.chess.domain.model;

public record Piece(PieceType type, PieceColor color) {
    public char toFenChar() {
        return type.toFenChar(color);
    }

    public static Piece fromFenChar(char c) {
        PieceColor color = Character.isUpperCase(c) ? PieceColor.WHITE : PieceColor.BLACK;
        return new Piece(PieceType.fromFenChar(c), color);
    }
}
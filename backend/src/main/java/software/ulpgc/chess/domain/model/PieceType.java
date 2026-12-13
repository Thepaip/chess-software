package software.ulpgc.chess.domain.model;

public enum PieceType {
    PAWN('p'), ROOK('r'), KNIGHT('n'), BISHOP('b'), QUEEN('q'), KING('k');

    private final char symbol;

    PieceType(char symbol) {
        this.symbol = symbol;
    }

    public char toFenChar(PieceColor color) {
        return color == PieceColor.WHITE ? Character.toUpperCase(symbol) : symbol;
    }

    public static PieceType fromFenChar(char c) {
        return switch (Character.toLowerCase(c)) {
            case 'p' -> PAWN;
            case 'r' -> ROOK;
            case 'n' -> KNIGHT;
            case 'b' -> BISHOP;
            case 'q' -> QUEEN;
            case 'k' -> KING;
            default -> throw new IllegalArgumentException("Símbolo de pieza inválido: " + c);
        };
    }
}
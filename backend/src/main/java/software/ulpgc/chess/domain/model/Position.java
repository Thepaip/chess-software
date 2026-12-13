package software.ulpgc.chess.domain.model;

import software.ulpgc.chess.domain.service.DomainException;

public record Position(int row, int col) {
    public Position {
        if (row < 0 || row > 7 || col < 0 || col > 7) {
            throw new DomainException("Posición fuera del tablero: (" + row + ", " + col + ")");
        }
    }

    public static Position fromAlgebraic(String square) {
        if (square == null || square.length() != 2) {
            throw new DomainException("Coordenada algebraica inválida: " + square);
        }
        char file = Character.toLowerCase(square.charAt(0));
        char rank = square.charAt(1);
        int col = file - 'a';
        int row = 8 - (rank - '0');
        return new Position(row, col);
    }

    public String toAlgebraic() {
        char file = (char) ('a' + col);
        int rank = 8 - row;
        return "" + file + rank;
    }
}
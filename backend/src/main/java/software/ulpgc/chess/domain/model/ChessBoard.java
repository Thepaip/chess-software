package software.ulpgc.chess.domain.model;

import java.util.Optional;

public class ChessBoard {
    public static final String INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w - - 0 1";
    private final Piece[][] grid = new Piece[8][8];

    public static ChessBoard initialBoard() {
        return fromFen(INITIAL_FEN);
    }

    public static ChessBoard fromFen(String fen) {
        ChessBoard board = new ChessBoard();
        String placement = fen.split(" ")[0];
        String[] ranks = placement.split("/");
        for (int r = 0; r < 8; r++) {
            int c = 0;
            for (char ch : ranks[r].toCharArray()) {
                if (Character.isDigit(ch)) {
                    c += Character.getNumericValue(ch);
                } else {
                    board.grid[r][c++] = Piece.fromFenChar(ch);
                }
            }
        }
        return board;
    }

    public Optional<Piece> pieceAt(Position pos) {
        return Optional.ofNullable(grid[pos.row()][pos.col()]);
    }

    public void setPiece(Position pos, Piece piece) {
        grid[pos.row()][pos.col()] = piece;
    }

    public ChessBoard copy() {
        ChessBoard clone = new ChessBoard();
        for (int r = 0; r < 8; r++) {
            System.arraycopy(this.grid[r], 0, clone.grid[r], 0, 8);
        }
        return clone;
    }

    public String toFen(PieceColor activeTurn, int fullMoveNumber) {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < 8; r++) {
            int empty = 0;
            for (int c = 0; c < 8; c++) {
                Piece p = grid[r][c];
                if (p == null) {
                    empty++;
                } else {
                    if (empty > 0) {
                        sb.append(empty);
                        empty = 0;
                    }
                    sb.append(p.toFenChar());
                }
            }
            if (empty > 0) sb.append(empty);
            if (r < 7) sb.append('/');
        }
        sb.append(activeTurn == PieceColor.WHITE ? " w " : " b ");
        sb.append("- - 0 ").append(fullMoveNumber);
        return sb.toString();
    }
}
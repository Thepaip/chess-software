package software.ulpgc.chess.domain.service;

import software.ulpgc.chess.domain.model.*;

public class MoveValidator {

    public ChessBoard validateAndApply(ChessBoard board, PieceColor turn, Move move) {
        Piece piece = board.pieceAt(move.from())
                .orElseThrow(() -> new DomainException("No hay ninguna pieza en " + move.from().toAlgebraic()));

        if (piece.color() != turn) {
            throw new DomainException("No puedes mover piezas del color " + piece.color());
        }
        if (move.from().equals(move.to())) {
            throw new DomainException("La casilla de origen y destino no pueden ser la misma");
        }

        Piece target = board.pieceAt(move.to()).orElse(null);
        if (target != null && target.color() == turn) {
            throw new DomainException("No puedes capturar tu propia pieza en " + move.to().toAlgebraic());
        }

        if (!isPseudoLegalMove(board, piece, move.from(), move.to(), target != null)) {
            throw new DomainException("Movimiento ilegal para " + piece.type() + ": " + move.notation());
        }

        ChessBoard nextBoard = applyRawMove(board, piece, move);
        if (isKingInCheck(nextBoard, turn)) {
            throw new DomainException("Movimiento ilegal: deja a tu propio rey en jaque");
        }
        return nextBoard;
    }

    public GameStatus evaluateStatus(ChessBoard board, PieceColor sideToMove) {
        boolean inCheck = isKingInCheck(board, sideToMove);
        boolean hasLegal = hasAnyLegalMove(board, sideToMove);
        if (!hasLegal) {
            return inCheck ? GameStatus.CHECKMATE : GameStatus.STALEMATE;
        }
        return inCheck ? GameStatus.CHECK : GameStatus.IN_PROGRESS;
    }

    private ChessBoard applyRawMove(ChessBoard board, Piece piece, Move move) {
        ChessBoard copy = board.copy();
        copy.setPiece(move.from(), null);
        Piece placed = piece;
        if (piece.type() == PieceType.PAWN && (move.to().row() == 0 || move.to().row() == 7)) {
            PieceType promoType = (move.promotion() != null && move.promotion() != PieceType.KING && move.promotion() != PieceType.PAWN)
                    ? move.promotion() : PieceType.QUEEN;
            placed = new Piece(promoType, piece.color());
        }
        copy.setPiece(move.to(), placed);
        return copy;
    }

    private boolean isPseudoLegalMove(ChessBoard board, Piece piece, Position from, Position to, boolean isCapture) {
        int dr = to.row() - from.row();
        int dc = to.col() - from.col();
        int absR = Math.abs(dr);
        int absC = Math.abs(dc);

        return switch (piece.type()) {
            case PAWN -> isValidPawnMove(board, piece.color(), from, to, dr, dc, isCapture);
            case ROOK -> (dr == 0 || dc == 0) && isPathClear(board, from, to);
            case BISHOP -> (absR == absC) && isPathClear(board, from, to);
            case QUEEN -> (dr == 0 || dc == 0 || absR == absC) && isPathClear(board, from, to);
            case KNIGHT -> (absR == 2 && absC == 1) || (absR == 1 && absC == 2);
            case KING -> absR <= 1 && absC <= 1;
        };
    }

    private boolean isValidPawnMove(ChessBoard board, PieceColor color, Position from, Position to, int dr, int dc, boolean isCapture) {
        int dir = (color == PieceColor.WHITE) ? -1 : 1;
        int startRow = (color == PieceColor.WHITE) ? 6 : 1;

        if (dc == 0 && !isCapture) {
            if (dr == dir) return true;
            if (from.row() == startRow && dr == 2 * dir) {
                Position middle = new Position(from.row() + dir, from.col());
                return board.pieceAt(middle).isEmpty();
            }
        }
        return Math.abs(dc) == 1 && dr == dir && isCapture;
    }

    private boolean isPathClear(ChessBoard board, Position from, Position to) {
        int stepR = Integer.compare(to.row(), from.row());
        int stepC = Integer.compare(to.col(), from.col());
        int r = from.row() + stepR;
        int c = from.col() + stepC;
        while (r != to.row() || c != to.col()) {
            if (board.pieceAt(new Position(r, c)).isPresent()) {
                return false;
            }
            r += stepR;
            c += stepC;
        }
        return true;
    }

    private boolean isKingInCheck(ChessBoard board, PieceColor kingColor) {
        Position kingPos = findKing(board, kingColor);
        if (kingPos == null) return false;
        PieceColor enemy = kingColor.opposite();

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Position pos = new Position(r, c);
                Piece attacker = board.pieceAt(pos).orElse(null);
                if (attacker != null && attacker.color() == enemy) {
                    if (isPseudoLegalMove(board, attacker, pos, kingPos, true)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private Position findKing(ChessBoard board, PieceColor color) {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Position pos = new Position(r, c);
                Piece p = board.pieceAt(pos).orElse(null);
                if (p != null && p.color() == color && p.type() == PieceType.KING) {
                    return pos;
                }
            }
        }
        return null;
    }

    private boolean hasAnyLegalMove(ChessBoard board, PieceColor color) {
        for (int r1 = 0; r1 < 8; r1++) {
            for (int c1 = 0; c1 < 8; c1++) {
                Position from = new Position(r1, c1);
                Piece p = board.pieceAt(from).orElse(null);
                if (p == null || p.color() != color) continue;

                for (int r2 = 0; r2 < 8; r2++) {
                    for (int c2 = 0; c2 < 8; c2++) {
                        Position to = new Position(r2, c2);
                        if (from.equals(to)) continue;
                        Piece target = board.pieceAt(to).orElse(null);
                        if (target != null && target.color() == color) continue;

                        if (isPseudoLegalMove(board, p, from, to, target != null)) {
                            ChessBoard candidate = applyRawMove(board, p, new Move(from, to, null, "", null));
                            if (!isKingInCheck(candidate, color)) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }
}
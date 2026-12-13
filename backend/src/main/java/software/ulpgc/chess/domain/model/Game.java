package software.ulpgc.chess.domain.model;

import software.ulpgc.chess.domain.service.DomainException;
import software.ulpgc.chess.domain.service.MoveValidator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Game {
    private ChessBoard board;
    private PieceColor currentTurn;
    private GameStatus status;
    private PieceColor winner;
    private final List<Move> moveHistory;

    public Game() {
        this.board = ChessBoard.initialBoard();
        this.currentTurn = PieceColor.WHITE;
        this.status = GameStatus.WAITING;
        this.moveHistory = new ArrayList<>();
    }

    public Game(ChessBoard board, PieceColor currentTurn, GameStatus status, PieceColor winner, List<Move> history) {
        this.board = board;
        this.currentTurn = currentTurn;
        this.status = status;
        this.winner = winner;
        this.moveHistory = new ArrayList<>(history);
    }

    public void start() {
        if (this.status == GameStatus.WAITING) {
            this.status = GameStatus.IN_PROGRESS;
        }
    }

    public Move playMove(Move move, MoveValidator validator) {
        if (status == GameStatus.WAITING) {
            throw new DomainException("La partida aún espera al segundo jugador");
        }
        if (status == GameStatus.CHECKMATE || status == GameStatus.STALEMATE) {
            throw new DomainException("La partida ya ha finalizado (" + status + ")");
        }

        ChessBoard updatedBoard = validator.validateAndApply(board, currentTurn, move);
        PieceColor nextTurn = currentTurn.opposite();
        GameStatus nextStatus = validator.evaluateStatus(updatedBoard, nextTurn);

        String suffix = switch (nextStatus) {
            case CHECKMATE -> "#";
            case CHECK -> "+";
            default -> "";
        };
        Move recordedMove = new Move(move.from(), move.to(), move.promotion(), move.notation() + suffix, move.timestamp());

        this.board = updatedBoard;
        this.moveHistory.add(recordedMove);
        this.status = nextStatus;
        if (nextStatus == GameStatus.CHECKMATE) {
            this.winner = currentTurn;
        }
        this.currentTurn = nextTurn;
        return recordedMove;
    }

    public ChessBoard getBoard() { return board; }
    public PieceColor getCurrentTurn() { return currentTurn; }
    public GameStatus getStatus() { return status; }
    public PieceColor getWinner() { return winner; }
    public List<Move> getMoveHistory() { return Collections.unmodifiableList(moveHistory); }
    public String getCurrentFen() { return board.toFen(currentTurn, (moveHistory.size() / 2) + 1); }
}
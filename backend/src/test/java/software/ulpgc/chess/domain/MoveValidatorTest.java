package software.ulpgc.chess.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.domain.model.*;
import software.ulpgc.chess.domain.service.DomainException;
import software.ulpgc.chess.domain.service.MoveValidator;

import static org.junit.jupiter.api.Assertions.*;

class MoveValidatorTest {
    private MoveValidator validator;

    @BeforeEach
    void setUp() {
        validator = new MoveValidator();
    }

    @Test
    void shouldAllowValidOpeningPawnMove() {
        Game game = new Game();
        game.start();
        Move recorded = game.playMove(Move.of("e2", "e4", null), validator);
        assertEquals("e2-e4", recorded.notation());
        assertEquals(PieceColor.BLACK, game.getCurrentTurn());
    }

    @Test
    void shouldDetectScholarsMateCheckmate() {
        Game game = new Game();
        game.start();
        game.playMove(Move.of("e2", "e4", null), validator);
        game.playMove(Move.of("e7", "e5", null), validator);
        game.playMove(Move.of("f1", "c4", null), validator);
        game.playMove(Move.of("b8", "c6", null), validator);
        game.playMove(Move.of("d1", "h5", null), validator);
        game.playMove(Move.of("g8", "f6", null), validator);
        Move mateMove = game.playMove(Move.of("h5", "f7", null), validator);

        assertEquals(GameStatus.CHECKMATE, game.getStatus());
        assertEquals(PieceColor.WHITE, game.getWinner());
        assertTrue(mateMove.notation().endsWith("#"));
    }

    @Test
    void shouldRejectMoveThatExposesOwnKingToCheck() {
        ChessBoard pinnedBoard = ChessBoard.fromFen("4r3/8/8/8/8/8/4R3/4K3 w - - 0 1");
        assertThrows(DomainException.class, () ->
                validator.validateAndApply(pinnedBoard, PieceColor.WHITE, Move.of("e2", "d2", null)));
    }
}
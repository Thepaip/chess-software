package software.ulpgc.chess.infrastructure.persistence;

import software.ulpgc.chess.application.port.out.RoomRepository;
import software.ulpgc.chess.domain.model.*;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcRoomRepository implements RoomRepository {
    private final String jdbcUrl;
    private final String user;
    private final String password;

    public JdbcRoomRepository(String jdbcUrl, String user, String password) {
        this.jdbcUrl = jdbcUrl;
        this.user = user;
        this.password = password;
    }

    private Connection openConnection() throws SQLException {
        if (user == null || user.isBlank()) {
            return DriverManager.getConnection(jdbcUrl);
        }
        return DriverManager.getConnection(jdbcUrl, user, password);
    }

    public void initializeSchema() {
        String createRoomsSql = """
                CREATE TABLE IF NOT EXISTS rooms (
                    id VARCHAR(32) PRIMARY KEY,
                    name VARCHAR(100) NOT NULL,
                    white_player VARCHAR(64),
                    black_player VARCHAR(64),
                    status VARCHAR(24) NOT NULL,
                    current_turn VARCHAR(10) NOT NULL,
                    winner VARCHAR(10),
                    current_fen TEXT NOT NULL,
                    created_at VARCHAR(40) NOT NULL
                )
                """;
        String createMovesSql = """
                CREATE TABLE IF NOT EXISTS moves (
                    room_id VARCHAR(32) NOT NULL REFERENCES rooms(id) ON DELETE CASCADE,
                    move_number INT NOT NULL,
                    from_square VARCHAR(4) NOT NULL,
                    to_square VARCHAR(4) NOT NULL,
                    promotion VARCHAR(16),
                    notation VARCHAR(24) NOT NULL,
                    fen_after TEXT NOT NULL,
                    played_at VARCHAR(40) NOT NULL,
                    PRIMARY KEY (room_id, move_number)
                )
                """;
        try (Connection conn = openConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createRoomsSql);
            stmt.execute(createMovesSql);
        } catch (SQLException e) {
            throw new PersistenceException("Error al inicializar el esquema de base de datos", e);
        }
    }

    @Override
    public void save(Room room) {
        String checkSql = "SELECT 1 FROM rooms WHERE id = ?";
        String insertSql = """
                INSERT INTO rooms (id, name, white_player, black_player, status, current_turn, winner, current_fen, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        String updateSql = """
                UPDATE rooms
                SET name = ?, white_player = ?, black_player = ?, status = ?, current_turn = ?, winner = ?, current_fen = ?
                WHERE id = ?
                """;

        Game game = room.getGame();
        try (Connection conn = openConnection()) {
            boolean exists;
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setString(1, room.getId());
                try (ResultSet rs = checkStmt.executeQuery()) {
                    exists = rs.next();
                }
            }

            if (!exists) {
                try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
                    stmt.setString(1, room.getId());
                    stmt.setString(2, room.getName());
                    stmt.setString(3, room.getWhitePlayer());
                    stmt.setString(4, room.getBlackPlayer());
                    stmt.setString(5, game.getStatus().name());
                    stmt.setString(6, game.getCurrentTurn().name());
                    stmt.setString(7, game.getWinner() != null ? game.getWinner().name() : null);
                    stmt.setString(8, game.getCurrentFen());
                    stmt.setString(9, room.getCreatedAt().toString());
                    stmt.executeUpdate();
                }
            } else {
                try (PreparedStatement stmt = conn.prepareStatement(updateSql)) {
                    stmt.setString(1, room.getName());
                    stmt.setString(2, room.getWhitePlayer());
                    stmt.setString(3, room.getBlackPlayer());
                    stmt.setString(4, game.getStatus().name());
                    stmt.setString(5, game.getCurrentTurn().name());
                    stmt.setString(6, game.getWinner() != null ? game.getWinner().name() : null);
                    stmt.setString(7, game.getCurrentFen());
                    stmt.setString(8, room.getId());
                    stmt.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException("Error al guardar la sala " + room.getId() + " en base de datos", e);
        }
    }

    @Override
    public Optional<Room> findById(String roomId) {
        String sql = "SELECT id, name, white_player, black_player, status, current_turn, winner, current_fen, created_at FROM rooms WHERE id = ?";
        try (Connection conn = openConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, roomId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                List<Move> moves = loadMovesForRoom(conn, roomId);
                return Optional.of(mapRowToRoom(rs, moves));
            }
        } catch (SQLException e) {
            throw new PersistenceException("Error al consultar la sala " + roomId, e);
        }
    }

    @Override
    public List<Room> findAll() {
        String sql = "SELECT id, name, white_player, black_player, status, current_turn, winner, current_fen, created_at FROM rooms ORDER BY created_at DESC";
        List<Room> result = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString("id");
                List<Move> moves = loadMovesForRoom(conn, id);
                result.add(mapRowToRoom(rs, moves));
            }
            return result;
        } catch (SQLException e) {
            throw new PersistenceException("Error al listar las salas desde base de datos", e);
        }
    }

    @Override
    public void saveMove(String roomId, int moveNumber, Move move, String fenAfter) {
        String sql = """
                INSERT INTO moves (room_id, move_number, from_square, to_square, promotion, notation, fen_after, played_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = openConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, roomId);
            stmt.setInt(2, moveNumber);
            stmt.setString(3, move.from().toAlgebraic());
            stmt.setString(4, move.to().toAlgebraic());
            stmt.setString(5, move.promotion() != null ? move.promotion().name() : null);
            stmt.setString(6, move.notation());
            stmt.setString(7, fenAfter);
            stmt.setString(8, move.timestamp().toString());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Error al registrar el movimiento #" + moveNumber + " en sala " + roomId, e);
        }
    }

    private List<Move> loadMovesForRoom(Connection conn, String roomId) throws SQLException {
        String sql = "SELECT from_square, to_square, promotion, notation, played_at FROM moves WHERE room_id = ? ORDER BY move_number ASC";
        List<Move> moves = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, roomId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String promoRaw = rs.getString("promotion");
                    PieceType promotion = (promoRaw != null && !promoRaw.isBlank()) ? PieceType.valueOf(promoRaw) : null;
                    moves.add(new Move(
                            Position.fromAlgebraic(rs.getString("from_square")),
                            Position.fromAlgebraic(rs.getString("to_square")),
                            promotion,
                            rs.getString("notation"),
                            Instant.parse(rs.getString("played_at"))
                    ));
                }
            }
        }
        return moves;
    }

    private Room mapRowToRoom(ResultSet rs, List<Move> moves) throws SQLException {
        ChessBoard board = ChessBoard.fromFen(rs.getString("current_fen"));
        PieceColor turn = PieceColor.valueOf(rs.getString("current_turn"));
        GameStatus status = GameStatus.valueOf(rs.getString("status"));
        String winnerRaw = rs.getString("winner");
        PieceColor winner = (winnerRaw != null && !winnerRaw.isBlank()) ? PieceColor.valueOf(winnerRaw) : null;

        Game game = new Game(board, turn, status, winner, moves);
        return new Room(
                rs.getString("id"),
                rs.getString("name"),
                rs.getString("white_player"),
                rs.getString("black_player"),
                game,
                Instant.parse(rs.getString("created_at"))
        );
    }
}
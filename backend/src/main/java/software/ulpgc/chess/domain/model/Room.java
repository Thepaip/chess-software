package software.ulpgc.chess.domain.model;

import software.ulpgc.chess.domain.service.DomainException;
import java.time.Instant;

public class Room {
    private final String id;
    private final String name;
    private String whitePlayer;
    private String blackPlayer;
    private final Game game;
    private final Instant createdAt;

    public Room(String id, String name, String creatorName, PieceColor creatorColor) {
        if (creatorName == null || creatorName.isBlank()) {
            throw new DomainException("El nombre del jugador es obligatorio");
        }
        this.id = id;
        this.name = (name == null || name.isBlank()) ? "Sala " + id : name.trim();
        this.game = new Game();
        this.createdAt = Instant.now();

        if (creatorColor == PieceColor.BLACK) {
            this.blackPlayer = creatorName.trim();
        } else {
            this.whitePlayer = creatorName.trim();
        }
    }

    public Room(String id, String name, String whitePlayer, String blackPlayer, Game game, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.whitePlayer = whitePlayer;
        this.blackPlayer = blackPlayer;
        this.game = game;
        this.createdAt = createdAt;
    }

    public PieceColor join(String playerName) {
        if (playerName == null || playerName.isBlank()) {
            throw new DomainException("Debes indicar un nombre de jugador para unirte");
        }
        String cleanName = playerName.trim();
        if (cleanName.equalsIgnoreCase(whitePlayer)) return PieceColor.WHITE;
        if (cleanName.equalsIgnoreCase(blackPlayer)) return PieceColor.BLACK;

        if (whitePlayer == null) {
            whitePlayer = cleanName;
            if (blackPlayer != null) game.start();
            return PieceColor.WHITE;
        }
        if (blackPlayer == null) {
            blackPlayer = cleanName;
            if (whitePlayer != null) game.start();
            return PieceColor.BLACK;
        }
        throw new DomainException("La sala ya está completa");
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getWhitePlayer() { return whitePlayer; }
    public String getBlackPlayer() { return blackPlayer; }
    public Game getGame() { return game; }
    public Instant getCreatedAt() { return createdAt; }
}
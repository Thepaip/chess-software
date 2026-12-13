package software.ulpgc.chess.application.service;

import software.ulpgc.chess.application.dto.*;
import software.ulpgc.chess.application.port.in.GameCommandUseCase;
import software.ulpgc.chess.application.port.in.GameQueryUseCase;
import software.ulpgc.chess.application.port.out.RoomEventPublisher;
import software.ulpgc.chess.application.port.out.RoomRepository;
import software.ulpgc.chess.domain.model.*;
import software.ulpgc.chess.domain.service.DomainException;
import software.ulpgc.chess.domain.service.MoveValidator;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ChessApplicationService implements GameCommandUseCase, GameQueryUseCase {
    private final RoomRepository roomRepository;
    private final RoomEventPublisher eventPublisher;
    private final MoveValidator moveValidator;

    public ChessApplicationService(
            RoomRepository roomRepository,
            RoomEventPublisher eventPublisher,
            MoveValidator moveValidator
    ) {
        this.roomRepository = roomRepository;
        this.eventPublisher = eventPublisher;
        this.moveValidator = moveValidator;
    }

    @Override
    public synchronized JoinRoomResult createRoom(CreateRoomCommand command) {
        if (command == null || command.creatorName() == null || command.creatorName().isBlank()) {
            throw new DomainException("Debes indicar tu nombre de jugador");
        }
        PieceColor creatorColor = "BLACK".equalsIgnoreCase(command.preferredColor())
                ? PieceColor.BLACK : PieceColor.WHITE;

        String roomId = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Room room = new Room(roomId, command.roomName(), command.creatorName(), creatorColor);
        roomRepository.save(room);

        return new JoinRoomResult(toSnapshot(room), creatorColor.name());
    }

    @Override
    public synchronized JoinRoomResult joinRoom(JoinRoomCommand command) {
        if (command == null || command.roomId() == null || command.roomId().isBlank()) {
            throw new DomainException("Debes indicar el código de la sala");
        }
        Room room = findRoomOrThrow(command.roomId().trim().toUpperCase());
        PieceColor assigned = room.join(command.playerName());
        roomRepository.save(room);

        RoomSnapshot snapshot = toSnapshot(room);
        eventPublisher.publishRoomUpdated(snapshot);
        return new JoinRoomResult(snapshot, assigned.name());
    }

    @Override
    public synchronized RoomSnapshot makeMove(MakeMoveCommand command) {
        if (command == null || command.roomId() == null || command.playerName() == null) {
            throw new DomainException("Datos de jugada incompletos");
        }
        Room room = findRoomOrThrow(command.roomId().trim().toUpperCase());
        Game game = room.getGame();

        PieceColor turn = game.getCurrentTurn();
        String expectedPlayer = (turn == PieceColor.WHITE) ? room.getWhitePlayer() : room.getBlackPlayer();
        if (expectedPlayer == null || !expectedPlayer.equalsIgnoreCase(command.playerName().trim())) {
            throw new DomainException("No es tu turno o no perteneces a las piezas " + turn);
        }

        PieceType promotion = parsePromotion(command.promotion());
        Move move = Move.of(command.from(), command.to(), promotion);
        Move recorded = game.playMove(move, moveValidator);

        int moveNumber = game.getMoveHistory().size();
        roomRepository.save(room);
        roomRepository.saveMove(room.getId(), moveNumber, recorded, game.getCurrentFen());

        RoomSnapshot snapshot = toSnapshot(room);
        eventPublisher.publishRoomUpdated(snapshot);
        return snapshot;
    }

    @Override
    public ChatMessage sendChatMessage(SendChatCommand command) {
        if (command == null || command.roomId() == null || command.sender() == null || command.sender().isBlank()) {
            throw new DomainException("Remitente o sala inválidos");
        }
        if (command.message() == null || command.message().isBlank()) {
            throw new DomainException("El mensaje no puede estar vacío");
        }
        Room room = findRoomOrThrow(command.roomId().trim().toUpperCase());
        ChatMessage chat = new ChatMessage(
                room.getId(), command.sender().trim(), command.message().trim(), Instant.now()
        );
        eventPublisher.publishChatMessage(chat);
        return chat;
    }

    @Override
    public RoomSnapshot getRoom(String roomId) {
        if (roomId == null || roomId.isBlank()) {
            throw new DomainException("El ID de sala es obligatorio");
        }
        return toSnapshot(findRoomOrThrow(roomId.trim().toUpperCase()));
    }

    @Override
    public List<RoomSnapshot> listRooms() {
        return roomRepository.findAll().stream().map(this::toSnapshot).toList();
    }

    private Room findRoomOrThrow(String roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new DomainException("Sala no encontrada: " + roomId));
    }

    private PieceType parsePromotion(String promo) {
        if (promo == null || promo.isBlank()) return null;
        return switch (promo.trim().toUpperCase()) {
            case "Q", "QUEEN" -> PieceType.QUEEN;
            case "R", "ROOK" -> PieceType.ROOK;
            case "B", "BISHOP" -> PieceType.BISHOP;
            case "N", "KNIGHT" -> PieceType.KNIGHT;
            default -> throw new DomainException("Pieza de promoción inválida: " + promo);
        };
    }

    private RoomSnapshot toSnapshot(Room room) {
        Game game = room.getGame();
        List<Move> history = game.getMoveHistory();
        List<MoveView> moveViews = new ArrayList<>(history.size());
        for (int i = 0; i < history.size(); i++) {
            Move m = history.get(i);
            moveViews.add(new MoveView(
                    i + 1,
                    m.from().toAlgebraic(),
                    m.to().toAlgebraic(),
                    m.promotion() != null ? m.promotion().name() : null,
                    m.notation(),
                    m.timestamp()
            ));
        }
        return new RoomSnapshot(
                room.getId(),
                room.getName(),
                room.getWhitePlayer(),
                room.getBlackPlayer(),
                game.getCurrentFen(),
                game.getCurrentTurn().name(),
                game.getStatus().name(),
                game.getWinner() != null ? game.getWinner().name() : null,
                moveViews
        );
    }
}
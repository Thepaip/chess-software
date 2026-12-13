package software.ulpgc.chess.application.port.in;

import software.ulpgc.chess.application.dto.*;

public interface GameCommandUseCase {
    JoinRoomResult createRoom(CreateRoomCommand command);
    JoinRoomResult joinRoom(JoinRoomCommand command);
    RoomSnapshot makeMove(MakeMoveCommand command);
    ChatMessage sendChatMessage(SendChatCommand command);
}

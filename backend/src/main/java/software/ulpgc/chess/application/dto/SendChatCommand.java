package software.ulpgc.chess.application.dto;

public record SendChatCommand(String roomId, String sender, String message) {}
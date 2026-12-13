package software.ulpgc.chess.application.dto;

public record MakeMoveCommand(String roomId, String playerName, String from, String to, String promotion) {}
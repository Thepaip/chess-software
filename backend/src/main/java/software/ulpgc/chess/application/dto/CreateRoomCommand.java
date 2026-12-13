package software.ulpgc.chess.application.dto;

public record CreateRoomCommand(String roomName, String creatorName, String preferredColor) {}
package software.ulpgc.chess.application.dto;

import java.time.Instant;

public record ChatMessage(String roomId, String sender, String message, Instant timestamp) {}
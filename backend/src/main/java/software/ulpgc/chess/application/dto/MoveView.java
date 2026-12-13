package software.ulpgc.chess.application.dto;

import java.time.Instant;

public record MoveView(int moveNumber, String from, String to, String promotion, String notation, Instant timestamp) {}
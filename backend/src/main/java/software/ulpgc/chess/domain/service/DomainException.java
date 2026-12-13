package software.ulpgc.chess.domain.service;

public class DomainException extends RuntimeException {
    public DomainException(String message) {
        super(message);
    }
}
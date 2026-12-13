package software.ulpgc.chess.infrastructure.io;

import software.ulpgc.chess.application.dto.MakeMoveCommand;
import software.ulpgc.chess.domain.service.DomainException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class GameMovesStreamImporter {

    public List<MakeMoveCommand> importCommands(String roomId, String whitePlayer, String blackPlayer, InputStream input) {
        if (input == null) {
            throw new DomainException("El flujo de entrada no puede ser nulo");
        }
        List<MakeMoveCommand> commands = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                String[] parts = trimmed.split(";");
                if (parts.length < 2 || parts.length > 3) {
                    throw new DomainException("Formato inválido en línea " + lineNumber + ": se esperaba 'origen;destino[;promocion]'");
                }
                String player = (commands.size() % 2 == 0) ? whitePlayer : blackPlayer;
                String promotion = (parts.length == 3 && !parts[2].isBlank()) ? parts[2].trim() : null;
                commands.add(new MakeMoveCommand(roomId, player, parts[0].trim(), parts[1].trim(), promotion));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Error de lectura en el stream de jugadas", e);
        }
        if (commands.isEmpty()) {
            throw new DomainException("El stream de jugadas está vacío o no contiene movimientos válidos");
        }
        return commands;
    }
}
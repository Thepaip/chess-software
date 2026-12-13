package software.ulpgc.chess;

import com.google.gson.Gson;
import software.ulpgc.chess.application.port.out.RoomRepository;
import software.ulpgc.chess.application.service.ChessApplicationService;
import software.ulpgc.chess.domain.service.MoveValidator;
import software.ulpgc.chess.infrastructure.discovery.ConsulServiceRegistrar;
import software.ulpgc.chess.infrastructure.io.GameSummaryExporter;
import software.ulpgc.chess.infrastructure.persistence.InMemoryRoomRepository;
import software.ulpgc.chess.infrastructure.persistence.JdbcRoomRepository;
import software.ulpgc.chess.infrastructure.persistence.LoggingRoomRepositoryDecorator;
import software.ulpgc.chess.infrastructure.web.GsonFactory;
import software.ulpgc.chess.infrastructure.web.JavalinChessController;
import software.ulpgc.chess.infrastructure.web.WebSocketRoomEventPublisher;

public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(envOrDefault("PORT", "8080"));
        String nodeName = envOrDefault("NODE_NAME", "chess-node-1");
        String dbType = envOrDefault("DB_TYPE", "memory");

        RoomRepository repository = new LoggingRoomRepositoryDecorator(createRepository(dbType));
        Gson gson = GsonFactory.create();
        WebSocketRoomEventPublisher eventPublisher = new WebSocketRoomEventPublisher(gson);

        ChessApplicationService applicationService = new ChessApplicationService(
                repository, eventPublisher, new MoveValidator()
        );

        JavalinChessController controller = new JavalinChessController(
                applicationService, applicationService, eventPublisher,
                new GameSummaryExporter(), gson, nodeName
        );

        controller.createApp().start(port);

        String consulUrl = System.getenv("CONSUL_URL");
        if (consulUrl != null && !consulUrl.isBlank()) {
            String serviceName = envOrDefault("SERVICE_NAME", "chess-api-v1");
            String serviceHost = envOrDefault("SERVICE_HOST", nodeName);
            ConsulServiceRegistrar registrar = new ConsulServiceRegistrar(gson);
            registrar.register(consulUrl, serviceName, nodeName, serviceHost, port);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> registrar.deregister(consulUrl, nodeName)));
        }
    }

    private static RoomRepository createRepository(String dbType) {
        if ("jdbc".equalsIgnoreCase(dbType)) {
            String url = envOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/chess_db");
            String user = envOrDefault("DB_USER", "chess");
            String password = envOrDefault("DB_PASSWORD", "chess_secret_password");
            JdbcRoomRepository jdbcRepository = new JdbcRoomRepository(url, user, password);
            jdbcRepository.initializeSchema();
            return jdbcRepository;
        }
        return new InMemoryRoomRepository();
    }

    private static String envOrDefault(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
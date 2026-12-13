package software.ulpgc.chess.infrastructure.discovery;

import com.google.gson.Gson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

public class ConsulServiceRegistrar {
    private static final Logger log = LoggerFactory.getLogger(ConsulServiceRegistrar.class);
    private final HttpClient client;
    private final Gson gson;

    public ConsulServiceRegistrar(Gson gson) {
        this.gson = gson;
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    }

    public void register(String consulUrl, String serviceName, String serviceId, String address, int port) {
        Map<String, Object> registration = Map.of(
                "ID", serviceId,
                "Name", serviceName,
                "Address", address,
                "Port", port,
                "Check", Map.of(
                        "HTTP", "http://" + address + ":" + port + "/health",
                        "Interval", "5s",
                        "Timeout", "2s",
                        "DeregisterCriticalServiceAfter", "15s"
                )
        );
        sendPut(consulUrl + "/v1/agent/service/register", gson.toJson(registration));
        log.info("Registrado en Consul: service={}, id={}, endpoint={}:{}", serviceName, serviceId, address, port);
    }

    public void deregister(String consulUrl, String serviceId) {
        sendPut(consulUrl + "/v1/agent/service/deregister/" + serviceId, "");
    }

    private void sendPut(String url, String body) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            client.send(request, HttpResponse.BodyHandlers.discarding());
        } catch (Exception e) {
            log.warn("No se pudo comunicar con Consul en {}: {}", url, e.getMessage());
        }
    }
}
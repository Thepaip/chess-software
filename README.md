# Chess ULPGC (`chess-software`) — Ingeniería del Software II

Aplicación web full-stack de ajedrez multijugador en tiempo real con historial de jugadas, chat de sala, repetición paso a paso (*replay*), persistencia relacional y balanceo de carga dinámico con NGINX y Consul.

---

## 1. Objetivo y Arquitectura

El sistema sigue una **Arquitectura Hexagonal (Puertos y Adaptadores)** que aísla completamente las reglas del ajedrez de los detalles de red, serialización y almacenamiento[cite: 11, 14]:

* **Dominio (`software.ulpgc.chess.domain`):** Entidades (`Room`, `Board`, `Piece`, `Move`, `PlayerColor`, `PieceType`), validación completa de movimientos legales, promoción, detección de jaque/jaque mate y exportación/importación FEN (`MoveValidator`, `DomainException`).
* **Aplicación (`software.ulpgc.chess.application`):** Casos de uso CQRS (`GameCommandUseCase`, `GameQueryUseCase`), DTOs (`RoomSnapshot`, `JoinRoomResult`, `ChatMessage`), puertos de salida (`RoomRepository`, `RoomEventPublisher`) y orquestación (`ChessApplicationService`).
* **Infraestructura (`software.ulpgc.chess.infrastructure`):**
    * **E/S por Streams (`io`):** Carga de aperturas desde `InputStream` y exportación de actas de partida a `OutputStream` (`OpeningBookLoader`, `GameSummaryExporter`)[cite: 13].
    * **Persistencia Dual (`persistence`):** Adaptador en memoria (`InMemoryRoomRepository`), adaptador JDBC (`JdbcRoomRepository`) compatible con **SQLite** y **PostgreSQL**, y decorador de trazas (`LoggingRoomRepositoryDecorator`)[cite: 14, 16].
    * **API REST y WebSockets (`web`):** Controlador Javalin (`JavalinChessController`), fábrica de Gson (`GsonFactory`) y publicador en tiempo real (`WebSocketRoomEventPublisher`)[cite: 11, 16].
    * **Cliente HTTP (`client`):** `ChessHttpClient` basado en `java.net.http.HttpClient` con control de *timeout*, códigos HTTP y serialización JSON en UTF-8[cite: 9].
    * **Descubrimiento de Servicios (`discovery`):** `ConsulServiceRegistrar` para alta/baja automática de réplicas con *healthcheck* en `/health`.

---

## 2. Requisitos y Dependencias

* **JDK:** Java 21 (compatible con OpenJDK 21 / 27 configurado con `<maven.compiler.source>21</maven.compiler.source>`).
* **Build:** Apache Maven 3.9+.
* **Dependencias Backend:** Javalin `6.7.0`, Gson `2.13.2`, SQLite JDBC `3.54.1.0`, PostgreSQL JDBC `42.7.15`, SLF4J Simple `2.0.17`, JUnit Jupiter `5.13.4`.
* **Infraestructura Docker:** Docker Engine + Docker Compose v2, NGINX `1.27.3-alpine`, HashiCorp Consul `1.20`, PostgreSQL `16-alpine`.

---

## 3. Cómo Compilar, Probar y Ejecutar

### A) Compilación y Tests Automatizados (JUnit 5)
```bash
mvn clean test
package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.config.ClientConfig;
import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.bengkel.inventory.desktop.session.UserSession;
import com.fasterxml.jackson.core.type.TypeReference;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ApiClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) server.stop(0);
    }

    @Test
    void parsesSuccessfulResponse() throws Exception {
        start("{\"timestamp\":\"2026-12-10T10:00:00Z\",\"status\":200,\"success\":true,\"message\":\"OK\",\"data\":\"ready\"}", 200);
        ApiClient client = client(new UserSession(), () -> { });
        String value = client.get("/api/test", new TypeReference<ApiResponse<String>>() { });
        assertEquals("ready", value);
    }

    @Test
    void parsesApiErrorResponse() throws Exception {
        start("{\"timestamp\":\"2026-12-10T10:00:00Z\",\"status\":401,\"code\":\"INVALID_CREDENTIALS\",\"message\":\"Username atau password salah\",\"errors\":[]}", 401);
        UserSession session = new UserSession();
        session.start("expired", "admin", "ADMIN");
        AtomicBoolean unauthorized = new AtomicBoolean();
        ApiException exception = assertThrows(ApiException.class,
                () -> client(session, () -> unauthorized.set(true)).get("/api/test", new TypeReference<ApiResponse<String>>() { }));
        assertEquals(401, exception.status());
        assertEquals("INVALID_CREDENTIALS", exception.code());
        assertEquals("Username atau password salah", exception.getMessage());
        assertTrue(unauthorized.get());
        assertFalse(session.isAuthenticated());
    }

    private ApiClient client(UserSession session, Runnable unauthorized) {
        ClientConfig config = new ClientConfig(URI.create("http://localhost:" + server.getAddress().getPort()),
                Duration.ofSeconds(2), Duration.ofSeconds(2), Duration.ofSeconds(2));
        return new ApiClient(config, session, unauthorized);
    }

    private void start(String body, int status) throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/test", exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (var output = exchange.getResponseBody()) { output.write(bytes); }
        });
        server.start();
    }
}

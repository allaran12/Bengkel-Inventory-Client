package com.bengkel.inventory.desktop.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.bengkel.inventory.desktop.config.ClientConfig;
import com.bengkel.inventory.desktop.session.UserSession;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

class BackupApiTest {
    @Test
    void sendsOnlyValidBackupRequestsAndParsesMetadata() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        String filename = "bengkel_inventory_20261212_080000.sql";
        var requests = new CopyOnWriteArrayList<List<String>>();
        server.createContext("/api/backups", exchange -> {
            var path = exchange.getRequestURI().getPath();
            var body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requests.add(List.of(exchange.getRequestMethod(), path,
                    exchange.getRequestHeaders().getFirst("Authorization"), body));
            boolean restore = path.endsWith("/restore");
            int status = restore ? 200 : 201;
            var json = """
                    {"timestamp":"2026-12-12T01:00:00Z","status":%d,"success":true,"message":"OK",
                     "data":{"filename":"%s","sizeBytes":4096,"createdAt":"2026-12-12T01:00:00Z"}}
                    """.formatted(status, filename).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, json.length);
            try (var output = exchange.getResponseBody()) {
                output.write(json);
            }
        });
        server.start();
        try {
            var uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
            var config = new ClientConfig(uri, Duration.ofSeconds(2), Duration.ofSeconds(5), Duration.ofSeconds(5));
            var session = new UserSession();
            session.start("test-token", "admin", "ADMIN");
            var client = new ApiClient(config, session, null);
            var api = new BackupApi(client);
            assertEquals(filename, api.create().filename());
            var restored = api.restore(filename);
            assertEquals(4096, restored.sizeBytes());
            assertEquals(Instant.parse("2026-12-12T01:00:00Z"), restored.createdAt());
            assertThrows(IllegalArgumentException.class, () -> api.restore("../" + filename));
            assertThrows(IllegalArgumentException.class, () -> client.updateTimeouts(new ClientConfig(
                    URI.create("http://other.example"), config.connectTimeout(), config.requestTimeout(), config.reportTimeout())));
            assertEquals(2, requests.size());
            assertEquals(List.of("POST", "/api/backups", "Bearer test-token", ""), requests.get(0));
            assertEquals(List.of("POST", "/api/backups/restore", "Bearer test-token"), requests.get(1).subList(0, 3));
            assertEquals(filename, JsonMapper.builder().build().readTree(requests.get(1).get(3)).path("filename").asText());
        } finally {
            server.stop(0);
        }
    }
}

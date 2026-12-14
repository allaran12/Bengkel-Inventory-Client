package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.config.ClientConfig;
import com.bengkel.inventory.desktop.dto.StockMovementDto;
import com.bengkel.inventory.desktop.session.UserSession;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockMovementSourceTest {
    @Test
    void resolvesHistoricalSourcesThroughExistingReadEndpoints() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        List<URI> queries = java.util.Collections.synchronizedList(new ArrayList<>());
        server.createContext("/api/", exchange -> {
            queries.add(exchange.getRequestURI());
            String result = switch (exchange.getRequestURI().getPath()) {
                case "/api/purchases/2" -> "{\"id\":2,\"nomorTransaksi\":\"PB-2\"}";
                case "/api/sales/6" -> "{\"id\":6,\"nomorTransaksi\":\"PJ-6\"}";
                case "/api/stock-adjustments" -> exchange.getRequestURI().getQuery().contains("page=1")
                        ? "{\"content\":[{\"id\":3,\"alasan\":\"Opname rutin\"}],\"totalPages\":2}"
                        : "{\"content\":[{\"id\":4,\"alasan\":\"Bukan sumber baris\"}],\"totalPages\":2}";
                default -> "null";
            };
            byte[] response = ("{\"success\":true,\"data\":" + result + "}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, response.length);
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        server.start();
        try {
            Duration deadline = Duration.ofSeconds(2);
            StockApi stock = new StockApi(new ApiClient(new ClientConfig(
                    URI.create("http://127.0.0.1:" + server.getAddress().getPort()), deadline, deadline, deadline),
                    new UserSession(), () -> { }));
            assertEquals("PB-2", stock.findMovementSource(movement("PURCHASE_IN", 2L)));
            assertEquals("PJ-6", stock.findMovementSource(movement("SALE_OUT", 6L)));
            assertEquals("Opname rutin", stock.findMovementSource(movement("ADJUSTMENT_OUT", 3L)));
            assertNull(stock.findMovementSource(movement("CANCELLATION_OUT", 5L)));
            assertEquals(4, queries.size());
            assertTrue(queries.get(2).getQuery().contains("productId=1&startDate=2026-12-14&endDate=2026-12-14"));
        } finally {
            server.stop(0);
        }
    }

    private static StockMovementDto movement(String type, Long source) {
        return new StockMovementDto(1L, 1L, "OLI", "Oli", 1L, "Oli", type, source,
                LocalDateTime.of(2026, 12, 14, 10, 0), 1, 1, 0, 0, 1, "Admin");
    }
}

package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.config.ClientConfig;
import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.bengkel.inventory.desktop.dto.ErrorResponse;
import com.bengkel.inventory.desktop.session.UserSession;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

public class ApiClient {

    private static final System.Logger LOGGER = System.getLogger(ApiClient.class.getName());
    private volatile ClientConfig config;
    private final UserSession session;
    private volatile Runnable onUnauthorized;
    private volatile HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public ApiClient(ClientConfig config, UserSession session, Runnable onUnauthorized) {
        this(config, session, onUnauthorized, HttpClient.newBuilder().connectTimeout(config.connectTimeout()).build(),
                JsonMapper.builder().addModule(new JavaTimeModule())
                        .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build());
    }

    ApiClient(ClientConfig config, UserSession session, Runnable onUnauthorized,
            HttpClient httpClient, ObjectMapper objectMapper) {
        this.config = config;
        this.session = session;
        this.onUnauthorized = onUnauthorized == null ? () -> { } : onUnauthorized;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    public ClientConfig config() {
        return config;
    }

    public void updateTimeouts(ClientConfig updated) {
        if (!config.baseUri().equals(updated.baseUri())) {
            throw new IllegalArgumentException("Alamat server baru memerlukan sesi baru");
        }
        this.httpClient = HttpClient.newBuilder().connectTimeout(updated.connectTimeout()).build();
        this.config = updated;
    }

    public void setOnUnauthorized(Runnable onUnauthorized) {
        this.onUnauthorized = onUnauthorized == null ? () -> { } : onUnauthorized;
    }

    public <T> T get(String path, TypeReference<ApiResponse<T>> responseType) {
        return request("GET", path, null, responseType, config.requestTimeout()).data();
    }

    public <T> T get(String path, TypeReference<ApiResponse<T>> responseType, Duration timeout) {
        return request("GET", path, null, responseType, timeout).data();
    }

    public <T> T post(String path, Object body, TypeReference<ApiResponse<T>> responseType) {
        return request("POST", path, body, responseType, config.requestTimeout()).data();
    }

    public <T> T post(String path, Object body, TypeReference<ApiResponse<T>> responseType, Duration timeout) {
        return request("POST", path, body, responseType, timeout).data();
    }

    public <T> T put(String path, Object body, TypeReference<ApiResponse<T>> responseType) {
        return request("PUT", path, body, responseType, config.requestTimeout()).data();
    }

    public <T> T patch(String path, Object body, TypeReference<ApiResponse<T>> responseType) {
        return request("PATCH", path, body, responseType, config.requestTimeout()).data();
    }

    public String getText(String path, Duration timeout) {
        HttpRequest.Builder request = HttpRequest.newBuilder(resolve(path)).timeout(timeout)
                .header("Accept", "text/csv").GET();
        String token = session.token();
        if (token != null && !token.isBlank()) request.header("Authorization", "Bearer " + token);
        try {
            HttpResponse<String> response = httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString(java.nio.charset.StandardCharsets.UTF_8));
            if (response.statusCode() == 401) { session.clear(); onUnauthorized.run(); }
            if (response.statusCode() < 200 || response.statusCode() >= 300) throw error(response.statusCode(), response.body());
            return response.body();
        } catch (HttpTimeoutException exception) {
            throw new ApiException("TIMEOUT", "Server tidak merespons. Coba lagi.", exception);
        } catch (IOException exception) {
            if (hasCause(exception, ConnectException.class)) throw new ApiException("CONNECTION_FAILED",
                    "Tidak dapat terhubung ke server. Pastikan aplikasi server berjalan.", exception);
            throw new ApiException("CONNECTION_FAILED", "Tidak dapat terhubung ke server.", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ApiException("REQUEST_INTERRUPTED", "Permintaan dibatalkan.", exception);
        }
    }

    private <T> ApiResponse<T> request(String method, String path, Object body,
            TypeReference<ApiResponse<T>> responseType, Duration timeout) {
        HttpRequest.Builder request = HttpRequest.newBuilder(resolve(path))
                .timeout(timeout)
                .header("Accept", "application/json");
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(toJson(body)));
        }
        String token = session.token();
        if (token != null && !token.isBlank()) {
            request.header("Authorization", "Bearer " + token);
        }
        HttpResponse<String> response;
        try {
            response = httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (HttpTimeoutException exception) {
            throw new ApiException("TIMEOUT", "Server tidak merespons. Coba lagi.", exception);
        } catch (IOException exception) {
            if (hasCause(exception, ConnectException.class)) {
                throw new ApiException("CONNECTION_FAILED",
                        "Tidak dapat terhubung ke server. Pastikan aplikasi server berjalan.", exception);
            }
            throw new ApiException("CONNECTION_FAILED", "Tidak dapat terhubung ke server.", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ApiException("REQUEST_INTERRUPTED", "Permintaan dibatalkan.", exception);
        }
        if (response.statusCode() == 401 && !path.equals("/api/auth/login")) {
            session.clear();
            onUnauthorized.run();
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw error(response.statusCode(), response.body());
        }
        try {
            return objectMapper.readValue(response.body(), responseType);
        } catch (JsonProcessingException exception) {
            LOGGER.log(System.Logger.Level.WARNING, "Response server tidak dapat dibaca, status={0}", response.statusCode());
            throw new ApiException("INVALID_RESPONSE", "Respons server tidak dapat diproses.", exception);
        }
    }

    private URI resolve(String path) {
        String normalizedPath = path.startsWith("/") ? path.substring(1) : path;
        String base = config.baseUri().toString();
        if (!base.endsWith("/")) {
            base += "/";
        }
        return URI.create(base).resolve(normalizedPath);
    }

    private String toJson(Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException exception) {
            throw new ApiException("INVALID_REQUEST", "Data permintaan tidak dapat diproses.", exception);
        }
    }

    private ApiException error(int status, String responseBody) {
        if (status == 403) return new ApiException(403, "FORBIDDEN", "Anda tidak memiliki hak akses", List.of());
        try {
            ErrorResponse error = objectMapper.readValue(responseBody, ErrorResponse.class);
            return new ApiException(status, error.code(), error.message(), error.errors());
        } catch (JsonProcessingException exception) {
            return new ApiException(status, "HTTP_ERROR", "Permintaan gagal (" + status + ").", List.of());
        }
    }

    private boolean hasCause(Throwable error, Class<? extends Throwable> type) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (type.isInstance(cause)) {
                return true;
            }
        }
        return false;
    }
}

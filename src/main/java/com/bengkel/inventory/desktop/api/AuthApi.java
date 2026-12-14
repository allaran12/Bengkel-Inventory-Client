package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.fasterxml.jackson.core.type.TypeReference;

public class AuthApi {

    private static final TypeReference<ApiResponse<LoginData>> LOGIN_RESPONSE = new TypeReference<>() { };
    private static final TypeReference<ApiResponse<Void>> LOGOUT_RESPONSE = new TypeReference<>() { };
    private final ApiClient apiClient;

    public AuthApi(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public LoginData login(String username, char[] password) {
        return apiClient.post("/api/auth/login", new LoginRequest(username, password), LOGIN_RESPONSE);
    }

    public void logout() {
        apiClient.post("/api/auth/logout", null, LOGOUT_RESPONSE);
    }

    public record LoginRequest(String username, char[] password) {
        @Override public String toString() { return "LoginRequest[redacted]"; }
    }

    public record LoginData(String accessToken, String tokenType, long expiresIn, String username, String namaRole) {
        @Override public String toString() { return "LoginData[redacted]"; }
    }
}

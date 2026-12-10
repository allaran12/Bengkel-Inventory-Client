package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.SupplierCreateRequest;
import com.bengkel.inventory.desktop.dto.SupplierDto;
import com.bengkel.inventory.desktop.dto.SupplierUpdateRequest;
import com.fasterxml.jackson.core.type.TypeReference;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class SupplierApi {

    private static final TypeReference<ApiResponse<PageDto<SupplierDto>>> PAGE_RESPONSE = new TypeReference<>() { };
    private static final TypeReference<ApiResponse<SupplierDto>> SUPPLIER_RESPONSE = new TypeReference<>() { };
    private final ApiClient apiClient;

    public SupplierApi(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public PageDto<SupplierDto> findAll(String keyword, String status, int page, int size, String sort) {
        StringBuilder path = new StringBuilder("/api/suppliers?page=").append(page)
                .append("&size=").append(size).append("&sort=").append(encode(sort));
        if (keyword != null && !keyword.isBlank()) path.append("&keyword=").append(encode(keyword));
        if (status != null) path.append("&status=").append(encode(status));
        return apiClient.get(path.toString(), PAGE_RESPONSE);
    }

    public SupplierDto create(String namaSupplier, String alamat, String telepon) {
        return apiClient.post("/api/suppliers", new SupplierCreateRequest(namaSupplier, alamat, telepon), SUPPLIER_RESPONSE);
    }

    public SupplierDto update(long id, String namaSupplier, String alamat, String telepon, String status) {
        return apiClient.put("/api/suppliers/" + id,
                new SupplierUpdateRequest(namaSupplier, alamat, telepon, status), SUPPLIER_RESPONSE);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}

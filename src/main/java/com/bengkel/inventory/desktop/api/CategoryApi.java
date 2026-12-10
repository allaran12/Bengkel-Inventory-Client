package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.bengkel.inventory.desktop.dto.CategoryDto;
import com.bengkel.inventory.desktop.dto.CategoryCreateRequest;
import com.bengkel.inventory.desktop.dto.CategoryUpdateRequest;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.fasterxml.jackson.core.type.TypeReference;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class CategoryApi {

    private static final TypeReference<ApiResponse<PageDto<CategoryDto>>> PAGE_RESPONSE = new TypeReference<>() { };
    private static final TypeReference<ApiResponse<CategoryDto>> CATEGORY_RESPONSE = new TypeReference<>() { };
    private final ApiClient apiClient;

    public CategoryApi(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public PageDto<CategoryDto> findAll(String nama, String status, int page, int size, String sort) {
        StringBuilder path = new StringBuilder("/api/categories?page=").append(page)
                .append("&size=").append(size).append("&sort=").append(encode(sort));
        if (nama != null && !nama.isBlank()) {
            path.append("&nama=").append(encode(nama));
        }
        if (status != null) {
            path.append("&status=").append(encode(status));
        }
        return apiClient.get(path.toString(), PAGE_RESPONSE);
    }

    public CategoryDto create(String namaKategori) {
        return apiClient.post("/api/categories", new CategoryCreateRequest(namaKategori), CATEGORY_RESPONSE);
    }

    public CategoryDto update(long id, String namaKategori, String status) {
        return apiClient.put("/api/categories/" + id, new CategoryUpdateRequest(namaKategori, status), CATEGORY_RESPONSE);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

}

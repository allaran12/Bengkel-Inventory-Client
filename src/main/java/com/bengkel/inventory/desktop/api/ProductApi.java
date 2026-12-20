package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.ProductDto;
import com.bengkel.inventory.desktop.dto.ProductStatusRequest;
import com.bengkel.inventory.desktop.dto.ProductUpdateRequest;
import com.fasterxml.jackson.core.type.TypeReference;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class ProductApi {

    private static final TypeReference<ApiResponse<PageDto<ProductDto>>> PAGE_RESPONSE = new TypeReference<>() { };
    private static final TypeReference<ApiResponse<ProductDto>> PRODUCT_RESPONSE = new TypeReference<>() { };
    private final ApiClient apiClient;

    public ProductApi(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public PageDto<ProductDto> findAll(String keyword, Long categoryId, Long supplierId, String stockStatus,
            String status, int page, int size, String sort) {
        StringBuilder path = new StringBuilder("/api/products?page=").append(page)
                .append("&size=").append(size).append("&sort=").append(encode(sort));
        if (keyword != null && !keyword.isBlank()) path.append("&keyword=").append(encode(keyword));
        if (categoryId != null) path.append("&categoryId=").append(categoryId);
        if (supplierId != null) path.append("&supplierId=").append(supplierId);
        if (stockStatus != null && !stockStatus.isBlank()) path.append("&stockStatus=").append(encode(stockStatus));
        if (status != null && !status.isBlank()) path.append("&status=").append(encode(status));
        return apiClient.get(path.toString(), PAGE_RESPONSE);
    }

    public ProductDto findById(long id) {
        return apiClient.get("/api/products/" + id, PRODUCT_RESPONSE);
    }

    public ProductDto update(long id, ProductUpdateRequest request) {
        return apiClient.put("/api/products/" + id, request, PRODUCT_RESPONSE);
    }

    public ProductDto approvePrices(long id, com.bengkel.inventory.desktop.dto.ProductPricesRequest request) {
        return apiClient.put("/api/products/" + id + "/prices", request, PRODUCT_RESPONSE);
    }

    public ProductDto changeStatus(long id, String status) {
        return apiClient.patch("/api/products/" + id + "/status", new ProductStatusRequest(status), PRODUCT_RESPONSE);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}

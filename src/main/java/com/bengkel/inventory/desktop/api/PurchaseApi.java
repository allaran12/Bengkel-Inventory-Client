package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.PurchaseCreateRequest;
import com.bengkel.inventory.desktop.dto.PurchaseDetailDto;
import com.bengkel.inventory.desktop.dto.PurchaseDto;
import com.fasterxml.jackson.core.type.TypeReference;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class PurchaseApi {

    private static final TypeReference<ApiResponse<PageDto<PurchaseDto>>> PAGE_RESPONSE = new TypeReference<>() { };
    private static final TypeReference<ApiResponse<PurchaseDetailDto>> DETAIL_RESPONSE = new TypeReference<>() { };
    private final ApiClient apiClient;

    public PurchaseApi(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public PageDto<PurchaseDto> findAll(String keyword, Long supplierId, String startDate, String endDate,
            int page, int size, String sort) {
        StringBuilder path = new StringBuilder("/api/purchases?page=").append(page)
                .append("&size=").append(size).append("&sort=").append(encode(sort));
        if (keyword != null && !keyword.isBlank()) path.append("&keyword=").append(encode(keyword));
        if (supplierId != null) path.append("&supplierId=").append(supplierId);
        if (startDate != null && !startDate.isBlank()) path.append("&startDate=").append(encode(startDate));
        if (endDate != null && !endDate.isBlank()) path.append("&endDate=").append(encode(endDate));
        return apiClient.get(path.toString(), PAGE_RESPONSE);
    }

    public PurchaseDetailDto create(PurchaseCreateRequest request) {
        return apiClient.post("/api/purchases", request, DETAIL_RESPONSE, Duration.ofSeconds(60));
    }

    public PurchaseDetailDto findById(long id) {
        return apiClient.get("/api/purchases/" + id, DETAIL_RESPONSE);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}

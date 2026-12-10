package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.SaleCreateRequest;
import com.bengkel.inventory.desktop.dto.SaleDetailDto;
import com.bengkel.inventory.desktop.dto.SaleDto;
import com.fasterxml.jackson.core.type.TypeReference;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class SaleApi {
    private static final TypeReference<ApiResponse<PageDto<SaleDto>>> PAGE_RESPONSE = new TypeReference<>() { };
    private static final TypeReference<ApiResponse<SaleDetailDto>> DETAIL_RESPONSE = new TypeReference<>() { };
    private final ApiClient apiClient;

    public SaleApi(ApiClient apiClient) { this.apiClient = apiClient; }

    public PageDto<SaleDto> findAll(String keyword, String startDate, String endDate,
            int page, int size, String sort) {
        StringBuilder path = new StringBuilder("/api/sales?page=").append(page).append("&size=").append(size)
                .append("&sort=").append(encode(sort));
        if (keyword != null && !keyword.isBlank()) path.append("&keyword=").append(encode(keyword));
        if (startDate != null && !startDate.isBlank()) path.append("&startDate=").append(encode(startDate));
        if (endDate != null && !endDate.isBlank()) path.append("&endDate=").append(encode(endDate));
        return apiClient.get(path.toString(), PAGE_RESPONSE);
    }

    public SaleDetailDto create(SaleCreateRequest request) {
        return apiClient.post("/api/sales", request, DETAIL_RESPONSE, Duration.ofSeconds(60));
    }

    public SaleDetailDto findById(long id) { return apiClient.get("/api/sales/" + id, DETAIL_RESPONSE); }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}

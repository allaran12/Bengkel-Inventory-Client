package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class ReportApi {
    public enum Kind {
        STOCK("/api/reports/stock"), PURCHASES("/api/reports/purchases"), SALES("/api/reports/sales"),
        PROFIT("/api/reports/profit"), PRICE_HISTORIES("/api/price-histories");
        private final String path;
        Kind(String path) { this.path = path; }
        public String path() { return path; }
    }
    private static final TypeReference<ApiResponse<PageDto<JsonNode>>> PAGE = new TypeReference<>() { };
    private final ApiClient client;
    public ReportApi(ApiClient client) { this.client = client; }
    public PageDto<JsonNode> find(Kind kind, String startDate, String endDate, Long productId, Long categoryId,
            Long supplierId, int page, int size, String stockStatus, String sort) {
        StringBuilder path = new StringBuilder(kind.path()).append("?page=").append(page).append("&size=").append(size);
        if(sort!=null&&!sort.isBlank()) path.append("&sort=").append(encode(sort));
        if (startDate != null && !startDate.isBlank()) path.append("&startDate=").append(encode(startDate));
        if (endDate != null && !endDate.isBlank()) path.append("&endDate=").append(encode(endDate));
        if (productId != null) path.append("&productId=").append(productId);
        if (categoryId != null) path.append("&categoryId=").append(categoryId);
        if (supplierId != null) path.append("&supplierId=").append(supplierId);
        if (stockStatus != null && !stockStatus.isBlank()) path.append("&stockStatus=").append(encode(stockStatus));
        return client.get(path.toString(), PAGE, Duration.ofSeconds(60));
    }
    public String exportCsv(Kind kind, String startDate, String endDate, Long productId, Long categoryId,
            Long supplierId, String stockStatus) {
        StringBuilder path = new StringBuilder(kind.path()).append("?format=csv");
        if (startDate != null && !startDate.isBlank()) path.append("&startDate=").append(encode(startDate));
        if (endDate != null && !endDate.isBlank()) path.append("&endDate=").append(encode(endDate));
        if (productId != null) path.append("&productId=").append(productId);
        if (categoryId != null) path.append("&categoryId=").append(categoryId);
        if (supplierId != null) path.append("&supplierId=").append(supplierId);
        if (stockStatus != null && !stockStatus.isBlank()) path.append("&stockStatus=").append(encode(stockStatus));
        return client.getText(path.toString(), Duration.ofSeconds(60));
    }
    private String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
}

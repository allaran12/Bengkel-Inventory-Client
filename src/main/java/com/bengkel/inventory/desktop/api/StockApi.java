package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.bengkel.inventory.desktop.dto.PageDto;
import com.bengkel.inventory.desktop.dto.StockAdjustmentCreateRequest;
import com.bengkel.inventory.desktop.dto.StockAdjustmentDto;
import com.bengkel.inventory.desktop.dto.StockMovementDto;
import com.fasterxml.jackson.core.type.TypeReference;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class StockApi {
    private static final TypeReference<ApiResponse<PageDto<StockAdjustmentDto>>> ADJUSTMENT_PAGE = new TypeReference<>() { };
    private static final TypeReference<ApiResponse<PageDto<StockMovementDto>>> MOVEMENT_PAGE = new TypeReference<>() { };
    private static final TypeReference<ApiResponse<StockAdjustmentDto>> ADJUSTMENT = new TypeReference<>() { };
    private final ApiClient apiClient;
    private final SaleApi sales;
    private final PurchaseApi purchases;

    public StockApi(ApiClient apiClient) {
        this.apiClient = apiClient;
        sales = new SaleApi(apiClient);
        purchases = new PurchaseApi(apiClient);
    }

    public String findMovementSource(StockMovementDto movement) {
        Long id = movement.sumberId();
        if (id == null) return null;
        return switch (movement.tipe() == null ? "" : movement.tipe()) {
            case "PURCHASE_IN" -> purchases.findById(id).nomorTransaksi();
            case "SALE_OUT" -> sales.findById(id).nomorTransaksi();
            case "ADJUSTMENT_IN", "ADJUSTMENT_OUT" -> findAdjustmentReason(movement, id);
            default -> null;
        };
    }

    private String findAdjustmentReason(StockMovementDto movement, long id) {
        if (movement.productId() == null || movement.tanggal() == null) return null;
        String day = movement.tanggal().toLocalDate().toString();
        int page = 0;
        PageDto<StockAdjustmentDto> results;
        do {
            results = findAdjustments(movement.productId(), day, day, page++, 100, "tanggal,desc");
            for (StockAdjustmentDto row : results.content()) {
                if (Long.valueOf(id).equals(row.id())) return row.alasan();
            }
        } while (page < results.totalPages() && !Thread.currentThread().isInterrupted());
        return null;
    }

    public StockAdjustmentDto createAdjustment(StockAdjustmentCreateRequest request) {
        return apiClient.post("/api/stock-adjustments", request, ADJUSTMENT);
    }
    public PageDto<StockAdjustmentDto> findAdjustments(Long productId, String startDate, String endDate,
            int page, int size, String sort) {
        StringBuilder path = new StringBuilder("/api/stock-adjustments?page=").append(page).append("&size=").append(size)
                .append("&sort=").append(encode(sort));
        if (productId != null) path.append("&productId=").append(productId);
        if (startDate != null && !startDate.isBlank()) path.append("&startDate=").append(encode(startDate));
        if (endDate != null && !endDate.isBlank()) path.append("&endDate=").append(encode(endDate));
        return apiClient.get(path.toString(), ADJUSTMENT_PAGE);
    }
    public PageDto<StockMovementDto> findMovements(Long productId, Long categoryId, String type,
            String startDate, String endDate, int page, int size, String sort) {
        StringBuilder path = new StringBuilder("/api/stock-movements?page=").append(page).append("&size=").append(size)
                .append("&sort=").append(encode(sort));
        if (productId != null) path.append("&productId=").append(productId);
        if (categoryId != null) path.append("&categoryId=").append(categoryId);
        if (type != null && !type.isBlank()) path.append("&tipe=").append(encode(type));
        if (startDate != null && !startDate.isBlank()) path.append("&startDate=").append(encode(startDate));
        if (endDate != null && !endDate.isBlank()) path.append("&endDate=").append(encode(endDate));
        return apiClient.get(path.toString(), MOVEMENT_PAGE);
    }
    public String exportMovements(Long productId, Long categoryId, String type, String startDate, String endDate) {
        StringBuilder path = new StringBuilder("/api/stock-movements?format=csv");
        if (productId != null) path.append("&productId=").append(productId);
        if (categoryId != null) path.append("&categoryId=").append(categoryId);
        if (type != null && !type.isBlank()) path.append("&tipe=").append(encode(type));
        if (startDate != null && !startDate.isBlank()) path.append("&startDate=").append(encode(startDate));
        if (endDate != null && !endDate.isBlank()) path.append("&endDate=").append(encode(endDate));
        return apiClient.getText(path.toString(), Duration.ofSeconds(60));
    }
    private String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20"); }
}

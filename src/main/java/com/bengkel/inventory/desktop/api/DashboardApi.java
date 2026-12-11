package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.bengkel.inventory.desktop.dto.DashboardSummaryDto;
import com.fasterxml.jackson.core.type.TypeReference;
import java.time.LocalDate;
import java.util.Optional;

public class DashboardApi {

    private static final TypeReference<ApiResponse<DashboardSummaryDto>> SUMMARY_RESPONSE = new TypeReference<>() { };
    private final ApiClient apiClient;

    public DashboardApi(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public DashboardSummaryDto getSummary(Optional<LocalDate> startDate, Optional<LocalDate> endDate) {
        StringBuilder path = new StringBuilder("/api/dashboard/summary");
        if (startDate.isPresent() || endDate.isPresent()) {
            path.append("?");
            if (startDate.isPresent()) {
                path.append("startDate=").append(startDate.get());
                if (endDate.isPresent()) path.append("&");
            }
            if (endDate.isPresent()) {
                path.append("endDate=").append(endDate.get());
            }
        }
        return apiClient.get(path.toString(), SUMMARY_RESPONSE);
    }
}

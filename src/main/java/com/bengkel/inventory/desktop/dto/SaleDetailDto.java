package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SaleDetailDto(Long id, String nomorTransaksi, LocalDateTime tanggal, BigDecimal total,
        BigDecimal totalModal, BigDecimal totalKeuntungan, String status, List<SaleDetailItemDto> details, String username) { }

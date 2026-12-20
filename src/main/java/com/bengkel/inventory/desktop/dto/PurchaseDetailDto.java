package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PurchaseDetailDto(Long id, String nomorTransaksi, LocalDateTime tanggal, Long supplierId,
        String namaSupplier, BigDecimal total, String status, List<PurchaseDetailItemDto> details, String username) { }

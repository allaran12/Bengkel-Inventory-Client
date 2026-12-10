package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SaleDto(Long id, String nomorTransaksi, LocalDateTime tanggal, int jumlahBarang,
        BigDecimal total, BigDecimal totalModal, BigDecimal totalKeuntungan, String status) { }

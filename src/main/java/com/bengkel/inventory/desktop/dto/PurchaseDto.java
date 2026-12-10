package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PurchaseDto(Long id, String nomorTransaksi, LocalDateTime tanggal, Long supplierId,
        String namaSupplier, int jumlahBarang, BigDecimal total, String status) { }

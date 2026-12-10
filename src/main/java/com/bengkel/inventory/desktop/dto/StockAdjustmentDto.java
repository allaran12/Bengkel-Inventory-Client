package com.bengkel.inventory.desktop.dto;

import java.time.LocalDateTime;

public record StockAdjustmentDto(Long id, LocalDateTime tanggal, Long productId, String kodeBarang,
        String namaBarang, int stokSistem, int stokFisik, int selisih, String alasan, String username) { }

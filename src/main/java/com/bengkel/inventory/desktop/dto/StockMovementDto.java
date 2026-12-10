package com.bengkel.inventory.desktop.dto;

import java.time.LocalDateTime;

public record StockMovementDto(Long id, Long productId, String kodeBarang, String namaBarang,
        Long categoryId, String namaKategori, String tipe, Long sumberId, LocalDateTime tanggal,
        int jumlah, int masuk, int keluar, int stokSebelum, int stokSesudah, String username) { }

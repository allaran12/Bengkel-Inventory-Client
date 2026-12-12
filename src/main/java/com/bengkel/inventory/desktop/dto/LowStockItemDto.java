package com.bengkel.inventory.desktop.dto;

public record LowStockItemDto(
    Long productId,
    String kodeBarang,
    String namaBarang,
    int stok,
    int stokMinimum,
    String satuan
) {}

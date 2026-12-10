package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;

public record ProductUpdateRequest(String namaBarang, Long categoryId, String satuan,
        BigDecimal hargaBeli, BigDecimal hargaJual, int stokMinimum) {
}

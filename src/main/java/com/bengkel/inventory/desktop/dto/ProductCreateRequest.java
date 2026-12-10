package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;

public record ProductCreateRequest(String kodeBarang, String namaBarang, Long categoryId, String satuan,
        BigDecimal hargaBeli, BigDecimal hargaJual, int stokMinimum) {
}

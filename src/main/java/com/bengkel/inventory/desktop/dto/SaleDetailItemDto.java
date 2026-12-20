package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;

public record SaleDetailItemDto(Long productId, String kodeBarang, String namaBarang, String satuan,
        int jumlah, BigDecimal hargaJual, BigDecimal hargaModal, BigDecimal subtotal, BigDecimal keuntungan, BigDecimal totalModal) { }

package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;

public record PurchaseDetailItemDto(Long productId, String kodeBarang, String namaBarang, String satuan,
        int jumlah, BigDecimal hargaBeli, BigDecimal subtotal) { }

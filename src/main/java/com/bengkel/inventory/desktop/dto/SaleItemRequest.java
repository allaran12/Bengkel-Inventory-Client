package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;

public record SaleItemRequest(Long productId, int jumlah, BigDecimal hargaJual) { }

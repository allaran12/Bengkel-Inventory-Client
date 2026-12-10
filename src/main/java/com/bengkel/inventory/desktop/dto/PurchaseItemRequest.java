package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;

public record PurchaseItemRequest(Long productId, int jumlah, BigDecimal hargaBeli) { }

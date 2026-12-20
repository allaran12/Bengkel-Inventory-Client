package com.bengkel.inventory.desktop.dto;

public record StockAdjustmentCreateRequest(Long productId, int stokFisik, String alasan, int stokSistem) { }

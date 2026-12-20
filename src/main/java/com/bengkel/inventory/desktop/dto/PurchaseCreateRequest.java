package com.bengkel.inventory.desktop.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PurchaseCreateRequest(Long supplierId, LocalDateTime tanggal, List<PurchaseItemRequest> items, String referensi) { }

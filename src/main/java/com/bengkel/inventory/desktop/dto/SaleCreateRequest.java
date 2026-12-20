package com.bengkel.inventory.desktop.dto;

import java.time.LocalDateTime;
import java.util.List;

public record SaleCreateRequest(LocalDateTime tanggal, List<SaleItemRequest> items, String referensi) { }

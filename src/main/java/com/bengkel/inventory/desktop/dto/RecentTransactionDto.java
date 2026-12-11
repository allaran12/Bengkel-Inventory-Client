package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecentTransactionDto(
    String jenis,
    String nomorTransaksi,
    LocalDateTime tanggal,
    BigDecimal total
) {}

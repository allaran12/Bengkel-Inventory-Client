package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardSummaryDto(
    LocalDate startDate,
    LocalDate endDate,
    int totalJenisBarang,
    int jumlahStokRendah,
    int jumlahStokHabis,
    BigDecimal nilaiPembelian,
    BigDecimal nilaiPenjualan,
    BigDecimal keuntungan,
    List<LowStockItemDto> barangPerluDibeli,
    List<RecentTransactionDto> transaksiTerbaru,
    Long selisihStok,
    Long selisihTransaksi
) {}

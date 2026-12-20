package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;

public record ProductDto(Long id, String kodeBarang, String namaBarang, Long categoryId,
        String namaKategori, String satuan, BigDecimal hargaBeli, BigDecimal hargaJual,
        int stok, int stokMinimum, boolean lowStock, String status, String namaSupplierTerakhir,
        BigDecimal hargaDiskon, boolean hargaDisetujui) {
    public BigDecimal effectivePrice() {
        return hargaDiskon == null ? hargaJual : hargaDiskon;
    }
}

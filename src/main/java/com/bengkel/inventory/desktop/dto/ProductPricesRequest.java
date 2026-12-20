package com.bengkel.inventory.desktop.dto;

import java.math.BigDecimal;

public record ProductPricesRequest(BigDecimal hargaJual, boolean diskonAktif, BigDecimal hargaDiskon) { }

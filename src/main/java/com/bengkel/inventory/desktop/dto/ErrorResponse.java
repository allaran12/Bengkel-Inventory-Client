package com.bengkel.inventory.desktop.dto;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(Instant timestamp, int status, String code, String message, List<FieldErrorDetail> errors) {
}

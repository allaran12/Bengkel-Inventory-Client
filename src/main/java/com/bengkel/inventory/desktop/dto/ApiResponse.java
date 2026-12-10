package com.bengkel.inventory.desktop.dto;

import java.time.Instant;

public record ApiResponse<T>(Instant timestamp, int status, boolean success, String message, T data) {
}

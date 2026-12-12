package com.bengkel.inventory.desktop.dto;

import java.time.Instant;
import java.util.regex.Pattern;

public record BackupDto(String filename, long sizeBytes, Instant createdAt) {
    private static final Pattern FILENAME = Pattern.compile("bengkel_inventory_[0-9]{8}_[0-9]{6}\\.sql");

    public BackupDto {
        if (!isValidFilename(filename) || sizeBytes < 0 || createdAt == null) {
            throw new IllegalArgumentException("Metadata cadangan tidak valid");
        }
    }

    public static boolean isValidFilename(String filename) {
        return filename != null && FILENAME.matcher(filename).matches();
    }
}

package com.bengkel.inventory.desktop.api;

import com.bengkel.inventory.desktop.dto.ApiResponse;
import com.bengkel.inventory.desktop.dto.BackupDto;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.List;

public class BackupApi {
    private final ApiClient client;
    private static final TypeReference<ApiResponse<BackupDto>> RESPONSE = new TypeReference<>() { };

    public BackupApi(ApiClient client) {
        this.client = client;
    }

    public BackupDto create() {
        return metadata(client.post("/api/backups", null, RESPONSE, client.config().reportTimeout()));
    }

    public BackupDto restore(String filename) {
        if (!BackupDto.isValidFilename(filename)) {
            throw new IllegalArgumentException("Nama file cadangan tidak valid");
        }
        return metadata(client.post("/api/backups/restore", new RestoreRequest(filename), RESPONSE, client.config().reportTimeout()));
    }

    private BackupDto metadata(BackupDto backup) {
        if (backup == null) {
            throw new ApiException(0, "INVALID_RESPONSE", "Server tidak mengirim metadata cadangan.", List.of());
        }
        return backup;
    }

    private record RestoreRequest(String filename) { }
}

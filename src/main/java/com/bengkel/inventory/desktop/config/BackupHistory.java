package com.bengkel.inventory.desktop.config;

import com.bengkel.inventory.desktop.dto.BackupDto;
import com.bengkel.inventory.desktop.util.LocalFiles;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BackupHistory {
    private static final int LIMIT = 5;
    private static final JsonMapper JSON = JsonMapper.builder().addModule(new JavaTimeModule()).build();
    private static final TypeReference<Map<String, List<BackupDto>>> TYPE = new TypeReference<>() { };
    private final Path file;

    public BackupHistory(Path file) {
        this.file = file;
    }

    public List<BackupDto> load(URI server) throws IOException {
        return read().getOrDefault(server.toString(), List.of()).stream().limit(LIMIT).toList();
    }

    public synchronized List<BackupDto> remember(URI server, BackupDto backup) throws IOException {
        Map<String, List<BackupDto>> history = read();
        List<BackupDto> latest = new ArrayList<>();
        latest.add(backup);
        history.getOrDefault(server.toString(), List.of()).stream()
                .filter(item -> !item.filename().equals(backup.filename())).limit(LIMIT - 1).forEach(latest::add);
        history.put(server.toString(), latest);
        LocalFiles.write(file, JSON.writeValueAsBytes(history));
        return List.copyOf(latest);
    }

    private Map<String, List<BackupDto>> read() throws IOException {
        try {
            Map<String, List<BackupDto>> history = JSON.readValue(Files.readAllBytes(file), TYPE);
            if (history == null || history.values().stream().anyMatch(items -> items == null || items.contains(null))) {
                throw new IOException("Riwayat cadangan lokal tidak valid");
            }
            return history;
        } catch (NoSuchFileException exception) {
            return new LinkedHashMap<>();
        }
    }
}

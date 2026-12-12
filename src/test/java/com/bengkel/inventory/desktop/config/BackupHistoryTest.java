package com.bengkel.inventory.desktop.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bengkel.inventory.desktop.dto.BackupDto;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BackupHistoryTest {
    @TempDir Path directory;

    @Test
    void storesFiveLatestUniqueBackupsPerServer() throws Exception {
        var path = directory.resolve("backup-history.json");
        var first = URI.create("http://localhost:8080");
        var second = URI.create("https://workshop.example");
        var history = new BackupHistory(path);
        assertTrue(history.load(first).isEmpty());
        for (int i = 0; i < 7; i++) history.remember(first, backup(i));
        history.remember(second, backup(1));
        history.remember(first, backup(4));
        assertEquals(List.of(backup(4), backup(6), backup(5), backup(3), backup(2)),
                new BackupHistory(path).load(first));
        assertEquals(List.of(backup(1)), new BackupHistory(path).load(second));
    }

    @Test
    void keepsUnreadableHistoryIntactOnSave() throws Exception {
        var path = Files.writeString(directory.resolve("backup-history.json"), "{");
        var history = new BackupHistory(path);
        assertThrows(IOException.class, () -> history.remember(URI.create("http://localhost:8080"), backup(1)));
        assertEquals("{", Files.readString(path));
    }

    private static BackupDto backup(int index) {
        return new BackupDto("bengkel_inventory_20261212_08000" + index + ".sql", 4096,
                Instant.parse("2026-12-12T01:00:00Z").plusSeconds(index));
    }
}

package com.bengkel.inventory.desktop.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URI;
import java.time.Duration;
import java.util.Properties;

public record ClientConfig(URI baseUri, Duration connectTimeout, Duration requestTimeout, Duration reportTimeout) {

    public ClientConfig {
        if (baseUri == null || !baseUri.isAbsolute()
                || !("http".equalsIgnoreCase(baseUri.getScheme()) || "https".equalsIgnoreCase(baseUri.getScheme()))) {
            throw new IllegalArgumentException("Alamat server harus berupa URL HTTP atau HTTPS");
        }
        if (connectTimeout == null || connectTimeout.isZero() || connectTimeout.isNegative()
                || requestTimeout == null || requestTimeout.isZero() || requestTimeout.isNegative()
                || reportTimeout == null || reportTimeout.isZero() || reportTimeout.isNegative()) {
            throw new IllegalArgumentException("Batas waktu harus lebih dari 0 detik");
        }
    }

    public static ClientConfig load() throws IOException {
        Properties properties = new Properties();
        Path userConfig = Path.of(System.getProperty("user.home"), ".bengkel-inventory", "client.properties");
        if (Files.isRegularFile(userConfig)) {
            try (InputStream input = Files.newInputStream(userConfig)) {
                properties.load(input);
            }
            return from(properties);
        }
        try (InputStream input = ClientConfig.class.getResourceAsStream("/client.properties")) {
            if (input == null) {
                throw new IOException("client.properties tidak ditemukan");
            }
            properties.load(input);
        }
        return from(properties);
    }

    public static ClientConfig from(Properties properties) {
        return new ClientConfig(
                URI.create(required(properties, "api.base-url")),
                seconds(properties, "api.connect-timeout-seconds"),
                seconds(properties, "api.request-timeout-seconds"),
                seconds(properties, "api.report-timeout-seconds"));
    }

    public void save() throws IOException {
        Path directory = Path.of(System.getProperty("user.home"), ".bengkel-inventory");
        Files.createDirectories(directory);
        Properties properties = new Properties();
        properties.setProperty("api.base-url", baseUri.toString());
        properties.setProperty("api.connect-timeout-seconds", Long.toString(connectTimeout.toSeconds()));
        properties.setProperty("api.request-timeout-seconds", Long.toString(requestTimeout.toSeconds()));
        properties.setProperty("api.report-timeout-seconds", Long.toString(reportTimeout.toSeconds()));
        try (OutputStream output = Files.newOutputStream(directory.resolve("client.properties"))) {
            properties.store(output, "Inventaris Bengkel client settings");
        }
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Properti " + key + " wajib diisi");
        }
        return value.trim();
    }

    private static Duration seconds(Properties properties, String key) {
        try {
            return Duration.ofSeconds(Long.parseLong(required(properties, key)));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Properti " + key + " harus berupa angka detik", exception);
        }
    }
}

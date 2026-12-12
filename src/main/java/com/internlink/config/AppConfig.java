package com.internlink.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Loads database settings. Precedence (highest first):
 * Java system property -> environment variable -> config/db.properties (next to the app) -> bundled db.properties.
 */
public final class AppConfig {

    private static AppConfig instance;
    private final Properties props = new Properties();

    private AppConfig() {
        try (InputStream in = AppConfig.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
            // fall back to defaults below
        }
        Path external = Path.of("config", "db.properties");
        if (Files.isRegularFile(external)) {
            try (Reader reader = Files.newBufferedReader(external)) {
                props.load(reader);
            } catch (IOException ignored) {
                // keep bundled values
            }
        }
    }

    public static synchronized AppConfig get() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }

    public String dbUrl() {
        return value("internlink.db.url", "INTERNLINK_DB_URL", "db.url",
                "jdbc:mysql://localhost:3307/internlink?useSSL=false&allowPublicKeyRetrieval=true");
    }

    public String dbUser() {
        return value("internlink.db.user", "INTERNLINK_DB_USER", "db.user", "internlink_app");
    }

    public String dbPassword() {
        return value("internlink.db.password", "INTERNLINK_DB_PASSWORD", "db.password", "internlink_pass");
    }

    public int poolSize() {
        try {
            return Integer.parseInt(value("internlink.db.pool.size", "INTERNLINK_DB_POOL_SIZE", "db.pool.size", "8"));
        } catch (NumberFormatException e) {
            return 8;
        }
    }

    private String value(String sysProp, String envVar, String fileKey, String fallback) {
        String v = System.getProperty(sysProp);
        if (v == null || v.isBlank()) {
            v = System.getenv(envVar);
        }
        if (v == null || v.isBlank()) {
            v = props.getProperty(fileKey);
        }
        return (v == null || v.isBlank()) ? fallback : v.trim();
    }
}

package com.woodlogix.desktop.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfigLoaderTest {
    private static final String CONFIG_FILE_PROPERTY = "woodlogix.config.file";
    private final String originalConfigFile = System.getProperty(CONFIG_FILE_PROPERTY);
    private final String originalApiBaseUrl =
            System.getProperty("woodlogix.api.base-url");

    @TempDir
    Path temporaryDirectory;

    @AfterEach
    void restoreConfigFileProperty() {
        if (originalConfigFile == null) {
            System.clearProperty(CONFIG_FILE_PROPERTY);
        } else {
            System.setProperty(CONFIG_FILE_PROPERTY, originalConfigFile);
        }
        if (originalApiBaseUrl == null) {
            System.clearProperty("woodlogix.api.base-url");
        } else {
            System.setProperty("woodlogix.api.base-url", originalApiBaseUrl);
        }
    }

    @Test
    void loadsExternalOverridesAndKeepsApplicationDefaults() throws IOException {
        Path externalConfig = temporaryDirectory.resolve("woodlogix.properties");
        Files.writeString(externalConfig,
                "woodlogix.api.base-url=http://127.0.0.1:9090/api/v1/\n");
        System.setProperty(CONFIG_FILE_PROPERTY, externalConfig.toString());
        System.clearProperty("woodlogix.api.base-url");

        Properties properties = ConfigLoader.load();

        assertEquals("http://127.0.0.1:9090/api/v1/",
                properties.getProperty("woodlogix.api.base-url"));
        assertEquals("pt-BR", properties.getProperty("woodlogix.ui.locale"));
    }
}

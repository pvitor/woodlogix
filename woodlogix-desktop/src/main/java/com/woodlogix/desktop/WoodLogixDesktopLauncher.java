package com.woodlogix.desktop;

import javafx.application.Application;

import java.nio.file.Files;
import java.nio.file.Path;

public final class WoodLogixDesktopLauncher {
    private WoodLogixDesktopLauncher() {
    }

    public static void main(String[] args) {
        configurePersistentDirectories();
        Application.launch(AppLauncher.class, args);
    }

    private static void configurePersistentDirectories() {
        String localAppData = System.getenv("LOCALAPPDATA");
        Path root;
        if (localAppData != null && !localAppData.isBlank()) {
            root = Path.of(localAppData).resolve("WoodLogix");
        } else {
            root = Path.of(System.getProperty("user.home"))
                    .resolve(".woodlogix");
        }

        try {
            Files.createDirectories(root.resolve("logs"));
            Files.createDirectories(root.resolve("propostas"));
        } catch (java.io.IOException ignored) {
            // Spring and the UI will report any directory-specific I/O failure.
        }

        if (System.getProperty("logging.file.name") == null
                && System.getenv("WOODLOGIX_LOG_FILE") == null) {
            System.setProperty("logging.file.name",
                    root.resolve("logs").resolve("woodlogix.log").toString());
        }
        if (System.getProperty("woodlogix.proposals.directory") == null) {
            System.setProperty("woodlogix.proposals.directory",
                    root.resolve("propostas").toString());
        }
    }
}

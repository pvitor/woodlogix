package com.woodlogix.desktop.server;

import com.woodlogix.server.WoodLogixServerApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;

public final class LocalServerLifecycle implements AutoCloseable {
    public static final String SERVER_PORT_PROPERTY = "woodlogix.server.port";
    public static final String SERVER_DATABASE_PROPERTY = "woodlogix.server.database.path";
    public static final String SERVER_DATABASE_ENV = "WOODLOGIX_SERVER_DATABASE_PATH";
    public static final String API_BASE_URL_PROPERTY = "woodlogix.api.base-url";

    private final Properties properties;
    private final HttpClient httpClient;
    private ConfigurableApplicationContext serverContext;
    private URI baseUri;
    private int port;
    private Path databasePath;
    private String serverAddress = "127.0.0.1";
    private boolean apiBaseUrlPropertyCaptured;
    private String previousApiBaseUrl;

    public LocalServerLifecycle(Properties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(1))
                .build();
    }

    public synchronized void start() {
        if (isRunning()) {
            return;
        }

        port = resolvePort();
        databasePath = resolveDatabasePath();
        baseUri = URI.create("http://127.0.0.1:" + port + "/api/v1/");
        if (!apiBaseUrlPropertyCaptured) {
            previousApiBaseUrl = System.getProperty(API_BASE_URL_PROPERTY);
            apiBaseUrlPropertyCaptured = true;
        }
        System.setProperty(API_BASE_URL_PROPERTY, baseUri.toString());

        try {
            serverContext = new SpringApplicationBuilder(WoodLogixServerApplication.class)
                    .web(WebApplicationType.SERVLET)
                    .run(
                            "--spring.main.web-application-type=servlet",
                            "--server.address=127.0.0.1",
                            "--server.port=" + port,
                            "--woodlogix.database.path=" + databasePath.toAbsolutePath().normalize(),
                            "--spring.main.banner-mode=off",
                            "--logging.level.root=INFO"
                    );
            awaitAvailable();
        } catch (RuntimeException | Error failure) {
            close();
            throw new IllegalStateException(
                    "Could not start the local WoodLogix Server", failure);
        }
    }

    public synchronized void close() {
        try {
            if (serverContext != null) {
                ConfigurableApplicationContext context = serverContext;
                serverContext = null;
                context.close();
            }
        } finally {
            if (apiBaseUrlPropertyCaptured) {
                if (previousApiBaseUrl == null) {
                    System.clearProperty(API_BASE_URL_PROPERTY);
                } else {
                    System.setProperty(API_BASE_URL_PROPERTY, previousApiBaseUrl);
                }
                apiBaseUrlPropertyCaptured = false;
                previousApiBaseUrl = null;
            }
        }
    }

    public synchronized boolean isRunning() {
        return serverContext != null && serverContext.isActive();
    }

    public URI getBaseUri() {
        return baseUri;
    }

    public int getPort() {
        return port;
    }

    public String getServerAddress() {
        return serverAddress;
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    private void awaitAvailable() {
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (System.nanoTime() < deadline) {
            try {
                HttpRequest request = HttpRequest.newBuilder(
                                URI.create("http://127.0.0.1:" + port + "/api/v1/customers"))
                        .timeout(Duration.ofSeconds(1))
                        .GET()
                        .build();
                HttpResponse<String> response = httpClient.send(
                        request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    return;
                }
            } catch (ConnectException ignored) {
                // Server is still binding.
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(
                        "Interrupted while waiting for the local Server", exception);
            } catch (java.io.IOException ignored) {
                // Server is still starting or not reachable yet.
            }

            try {
                Thread.sleep(100);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(
                        "Interrupted while waiting for the local Server", exception);
            }
        }
        throw new IllegalStateException(
                "The local WoodLogix Server did not become available");
    }

    private int resolvePort() {
        String value = System.getProperty(SERVER_PORT_PROPERTY);
        if (isBlank(value)) {
            value = System.getenv("WOODLOGIX_SERVER_PORT");
        }
        if (isBlank(value)) {
            value = properties.getProperty(SERVER_PORT_PROPERTY, "8080");
        }
        value = value.trim();
        try {
            int resolved = Integer.parseInt(value);
            if (resolved < 1 || resolved > 65535) {
                throw new IllegalArgumentException("invalid port");
            }
            return resolved;
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    SERVER_PORT_PROPERTY + " must be a valid port", exception);
        }
    }

    private Path resolveDatabasePath() {
        String configured = System.getProperty(SERVER_DATABASE_PROPERTY);
        if (isBlank(configured)) {
            configured = System.getenv(SERVER_DATABASE_ENV);
        }
        if (isBlank(configured)) {
            configured = properties.getProperty(SERVER_DATABASE_PROPERTY);
        }

        Path resolved;
        if (!isBlank(configured)) {
            resolved = Path.of(configured);
        } else {
            resolved = defaultDatabaseDirectory().resolve("woodlogix-server.db");
        }

        resolved = resolved.toAbsolutePath().normalize();
        try {
            Path parent = resolved.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(
                    "Could not create the local Server database directory", exception);
        }
        return resolved;
    }

    private static Path defaultDatabaseDirectory() {
        String localAppData = System.getenv("LOCALAPPDATA");
        if (!isBlank(localAppData)) {
            return Path.of(localAppData).resolve("WoodLogix").resolve("data");
        }

        String osName = System.getProperty("os.name", "").toLowerCase();
        Path home = Path.of(System.getProperty("user.home"));
        if (osName.contains("mac")) {
            return home.resolve("Library").resolve("Application Support")
                    .resolve("WoodLogix").resolve("data");
        }
        if (osName.contains("win")) {
            return home.resolve("AppData").resolve("Local")
                    .resolve("WoodLogix").resolve("data");
        }
        return home.resolve(".local").resolve("share")
                .resolve("woodlogix").resolve("data");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

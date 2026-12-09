package com.woodlogix.desktop.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalServerLifecycleTest {
    @TempDir
    Path temporaryDirectory;
    private boolean apiBaseUrlWasPresent;
    private String originalApiBaseUrl;

    @BeforeEach
    void preserveApiBaseUrlProperty() {
        apiBaseUrlWasPresent =
                System.getProperty(LocalServerLifecycle.API_BASE_URL_PROPERTY) != null;
        originalApiBaseUrl =
                System.getProperty(LocalServerLifecycle.API_BASE_URL_PROPERTY);
    }

    @AfterEach
    void restoreApiBaseUrlProperty() {
        if (apiBaseUrlWasPresent) {
            System.setProperty(LocalServerLifecycle.API_BASE_URL_PROPERTY,
                    originalApiBaseUrl);
        } else {
            System.clearProperty(LocalServerLifecycle.API_BASE_URL_PROPERTY);
        }
    }

    @Test
    void startsWithTemporarySqliteAndAnswersHttpOnLoopback() throws Exception {
        int port = availablePort();
        Path serverDatabase = temporaryDirectory.resolve("server.db");
        Path legacyDatabase = temporaryDirectory.resolve("woodlogix_workshop.db");
        Properties properties = properties(port, serverDatabase);
        properties.setProperty("woodlogix.database.path", legacyDatabase.toString());
        LocalServerLifecycle lifecycle = new LocalServerLifecycle(properties);

        try {
            lifecycle.start();

            assertTrue(lifecycle.isRunning());
            assertEquals("127.0.0.1", lifecycle.getServerAddress());
            assertTrue(Files.isRegularFile(serverDatabase));
            assertFalse(Files.exists(legacyDatabase));

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder(
                                    URI.create("http://127.0.0.1:" + port + "/api/v1/customers"))
                            .timeout(Duration.ofSeconds(2))
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode());
            assertTrue(response.body().startsWith("["));
        } finally {
            lifecycle.close();
        }
    }

    @Test
    void rejectsOccupiedPortAndLeavesLifecycleStopped() throws Exception {
        try (ServerSocket occupied = new ServerSocket()) {
            occupied.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0));
            int port = occupied.getLocalPort();
            LocalServerLifecycle lifecycle = new LocalServerLifecycle(
                    properties(port, temporaryDirectory.resolve("occupied.db")));

            assertThrows(IllegalStateException.class, lifecycle::start);
            assertFalse(lifecycle.isRunning());
        }
    }

    @Test
    void closesContextAndReleasesLoopbackPort() throws Exception {
        int port = availablePort();
        LocalServerLifecycle lifecycle = new LocalServerLifecycle(
                properties(port, temporaryDirectory.resolve("close.db")));
        lifecycle.start();

        lifecycle.close();

        assertFalse(lifecycle.isRunning());
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port),
                    250);
            throw new AssertionError("The Server port should be closed");
        } catch (IOException ignored) {
            // Expected after lifecycle shutdown.
        }
    }

    @Test
    void restartsAfterCloseOnTheSameLifecycle() throws Exception {
        int port = availablePort();
        LocalServerLifecycle lifecycle = new LocalServerLifecycle(
                properties(port, temporaryDirectory.resolve("restart.db")));

        try {
            lifecycle.start();

            assertTrue(lifecycle.isRunning());
            assertEquals(200, getCustomersStatus(port));

            lifecycle.close();

            assertFalse(lifecycle.isRunning());
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port),
                        250);
                throw new AssertionError("The Server port should be closed");
            } catch (IOException ignored) {
                // Expected after lifecycle shutdown.
            }

            lifecycle.start();

            assertTrue(lifecycle.isRunning());
            assertEquals(200, getCustomersStatus(port));
        } finally {
            lifecycle.close();
        }
    }

    @Test
    void keepsServerDatabaseSeparatedFromLegacyDesktopDatabase() throws Exception {
        int port = availablePort();
        Path serverDatabase = temporaryDirectory.resolve("server").resolve("woodlogix-server.db");
        Path legacyDatabase = temporaryDirectory.resolve("desktop").resolve("woodlogix_workshop.db");
        Properties properties = properties(port, serverDatabase);
        properties.setProperty("woodlogix.database.path", legacyDatabase.toString());
        LocalServerLifecycle lifecycle = new LocalServerLifecycle(properties);

        try {
            lifecycle.start();
            assertEquals(serverDatabase.toAbsolutePath().normalize(),
                    lifecycle.getDatabasePath());
            assertTrue(Files.isRegularFile(serverDatabase));
            assertFalse(Files.exists(legacyDatabase));
        } finally {
            lifecycle.close();
        }
    }

    @Test
    void restoresPreviousApiBaseUrlPropertyAfterClose() throws Exception {
        int port = availablePort();
        String previous = "http://127.0.0.1:7777/api/v1/";
        System.setProperty(LocalServerLifecycle.API_BASE_URL_PROPERTY, previous);
        LocalServerLifecycle lifecycle = new LocalServerLifecycle(
                properties(port, temporaryDirectory.resolve("property.db")));
        try {
            lifecycle.start();
            assertEquals("http://127.0.0.1:" + port + "/api/v1/",
                    System.getProperty(LocalServerLifecycle.API_BASE_URL_PROPERTY));
        } finally {
            lifecycle.close();
        }
        assertEquals(previous,
                System.getProperty(LocalServerLifecycle.API_BASE_URL_PROPERTY));
    }

    @Test
    void clearsApiBaseUrlPropertyWhenItWasAbsentBeforeStart() throws Exception {
        int port = availablePort();
        System.clearProperty(LocalServerLifecycle.API_BASE_URL_PROPERTY);
        LocalServerLifecycle lifecycle = new LocalServerLifecycle(
                properties(port, temporaryDirectory.resolve("property-clear.db")));
        try {
            lifecycle.start();
            assertTrue(System.getProperty(LocalServerLifecycle.API_BASE_URL_PROPERTY) != null);
        } finally {
            lifecycle.close();
        }
        assertTrue(System.getProperty(LocalServerLifecycle.API_BASE_URL_PROPERTY) == null);
    }

    private Properties properties(int port, Path database) {
        Properties properties = new Properties();
        properties.setProperty(LocalServerLifecycle.SERVER_PORT_PROPERTY,
                Integer.toString(port));
        properties.setProperty(LocalServerLifecycle.SERVER_DATABASE_PROPERTY,
                database.toString());
        return properties;
    }

    private int availablePort() throws IOException {
        try (ServerSocket socket = new ServerSocket()) {
            socket.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0));
            return socket.getLocalPort();
        }
    }

    private int getCustomersStatus(int port) throws IOException, InterruptedException {
        HttpResponse<String> response = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(
                                URI.create("http://127.0.0.1:" + port + "/api/v1/customers"))
                        .timeout(Duration.ofSeconds(2))
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        return response.statusCode();
    }

}

package com.woodlogix.desktop.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.woodlogix.desktop.api.client.ApiHttpClient;
import com.woodlogix.desktop.api.client.Balcao01CommercialCompositionApiClient;
import com.woodlogix.desktop.api.client.CustomerApiClient;
import com.woodlogix.desktop.api.client.MaterialApiClient;
import com.woodlogix.desktop.api.dto.Balcao01CommercialCompositionRequest;
import com.woodlogix.desktop.api.dto.CustomerRequest;
import com.woodlogix.desktop.api.dto.CustomerResponse;
import com.woodlogix.desktop.api.dto.MaterialRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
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
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.util.List;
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
    void createsAndReadsCustomerThroughDesktopHttpAndTemporarySqlite() throws Exception {
        int port = availablePort();
        Path serverDatabase = temporaryDirectory.resolve("customer-integration.db");
        String previousServerPort = System.getProperty(
                LocalServerLifecycle.SERVER_PORT_PROPERTY);
        String previousServerDatabase = System.getProperty(
                LocalServerLifecycle.SERVER_DATABASE_PROPERTY);
        LocalServerLifecycle lifecycle = new LocalServerLifecycle(
                properties(port, serverDatabase));

        try {
            System.setProperty(LocalServerLifecycle.SERVER_PORT_PROPERTY,
                    Integer.toString(port));
            System.setProperty(LocalServerLifecycle.SERVER_DATABASE_PROPERTY,
                    serverDatabase.toString());

            lifecycle.start();

            assertEquals(port, lifecycle.getPort());
            assertEquals(serverDatabase.toAbsolutePath().normalize(),
                    lifecycle.getDatabasePath());

            ApiHttpClient httpClient = new ApiHttpClient(
                    lifecycle.getBaseUri(),
                    Duration.ofSeconds(1),
                    Duration.ofSeconds(2));
            CustomerApiClient customerClient = new CustomerApiClient(httpClient);

            CustomerRequest request = new CustomerRequest(
                    "Ana Integrated", "11999991111", "ana.integrated@example.test", "Street 1");
            CustomerResponse created = customerClient.create(request);

            assertTrue(created.id() != null && !created.id().isBlank());
            assertEquals(request.fullName(), created.fullName());
            assertEquals(request.phone(), created.phone());
            assertEquals(request.email(), created.email());
            assertEquals(request.address(), created.address());

            List<CustomerResponse> customers = customerClient.findAll();
            CustomerResponse persistedByHttp = customers.stream()
                    .filter(customer -> created.id().equals(customer.id()))
                    .findFirst()
                    .orElseThrow();

            assertEquals(created, persistedByHttp);

            String databaseUrl = "jdbc:sqlite:"
                    + lifecycle.getDatabasePath();
            try (Connection connection = DriverManager.getConnection(databaseUrl);
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT id, full_name, phone, email, address "
                                 + "FROM customers WHERE id = ?")) {
                statement.setString(1, created.id());
                try (ResultSet result = statement.executeQuery()) {
                    assertTrue(result.next());
                    assertEquals(created.id(), result.getString("id"));
                    assertEquals(request.fullName(), result.getString("full_name"));
                    assertEquals(request.phone(), result.getString("phone"));
                    assertEquals(request.email(), result.getString("email"));
                    assertEquals(request.address(), result.getString("address"));
                    assertFalse(result.next());
                }
            }

            lifecycle.close();

            assertFalse(lifecycle.isRunning());
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port),
                        250);
                throw new AssertionError("The Server port should be closed");
            } catch (IOException ignored) {
                // Expected after lifecycle shutdown.
            }
        } finally {
            lifecycle.close();
            if (previousServerPort == null) {
                System.clearProperty(LocalServerLifecycle.SERVER_PORT_PROPERTY);
            } else {
                System.setProperty(LocalServerLifecycle.SERVER_PORT_PROPERTY,
                        previousServerPort);
            }
            if (previousServerDatabase == null) {
                System.clearProperty(LocalServerLifecycle.SERVER_DATABASE_PROPERTY);
            } else {
                System.setProperty(LocalServerLifecycle.SERVER_DATABASE_PROPERTY,
                        previousServerDatabase);
            }
        }
    }

    @Test
    void consumesCompleteBalcaoCompositionFromEmbeddedServer() throws Exception {
        int port = availablePort();
        LocalServerLifecycle lifecycle = new LocalServerLifecycle(
                properties(port, temporaryDirectory.resolve("balcao-composition.db")));
        try {
            lifecycle.start();
            ApiHttpClient http = new ApiHttpClient(
                    lifecycle.getBaseUri(), Duration.ofSeconds(2), Duration.ofSeconds(10));
            MaterialApiClient materials = new MaterialApiClient(http);
            String mdf18 = materials.create(new MaterialRequest(
                    "MDF 18", "White", new BigDecimal("18"),
                    new BigDecimal("2750"), new BigDecimal("1840"),
                    new BigDecimal("200"))).id();
            String mdf6 = materials.create(new MaterialRequest(
                    "MDF 6", "White", new BigDecimal("6"),
                    new BigDecimal("2750"), new BigDecimal("1840"),
                    new BigDecimal("120"))).id();
            var request = new Balcao01CommercialCompositionRequest(mdf18, mdf6);
            var client = new Balcao01CommercialCompositionApiClient(http);
            var result = client.calculate(request);
            var withoutMdf6 = client.calculate(
                    new Balcao01CommercialCompositionRequest(mdf18, null));
            ObjectMapper mapper = new ObjectMapper();
            HttpResponse<String> raw = HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder(lifecycle.getBaseUri().resolve(
                                    "furniture/balcao-01/commercial-composition"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(
                                    mapper.writeValueAsString(request)))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            assertEquals(200, raw.statusCode());
            assertEquals(mapper.readTree(raw.body()),
                    mapper.readTree(mapper.writeValueAsString(result)));
            assertEquals(6, result.composition().calculatedLines().size());
            assertEquals(2, result.composition().estimatedLines().size());
            assertEquals("PRICE_PENDING",
                    result.composition().solidComponents().get(0).commercialStatus());
            assertTrue(result.composition().incomplete());
            assertFalse(result.resolved().manufacturingReady());
            assertTrue(withoutMdf6.resolved().pendingTechnicalData().contains(
                    "MDF6_MATERIAL_REQUIRED"));
            assertEquals(5, withoutMdf6.composition().calculatedLines().size());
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

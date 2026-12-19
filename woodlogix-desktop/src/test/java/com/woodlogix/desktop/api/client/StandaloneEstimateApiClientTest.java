package com.woodlogix.desktop.api.client;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.woodlogix.desktop.api.dto.StandaloneEstimateRequest;
import com.woodlogix.desktop.api.dto.StandaloneEstimateResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StandaloneEstimateApiClientTest {
    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void supportsCrudWithExactJsonAndEncodedIds() throws IOException {
        List<String> requests = new ArrayList<>();
        List<String> bodies = new ArrayList<>();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/standalone-estimates", exchange -> {
            String method = exchange.getRequestMethod();
            requests.add(method + " " + exchange.getRequestURI().getRawPath());
            if ("POST".equals(method) || "PUT".equals(method)) {
                bodies.add(new String(
                        exchange.getRequestBody().readAllBytes(),
                        StandardCharsets.UTF_8));
            }
            if ("DELETE".equals(method)) {
                respond(exchange, 204, "");
            } else if ("GET".equals(method)
                    && exchange.getRequestURI().getPath()
                    .equals("/api/v1/standalone-estimates")) {
                respond(exchange, 200, "[" + responseJson() + "]");
            } else {
                respond(exchange, "POST".equals(method) ? 201 : 200, responseJson());
            }
        });
        server.start();
        StandaloneEstimateApiClient client = client(Duration.ofSeconds(2));
        StandaloneEstimateRequest request = request();

        StandaloneEstimateResponse created = client.create(request);
        List<StandaloneEstimateResponse> found = client.findAllValid();
        StandaloneEstimateResponse loaded = client.findById("estimate/id 1");
        StandaloneEstimateResponse updated =
                client.update("estimate/id 1", request);
        client.delete("estimate/id 1");

        assertEquals(new BigDecimal("123.4500000000000001"),
                created.hourlyRate());
        assertEquals(LocalDate.of(2027, 1, 15), created.expiresOn());
        assertEquals(List.of("line-b", "line-a"),
                created.lines().stream()
                        .map(StandaloneEstimateResponse.LineResponse::id)
                        .toList());
        assertEquals(List.of("hardware-b", "hardware-a"),
                found.get(0).hardwares().stream()
                        .map(StandaloneEstimateResponse.HardwareResponse::hardwareId)
                        .toList());
        assertEquals(created, loaded);
        assertEquals(created, updated);
        assertEquals(List.of(
                "POST /api/v1/standalone-estimates",
                "GET /api/v1/standalone-estimates",
                "GET /api/v1/standalone-estimates/estimate%2Fid%201",
                "PUT /api/v1/standalone-estimates/estimate%2Fid%201",
                "DELETE /api/v1/standalone-estimates/estimate%2Fid%201"
        ), requests);
        assertEquals(2, bodies.size());
        assertTrue(bodies.stream().allMatch(body ->
                body.contains("\"expiresOn\":\"2027-01-15\"")));
        assertTrue(bodies.stream().allMatch(body ->
                body.contains("\"hourlyRate\":123.4500000000000001")));
        assertTrue(bodies.stream().allMatch(body ->
                body.indexOf("\"id\":\"line-b\"")
                        < body.indexOf("\"id\":\"line-a\"")));
    }

    @Test
    void exposesBadRequestNotFoundAndGoneResponses() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/standalone-estimates", exchange -> {
            String path = exchange.getRequestURI().getPath();
            int status = path.endsWith("/bad") ? 400
                    : path.endsWith("/missing") ? 404
                    : 410;
            String key = status == 410
                    ? "error.standalone-estimate-expired"
                    : "error.standalone-estimate";
            respond(exchange, status,
                    "{\"code\":\"ERROR\",\"messageKey\":\"" + key
                            + "\",\"fieldErrors\":[],\"diagnosticId\":null}");
        });
        server.start();
        StandaloneEstimateApiClient client = client(Duration.ofSeconds(2));

        assertEquals(400, assertThrows(ApiHttpException.class,
                () -> client.findById("bad")).statusCode());
        assertEquals(404, assertThrows(ApiHttpException.class,
                () -> client.update("missing", request())).statusCode());
        ApiHttpException expired = assertThrows(ApiHttpException.class,
                () -> client.findById("expired"));
        assertEquals(410, expired.statusCode());
        assertEquals("error.standalone-estimate-expired", expired.messageKey());
    }

    @Test
    void exposesUnprocessableEntityResponses() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/standalone-estimates", exchange ->
                respond(exchange, 422,
                        "{\"code\":\"VALIDATION_ERROR\","
                                + "\"messageKey\":\"validation.invalid\","
                                + "\"fieldErrors\":[],\"diagnosticId\":null}"));
        server.start();

        ApiHttpException failure = assertThrows(ApiHttpException.class,
                () -> client(Duration.ofSeconds(2)).create(request()));

        assertEquals(422, failure.statusCode());
        assertEquals("VALIDATION_ERROR", failure.code());
    }

    @Test
    void reportsConnectionFailuresAndTimeouts() throws Exception {
        CountDownLatch requestReceived = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/standalone-estimates", exchange -> {
            requestReceived.countDown();
            try {
                release.await(2, TimeUnit.SECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            respond(exchange, 200, responseJson());
        });
        server.start();

        int port = server.getAddress().getPort();
        ApiTransportException timeout = assertThrows(ApiTransportException.class,
                () -> client(Duration.ofMillis(100)).findAllValid());
        try {
            assertEquals(ApiTransportException.Reason.TIMEOUT, timeout.reason());
            assertTrue(requestReceived.await(2, TimeUnit.SECONDS));
        } finally {
            release.countDown();
        }

        server.stop(0);
        server = null;
        StandaloneEstimateApiClient unavailableClient = new StandaloneEstimateApiClient(
                new ApiHttpClient(
                        URI.create("http://127.0.0.1:" + port + "/api/v1"),
                        Duration.ofMillis(500),
                        Duration.ofSeconds(1)));
        ApiTransportException failure = assertThrows(ApiTransportException.class,
                unavailableClient::findAllValid);
        assertEquals(ApiTransportException.Reason.CONNECTION_FAILURE, failure.reason());
    }

    private StandaloneEstimateApiClient client(Duration timeout) {
        return new StandaloneEstimateApiClient(new ApiHttpClient(
                URI.create("http://127.0.0.1:"
                        + server.getAddress().getPort() + "/api/v1"),
                Duration.ofSeconds(1),
                timeout));
    }

    private static StandaloneEstimateRequest request() {
        return new StandaloneEstimateRequest(
                "Customer",
                new BigDecimal("15.0000000000000001"),
                new BigDecimal("2.50"),
                new BigDecimal("123.4500000000000001"),
                new BigDecimal("20.00"),
                new BigDecimal("30.00"),
                LocalDate.of(2027, 1, 15),
                List.of(
                        new StandaloneEstimateRequest.LineRequest(
                                "line-b", "Panel B", new BigDecimal("600.001"),
                                new BigDecimal("400.002"), 2, "material-1",
                                null, false, false, false, false),
                        new StandaloneEstimateRequest.LineRequest(
                                "line-a", "Panel A", new BigDecimal("300.00"),
                                new BigDecimal("200.00"), 1, "material-2",
                                "edge-1", true, false, false, false)),
                List.of(
                        new StandaloneEstimateRequest.HardwareRequest("hardware-b", 3),
                        new StandaloneEstimateRequest.HardwareRequest("hardware-a", 1)));
    }

    private static String responseJson() {
        return """
                {
                  "id":"estimate-1",
                  "customerName":"Customer",
                  "wasteFactor":15.0000000000000001,
                  "estimatedHours":2.50,
                  "hourlyRate":123.4500000000000001,
                  "machineRate":20.00,
                  "profitMargin":30.00,
                  "expiresOn":"2027-01-15",
                  "lines":[
                    {
                      "id":"line-b","name":"Panel B","lengthMm":600.001,
                      "widthMm":400.002,"quantity":2,"materialId":"material-1",
                      "edgeBandingId":null,"edgeTop":false,"edgeBottom":false,
                      "edgeLeft":false,"edgeRight":false
                    },
                    {
                      "id":"line-a","name":"Panel A","lengthMm":300.00,
                      "widthMm":200.00,"quantity":1,"materialId":"material-2",
                      "edgeBandingId":"edge-1","edgeTop":true,"edgeBottom":false,
                      "edgeLeft":false,"edgeRight":false
                    }
                  ],
                  "hardwares":[
                    {"hardwareId":"hardware-b","quantity":3},
                    {"hardwareId":"hardware-a","quantity":1}
                  ]
                }
                """;
    }

    private static void respond(
            HttpExchange exchange,
            int status,
            String body
    ) throws IOException {
        byte[] response = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, status == 204 ? -1 : response.length);
        if (status != 204) {
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        }
        exchange.close();
    }
}

package com.woodlogix.desktop.api.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.woodlogix.desktop.api.dto.Balcao01CommercialCompositionRequest;
import com.woodlogix.desktop.api.dto.Balcao01CommercialCompositionResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Balcao01CommercialCompositionApiClientTest {
    private static final String PATH = "/api/v1/furniture/balcao-01/commercial-composition";
    private final ObjectMapper objectMapper = new ObjectMapper();
    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void postsBothMaterialIdsOrNullAndPreservesCompleteResponse() throws Exception {
        List<String> requests = new ArrayList<>();
        List<String> bodies = new ArrayList<>();
        startServer(exchange -> {
            requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath());
            bodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            respond(exchange, 200, responseJson());
        });
        Balcao01CommercialCompositionApiClient client = client();

        Balcao01CommercialCompositionResponse result = client.calculate(
                new Balcao01CommercialCompositionRequest("mdf18", "mdf6"));
        Balcao01CommercialCompositionResponse withoutMdf6 = client.calculate(
                new Balcao01CommercialCompositionRequest("mdf18", null));

        assertEquals(List.of("POST " + PATH, "POST " + PATH), requests);
        assertEquals(objectMapper.readTree("""
                {"mdf18MaterialId":"mdf18","mdf6MaterialId":"mdf6"}
                """), objectMapper.readTree(bodies.get(0)));
        assertEquals(objectMapper.readTree("""
                {"mdf18MaterialId":"mdf18","mdf6MaterialId":null}
                """), objectMapper.readTree(bodies.get(1)));
        assertEquals(objectMapper.readTree(responseJson()),
                objectMapper.readTree(objectMapper.writeValueAsString(result)));
        assertEquals(result, withoutMdf6);
        assertFalse(result.resolved().manufacturingReady());
        assertEquals(new BigDecimal("382.50"),
                result.resolved().geometry().fixedShelfPosition().centerMm());
        assertEquals(new BigDecimal("6.50"),
                result.resolved().geometry().backPanelGeometry().channelGeometry()
                        .nominalWidthMm());
        assertEquals("FRONT_LEFT",
                result.resolved().geometry().footGeometry().assemblies().get(0).corner());
        assertEquals("PENDING", result.resolved().geometry().frontDoorGeometry()
                .hingePreparation().positionStatus());
        assertEquals("CALCULATED", result.composition().calculatedLines().get(0)
                .technicalStatus());
        assertNull(result.composition().estimatedLines().get(0).workpiece().edgeBanding());
        assertNull(result.composition().pendingLines().get(0).workpiece());
        assertEquals(6, result.composition().hardwareUsages().get(0).quantity());
        assertEquals("PRICE_PENDING",
                result.composition().solidComponents().get(0).commercialStatus());
        assertEquals("123456789012345678901234567890",
                result.composition().solidVolumeTotalMm3());
        assertEquals(new BigDecimal("123456789012345678901234567.890"),
                result.composition().solidVolumeTotalCm3());
        assertEquals(123.45, result.composition().calculatedSubtotal());
        assertEquals(67.89, result.composition().estimatedSubtotal());
        assertTrue(result.composition().incomplete());
    }

    @Test
    void propagatesBadRequestAndNotFoundWithoutInterpretingThem() throws Exception {
        startServer(exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8);
            int status = body.contains("missing") ? 404 : 400;
            String key = status == 404 ? "error.material-not-found" : "validation.material-invalid";
            respond(exchange, status, "{\"code\":\"ERROR\",\"messageKey\":\"" + key
                    + "\",\"fieldErrors\":[],\"diagnosticId\":null}");
        });
        Balcao01CommercialCompositionApiClient client = client();

        ApiHttpException invalid = assertThrows(ApiHttpException.class,
                () -> client.calculate(new Balcao01CommercialCompositionRequest("bad", null)));
        ApiHttpException missing = assertThrows(ApiHttpException.class,
                () -> client.calculate(new Balcao01CommercialCompositionRequest("missing", null)));

        assertEquals(400, invalid.statusCode());
        assertEquals("validation.material-invalid", invalid.messageKey());
        assertEquals(404, missing.statusCode());
        assertEquals("error.material-not-found", missing.messageKey());
        assertEquals(ApiHttpException.ErrorBody.STRUCTURED, invalid.errorBody());
        assertEquals(ApiHttpException.ErrorBody.STRUCTURED, missing.errorBody());
    }

    @Test
    void propagatesTransportFailure() throws Exception {
        startServer(exchange -> respond(exchange, 200, responseJson()));
        Balcao01CommercialCompositionApiClient client = client();
        server.stop(0);
        server = null;

        ApiTransportException failure = assertThrows(ApiTransportException.class,
                () -> client.calculate(new Balcao01CommercialCompositionRequest("mdf18", null)));
        assertEquals(ApiTransportException.Reason.CONNECTION_FAILURE, failure.reason());
    }

    @Test
    void propagatesInvalidSuccessfulJson() throws Exception {
        startServer(exchange -> respond(exchange, 200, "{invalid"));

        ApiResponseException failure = assertThrows(ApiResponseException.class,
                () -> client().calculate(
                        new Balcao01CommercialCompositionRequest("mdf18", null)));
        assertEquals(200, failure.statusCode());
    }

    private void startServer(HttpHandler handler) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", handler);
        server.start();
    }

    private Balcao01CommercialCompositionApiClient client() {
        URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api/v1/");
        return new Balcao01CommercialCompositionApiClient(
                new ApiHttpClient(base, Duration.ofSeconds(2), Duration.ofSeconds(2)));
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private static String responseJson() {
        return """
                {
                  "resolved": {
                    "template":{"templateId":"template-balcao-01","code":"BALCAO-01","name":"Balcão 01"},
                    "templateVersion":{"versionId":"v1","templateId":"template-balcao-01",
                      "versionCode":"1-preliminary","ruleSetId":"BALCAO-01-PREVIEW-1",
                      "manufacturingApproved":false},
                    "configuration":{"externalWidthMm":1200.00,"externalDepthMm":550.00,
                      "externalHeightMm":900.00,"bodyHeightMm":800.00,"footHeightMm":100.00,
                      "doorCount":2,"fixedShelfCount":1,"backThicknessMm":6.00},
                    "geometry": {
                      "fixedShelfPosition":{"reference":"BODY","lowerFaceMm":373.00,
                        "upperFaceMm":392.00,"centerMm":382.50},
                      "backPanelGeometry":{"nominalWidthMm":1164.00,"nominalHeightMm":764.00,
                        "nominalThicknessMm":6.00,"channelGeometry":{"nominalWidthMm":6.50,
                          "nominalDepthMm":8.00,"rearEdgeOffsetMm":15.00,"offsetReference":"REAR",
                          "grooveCount":4,"grooveComponents":["LEFT","RIGHT"]},
                        "finalCutDimensionsApproved":false,"fixedShelfDepthRelationshipPending":true},
                      "footGeometry": {
                        "footSpecification":{"widthMm":50.00,"depthMm":50.00,"heightMm":100.00,
                          "externalSetbackMm":50.00},
                        "blockSpecification":{"widthMm":82.00,"depthMm":50.00,"heightMm":36.00},
                        "assemblies":[{"corner":"FRONT_LEFT",
                          "foot":{"corner":"FRONT_LEFT","specification":{"widthMm":50.00,
                            "depthMm":50.00,"heightMm":100.00,"externalSetbackMm":50.00},
                            "minimumXmm":50.00,"maximumXmm":100.00,"minimumYmm":50.00,
                            "maximumYmm":100.00,"minimumZmm":0.00,"maximumZmm":100.00},
                          "block":{"corner":"FRONT_LEFT","specification":{"widthMm":82.00,
                            "depthMm":50.00,"heightMm":36.00},"minimumXmm":18.00,
                            "maximumXmm":100.00,"minimumYmm":50.00,"maximumYmm":100.00,
                            "minimumZmm":118.00,"maximumZmm":154.00}}],
                        "externalWidthMm":1200.00,"externalDepthMm":550.00,"sideThicknessMm":18.00,
                        "baseThicknessMm":18.00,"baseUpperFaceMm":118.00,
                        "rearGrooveClearanceMm":28.50},
                      "frontDoorGeometry":{"doors":[{"id":"door","side":"LEFT","name":"Door",
                        "nominalWidthMm":597.00,"nominalHeightMm":796.00,"nominalThicknessMm":18.00,
                        "quantity":1,"material":{"id":"mdf18","name":"MDF","color":"White",
                          "thicknessMm":18.00,"lengthMm":2750.00,"widthMm":1840.00,
                          "pricePerSheet":200.50}}],
                        "nominalWidthMm":597.00,"nominalHeightMm":796.00,"nominalThicknessMm":18.00,
                        "leftOuterGapMm":2.00,"rightOuterGapMm":2.00,"interDoorGapMm":2.00,
                        "topGapMm":2.00,"bottomGapMm":2.00,"finalCutDimensionsApproved":false,
                        "mountingType":"OVERLAY","mountingValidationStatus":"PENDING",
                        "hingePreparation":{"hingeCode":"71B3550","mountingPlateCode":"173L6100",
                          "openingAngleDegrees":110,"cupDiameterMm":35.00,"cupDepthMm":13.00,
                          "damped":true,"hypothesisCountPerDoor":3,"countStatus":"PENDING",
                          "doorWeightStatus":"PENDING","positionStatus":"PENDING",
                          "lowerHingeInterferenceStatus":"PENDING","holeReleaseStatus":"PENDING",
                          "manufacturingReleaseStatus":"PENDING","fdMm":11.00,"bMm":5.00,
                          "nominalHeightHMm":0.00,"physicalPlateHeightMm":8.50,
                          "verticalAdjustmentMinimumMm":-3.00,"verticalAdjustmentMaximumMm":3.00,
                          "lateralAdjustmentMinimumMm":-2.00,"lateralAdjustmentMaximumMm":2.00,
                          "depthAdjustmentMinimumMm":-2.00,"depthAdjustmentMaximumMm":3.00,
                          "nominalOverlayMm":16.00,"minimumReferenceGapMm":0.80,
                          "minimumReferenceGapScopeStatus":"PENDING","doorThicknessMm":18.00,
                          "drillingPositionsModeled":false,"manufacturingReady":false}}
                    },
                    "manufacturingReady":false,"pendingTechnicalData":["HINGE"],
                    "assumptions":["Preliminary"]
                  },
                  "composition": {
                    "calculatedLines":[{"id":"side","description":"Side","technicalStatus":"CALCULATED",
                      "commercialStatus":"PRICED","workpiece":{"id":"side","name":"Side",
                        "lengthMm":800.0,"widthMm":550.0,"quantity":1,
                        "material":{"id":"mdf18","name":"MDF","color":"White","thicknessMm":18.00,
                          "lengthMm":2750.00,"widthMm":1840.00,"pricePerSheet":200.50},
                        "edgeBanding":{"id":"edge","name":"PVC","widthMm":22.0,
                          "pricePerLinearMeter":2.5},"edgeTop":true,"edgeBottom":false,
                        "edgeLeft":true,"edgeRight":false},"pendingData":null}],
                    "estimatedLines":[{"id":"door","description":"Door","technicalStatus":"ESTIMATED",
                      "commercialStatus":"PRICED","workpiece":{"id":"door","name":"Door",
                        "lengthMm":796.0,"widthMm":597.0,"quantity":2,
                        "material":{"id":"mdf18","name":"MDF","color":"White","thicknessMm":18.00,
                          "lengthMm":2750.00,"widthMm":1840.00,"pricePerSheet":200.50},
                        "edgeBanding":null,"edgeTop":false,"edgeBottom":false,"edgeLeft":false,
                        "edgeRight":false},"pendingData":null}],
                    "pendingLines":[{"id":"HINGE","description":"Hinge","technicalStatus":"PENDING",
                      "commercialStatus":"NOT_APPLICABLE","workpiece":null,"pendingData":"HINGE"}],
                    "hardwareUsages":[{"hardware":{"id":"hinge","name":"Hinge","unit":"UNIT",
                      "unitPrice":12.5},"quantity":6}],
                    "solidComponents":[{"id":"feet","description":"Feet","lengthMm":"50",
                      "widthMm":"50","heightMm":"100","quantity":4,"technicalStatus":"CALCULATED",
                      "commercialStatus":"PRICE_PENDING",
                      "unitVolumeMm3":"30864197253086419725308641972",
                      "totalVolumeMm3":"123456789012345678901234567890",
                      "totalVolumeCm3":123456789012345678901234567.890,
                      "totalVolumeM3":123456789012345678901.234567890}],
                    "solidVolumeTotalMm3":"123456789012345678901234567890",
                    "solidVolumeTotalCm3":123456789012345678901234567.890,
                    "solidVolumeTotalM3":123456789012345678901.234567890,
                    "calculatedSubtotal":123.45,"estimatedSubtotal":67.89,
                    "areaBasedSheetPurchaseEstimate":320.0,"nominalWasteFactorPercentage":0.0,
                    "assumptions":["Partial estimate"],"incomplete":true
                  }
                }
                """;
    }
}

package com.woodlogix.server.api.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.woodlogix.application.edgebanding.EdgeBandingCatalogPort;
import com.woodlogix.application.hardware.HardwareCatalogPort;
import com.woodlogix.application.material.MaterialCatalogPort;
import com.woodlogix.application.standalone.StandaloneEstimateManagement;
import com.woodlogix.application.standalone.StandaloneEstimatePersistencePort;
import com.woodlogix.application.transaction.TransactionPort;
import com.woodlogix.server.WoodLogixServerApplication;
import com.woodlogix.server.api.dto.ApiErrorResponse;
import com.woodlogix.server.api.dto.StandaloneEstimateRequest;
import com.woodlogix.server.api.dto.StandaloneEstimateResponse;
import com.woodlogix.server.api.mapper.StandaloneEstimateMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = WoodLogixServerApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
class StandaloneEstimateControllerIntegrationTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);
    private static final LocalDate EXPIRES_ON = TODAY.plusDays(15);

    @TempDir
    static Path temporaryDirectory;

    @Autowired
    private StandaloneEstimatePersistencePort estimates;

    @Autowired
    private MaterialCatalogPort materials;

    @Autowired
    private EdgeBandingCatalogPort edgeBandings;

    @Autowired
    private HardwareCatalogPort hardwares;

    @Autowired
    private TransactionPort transactions;

    @Autowired
    private StandaloneEstimateMapper mapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mockMvc;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("woodlogix.database.path",
                () -> temporaryDirectory.resolve("standalone-estimates-api.db").toString());
        registry.add("spring.main.banner-mode", () -> "off");
        registry.add("logging.level.root", () -> "ERROR");
        registry.add("logging.file.name", () -> "");
    }

    @BeforeEach
    void setUp() {
        clearFixtures();
        insertCatalogReferences();
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-18T12:00:00Z"),
                ZoneOffset.UTC);
        StandaloneEstimateManagement management = new StandaloneEstimateManagement(
                estimates,
                materials,
                edgeBandings,
                hardwares,
                transactions,
                clock);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new StandaloneEstimateController(
                        management,
                        mapper))
                .build();
    }

    @Test
    void createsEstimateAndReturns201WithPreciseValuesAndOrderedLines() throws Exception {
        StandaloneEstimateResponse response = create(request(EXPIRES_ON));

        assertNotNull(response.id());
        assertEquals(new BigDecimal("12.34567890123456789"), response.wasteFactor());
        assertEquals(List.of("First", "Second"),
                response.lines().stream()
                        .map(StandaloneEstimateResponse.LineResponse::name)
                        .toList());
        assertNotNull(response.lines().get(0).id());
        assertNotNull(response.lines().get(1).id());
        assertEquals(1, count("standalone_estimates", "id", response.id()));
        assertEquals("12.34567890123456789", jdbc.queryForObject(
                "SELECT waste_factor FROM standalone_estimates WHERE id = ?",
                String.class,
                response.id()));
    }

    @Test
    void listsOnlyValidEstimates() throws Exception {
        StandaloneEstimateResponse valid = create(request(EXPIRES_ON));
        create(request(TODAY.minusDays(1)));

        List<StandaloneEstimateResponse> responses = read(mockMvc.perform(
                        get("/api/v1/standalone-estimates")
                                .accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andReturn(), new TypeReference<>() {
        });

        assertEquals(List.of(valid.id()),
                responses.stream().map(StandaloneEstimateResponse::id).toList());
    }

    @Test
    void getsEstimateById() throws Exception {
        StandaloneEstimateResponse created = create(request(EXPIRES_ON));

        StandaloneEstimateResponse response = read(mockMvc.perform(
                        get("/api/v1/standalone-estimates/{id}", created.id())
                                .accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn(), StandaloneEstimateResponse.class);

        assertEquals(created, response);
    }

    @Test
    void updatesEstimatePreservingLineIdsAndAssociatingThemById() throws Exception {
        StandaloneEstimateResponse created = create(request(EXPIRES_ON));
        String firstId = created.lines().get(0).id();
        String secondId = created.lines().get(1).id();
        StandaloneEstimateRequest request = new StandaloneEstimateRequest(
                "Updated customer",
                new BigDecimal("20.0000000000000001"),
                created.estimatedHours(),
                created.hourlyRate(),
                created.machineRate(),
                created.profitMargin(),
                TODAY.plusDays(30),
                List.of(
                        lineRequest(secondId, "Second changed"),
                        lineRequest(null, "New part"),
                        lineRequest(firstId, "First")),
                created.hardwares().stream()
                        .map(hardware ->
                                new StandaloneEstimateRequest.HardwareRequest(
                                        hardware.hardwareId(),
                                        hardware.quantity()))
                        .toList());

        StandaloneEstimateResponse updated = read(mockMvc.perform(
                        put("/api/v1/standalone-estimates/{id}", created.id())
                                .contentType(APPLICATION_JSON)
                                .accept(APPLICATION_JSON)
                                .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isOk())
                .andReturn(), StandaloneEstimateResponse.class);

        assertEquals(created.id(), updated.id());
        assertEquals("Updated customer", updated.customerName());
        assertEquals(List.of("Second changed", "New part", "First"),
                updated.lines().stream()
                        .map(StandaloneEstimateResponse.LineResponse::name)
                        .toList());
        assertEquals(secondId, updated.lines().get(0).id());
        assertNotNull(updated.lines().get(1).id());
        assertNotEquals(firstId, updated.lines().get(1).id());
        assertNotEquals(secondId, updated.lines().get(1).id());
        assertEquals(firstId, updated.lines().get(2).id());
        assertEquals(TODAY.plusDays(30), updated.expiresOn());
        assertEquals(3, count(
                "standalone_estimate_lines",
                "estimate_id",
                created.id()));
    }

    @Test
    void deletesEstimateAndChildren() throws Exception {
        StandaloneEstimateResponse created = create(request(EXPIRES_ON));

        mockMvc.perform(delete(
                        "/api/v1/standalone-estimates/{id}",
                        created.id()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertEquals(0, count("standalone_estimates", "id", created.id()));
        assertEquals(0, count(
                "standalone_estimate_lines",
                "estimate_id",
                created.id()));
    }

    @Test
    void missingEstimateReturns404ForReadUpdateAndDelete() throws Exception {
        assertError(mockMvc.perform(
                        get("/api/v1/standalone-estimates/{id}", "missing")
                                .accept(APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andReturn(), "error.standalone-estimate-not-found");
        assertError(mockMvc.perform(
                        put("/api/v1/standalone-estimates/{id}", "missing")
                                .contentType(APPLICATION_JSON)
                                .content(objectMapper.writeValueAsBytes(
                                        request(EXPIRES_ON))))
                .andExpect(status().isNotFound())
                .andReturn(), "error.standalone-estimate-not-found");
        assertError(mockMvc.perform(
                        delete("/api/v1/standalone-estimates/{id}", "missing")
                                .accept(APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andReturn(), "error.standalone-estimate-not-found");
    }

    @Test
    void expiredEstimateReturns410() throws Exception {
        StandaloneEstimateResponse expired = create(request(TODAY.minusDays(1)));

        assertError(mockMvc.perform(
                        get("/api/v1/standalone-estimates/{id}", expired.id())
                                .accept(APPLICATION_JSON))
                .andExpect(status().isGone())
                .andReturn(), "error.standalone-estimate-expired");
        assertError(mockMvc.perform(
                        put("/api/v1/standalone-estimates/{id}", expired.id())
                                .contentType(APPLICATION_JSON)
                                .content(objectMapper.writeValueAsBytes(
                                        request(EXPIRES_ON))))
                .andExpect(status().isGone())
                .andReturn(), "error.standalone-estimate-expired");
    }

    @Test
    void invalidReferencesReturn404WithoutPersisting() throws Exception {
        List<StandaloneEstimateRequest> invalidRequests = List.of(
                withIds(
                        request(EXPIRES_ON),
                        "missing-material",
                        "edge-1",
                        "hardware-1"),
                withIds(
                        request(EXPIRES_ON),
                        "material-1",
                        "missing-edge",
                        "hardware-1"),
                withIds(
                        request(EXPIRES_ON),
                        "material-1",
                        "edge-1",
                        "missing-hardware"));

        for (StandaloneEstimateRequest invalid : invalidRequests) {
            assertError(mockMvc.perform(post("/api/v1/standalone-estimates")
                            .contentType(APPLICATION_JSON)
                            .content(objectMapper.writeValueAsBytes(invalid)))
                    .andExpect(status().isNotFound())
                    .andReturn(), "error.standalone-estimate-reference-not-found");
        }
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM standalone_estimates",
                Integer.class));
    }

    @Test
    void rejectsMalformedAndMissingJsonData() throws Exception {
        assertError(mockMvc.perform(post("/api/v1/standalone-estimates")
                        .contentType(APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andReturn(), "validation.standalone-estimate-invalid");
        assertError(mockMvc.perform(post("/api/v1/standalone-estimates")
                        .contentType(APPLICATION_JSON)
                        .content("{\"wasteFactor\":1}"))
                .andExpect(status().isBadRequest())
                .andReturn(), "validation.standalone-estimate-invalid");
        assertError(mockMvc.perform(post("/api/v1/standalone-estimates")
                        .contentType(APPLICATION_JSON)
                        .content("null"))
                .andExpect(status().isBadRequest())
                .andReturn(), "validation.standalone-estimate-invalid");
        com.fasterxml.jackson.databind.JsonNode invalid =
                objectMapper.valueToTree(request(EXPIRES_ON));
        ((com.fasterxml.jackson.databind.node.ObjectNode)
                invalid.get("lines").get(0)).put("quantity", 0);
        assertError(mockMvc.perform(post("/api/v1/standalone-estimates")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(invalid)))
                .andExpect(status().isBadRequest())
                .andReturn(), "validation.standalone-estimate-invalid");
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM standalone_estimates",
                Integer.class));
    }

    private StandaloneEstimateResponse create(
            StandaloneEstimateRequest request) throws Exception {
        return read(mockMvc.perform(post("/api/v1/standalone-estimates")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andReturn(), StandaloneEstimateResponse.class);
    }

    private static StandaloneEstimateRequest request(LocalDate expiresOn) {
        return new StandaloneEstimateRequest(
                "Customer",
                new BigDecimal("12.34567890123456789"),
                new BigDecimal("2.50"),
                new BigDecimal("35.125"),
                new BigDecimal("8.25"),
                new BigDecimal("25.00"),
                expiresOn,
                List.of(
                        lineRequest(null, "First"),
                        lineRequest(null, "Second")),
                List.of(new StandaloneEstimateRequest.HardwareRequest(
                        "hardware-1", 2)));
    }

    private static StandaloneEstimateRequest.LineRequest lineRequest(
            String id,
            String name) {
        return new StandaloneEstimateRequest.LineRequest(
                id,
                name,
                new BigDecimal("600.0001"),
                new BigDecimal("400.0002"),
                1,
                "material-1",
                "edge-1",
                true,
                false,
                false,
                false);
    }

    private static StandaloneEstimateRequest withIds(
            StandaloneEstimateRequest request,
            String materialId,
            String edgeBandingId,
            String hardwareId) {
        return new StandaloneEstimateRequest(
                request.customerName(),
                request.wasteFactor(),
                request.estimatedHours(),
                request.hourlyRate(),
                request.machineRate(),
                request.profitMargin(),
                request.expiresOn(),
                request.lines().stream()
                        .map(line -> new StandaloneEstimateRequest.LineRequest(
                                line.id(),
                                line.name(),
                                line.lengthMm(),
                                line.widthMm(),
                                line.quantity(),
                                materialId,
                                edgeBandingId,
                                line.edgeTop(),
                                line.edgeBottom(),
                                line.edgeLeft(),
                                line.edgeRight()))
                        .toList(),
                List.of(new StandaloneEstimateRequest.HardwareRequest(
                        hardwareId, 2)));
    }

    private void clearFixtures() {
        jdbc.update("DELETE FROM standalone_estimate_hardwares");
        jdbc.update("DELETE FROM standalone_estimate_lines");
        jdbc.update("DELETE FROM standalone_estimates");
        jdbc.update("DELETE FROM hardwares");
        jdbc.update("DELETE FROM edge_bandings");
        jdbc.update("DELETE FROM materials");
    }

    private void insertCatalogReferences() {
        jdbc.update("""
                INSERT INTO materials
                    (price_per_sheet, length_mm, width_mm, thickness_mm, id, color, name)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                new BigDecimal("100.00"), new BigDecimal("2750"), new BigDecimal("1830"),
                new BigDecimal("18"), "material-1", "White", "MDF");
        jdbc.update("""
                INSERT INTO edge_bandings
                    (price_per_meter, width_mm, id, name)
                VALUES (?, ?, ?, ?)
                """,
                new BigDecimal("2.50"), new BigDecimal("22"), "edge-1", "PVC");
        jdbc.update("""
                INSERT INTO hardwares (unit_price, id, name, unit)
                VALUES (?, ?, ?, ?)
                """,
                new BigDecimal("3.50"), "hardware-1", "Hinge", "UNIT");
    }

    private int count(String table, String column, String value) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE " + column + " = ?",
                Integer.class,
                value);
    }

    private <T> T read(MvcResult result, Class<T> type) throws Exception {
        return objectMapper.readValue(
                result.getResponse().getContentAsString(),
                type);
    }

    private <T> T read(MvcResult result, TypeReference<T> type) throws Exception {
        return objectMapper.readValue(
                result.getResponse().getContentAsString(),
                type);
    }

    private void assertError(MvcResult result, String messageKey) throws Exception {
        ApiErrorResponse error = read(result, ApiErrorResponse.class);
        assertNotNull(error.code());
        assertFalse(error.messageKey().isBlank());
        assertEquals(messageKey, error.messageKey());
    }
}

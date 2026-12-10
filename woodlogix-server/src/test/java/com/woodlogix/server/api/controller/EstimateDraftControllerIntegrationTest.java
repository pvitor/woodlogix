package com.woodlogix.server.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.woodlogix.server.WoodLogixServerApplication;
import com.woodlogix.server.api.dto.ActiveDraftResponse;
import com.woodlogix.server.api.dto.EstimateDraftDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = WoodLogixServerApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@AutoConfigureMockMvc
class EstimateDraftControllerIntegrationTest {
    @TempDir
    static Path temporaryDirectory;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("woodlogix.database.path",
                () -> temporaryDirectory.resolve("estimate-draft-api.db").toString());
        registry.add("spring.main.banner-mode", () -> "off");
        registry.add("logging.level.root", () -> "ERROR");
        registry.add("logging.file.name", () -> "");
    }

    @BeforeEach
    void clearDraft() {
        jdbcTemplate.update("DELETE FROM project_estimate_hardwares");
        jdbcTemplate.update("DELETE FROM project_estimate_workpieces");
        jdbcTemplate.update("DELETE FROM project_estimates");
        jdbcTemplate.update("DELETE FROM hardwares");
        jdbcTemplate.update("DELETE FROM materials");
    }

    @Test
    void getWithoutDraftReturnsActiveDraftWithNullDraft() throws Exception {
        ActiveDraftResponse response = objectMapper.readValue(
                mockMvc.perform(get("/api/v1/active-draft").accept(APPLICATION_JSON))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString(),
                ActiveDraftResponse.class);

        assertNull(response.draft());
    }

    @Test
    void putCreatingUpdatingAndEmptyDraftPreservesActiveRecord() throws Exception {
        jdbcTemplate.update(
                "INSERT INTO materials "
                        + "(length_mm, price_per_sheet, thickness_mm, width_mm, id, color, name) "
                        + "VALUES (2750, 120.50, 18, 1840, 'material-1', 'White', 'MDF')");
        jdbcTemplate.update(
                "INSERT INTO hardwares (unit_price, id, name, unit) "
                        + "VALUES (12.34, 'hardware-1', 'Hinge', 'unit')");

        EstimateDraftDto first = new EstimateDraftDto(
                null,
                new BigDecimal("15"),
                new BigDecimal("2"),
                new BigDecimal("30"),
                new BigDecimal("5"),
                new BigDecimal("25"),
                List.of(new EstimateDraftDto.WorkpieceDto(
                        null,
                        "Panel",
                        new BigDecimal("100"),
                        new BigDecimal("200"),
                        2,
                        "material-1",
                        null,
                        false,
                        false,
                        false,
                        false)),
                List.of(new EstimateDraftDto.HardwareDto("hardware-1", 3)));
        mockMvc.perform(put("/api/v1/active-draft")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(first)))
                .andExpect(status().isOk());

        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM project_estimates WHERE id = 'active'",
                Integer.class));
        ActiveDraftResponse restored = objectMapper.readValue(
                mockMvc.perform(get("/api/v1/active-draft").accept(APPLICATION_JSON))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString(),
                ActiveDraftResponse.class);
        assertEquals("Panel", restored.draft().workpieces().get(0).name());
        assertEquals("hardware-1",
                restored.draft().hardwares().get(0).hardwareId());

        EstimateDraftDto updated = new EstimateDraftDto(
                null,
                new BigDecimal("20"),
                new BigDecimal("3"),
                new BigDecimal("35"),
                new BigDecimal("6"),
                new BigDecimal("30"),
                List.of(new EstimateDraftDto.WorkpieceDto(
                        null,
                        "Shelf",
                        new BigDecimal("150"),
                        new BigDecimal("250"),
                        1,
                        "material-1",
                        null,
                        false,
                        false,
                        false,
                        false)),
                List.of(new EstimateDraftDto.HardwareDto("hardware-1", 4)));
        mockMvc.perform(put("/api/v1/active-draft")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(updated)))
                .andExpect(status().isOk());
        ActiveDraftResponse updatedRestored = objectMapper.readValue(
                mockMvc.perform(get("/api/v1/active-draft").accept(APPLICATION_JSON))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString(),
                ActiveDraftResponse.class);
        assertEquals("Shelf", updatedRestored.draft().workpieces().get(0).name());
        assertEquals(4, updatedRestored.draft().hardwares().get(0).quantity());

        EstimateDraftDto empty = emptyDraft(null);
        mockMvc.perform(put("/api/v1/active-draft")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(empty)))
                .andExpect(status().isOk());

        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM project_estimates WHERE id = 'active'",
                Integer.class));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM project_estimate_workpieces",
                Integer.class));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM project_estimate_hardwares",
                Integer.class));
    }

    @Test
    void invalidProjectAndHardwareReferencesReturnNotFound() throws Exception {
        EstimateDraftDto missingProject = emptyDraft("missing-project");
        mockMvc.perform(put("/api/v1/active-draft")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(missingProject)))
                .andExpect(status().isNotFound());

        EstimateDraftDto missingHardware =
                new EstimateDraftDto(
                        null,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        List.of(),
                        List.of(new EstimateDraftDto.HardwareDto(
                                "missing-hardware", 1)));
        mockMvc.perform(put("/api/v1/active-draft")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(missingHardware)))
                .andExpect(status().isNotFound());
    }

    private static EstimateDraftDto emptyDraft(String projectId) {
        return new EstimateDraftDto(
                projectId,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                List.of(),
                List.of());
    }
}

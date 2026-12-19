package com.woodlogix.server.persistence;

import com.woodlogix.application.standalone.StandaloneEstimatePersistencePort;
import com.woodlogix.application.standalone.StandaloneEstimateRecord;
import com.woodlogix.core.model.StandaloneEstimate;
import com.woodlogix.core.model.StandaloneEstimateHardware;
import com.woodlogix.core.model.StandaloneEstimateId;
import com.woodlogix.core.model.StandaloneEstimateLine;
import com.woodlogix.core.model.StandaloneEstimateLineId;
import com.woodlogix.server.WoodLogixServerApplication;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StandaloneEstimatePersistenceIntegrationTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);

    @TempDir
    Path temporaryDirectory;

    private ConfigurableApplicationContext context;
    private StandaloneEstimatePersistencePort estimates;
    private JdbcTemplate jdbc;

    @BeforeEach
    void startServerContext() {
        context = new SpringApplicationBuilder(WoodLogixServerApplication.class)
                .web(WebApplicationType.NONE)
                .run(
                        "--spring.main.banner-mode=off",
                        "--logging.level.root=ERROR",
                        "--logging.file.name=",
                        "--woodlogix.database.path="
                                + temporaryDirectory.resolve("standalone-estimates.db"));
        estimates = context.getBean(StandaloneEstimatePersistencePort.class);
        jdbc = new JdbcTemplate(context.getBean(DataSource.class));
        insertCatalogReferences();
    }

    @AfterEach
    void closeServerContext() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void createsAndReloadsCompleteEstimatePreservingIdsOrderAndValues() {
        StandaloneEstimate estimate = estimate(
                "estimate-1",
                TODAY.plusDays(15),
                List.of(
                        line("line-2", "Second", "material-1", "edge-1",
                                "2450.125", "610.250", 3,
                                false, true, false, true),
                        line("line-1", "First", "material-2", null,
                                "1000.001", "500.002", 1,
                                false, false, false, false)),
                List.of(
                        new StandaloneEstimateHardware("hardware-1", 4),
                        new StandaloneEstimateHardware("hardware-2", 2)));

        StandaloneEstimateRecord saved = estimates.saveNew(estimate);
        StandaloneEstimate loaded = estimates.findById(estimate.getId())
                .orElseThrow()
                .estimate();

        assertEquals(estimate.getId(), saved.id());
        assertEquals(estimate.getId(), loaded.getId());
        assertEquals(List.of("line-2", "line-1"),
                loaded.getLines().stream().map(line -> line.getId().getValue()).toList());
        assertEquals(List.of("Second", "First"),
                loaded.getLines().stream().map(StandaloneEstimateLine::getName).toList());
        assertLine(
                loaded.getLines().get(0),
                "line-2",
                "2450.125",
                "610.250",
                3,
                "material-1",
                "edge-1",
                false,
                true,
                false,
                true);
        assertEquals(List.of("hardware-1:4", "hardware-2:2"),
                loaded.getHardwares().stream()
                        .map(hardware -> hardware.getHardwareId()
                                + ":" + hardware.getQuantity())
                        .sorted()
                        .toList());
        assertEquals(new BigDecimal("0.12345"), loaded.getWasteFactor());
        assertEquals(new BigDecimal("12.3400"), loaded.getEstimatedHours());
        assertEquals(new BigDecimal("1234.56789"), loaded.getHourlyRate());
        assertEquals(new BigDecimal("67.89012"), loaded.getMachineRate());
        assertEquals(new BigDecimal("25.6789"), loaded.getProfitMargin());
        assertEquals(TODAY.plusDays(15), loaded.getExpiresOn());
        assertEquals("0.12345", jdbc.queryForObject(
                "SELECT waste_factor FROM standalone_estimates WHERE id = ?",
                String.class,
                "estimate-1"));
    }

    @Test
    void updatesContentPreservingExistingLineIdsAndNewOrder() {
        estimates.saveNew(estimate(
                "estimate-update",
                TODAY.plusDays(10),
                List.of(
                        line("line-a", "A", "material-1", null,
                                "100", "50", 1, false, false, false, false),
                        line("line-b", "B", "material-1", null,
                                "200", "60", 2, false, false, false, false),
                        line("line-c", "C", "material-1", null,
                                "300", "70", 3, false, false, false, false)),
                List.of(new StandaloneEstimateHardware("hardware-1", 1))));

        StandaloneEstimate replacement = new StandaloneEstimate(
                new StandaloneEstimateId("estimate-update"),
                "Updated customer",
                new BigDecimal("0.25"),
                new BigDecimal("9.5"),
                new BigDecimal("321.99"),
                new BigDecimal("54.12"),
                new BigDecimal("31.4"),
                TODAY.plusDays(30),
                List.of(
                        line("line-c", "C edited", "material-2", "edge-1",
                                "350.50", "75.25", 4,
                                true, false, true, false),
                        line("line-new", "New", "material-1", null,
                                "25.01", "15.02", 1,
                                false, false, false, false),
                        line("line-a", "A", "material-1", null,
                                "100", "50", 2,
                                false, false, false, false)),
                List.of(new StandaloneEstimateHardware("hardware-2", 7)));

        estimates.update(replacement);
        StandaloneEstimate loaded = estimates.findById(replacement.getId())
                .orElseThrow()
                .estimate();

        assertEquals("Updated customer", loaded.getCustomerName());
        assertEquals(List.of("line-c", "line-new", "line-a"),
                loaded.getLines().stream().map(line -> line.getId().getValue()).toList());
        assertLine(
                loaded.getLines().get(0),
                "line-c",
                "350.50",
                "75.25",
                4,
                "material-2",
                "edge-1",
                true,
                false,
                true,
                false);
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM standalone_estimate_lines WHERE id = 'line-c'",
                Integer.class));
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM standalone_estimate_lines WHERE id = 'line-b'",
                Integer.class));
        assertEquals(List.of("hardware-2:7"),
                loaded.getHardwares().stream()
                        .map(hardware -> hardware.getHardwareId()
                                + ":" + hardware.getQuantity())
                        .toList());
    }

    @Test
    void listsByInclusiveExpiryAndDeletesExpiredOrRequestedEstimateWithChildren() {
        estimates.saveNew(singleLineEstimate("valid-today", TODAY, "line-today"));
        estimates.saveNew(singleLineEstimate("valid-future", TODAY.plusDays(1), "line-future"));
        estimates.saveNew(singleLineEstimate("expired", TODAY.minusDays(1), "line-expired"));

        assertEquals(List.of("valid-today", "valid-future"),
                estimates.findAllValid(TODAY).stream()
                        .map(record -> record.id().getValue())
                        .toList());

        assertEquals(1, estimates.deleteExpired(TODAY));
        assertEquals(0, count("standalone_estimates", "id", "expired"));
        assertEquals(0, count("standalone_estimate_lines", "id", "line-expired"));
        assertEquals(0, count(
                "standalone_estimate_hardwares", "estimate_id", "expired"));

        assertTrue(estimates.deleteById(new StandaloneEstimateId("valid-today")));
        assertFalse(estimates.deleteById(new StandaloneEstimateId("missing")));
        assertEquals(0, count("standalone_estimate_lines", "id", "line-today"));
        assertEquals(0, count(
                "standalone_estimate_hardwares", "estimate_id", "valid-today"));
        assertEquals(1, count("standalone_estimates", "id", "valid-future"));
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
                INSERT INTO materials
                    (price_per_sheet, length_mm, width_mm, thickness_mm, id, color, name)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                new BigDecimal("120.00"), new BigDecimal("2750"), new BigDecimal("1830"),
                new BigDecimal("15"), "material-2", "Natural", "Plywood");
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
        jdbc.update("""
                INSERT INTO hardwares (unit_price, id, name, unit)
                VALUES (?, ?, ?, ?)
                """,
                new BigDecimal("8.00"), "hardware-2", "Slide", "UNIT");
    }

    private static StandaloneEstimate estimate(
            String id,
            LocalDate expiresOn,
            List<StandaloneEstimateLine> lines,
            List<StandaloneEstimateHardware> hardwares) {
        return new StandaloneEstimate(
                new StandaloneEstimateId(id),
                "Customer",
                new BigDecimal("0.12345"),
                new BigDecimal("12.3400"),
                new BigDecimal("1234.56789"),
                new BigDecimal("67.89012"),
                new BigDecimal("25.6789"),
                expiresOn,
                lines,
                hardwares);
    }

    private static StandaloneEstimate singleLineEstimate(
            String id, LocalDate expiresOn, String lineId) {
        return estimate(
                id,
                expiresOn,
                List.of(line(
                        lineId, "Panel", "material-1", null,
                        "100", "50", 1, false, false, false, false)),
                List.of(new StandaloneEstimateHardware("hardware-1", 2)));
    }

    private static StandaloneEstimateLine line(
            String id,
            String name,
            String materialId,
            String edgeBandingId,
            String length,
            String width,
            int quantity,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight) {
        return new StandaloneEstimateLine(
                new StandaloneEstimateLineId(id),
                name,
                new BigDecimal(length),
                new BigDecimal(width),
                quantity,
                materialId,
                edgeBandingId,
                edgeTop,
                edgeBottom,
                edgeLeft,
                edgeRight);
    }

    private static void assertLine(
            StandaloneEstimateLine line,
            String id,
            String length,
            String width,
            int quantity,
            String materialId,
            String edgeBandingId,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight) {
        assertEquals(id, line.getId().getValue());
        assertEquals(new BigDecimal(length), line.getLength());
        assertEquals(new BigDecimal(width), line.getWidth());
        assertEquals(quantity, line.getQuantity());
        assertEquals(materialId, line.getMaterialId());
        assertEquals(edgeBandingId, line.getEdgeBandingId());
        assertEquals(edgeTop, line.isEdgeTop());
        assertEquals(edgeBottom, line.isEdgeBottom());
        assertEquals(edgeLeft, line.isEdgeLeft());
        assertEquals(edgeRight, line.isEdgeRight());
    }

    private int count(String table, String column, String value) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE " + column + " = ?",
                Integer.class,
                value);
    }
}

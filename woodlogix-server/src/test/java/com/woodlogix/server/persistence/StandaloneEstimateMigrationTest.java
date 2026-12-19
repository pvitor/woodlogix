package com.woodlogix.server.persistence;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StandaloneEstimateMigrationTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void v3DeletesOnlyStandaloneLegacyDraftAndPreservesProjectDraftData() {
        SQLiteConfig configuration = new SQLiteConfig();
        configuration.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(configuration);
        dataSource.setUrl(
                "jdbc:sqlite:" + temporaryDirectory.resolve("migration-v3.db"));

        migrateTo(dataSource, "2");
        insertLegacyData(new JdbcTemplate(dataSource));
        migrateTo(dataSource, "3");

        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM project_estimates WHERE id = 'active'",
                Integer.class));
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM project_estimate_workpieces "
                        + "WHERE estimate_id = 'active'",
                Integer.class));
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM project_estimate_hardwares "
                        + "WHERE estimate_id = 'active'",
                Integer.class));

        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM project_estimates
                WHERE id = 'linked'
                  AND project_id = 'project-1'
                  AND waste_factor = 0.125
                  AND estimated_hours = 12.5
                  AND hourly_rate = 100.25
                  AND machine_rate = 40.75
                  AND profit_margin = 25.5
                """,
                Integer.class));
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM project_estimate_workpieces
                WHERE id = 'linked-workpiece'
                  AND estimate_id = 'linked'
                  AND name = 'Linked panel'
                  AND length_mm = 1250.5
                  AND width_mm = 610.25
                  AND quantity = 3
                  AND material_id = 'material-1'
                  AND edge_banding_id = 'edge-1'
                  AND edge_top = 1
                  AND edge_right = 1
                """,
                Integer.class));
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM project_estimate_hardwares
                WHERE id = 'linked-hardware'
                  AND estimate_id = 'linked'
                  AND hardware_id = 'hardware-1'
                  AND quantity = 6
                """,
                Integer.class));
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM project_estimates
                WHERE id = 'other-standalone'
                  AND project_id IS NULL
                  AND waste_factor = 0.125
                  AND estimated_hours = 12.5
                  AND hourly_rate = 100.25
                  AND machine_rate = 40.75
                  AND profit_margin = 25.5
                """,
                Integer.class));
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM project_estimate_workpieces
                WHERE id = 'other-standalone-workpiece'
                  AND estimate_id = 'other-standalone'
                  AND name = 'Other standalone panel'
                  AND length_mm = 1250.5
                  AND width_mm = 610.25
                  AND quantity = 3
                  AND material_id = 'material-1'
                  AND edge_banding_id = 'edge-1'
                  AND edge_top = 1
                  AND edge_right = 1
                """,
                Integer.class));
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM project_estimate_hardwares
                WHERE id = 'other-standalone-hardware'
                  AND estimate_id = 'other-standalone'
                  AND hardware_id = 'hardware-1'
                  AND quantity = 6
                """,
                Integer.class));

        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM standalone_estimates",
                Integer.class));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history "
                        + "WHERE version = '3' AND success = 1",
                Integer.class));
    }

    private static void migrateTo(SQLiteDataSource dataSource, String version) {
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion(version))
                .load()
                .migrate();
    }

    private static void insertLegacyData(JdbcTemplate jdbc) {
        jdbc.update("""
                INSERT INTO customers (id, address, created_at, email, full_name, phone)
                VALUES ('customer-1', NULL, '2026-01-01T00:00:00', NULL,
                        'Customer', NULL)
                """);
        jdbc.update("""
                INSERT INTO sales_projects
                    (id, total_value, customer_id, environment_id, stage,
                     created_at, project_name)
                VALUES ('project-1', ?, 'customer-1', NULL, 'CONTACT',
                        '2026-01-01T00:00:00', 'Project')
                """, new BigDecimal("2500.00"));
        jdbc.update("""
                INSERT INTO materials
                    (id, name, color, thickness_mm, length_mm, width_mm, price_per_sheet)
                VALUES ('material-1', 'MDF', 'White', 18, 2750, 1830, 100)
                """);
        jdbc.update("""
                INSERT INTO edge_bandings (id, name, width_mm, price_per_meter)
                VALUES ('edge-1', 'PVC', 22, 2.5)
                """);
        jdbc.update("""
                INSERT INTO hardwares (id, name, unit, unit_price)
                VALUES ('hardware-1', 'Hinge', 'UNIT', 3.5)
                """);

        insertEstimate(jdbc, "active", null);
        insertEstimate(jdbc, "linked", "project-1");
        insertEstimate(jdbc, "other-standalone", null);
        insertWorkpiece(jdbc, "legacy-workpiece", "active", "Legacy panel");
        insertWorkpiece(jdbc, "linked-workpiece", "linked", "Linked panel");
        insertWorkpiece(jdbc, "other-standalone-workpiece",
                "other-standalone", "Other standalone panel");
        insertHardware(jdbc, "legacy-hardware", "active");
        insertHardware(jdbc, "linked-hardware", "linked");
        insertHardware(jdbc, "other-standalone-hardware", "other-standalone");
    }

    private static void insertEstimate(
            JdbcTemplate jdbc, String id, String projectId) {
        jdbc.update("""
                INSERT INTO project_estimates
                    (id, project_id, waste_factor, estimated_hours,
                     hourly_rate, machine_rate, profit_margin)
                VALUES (?, ?, 0.125, 12.5, 100.25, 40.75, 25.5)
                """, id, projectId);
    }

    private static void insertWorkpiece(
            JdbcTemplate jdbc, String id, String estimateId, String name) {
        jdbc.update("""
                INSERT INTO project_estimate_workpieces
                    (id, estimate_id, project_workpiece_id, name, length_mm,
                     width_mm, quantity, material_id, edge_banding_id,
                     edge_top, edge_bottom, edge_left, edge_right)
                VALUES (?, ?, NULL, ?, 1250.5, 610.25, 3,
                        'material-1', 'edge-1', 1, 0, 0, 1)
                """, id, estimateId, name);
    }

    private static void insertHardware(
            JdbcTemplate jdbc, String id, String estimateId) {
        jdbc.update("""
                INSERT INTO project_estimate_hardwares
                    (id, estimate_id, hardware_id, quantity)
                VALUES (?, ?, 'hardware-1', 6)
                """, id, estimateId);
    }
}

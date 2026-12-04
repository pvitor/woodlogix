package com.woodlogix.desktop.persistence;

import com.woodlogix.desktop.WoodLogixApplication;
import com.woodlogix.desktop.persistence.entity.ProjectEnvironmentEntity;
import com.woodlogix.desktop.persistence.repository.ProjectEnvironmentRepository;
import com.woodlogix.desktop.service.CustomerData;
import com.woodlogix.desktop.service.LocalCustomerService;
import com.woodlogix.application.environment.EnvironmentRow;
import com.woodlogix.application.environment.EnvironmentCatalog;
import com.woodlogix.application.environment.EnvironmentCatalogPort;
import com.woodlogix.desktop.service.EnvironmentService;
import com.woodlogix.desktop.service.SalesPipelineService;
import com.woodlogix.desktop.service.SalesProjectData;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityNotFoundException;
import org.hibernate.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.EntityManagerFactoryUtils;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

class EnvironmentAndDraftCharacterizationTest {
    @TempDir
    Path temporaryDirectory;

    private ConfigurableApplicationContext context;
    private JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        context = new SpringApplicationBuilder(WoodLogixApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.main.banner-mode=off",
                        "--logging.level.root=ERROR",
                        "--logging.file.name=",
                        "--woodlogix.database.path="
                                + temporaryDirectory.resolve("characterization.db"));
        jdbc = new JdbcTemplate(context.getBean(javax.sql.DataSource.class));
        assertEquals(1, count("PRAGMA foreign_keys"), "SQLite foreign keys must be enabled");
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void synchronizesNormalizedNamesAndPreservesIdsAcrossChanges() {
        var customer = context.getBean(LocalCustomerService.class)
                .create(new CustomerData("Customer", null, null, null));
        var service = context.getBean(EnvironmentService.class);
        var initial = service.saveOrUpdateCustomerEnvironments(
                customer.id(), List.of("Living Room", "Bedroom"));
        String livingId = initial.stream()
                .filter(row -> row.type().equals("Living Room"))
                .findFirst().orElseThrow().id();
        String bedroomId = initial.stream()
                .filter(row -> row.type().equals("Bedroom"))
                .findFirst().orElseThrow().id();

        var updated = service.saveOrUpdateCustomerEnvironments(customer.id(),
                List.of("  LIVING_room  ", "living-room", "Pantry"));

        assertEquals(2, updated.size());
        assertTrue(updated.stream().anyMatch(row -> row.id().equals(livingId)
                && row.type().equals("LIVING_room") && row.customerId().equals(customer.id())));
        assertTrue(updated.stream().anyMatch(row -> row.type().equals("Pantry")
                && !row.id().equals(livingId) && row.customerId().equals(customer.id())));
        assertFalse(context.getBean(ProjectEnvironmentRepository.class).existsById(bedroomId));
        assertEquals(sortedRows(updated), sortedRows(service.findByCustomer(customer.id())));
        assertTrue(service.saveOrUpdateCustomerEnvironments(customer.id(), List.of()).isEmpty());
        assertTrue(service.findByCustomer(customer.id()).isEmpty());
    }

    @Test
    void rejectsReplacingEnvironmentReferencedBySalesProject() {
        var customer = context.getBean(LocalCustomerService.class)
                .create(new CustomerData("Customer", null, null, null));
        var environments = context.getBean(EnvironmentService.class);
        var original = environments.saveOrUpdateCustomerEnvironments(
                customer.id(), List.of("Kitchen"));
        var project = context.getBean(SalesPipelineService.class).create(
                new SalesProjectData(customer.id(), original.get(0).id(),
                        "Project", new BigDecimal("1250")));

        var failure = assertThrows(IllegalStateException.class, () ->
                environments.saveOrUpdateCustomerEnvironments(customer.id(), List.of("Pantry")));

        assertEquals("error.environment-has-related-records", failure.getMessage());
        assertEquals(original, environments.findByCustomer(customer.id()));
        assertEquals("Kitchen", context.getBean(SalesPipelineService.class)
                .findById(project.id()).environmentName());
    }

    @Test
    void rollsBackEnvironmentReplacementAfterRealFlushedWrites() {
        var customer = context.getBean(LocalCustomerService.class)
                .create(new CustomerData("Customer", null, null, null));
        var service = context.getBean(EnvironmentService.class);
        var original = service.saveOrUpdateCustomerEnvironments(
                customer.id(), List.of("Kitchen", "Bedroom"));
        var before = sortedRows(original);
        var physicalBefore = environmentRows();
        assertEquals(2, physicalBefore.size());
        String removedId = original.stream().filter(row -> row.type().equals("Bedroom"))
                .findFirst().orElseThrow().id();
        var catalog = context.getBean(EnvironmentCatalog.class);
        var realPort = context.getBean(EnvironmentCatalogPort.class);
        var intercepted = mock(EnvironmentCatalogPort.class, delegatesTo(realPort));
        var observedWrite = new AtomicBoolean();

        doAnswer(invocation -> {
            realPort.createAllAndFlush(invocation.getArgument(0), invocation.getArgument(1));
            assertEquals(0L, transactionalCount(
                    "SELECT COUNT(e) FROM ProjectEnvironmentEntity e WHERE e.id = ?1", removedId));
            assertEquals(1L, transactionalCount(
                    "SELECT COUNT(e) FROM ProjectEnvironmentEntity e WHERE e.customer.id = ?1 AND e.type = ?2",
                    customer.id(), "Pantry"));
            observedWrite.set(true);
            throw new IllegalStateException("injected environment failure");
        }).when(intercepted).createAllAndFlush(any(), any());

        ReflectionTestUtils.setField(catalog, "environments", intercepted);
        try {
            var failure = assertThrows(IllegalStateException.class, () ->
                    service.saveOrUpdateCustomerEnvironments(
                            customer.id(), List.of("KITCHEN", "Pantry")));
            assertEquals("injected environment failure", failure.getMessage());
        } finally {
            ReflectionTestUtils.setField(catalog, "environments", realPort);
        }

        assertTrue(observedWrite.get());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals(physicalBefore, environmentRows());
        assertEquals(before, sortedRows(service.findByCustomer(customer.id())));
        assertEquals(1, count("SELECT COUNT(*) FROM project_environments WHERE id = ?", removedId));
        assertEquals(0, count("SELECT COUNT(*) FROM project_environments WHERE customer_id = ? AND environment_type = ?",
                customer.id(), "Pantry"));
    }

    private static List<EnvironmentRow> sortedRows(List<EnvironmentRow> rows) {
        return rows.stream().sorted(Comparator.comparing(EnvironmentRow::id)).toList();
    }

    private int count(String sql, Object... parameters) {
        return jdbc.queryForObject(sql, Integer.class, parameters);
    }

    private long transactionalCount(String jpql, Object... parameters) {
        assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
        var entityManager = EntityManagerFactoryUtils.getTransactionalEntityManager(
                context.getBean(EntityManagerFactory.class));
        assertTrue(entityManager != null && entityManager.isJoinedToTransaction());
        int foreignKeys = entityManager.unwrap(Session.class).doReturningWork(connection -> {
            try (var statement = connection.createStatement();
                 var result = statement.executeQuery("PRAGMA foreign_keys")) {
                if (!result.next()) {
                    throw new java.sql.SQLException("SQLite foreign_keys pragma returned no rows");
                }
                return result.getInt(1);
            }
        });
        assertEquals(1, foreignKeys, "Transactional SQLite connection must enforce foreign keys");
        var query = entityManager.createQuery(jpql, Long.class);
        for (int i = 0; i < parameters.length; i++) {
            query.setParameter(i + 1, parameters[i]);
        }
        return query.getSingleResult();
    }

    private List<Map<String, Object>> environmentRows() {
        return jdbc.queryForList("SELECT * FROM project_environments ORDER BY id");
    }

}

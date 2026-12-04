package com.woodlogix.desktop.persistence;

import com.woodlogix.core.enums.MaterialType;
import com.woodlogix.core.enums.RoomType;
import com.woodlogix.core.enums.VisibleEdge;
import com.woodlogix.desktop.WoodLogixApplication;
import com.woodlogix.desktop.persistence.entity.CustomerEntity;
import com.woodlogix.desktop.persistence.entity.FurniturePartEntity;
import com.woodlogix.desktop.persistence.entity.FurnitureItemEntity;
import com.woodlogix.desktop.persistence.entity.EdgeBandingEntity;
import com.woodlogix.desktop.persistence.entity.HardwareEntity;
import com.woodlogix.desktop.persistence.entity.LocalDateTimeText;
import com.woodlogix.desktop.persistence.entity.MaterialEntity;
import com.woodlogix.desktop.persistence.entity.MaterialTypeConverter;
import com.woodlogix.desktop.persistence.entity.ProjectEnvironmentEntity;
import com.woodlogix.desktop.persistence.repository.CustomerRepository;
import com.woodlogix.desktop.persistence.repository.FurnitureItemRepository;
import com.woodlogix.desktop.persistence.repository.FurniturePartRepository;
import com.woodlogix.desktop.persistence.repository.ProjectEnvironmentRepository;
import com.woodlogix.desktop.persistence.repository.EdgeBandingRepository;
import com.woodlogix.desktop.persistence.repository.HardwareRepository;
import com.woodlogix.desktop.persistence.repository.MaterialRepository;
import com.woodlogix.desktop.service.LocalCustomerService;
import com.woodlogix.desktop.service.CustomerData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import jakarta.validation.ConstraintViolationException;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import jakarta.persistence.EntityNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistenceRepositoryTest {
    @TempDir
    Path temporaryDirectory;

    private ConfigurableApplicationContext applicationContext;
    private CustomerRepository customerRepository;
    private FurnitureItemRepository furnitureItemRepository;
    private ProjectEnvironmentRepository projectEnvironmentRepository;
    private FurniturePartRepository furniturePartRepository;

    @BeforeEach
    void setUp() {
        applicationContext = new SpringApplicationBuilder(WoodLogixApplication.class)
                .web(WebApplicationType.NONE)
                .run(
                        "--spring.main.banner-mode=off",
                        "--logging.level.root=ERROR",
                        "--logging.file.name=",
                        "--woodlogix.database.path="
                                + temporaryDirectory.resolve("woodlogix-test.db")
                );
        customerRepository = applicationContext.getBean(CustomerRepository.class);
        furnitureItemRepository = applicationContext.getBean(FurnitureItemRepository.class);
        projectEnvironmentRepository =
                applicationContext.getBean(ProjectEnvironmentRepository.class);
        furniturePartRepository = applicationContext.getBean(FurniturePartRepository.class);
    }

    @AfterEach
    void tearDown() {
        applicationContext.close();
    }

    @Test
    void persistsClientEnvironmentAndPartWithVisibleEdges() {
        CustomerEntity customer = customerRepository.saveAndFlush(
                new CustomerEntity("Test Customer", "11999999999", "test@example.test",
                        "Test street")
        );
        ProjectEnvironmentEntity projectEnvironment = projectEnvironmentRepository.saveAndFlush(
                new ProjectEnvironmentEntity(customer, "Kitchen")
        );
        FurniturePartEntity part = furniturePartRepository.saveAndFlush(new FurniturePartEntity(
                projectEnvironment,
                "Side panel",
                new BigDecimal("1200"),
                new BigDecimal("600"),
                new BigDecimal("18"),
                MaterialType.MDF,
                Set.of(VisibleEdge.TOP, VisibleEdge.LEFT)
        ));

        FurniturePartEntity persistedPart =
                furniturePartRepository.findById(part.getId()).orElseThrow();

        assertEquals(customer.getId(), projectEnvironmentRepository
                .findAllByCustomerId(customer.getId()).get(0).getCustomer().getId());
        assertEquals(Set.of(VisibleEdge.TOP, VisibleEdge.LEFT), persistedPart.getVisibleEdges());
        assertEquals(new BigDecimal("1.800"), persistedPart.calculateEdgeBandingMeters());
        assertEquals(MaterialType.MDF, persistedPart.getMaterial());
        assertEquals(1, furniturePartRepository
                .findAllByProjectEnvironmentIdOrderByNameAsc(projectEnvironment.getId()).size());
    }

    @Test
    void searchesCustomersByPartialNameEmailOrPhoneIgnoringCase() {
        LocalCustomerService customerService = applicationContext.getBean(LocalCustomerService.class);
        var first = customerService.create(
                new CustomerData("Ana Carvalho", "11999991111", "ana@example.com", null));
        var second = customerService.create(
                new CustomerData("Bruno Lima", "21988887777", "bruno@wood.test", null));
        customerService.create(
                new CustomerData("Carla Souza", null, "carla@example.org", null));

        assertEquals(List.of(first.id()), customerService.search("CARVALHO").stream()
                .map(row -> row.id()).toList());
        assertEquals(List.of(first.id()), customerService.search("ANA@EXAMPLE").stream()
                .map(row -> row.id()).toList());
        assertEquals(List.of(first.id()), customerService.findByName("carvalho").stream()
                .map(row -> row.id()).toList());
        assertEquals(List.of(second.id()), customerService.search("8888").stream()
                .map(row -> row.id()).toList());
        assertEquals(3, customerService.search("  ").size());
        assertTrue(customerService.search("not-found").isEmpty());
    }

    @Test
    void rejectsNonPositivePartDimensions() {
        CustomerEntity customer = customerRepository.saveAndFlush(
                new CustomerEntity("Test Customer", null, null, null)
        );
        ProjectEnvironmentEntity projectEnvironment = projectEnvironmentRepository.saveAndFlush(
                new ProjectEnvironmentEntity(customer, "Bedroom")
        );

        assertThrows(IllegalArgumentException.class, () -> new FurniturePartEntity(
                projectEnvironment,
                "Shelf",
                BigDecimal.ZERO,
                new BigDecimal("300"),
                new BigDecimal("18"),
                MaterialType.PLYWOOD,
                Set.of()
        ));
    }

    @Test
    void serviceRejectsInvalidCustomerDataBeforePersistence() {
        LocalCustomerService customerService = applicationContext.getBean(LocalCustomerService.class);

        assertThrows(ConstraintViolationException.class, () -> customerService.create(
                new CustomerData(" ", "invalid phone", "invalid-email", null)));
        assertTrue(customerRepository.findAll().isEmpty());
    }

    @Test
    void legacyFurnitureRecordsRemainPersistedWithoutRegistrationModule() {
        CustomerEntity customer = customerRepository.saveAndFlush(
                new CustomerEntity("Legacy furniture owner", null, null, null));
        ProjectEnvironmentEntity environment = projectEnvironmentRepository.saveAndFlush(
                new ProjectEnvironmentEntity(customer, RoomType.KITCHEN.name()));
        FurnitureItemEntity item = furnitureItemRepository.saveAndFlush(
                new FurnitureItemEntity(customer, environment, "Base cabinet",
                        "Kitchen cabinet", "Oak", new BigDecimal("1800"),
                        new BigDecimal("900"), new BigDecimal("600")));

        FurnitureItemEntity persisted = furnitureItemRepository.findById(item.getId())
                .orElseThrow();
        assertEquals(customer.getId(), persisted.getCustomer().getId());
        assertEquals(environment.getId(), persisted.getEnvironment().getId());
        assertEquals(new BigDecimal("1800"), persisted.getLengthMm());
        assertEquals(new BigDecimal("900"), persisted.getHeightMm());
        assertEquals(new BigDecimal("600"), persisted.getDepthMm());
        assertEquals(1, furnitureItemRepository.findAllByCustomerIdOrderByNameAsc(
                customer.getId()).size());
    }

    @Test
    void entityConstraintsAreAlsoEnforcedByJpaBeforePersistence() {
        assertThrows(ConstraintViolationException.class, () -> customerRepository.saveAndFlush(
                new CustomerEntity("Valid name", "bad-phone", "bad-email", null)));
        assertTrue(customerRepository.findAll().isEmpty());
    }

    @Test
    void readsLegacyPlywoodMaterialValue() {
        MaterialTypeConverter converter = new MaterialTypeConverter();

        assertEquals(MaterialType.PLYWOOD, converter.convertToEntityAttribute("COMPENSADO"));
        assertEquals("PLYWOOD", converter.convertToDatabaseColumn(MaterialType.PLYWOOD));
    }

    @Test
    void persistsAndReadsCustomerTimestampAsSqliteText() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 11, 4, 21, 40, 6, 123_000_000);
        String storedValue = LocalDateTimeText.format(createdAt);
        CustomerEntity customer = customerRepository.saveAndFlush(
                new CustomerEntity("Timestamp test", null, null, null)
        );

        assertEquals("2026-11-04T21:40:06.123", storedValue);
        assertEquals(createdAt, LocalDateTimeText.parse(storedValue));
        assertEquals(LocalDateTime.of(2026, 11, 4, 21, 40, 6),
                LocalDateTimeText.parse("2026-11-04 21:40:06"));
        assertEquals(customer.getId(), customerRepository.findAll().get(0).getId());
        assertNotNull(customerRepository.findById(customer.getId()).orElseThrow().getCreatedAt());
    }

    @Test
    void updatesAndDeletesCustomer() {
        LocalCustomerService customerService = applicationContext.getBean(LocalCustomerService.class);

        var customer = customerService.create(new CustomerData("Before update", null, null, null));
        var updatedCustomer = customerService.update(
                customer.id(), new CustomerData("After update", "11999999999",
                        "updated@example.test", "Updated address")
        );
        assertEquals("After update", updatedCustomer.fullName());
        assertEquals("updated@example.test", updatedCustomer.email());
        customerService.delete(customer.id());
        assertTrue(customerRepository.findById(customer.id()).isEmpty());
    }

    @Test
    void updateAndDeleteFailWithEntityNotFoundForUnknownCustomerIds() {
        LocalCustomerService customerService = applicationContext.getBean(LocalCustomerService.class);
        assertThrows(EntityNotFoundException.class, () ->
                customerService.update("missing", new CustomerData("Name", null, null, null)));
        assertThrows(EntityNotFoundException.class, () -> customerService.delete("missing"));
    }
}

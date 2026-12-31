package com.woodlogix.application.standalone;

import com.woodlogix.application.edgebanding.EdgeBandingCatalogPort;
import com.woodlogix.application.edgebanding.EdgeBandingInput;
import com.woodlogix.application.edgebanding.EdgeBandingRow;
import com.woodlogix.application.hardware.HardwareCatalogPort;
import com.woodlogix.application.hardware.HardwareInput;
import com.woodlogix.application.hardware.HardwareRow;
import com.woodlogix.application.material.MaterialCatalogPort;
import com.woodlogix.application.material.MaterialInput;
import com.woodlogix.application.material.MaterialRow;
import com.woodlogix.application.transaction.TransactionPort;
import com.woodlogix.core.model.StandaloneEstimate;
import com.woodlogix.core.model.StandaloneEstimateId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StandaloneEstimateManagementTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);

    @Test
    void createsWithDefaultAndChosenExpiry() {
        Fixture fixture = new Fixture();

        StandaloneEstimateRecord defaultRecord = fixture.management.create(createInput(null));
        StandaloneEstimateRecord chosenRecord = fixture.management.create(
                createInput(TODAY.plusDays(40)));

        assertEquals(TODAY.plusDays(15), defaultRecord.estimate().getExpiresOn());
        assertEquals(TODAY.plusDays(40), chosenRecord.estimate().getExpiresOn());
    }

    @Test
    void rejectsMissingCatalogReferences() {
        Fixture fixture = new Fixture();

        assertThrows(StandaloneEstimateReferenceNotFoundException.class,
                () -> fixture.management.create(createInput(null, "missing", "edge", "hardware")));
        assertThrows(StandaloneEstimateReferenceNotFoundException.class,
                () -> fixture.management.create(createInput(null, "material", "missing-edge", "hardware")));
        assertThrows(StandaloneEstimateReferenceNotFoundException.class,
                () -> fixture.management.create(createInput(null, "material", "edge", "missing")));
    }

    @Test
    void findsValidAndRejectsExpired() {
        Fixture fixture = new Fixture();
        StandaloneEstimateRecord valid = fixture.management.create(createInput(null));
        StandaloneEstimateRecord expired = fixture.management.create(
                createInput(TODAY.minusDays(1)));

        assertEquals(valid.id(), fixture.management.findById(valid.id()).id());
        assertThrows(StandaloneEstimateExpiredException.class,
                () -> fixture.management.findById(expired.id()));
        assertEquals(List.of(valid.id()),
                fixture.management.findAllValid().stream()
                        .map(StandaloneEstimateRow::id)
                        .toList());
    }

    @Test
    void updatesRealChangeAndRenewsByDefault() {
        Fixture fixture = new Fixture();
        StandaloneEstimateRecord created = fixture.management.create(createInput(null));
        UpdateStandaloneEstimateInput changed = updateInput(
                "Changed", null, createLine("Changed Part"));

        StandaloneEstimateRecord updated = fixture.management.update(created.id(), changed);

        assertEquals(TODAY.plusDays(15), updated.estimate().getExpiresOn());
        assertEquals("Changed", updated.estimate().getCustomerName());
    }

    @Test
    void doesNotPersistNoChangeOrExpiryOnlyChange() {
        Fixture fixture = new Fixture();
        StandaloneEstimateRecord created = fixture.management.create(createInput(null));
        String existingLineId = created.estimate().getLines().get(0)
                .getLineId().getValue();

        StandaloneEstimateRecord unchanged = fixture.management.update(
                created.id(), updateInput("Customer", null,
                        createLineWithId(existingLineId, "Part")));
        StandaloneEstimateRecord expiryOnly = fixture.management.update(
                created.id(), updateInput("Customer", TODAY.plusDays(50),
                        createLineWithId(existingLineId, "Part")));

        assertEquals(created.estimate(), unchanged.estimate());
        assertEquals(created.estimate(), expiryOnly.estimate());
        assertEquals(0, fixture.updateCount);
    }

    @Test
    void renewsWithExplicitExpiryWhenContentChanges() {
        Fixture fixture = new Fixture();
        StandaloneEstimateRecord created = fixture.management.create(createInput(null));
        UpdateStandaloneEstimateInput changed = updateInput(
                "Changed", TODAY.plusDays(60), createLine("Changed Part"));

        StandaloneEstimateRecord updated = fixture.management.update(created.id(), changed);

        assertEquals(TODAY.plusDays(60), updated.estimate().getExpiresOn());
    }

    @Test
    void rejectsExpiredUpdateAndDeletesAndCleansExpired() {
        Fixture fixture = new Fixture();
        StandaloneEstimateRecord expired = fixture.management.create(
                createInput(TODAY.minusDays(1)));

        assertThrows(StandaloneEstimateExpiredException.class,
                () -> fixture.management.update(expired.id(),
                        updateInput("Changed", null, createLine("Changed"))));
        assertEquals(1, fixture.management.deleteExpired());
        fixture.management.delete(fixture.management.create(createInput(null)).id());
    }

    @Test
    void preservesPieceOrder() {
        Fixture fixture = new Fixture();
        CreateStandaloneEstimateInput input = new CreateStandaloneEstimateInput(
                "Customer", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, null,
                List.of(createLine("First"), createLine("Second")),
                List.of());

        StandaloneEstimateRecord record = fixture.management.create(input);

        assertEquals(List.of("First", "Second"),
                record.estimate().getLines().stream()
                        .map(line -> line.getName())
                        .toList());
    }

    @Test
    void removesFirstPieceAndPreservesRemainingIds() {
        Fixture fixture = new Fixture();
        StandaloneEstimateRecord created = fixture.management.create(
                createInputWithLines(createLine("First"), createLine("Second"), createLine("Third")));
        List<String> originalIds = created.estimate().getLines().stream()
                .map(line -> line.getLineId().getValue())
                .toList();

        StandaloneEstimateRecord updated = fixture.management.update(
                created.id(),
                updateInput("Changed", null,
                        createLineWithId(originalIds.get(1), "Second"),
                        createLineWithId(originalIds.get(2), "Third")));

        assertEquals(List.of(originalIds.get(1), originalIds.get(2)),
                updated.estimate().getLines().stream()
                        .map(line -> line.getLineId().getValue())
                        .toList());
    }

    @Test
    void removesIntermediatePieceAndPreservesRemainingIds() {
        Fixture fixture = new Fixture();
        StandaloneEstimateRecord created = fixture.management.create(
                createInputWithLines(createLine("First"), createLine("Second"), createLine("Third")));
        List<String> originalIds = created.estimate().getLines().stream()
                .map(line -> line.getLineId().getValue())
                .toList();

        StandaloneEstimateRecord updated = fixture.management.update(
                created.id(),
                updateInput("Changed", null,
                        createLineWithId(originalIds.get(0), "First"),
                        createLineWithId(originalIds.get(2), "Third")));

        assertEquals(List.of(originalIds.get(0), originalIds.get(2)),
                updated.estimate().getLines().stream()
                        .map(line -> line.getLineId().getValue())
                        .toList());
    }

    @Test
    void reordersPiecesByIdAndPreservesEveryExistingId() {
        Fixture fixture = new Fixture();
        StandaloneEstimateRecord created = fixture.management.create(
                createInputWithLines(createLine("First"), createLine("Second"), createLine("Third")));
        List<String> originalIds = created.estimate().getLines().stream()
                .map(line -> line.getLineId().getValue())
                .toList();

        StandaloneEstimateRecord updated = fixture.management.update(
                created.id(),
                updateInput("Changed", null,
                        createLineWithId(originalIds.get(2), "Third"),
                        createLineWithId(originalIds.get(0), "First"),
                        createLineWithId(originalIds.get(1), "Second")));

        assertEquals(List.of(originalIds.get(2), originalIds.get(0), originalIds.get(1)),
                updated.estimate().getLines().stream()
                        .map(line -> line.getLineId().getValue())
                        .toList());
    }

    @Test
    void addsNewPieceWithExistingIdsAndEditsExistingPiece() {
        Fixture fixture = new Fixture();
        StandaloneEstimateRecord created = fixture.management.create(
                createInputWithLines(createLine("First"), createLine("Second")));
        List<String> originalIds = created.estimate().getLines().stream()
                .map(line -> line.getLineId().getValue())
                .toList();

        StandaloneEstimateRecord updated = fixture.management.update(
                created.id(),
                updateInput("Changed", null,
                        createLineWithId(originalIds.get(1), "Second edited"),
                        createLine("New"),
                        createLineWithId(originalIds.get(0), "First")));

        assertEquals(originalIds.get(1),
                updated.estimate().getLines().get(0).getLineId().getValue());
        assertEquals(originalIds.get(0),
                updated.estimate().getLines().get(2).getLineId().getValue());
        String newId = updated.estimate().getLines().get(1).getLineId().getValue();
        assertFalse(originalIds.contains(newId));
        assertEquals(List.of("Second edited", "New", "First"),
                updated.estimate().getLines().stream()
                        .map(line -> line.getName())
                        .toList());
    }

    @Test
    void suggestsDefaultExpiryWithoutPersisting() {
        Fixture fixture = new Fixture();

        assertEquals(TODAY.plusDays(15),
                fixture.management.suggestedExpiresOn());
        assertEquals(0, fixture.saveCount);
    }

    private static CreateStandaloneEstimateInput createInput(LocalDate expiresOn) {
        return createInput(expiresOn, "material", "edge", "hardware");
    }

    private static CreateStandaloneEstimateInput createInput(
            LocalDate expiresOn,
            String materialId,
            String edgeBandingId,
            String hardwareId) {
        return new CreateStandaloneEstimateInput(
                "Customer", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, expiresOn,
                List.of(new StandaloneEstimateLineInput(
                        "Part", BigDecimal.ONE, new BigDecimal("200"), 1,
                        materialId, edgeBandingId,
                        true, false, false, false)),
                List.of(new StandaloneEstimateHardwareInput(hardwareId, 2)));
    }

    private static StandaloneEstimateLineInput createLine(String name) {
        return new StandaloneEstimateLineInput(
                name, BigDecimal.ONE, new BigDecimal("200"), 1,
                "material", "edge", true, false, false, false);
    }

    private static StandaloneEstimateLineInput createLineWithId(
            String lineId,
            String name) {
        return new StandaloneEstimateLineInput(
                lineId, name, BigDecimal.ONE, new BigDecimal("200"), 1,
                "material", "edge", true, false, false, false);
    }

    private static CreateStandaloneEstimateInput createInputWithLines(
            StandaloneEstimateLineInput... lines) {
        return new CreateStandaloneEstimateInput(
                "Customer", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, null,
                List.of(lines),
                List.of(new StandaloneEstimateHardwareInput("hardware", 2)));
    }

    private static UpdateStandaloneEstimateInput updateInput(
            String customerName,
            LocalDate expiresOn,
            StandaloneEstimateLineInput line) {
        return new UpdateStandaloneEstimateInput(
                customerName, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, expiresOn,
                List.of(line),
                List.of(new StandaloneEstimateHardwareInput("hardware", 2)));
    }

    private static UpdateStandaloneEstimateInput updateInput(
            String customerName,
            LocalDate expiresOn,
            StandaloneEstimateLineInput... lines) {
        return new UpdateStandaloneEstimateInput(
                customerName, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, expiresOn,
                List.of(lines),
                List.of(new StandaloneEstimateHardwareInput("hardware", 2)));
    }

    private static final class Fixture
            implements StandaloneEstimatePersistencePort, TransactionPort {
        private final Map<StandaloneEstimateId, StandaloneEstimateRecord> estimates =
                new HashMap<>();
        private final StandaloneEstimateManagement management;
        private int saveCount;
        private int updateCount;

        private Fixture() {
            management = new StandaloneEstimateManagement(
                    this, new MaterialCatalogFake(), new EdgeBandingCatalogFake(),
                    new HardwareCatalogFake(), this,
                    Clock.fixed(Instant.parse("2026-12-18T12:00:00Z"), ZoneId.of("UTC")));
        }

        @Override
        public StandaloneEstimateRecord saveNew(StandaloneEstimate estimate) {
            saveCount++;
            StandaloneEstimateRecord record = new StandaloneEstimateRecord(estimate);
            estimates.put(estimate.getId(), record);
            return record;
        }

        @Override
        public StandaloneEstimateRecord update(StandaloneEstimate estimate) {
            updateCount++;
            StandaloneEstimateRecord record = new StandaloneEstimateRecord(estimate);
            estimates.put(estimate.getId(), record);
            return record;
        }

        @Override
        public Optional<StandaloneEstimateRecord> findById(StandaloneEstimateId id) {
            return Optional.ofNullable(estimates.get(id));
        }

        @Override
        public List<StandaloneEstimateRecord> findAllValid(LocalDate today) {
            return estimates.values().stream()
                    .filter(record -> !record.estimate().isExpired(today))
                    .toList();
        }

        @Override
        public boolean deleteById(StandaloneEstimateId id) {
            return estimates.remove(id) != null;
        }

        @Override
        public int deleteExpired(LocalDate today) {
            int count = 0;
            List<StandaloneEstimateId> expired = estimates.values().stream()
                    .filter(record -> record.estimate().isExpired(today))
                    .map(record -> record.estimate().getId())
                    .toList();
            for (StandaloneEstimateId id : expired) {
                estimates.remove(id);
                count++;
            }
            return count;
        }

        @Override
        public void execute(Runnable operation) {
            operation.run();
        }

        @Override
        public <T> T executeWithResult(Supplier<T> operation) {
            return operation.get();
        }

        @Override
        public <T> T executeReadOnly(Supplier<T> operation) {
            return operation.get();
        }
    }

    private static final class MaterialCatalogFake implements MaterialCatalogPort {
        @Override
        public MaterialRow create(MaterialInput input) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<MaterialRow> update(String id, MaterialInput input) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<MaterialRow> findById(String id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<MaterialRow> findAllOrdered() {
            return List.of();
        }

        @Override
        public boolean exists(String id) {
            return id.equals("material");
        }

        @Override
        public boolean isReferencedByProjectWorkpiece(String id) {
            return false;
        }

        @Override
        public boolean isReferencedByDraftWorkpiece(String id) {
            return false;
        }

        @Override
        public void deleteAndFlush(String id) {
        }
    }

    private static final class EdgeBandingCatalogFake implements EdgeBandingCatalogPort {
        @Override
        public EdgeBandingRow create(EdgeBandingInput input) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<EdgeBandingRow> update(String id, EdgeBandingInput input) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<EdgeBandingRow> findAllOrdered() {
            return List.of();
        }

        @Override
        public boolean exists(String id) {
            return id.equals("edge");
        }

        @Override
        public boolean isReferencedByProjectWorkpiece(String id) {
            return false;
        }

        @Override
        public boolean isReferencedByDraftWorkpiece(String id) {
            return false;
        }

        @Override
        public void deleteAndFlush(String id) {
        }
    }

    private static final class HardwareCatalogFake implements HardwareCatalogPort {
        @Override
        public HardwareRow create(HardwareInput input) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<HardwareRow> update(String id, HardwareInput input) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<HardwareRow> findAllByName() {
            return List.of(new HardwareRow("hardware", "Hardware", "UN", BigDecimal.ONE));
        }

        @Override
        public boolean exists(String id) {
            return id.equals("hardware");
        }
    }
}

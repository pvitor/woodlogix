package com.woodlogix.application.furniture;

import com.woodlogix.application.material.MaterialCatalogPort;
import com.woodlogix.application.material.MaterialInput;
import com.woodlogix.application.material.MaterialNotFoundException;
import com.woodlogix.application.material.MaterialRow;
import com.woodlogix.application.transaction.TransactionPort;
import com.woodlogix.core.model.Balcao01Template;
import com.woodlogix.core.model.FurnitureCommercialStatus;
import com.woodlogix.core.model.FurnitureConfiguration;
import com.woodlogix.core.model.FurniturePendingData;
import com.woodlogix.core.model.FurnitureTechnicalStatus;
import com.woodlogix.core.model.Workpiece;
import com.woodlogix.core.service.FurnitureCommercialCalculator;
import com.woodlogix.core.service.PricingEngine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Balcao01FurnitureCompositionUseCaseTest {
    @Test
    void resolvesAndComposesOncePreservingBothResults() {
        CountingPricingEngine pricingEngine = new CountingPricingEngine();
        Fixture fixture = new Fixture(pricingEngine, mdf18(), mdf6());
        FurnitureConfiguration configuration = referenceConfiguration();

        Balcao01FurnitureCompositionResult result = fixture.useCase.calculate(
                configuration, "mdf18", "mdf6");

        assertEquals(List.of("read", "find:mdf18", "find:mdf6"), fixture.events);
        assertEquals(1, pricingEngine.sheetConsumptionCalls);
        assertSame(Balcao01Template.TEMPLATE, result.resolved().getTemplate());
        assertSame(Balcao01Template.PRELIMINARY_VERSION,
                result.resolved().getTemplateVersion());
        assertSame(configuration, result.resolved().getConfiguration());
        assertFalse(result.resolved().isManufacturingReady());

        var composition = result.composition();
        assertEquals(result.resolved().getWorkpieces().size(),
                composition.getCalculatedLines().size());
        assertEquals(2, composition.getEstimatedLines().size());
        assertEquals(result.resolved().getPendingTechnicalData(),
                composition.getPendingLines().stream()
                        .map(line -> line.getPendingData()).toList());
        assertTrue(composition.getPendingLines().stream()
                .allMatch(line -> line.getTechnicalStatus()
                                == FurnitureTechnicalStatus.PENDING
                        && line.getCommercialStatus()
                                == FurnitureCommercialStatus.NOT_APPLICABLE));
        assertTrue(composition.getCalculatedLines().stream()
                .allMatch(line -> line.getCommercialStatus()
                        == FurnitureCommercialStatus.PRICED));
        assertTrue(composition.getEstimatedLines().stream()
                .allMatch(line -> line.getCommercialStatus()
                        == FurnitureCommercialStatus.PRICED));
        assertEquals(2, composition.getSolidComponents().size());
        assertTrue(composition.getSolidComponents().stream()
                .allMatch(component -> component.getCommercialStatus()
                                == FurnitureCommercialStatus.PRICE_PENDING
                        && component.getTechnicalStatus()
                                == FurnitureTechnicalStatus.CALCULATED));
        var feet = composition.getSolidComponents().stream()
                .filter(component -> component.getId().equals("balcao-01-feet"))
                .findFirst()
                .orElseThrow();
        assertEquals(4, feet.getQuantity());
        assertEquals(BigInteger.valueOf(50), feet.getLengthMm());
        assertEquals(BigInteger.valueOf(50), feet.getWidthMm());
        assertEquals(BigInteger.valueOf(100), feet.getHeightMm());
        var blocks = composition.getSolidComponents().stream()
                .filter(component -> component.getId()
                        .equals("balcao-01-reinforcement-blocks"))
                .findFirst()
                .orElseThrow();
        assertEquals(4, blocks.getQuantity());
        assertEquals(BigInteger.valueOf(82), blocks.getLengthMm());
        assertEquals(BigInteger.valueOf(50), blocks.getWidthMm());
        assertEquals(BigInteger.valueOf(36), blocks.getHeightMm());
        assertEquals(new BigInteger("1590400"),
                composition.getSolidVolumeTotalMm3());
        var expected = new FurnitureCommercialCalculator(new PricingEngine())
                .calculate(result.resolved());
        assertEquals(expected.getCalculatedSubtotal(),
                composition.getCalculatedSubtotal());
        assertEquals(expected.getEstimatedSubtotal(),
                composition.getEstimatedSubtotal());
        assertEquals(expected.getAreaBasedSheetPurchaseEstimate(),
                composition.getAreaBasedSheetPurchaseEstimate());
        assertEquals(expected.getAssumptions(), composition.getAssumptions());
        assertEquals(expected.isIncomplete(), composition.isIncomplete());
        assertTrue(composition.isIncomplete());
    }

    @Test
    void requiresMdf18AndDoesNotLookUpMdf6AfterMdf18IsMissing() {
        Fixture fixture = new Fixture(new PricingEngine(), mdf6());

        assertThrows(MaterialNotFoundException.class,
                () -> fixture.useCase.calculate(
                        referenceConfiguration(), "missing-mdf18", "mdf6"));

        assertEquals(List.of("read", "find:missing-mdf18"), fixture.events);
    }

    @Test
    void omittedMdf6KeepsResolverPendingState() {
        Fixture fixture = new Fixture(new PricingEngine(), mdf18());

        Balcao01FurnitureCompositionResult result = fixture.useCase.calculate(
                referenceConfiguration(), "mdf18", null);

        assertEquals(List.of("read", "find:mdf18"), fixture.events);
        assertTrue(result.resolved().getPendingTechnicalData()
                .contains(FurniturePendingData.MDF6_MATERIAL_REQUIRED));
        assertTrue(result.composition().getPendingLines().stream()
                .anyMatch(line -> line.getPendingData()
                        == FurniturePendingData.MDF6_MATERIAL_REQUIRED));
        assertTrue(result.composition().isIncomplete());
    }

    @Test
    void explicitlySelectedMdf6MustExist() {
        Fixture fixture = new Fixture(new PricingEngine(), mdf18());

        assertThrows(MaterialNotFoundException.class,
                () -> fixture.useCase.calculate(
                        referenceConfiguration(), "mdf18", "missing-mdf6"));

        assertEquals(List.of("read", "find:mdf18", "find:missing-mdf6"),
                fixture.events);
    }

    @Test
    void invalidConfigurationIsRejectedByResolver() {
        Fixture fixture = new Fixture(new PricingEngine(), mdf18(), mdf6());
        FurnitureConfiguration invalidForRuleSet = new FurnitureConfiguration(
                new BigDecimal("1100"),
                new BigDecimal("550"),
                new BigDecimal("900"),
                new BigDecimal("800"),
                new BigDecimal("100"),
                2,
                1,
                new BigDecimal("6"));

        assertThrows(IllegalArgumentException.class,
                () -> fixture.useCase.calculate(
                        invalidForRuleSet, "mdf18", "mdf6"));
        assertEquals(List.of("read", "find:mdf18", "find:mdf6"),
                fixture.events);
    }

    @Test
    void rejectsBlankSelectedMaterialIdsBeforeReading() {
        Fixture fixture = new Fixture(new PricingEngine(), mdf18());

        assertThrows(IllegalArgumentException.class,
                () -> fixture.useCase.calculate(
                        referenceConfiguration(), "mdf18", " "));

        assertTrue(fixture.events.isEmpty());
    }

    private static MaterialRow mdf18() {
        return row("mdf18", "MDF 18 mm", "Branco", "18", "200");
    }

    private static MaterialRow mdf6() {
        return row("mdf6", "MDF 6 mm", "Branco", "6", "120");
    }

    private static MaterialRow row(
            String id, String name, String color, String thickness, String price) {
        return new MaterialRow(
                id,
                name,
                color,
                new BigDecimal(thickness),
                new BigDecimal("2750"),
                new BigDecimal("1840"),
                new BigDecimal(price));
    }

    private static FurnitureConfiguration referenceConfiguration() {
        return new FurnitureConfiguration(
                new BigDecimal("1200"),
                new BigDecimal("550"),
                new BigDecimal("900"),
                new BigDecimal("800"),
                new BigDecimal("100"),
                2,
                1,
                new BigDecimal("6"));
    }

    private static final class Fixture
            implements MaterialCatalogPort, TransactionPort {
        private final List<String> events = new ArrayList<>();
        private final Map<String, MaterialRow> materials;
        private final Balcao01FurnitureCompositionUseCase useCase;

        private Fixture(PricingEngine pricingEngine, MaterialRow... rows) {
            materials = Arrays.stream(rows)
                    .collect(Collectors.toMap(MaterialRow::id, row -> row));
            useCase = new Balcao01FurnitureCompositionUseCase(
                    this,
                    this,
                    new FurnitureCommercialCompositionService(
                            new FurnitureCommercialCalculator(pricingEngine)));
        }

        @Override
        public Optional<MaterialRow> findById(String id) {
            events.add("find:" + id);
            return Optional.ofNullable(materials.get(id));
        }

        @Override
        public <T> T executeReadOnly(Supplier<T> operation) {
            events.add("read");
            return operation.get();
        }

        @Override
        public MaterialRow create(MaterialInput input) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<MaterialRow> update(String id, MaterialInput input) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<MaterialRow> findAllOrdered() {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean exists(String id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isReferencedByProjectWorkpiece(String id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isReferencedByDraftWorkpiece(String id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void deleteAndFlush(String id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void execute(Runnable operation) {
            throw new UnsupportedOperationException();
        }

        @Override
        public <T> T executeWithResult(Supplier<T> operation) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class CountingPricingEngine extends PricingEngine {
        private int sheetConsumptionCalls;

        @Override
        public double calculateSheetConsumption(
                List<Workpiece> workpieces,
                double wasteFactorPercentage) {
            sheetConsumptionCalls++;
            return super.calculateSheetConsumption(
                    workpieces, wasteFactorPercentage);
        }
    }
}

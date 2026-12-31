package com.woodlogix.application.furniture;

import com.woodlogix.core.model.FurnitureCommercialComposition;
import com.woodlogix.core.model.FurnitureCommercialLine;
import com.woodlogix.core.model.FurnitureCommercialStatus;
import com.woodlogix.core.model.FurnitureConfiguration;
import com.woodlogix.core.model.FurnitureSolidComponent;
import com.woodlogix.core.model.FurnitureTemplate;
import com.woodlogix.core.model.FurnitureTemplateId;
import com.woodlogix.core.model.FurnitureTemplateVersion;
import com.woodlogix.core.model.FurnitureTemplateVersionId;
import com.woodlogix.core.model.FurnitureTechnicalStatus;
import com.woodlogix.core.model.Material;
import com.woodlogix.core.model.ResolvedFurnitureConfiguration;
import com.woodlogix.core.model.Workpiece;
import com.woodlogix.core.service.Balcao01FurnitureRuleSet;
import com.woodlogix.core.service.FurnitureCommercialCalculator;
import com.woodlogix.core.service.PricingEngine;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FurnitureCommercialCompositionServiceTest {
    private static final FurnitureTemplate TEMPLATE = new FurnitureTemplate(
            new FurnitureTemplateId("template-balcao-01"),
            "BALCAO-01",
            "Balcao 01");
    private static final FurnitureTemplateVersion PRELIMINARY_VERSION =
            new FurnitureTemplateVersion(
                    new FurnitureTemplateVersionId("template-balcao-01-v1"),
                    TEMPLATE.getTemplateId(),
                    "1-preliminary",
                    Balcao01FurnitureRuleSet.RULE_SET_ID,
                    false);

    @Test
    void exposesCoreCompositionWithoutLosingItsCommercialData() {
        ResolvedFurnitureConfiguration resolved = resolvedBalcao01();
        FurnitureCommercialCalculator calculator =
                new FurnitureCommercialCalculator(new PricingEngine());
        FurnitureCommercialComposition expected =
                calculator.calculate(resolved);

        FurnitureCommercialComposition actual =
                new FurnitureCommercialCompositionService(calculator)
                        .calculate(resolved);

        assertNotNull(actual);
        assertEquals(expected.getCalculatedLines().size(),
                actual.getCalculatedLines().size());
        assertEquals(resolved.getWorkpieces().stream()
                        .map(Workpiece::getId).toList(),
                actual.getCalculatedLines().stream()
                        .map(FurnitureCommercialLine::getId).toList());
        assertEquals(expected.getCalculatedLines().stream()
                        .map(FurnitureCommercialLine::getCommercialStatus).toList(),
                actual.getCalculatedLines().stream()
                        .map(FurnitureCommercialLine::getCommercialStatus).toList());
        assertTrue(actual.getCalculatedLines().stream()
                .allMatch(line -> line.getTechnicalStatus()
                        == FurnitureTechnicalStatus.CALCULATED));

        assertEquals(expected.getEstimatedLines().size(),
                actual.getEstimatedLines().size());
        assertEquals(2, actual.getEstimatedLines().size());
        assertEquals(expected.getEstimatedLines().stream()
                        .map(FurnitureCommercialLine::getId).toList(),
                actual.getEstimatedLines().stream()
                        .map(FurnitureCommercialLine::getId).toList());
        assertEquals(expected.getEstimatedLines().stream()
                        .map(FurnitureCommercialLine::getCommercialStatus).toList(),
                actual.getEstimatedLines().stream()
                        .map(FurnitureCommercialLine::getCommercialStatus).toList());
        assertTrue(actual.getEstimatedLines().stream()
                .allMatch(line -> line.getTechnicalStatus()
                        == FurnitureTechnicalStatus.ESTIMATED));

        assertEquals(resolved.getPendingTechnicalData(),
                actual.getPendingLines().stream()
                        .map(FurnitureCommercialLine::getPendingData).toList());
        assertTrue(actual.getPendingLines().stream()
                .allMatch(line -> line.getTechnicalStatus()
                                == FurnitureTechnicalStatus.PENDING
                        && line.getCommercialStatus()
                                == FurnitureCommercialStatus.NOT_APPLICABLE));
        assertEquals(resolved.getHardwareUsages(), actual.getHardwareUsages());

        assertEquals(2, actual.getSolidComponents().size());
        FurnitureSolidComponent feet = actual.getSolidComponents().stream()
                .filter(component -> "balcao-01-feet".equals(component.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(BigInteger.valueOf(50), feet.getLengthMm());
        assertEquals(BigInteger.valueOf(50), feet.getWidthMm());
        assertEquals(BigInteger.valueOf(100), feet.getHeightMm());
        assertEquals(4, feet.getQuantity());
        assertEquals(new BigInteger("250000"), feet.getUnitVolumeMm3());
        assertEquals(new BigInteger("1000000"), feet.getTotalVolumeMm3());
        assertEquals(FurnitureTechnicalStatus.CALCULATED,
                feet.getTechnicalStatus());
        assertEquals(FurnitureCommercialStatus.PRICE_PENDING,
                feet.getCommercialStatus());

        FurnitureSolidComponent blocks = actual.getSolidComponents().stream()
                .filter(component -> "balcao-01-reinforcement-blocks"
                        .equals(component.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(BigInteger.valueOf(82), blocks.getLengthMm());
        assertEquals(BigInteger.valueOf(50), blocks.getWidthMm());
        assertEquals(BigInteger.valueOf(36), blocks.getHeightMm());
        assertEquals(4, blocks.getQuantity());
        assertEquals(new BigInteger("147600"), blocks.getUnitVolumeMm3());
        assertEquals(new BigInteger("590400"), blocks.getTotalVolumeMm3());
        assertEquals(FurnitureTechnicalStatus.CALCULATED,
                blocks.getTechnicalStatus());
        assertEquals(FurnitureCommercialStatus.PRICE_PENDING,
                blocks.getCommercialStatus());
        assertEquals(new BigInteger("1590400"),
                actual.getSolidVolumeTotalMm3());
        assertEquals(new BigDecimal("1590.4"),
                actual.getSolidVolumeTotalCm3());
        assertEquals(new BigDecimal("0.0015904"),
                actual.getSolidVolumeTotalM3());

        assertEquals(expected.getCalculatedSubtotal(),
                actual.getCalculatedSubtotal());
        assertEquals(expected.getEstimatedSubtotal(),
                actual.getEstimatedSubtotal());
        assertEquals(expected.getAreaBasedSheetPurchaseEstimate(),
                actual.getAreaBasedSheetPurchaseEstimate());
        assertEquals(expected.getNominalWasteFactorPercentage(),
                actual.getNominalWasteFactorPercentage());
        assertEquals(expected.getAssumptions(), actual.getAssumptions());
        assertEquals(expected.isIncomplete(), actual.isIncomplete());
        assertTrue(actual.isIncomplete());
        assertFalse(actual.getAssumptions().isEmpty());
    }

    @Test
    void rejectsNullCalculatorAndConfiguration() {
        assertThrows(NullPointerException.class,
                () -> new FurnitureCommercialCompositionService(null));

        FurnitureCommercialCompositionService service =
                new FurnitureCommercialCompositionService(
                        new FurnitureCommercialCalculator(new PricingEngine()));
        assertThrows(NullPointerException.class, () -> service.calculate(null));
    }

    private static ResolvedFurnitureConfiguration resolvedBalcao01() {
        Material mdf18 = new Material(
                "mdf-18",
                "MDF 18 mm",
                "Branco",
                18,
                2750,
                1840,
                200);
        Material mdf6 = new Material(
                "mdf-6",
                "MDF 6 mm",
                "Branco",
                6,
                2750,
                1840,
                120);
        FurnitureConfiguration configuration = new FurnitureConfiguration(
                new BigDecimal("1200"),
                new BigDecimal("550"),
                new BigDecimal("900"),
                new BigDecimal("800"),
                new BigDecimal("100"),
                2,
                1,
                new BigDecimal("6"));

        return new Balcao01FurnitureRuleSet(mdf18, mdf6).resolve(
                TEMPLATE,
                PRELIMINARY_VERSION,
                configuration);
    }
}

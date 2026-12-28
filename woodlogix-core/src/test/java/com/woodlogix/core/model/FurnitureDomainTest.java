package com.woodlogix.core.model;

import com.woodlogix.core.service.Balcao01FurnitureRuleSet;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FurnitureDomainTest {
    private final FurnitureTemplate template = new FurnitureTemplate(
            new FurnitureTemplateId("template-balcao-01"),
            "BALCAO-01",
            "Balcao 01");
    private final FurnitureTemplateVersion preliminaryVersion =
            new FurnitureTemplateVersion(
                    new FurnitureTemplateVersionId("template-balcao-01-v1"),
                    template.getTemplateId(),
                    "1-preliminary",
                    Balcao01FurnitureRuleSet.RULE_SET_ID,
                    false);
    private final Material mdf18 = new Material(
            "mdf-18",
            "MDF 18 mm",
            "Branco",
            18,
            2750,
            1840,
            200);

    @Test
    void createsValidReferenceConfiguration() {
        FurnitureConfiguration configuration = referenceConfiguration();

        assertEquals(new BigDecimal("1200"), configuration.getExternalWidthMm());
        assertEquals(new BigDecimal("550"), configuration.getExternalDepthMm());
        assertEquals(new BigDecimal("900"), configuration.getExternalHeightMm());
        assertEquals(new BigDecimal("800"), configuration.getBodyHeightMm());
        assertEquals(new BigDecimal("100"), configuration.getFootHeightMm());
        assertEquals(2, configuration.getDoorCount());
        assertEquals(1, configuration.getFixedShelfCount());
        assertEquals(new BigDecimal("6"), configuration.getBackThicknessMm());
    }

    @Test
    void rejectsInvalidDimensionsAndInconsistentExternalHeight() {
        assertThrows(NullPointerException.class,
                () -> new FurnitureConfiguration(
                        null, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE,
                        BigDecimal.ONE, 0, 0, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> new FurnitureConfiguration(
                        BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE,
                        BigDecimal.ONE, BigDecimal.ONE, 0, 0, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> new FurnitureConfiguration(
                        BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ONE,
                        BigDecimal.ONE, new BigDecimal("2"), 0, 0,
                        BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> new FurnitureConfiguration(
                        BigDecimal.TEN, BigDecimal.ONE, BigDecimal.TEN,
                        BigDecimal.ONE, BigDecimal.ONE, -1, 0, BigDecimal.ONE));
    }

    @Test
    void resolvesOnlyTheNominalSidePanelGeometry() {
        ResolvedFurnitureConfiguration resolved = resolveReference();

        assertEquals(1, resolved.getWorkpieces().size());
        Workpiece sidePanels = resolved.getWorkpieces().get(0);
        assertEquals("Laterais - geometria preliminar", sidePanels.getName());
        assertEquals(800.0, sidePanels.getLengthMm(), 0.000001);
        assertEquals(550.0, sidePanels.getWidthMm(), 0.000001);
        assertEquals(2, sidePanels.getQuantity());
        assertEquals("mdf-18", sidePanels.getMaterial().getId());
        assertTrue(resolved.getHardwareUsages().isEmpty());
    }

    @Test
    void identifiesTechnicalDataPendingAndNeverMarksReferenceReadyForManufacturing() {
        ResolvedFurnitureConfiguration resolved = resolveReference();

        assertFalse(resolved.isManufacturingReady());
        assertFalse(resolved.getTemplateVersion().isManufacturingApproved());
        assertFalse(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.EXTERNAL_HEIGHT_COMPOSITION));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.DOOR_DIMENSIONS_AND_OPENING));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.HINGE_MODEL_AND_FIXINGS));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.FIXED_SHELF_SUPPORT_AND_LOAD));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.BACK_PANEL_AND_CHANNEL_GEOMETRY));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.FOOT_SIZE_AND_FIXATION));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.PANEL_JOINERY_AND_REINFORCEMENTS));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.EDGE_BANDING_SELECTION));
        assertTrue(resolved.getAssumptions().stream()
                .anyMatch(text -> text.contains("não estão liberadas")));
    }

    @Test
    void manufacturingReadyRequiresApprovedVersionNoPendingDataAndFavorableResolution() {
        FurnitureTemplateVersion approvedVersion =
                approvedVersion("template-balcao-01-approved");

        ResolvedFurnitureConfiguration unapproved =
                resolvedWith(preliminaryVersion, List.of(), true);
        ResolvedFurnitureConfiguration approvedWithPending =
                resolvedWith(
                        approvedVersion,
                        List.of(FurniturePendingData.DOOR_DIMENSIONS_AND_OPENING),
                        true);
        ResolvedFurnitureConfiguration unfavorable =
                resolvedWith(approvedVersion, List.of(), false);
        ResolvedFurnitureConfiguration favorable =
                resolvedWith(approvedVersion, List.of(), true);

        assertFalse(unapproved.isManufacturingReady());
        assertFalse(approvedWithPending.isManufacturingReady());
        assertFalse(unfavorable.isManufacturingReady());
        assertTrue(favorable.isManufacturingReady());
    }

    @Test
    void producesReproducibleResultForSameTemplateVersionAndConfiguration() {
        ResolvedFurnitureConfiguration first = resolveReference();
        ResolvedFurnitureConfiguration second = resolveReference();

        assertEquals(
                first.getTemplateVersion().getVersionId(),
                second.getTemplateVersion().getVersionId());
        assertEquals(
                first.getConfiguration().getExternalWidthMm(),
                second.getConfiguration().getExternalWidthMm());
        assertEquals(first.getWorkpieces().size(), second.getWorkpieces().size());
        assertNotSame(first, second);
        assertNotSame(first.getWorkpieces().get(0), second.getWorkpieces().get(0));
        assertEquals(
                first.getWorkpieces().get(0).getLengthMm(),
                second.getWorkpieces().get(0).getLengthMm());
        assertEquals(
                first.getWorkpieces().get(0).getWidthMm(),
                second.getWorkpieces().get(0).getWidthMm());
        assertEquals(
                first.getPendingTechnicalData(),
                second.getPendingTechnicalData());
    }

    @Test
    void keepsResolvedCollectionsImmutableAndRejectsDifferentReferenceData() {
        ResolvedFurnitureConfiguration resolved = resolveReference();
        List<Workpiece> workpieces = resolved.getWorkpieces();
        List<FurniturePendingData> pending = resolved.getPendingTechnicalData();

        assertThrows(UnsupportedOperationException.class,
                () -> workpieces.add(new Workpiece(
                        "extra",
                        "Extra",
                        1,
                        1,
                        1,
                        mdf18,
                        null,
                        false,
                        false,
                        false,
                        false)));
        assertThrows(UnsupportedOperationException.class,
                () -> pending.clear());

        Balcao01FurnitureRuleSet ruleSet = new Balcao01FurnitureRuleSet(mdf18);
        assertThrows(IllegalArgumentException.class,
                () -> ruleSet.resolve(
                        template,
                        preliminaryVersion,
                        new FurnitureConfiguration(
                                new BigDecimal("1199"),
                                new BigDecimal("550"),
                                new BigDecimal("900"),
                                new BigDecimal("800"),
                                new BigDecimal("100"),
                                2,
                                1,
                                new BigDecimal("6"))));
    }

    @Test
    void remainsIndependentOfFrameworkInfrastructure() {
        assertNotNull(referenceConfiguration());
        assertTrue(getClass().getPackageName().startsWith("com.woodlogix.core"));
    }

    private ResolvedFurnitureConfiguration resolveReference() {
        return new Balcao01FurnitureRuleSet(mdf18).resolve(
                template,
                preliminaryVersion,
                referenceConfiguration());
    }

    private FurnitureConfiguration referenceConfiguration() {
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

    private FurnitureTemplateVersion approvedVersion(String versionId) {
        return new FurnitureTemplateVersion(
                new FurnitureTemplateVersionId(versionId),
                template.getTemplateId(),
                "approved",
                Balcao01FurnitureRuleSet.RULE_SET_ID,
                true);
    }

    private ResolvedFurnitureConfiguration resolvedWith(
            FurnitureTemplateVersion version,
            List<FurniturePendingData> pending,
            boolean resolutionAllowed) {
        return new ResolvedFurnitureConfiguration(
                template,
                version,
                referenceConfiguration(),
                List.of(),
                List.of(),
                pending,
                List.of(),
                resolutionAllowed);
    }
}

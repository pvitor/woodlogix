package com.woodlogix.core.model;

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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FurnitureDomainTest {
    private final FurnitureTemplate template = Balcao01Template.TEMPLATE;
    private final FurnitureTemplateVersion preliminaryVersion =
            Balcao01Template.PRELIMINARY_VERSION;
    private final Material mdf18 = new Material(
            "mdf-18",
            "MDF 18 mm",
            "Branco",
            18,
            2750,
            1840,
            200);
    private final Material mdf6 = new Material(
            "mdf-6",
            "MDF 6 mm",
            "Branco",
            6,
            2750,
            1840,
            120);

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
    void providesConsistentPreliminaryBalcao01TemplateIdentity() {
        assertEquals("template-balcao-01",
                Balcao01Template.TEMPLATE.getTemplateId().getValue());
        assertEquals("BALCAO-01", Balcao01Template.TEMPLATE.getCode());
        assertEquals("Balcão 01", Balcao01Template.TEMPLATE.getName());
        assertEquals("template-balcao-01-v1",
                Balcao01Template.PRELIMINARY_VERSION.getVersionId().getValue());
        assertEquals(Balcao01Template.TEMPLATE.getTemplateId(),
                Balcao01Template.PRELIMINARY_VERSION.getTemplateId());
        assertEquals("1-preliminary",
                Balcao01Template.PRELIMINARY_VERSION.getVersionCode());
        assertEquals("BALCAO-01-PREVIEW-1",
                Balcao01Template.PRELIMINARY_VERSION.getRuleSetId());
        assertEquals(Balcao01Template.RULE_SET_ID,
                Balcao01FurnitureRuleSet.RULE_SET_ID);
        assertEquals(Balcao01Template.RULE_SET_ID,
                Balcao01Template.PRELIMINARY_VERSION.getRuleSetId());
        assertFalse(
                Balcao01Template.PRELIMINARY_VERSION.isManufacturingApproved());
        assertTrue(Balcao01Template.PRELIMINARY_VERSION.isPreliminary());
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
    void resolvesTheFourMainReferencePanels() {
        ResolvedFurnitureConfiguration resolved = resolveReference();

        assertEquals(6, resolved.getWorkpieces().size());

        Workpiece leftSide = workpiece(resolved, "balcao-01-left-side");
        assertEquals("Lateral esquerda", leftSide.getName());
        assertEquals(800.0, leftSide.getLengthMm(), 0.000001);
        assertEquals(550.0, leftSide.getWidthMm(), 0.000001);
        assertEquals(1, leftSide.getQuantity());

        Workpiece rightSide = workpiece(resolved, "balcao-01-right-side");
        assertEquals("Lateral direita", rightSide.getName());
        assertEquals(800.0, rightSide.getLengthMm(), 0.000001);
        assertEquals(550.0, rightSide.getWidthMm(), 0.000001);
        assertEquals(1, rightSide.getQuantity());

        Workpiece top = workpiece(resolved, "balcao-01-top");
        assertEquals("Tampo", top.getName());
        assertEquals(1164.0, top.getLengthMm(), 0.000001);
        assertEquals(550.0, top.getWidthMm(), 0.000001);
        assertEquals(1, top.getQuantity());

        Workpiece base = workpiece(resolved, "balcao-01-base");
        assertEquals("Base", base.getName());
        assertEquals(1164.0, base.getLengthMm(), 0.000001);
        assertEquals(550.0, base.getWidthMm(), 0.000001);
        assertEquals(1, base.getQuantity());

        for (Workpiece piece : resolved.getWorkpieces().stream()
                .filter(piece -> !"balcao-01-back-panel".equals(piece.getId()))
                .toList()) {
            assertEquals("mdf-18", piece.getMaterial().getId());
            assertEquals("Branco", piece.getMaterial().getColor());
            assertEquals(18.0, piece.getMaterial().getThicknessMm(), 0.000001);
        }
        assertTrue(resolved.getHardwareUsages().isEmpty());
    }

    @Test
    void resolvesExactlyOneFixedCentralShelf() {
        ResolvedFurnitureConfiguration resolved = resolveReference();
        List<Workpiece> shelves = resolved.getWorkpieces().stream()
                .filter(piece -> "balcao-01-fixed-shelf".equals(piece.getId()))
                .toList();

        assertEquals(1, shelves.size());
        Workpiece shelf = shelves.get(0);
        assertEquals("Prateleira fixa", shelf.getName());
        assertEquals(1, shelf.getQuantity());
        assertEquals(1164.0, shelf.getLengthMm(), 0.000001);
        assertEquals(550.0, shelf.getWidthMm(), 0.000001);
        assertEquals("mdf-18", shelf.getMaterial().getId());
        assertEquals("Branco", shelf.getMaterial().getColor());
        assertEquals(18.0, shelf.getMaterial().getThicknessMm(), 0.000001);
    }

    @Test
    void resolvesTwoPreliminaryFrontDoorsWithNominalDimensionsAndGapData() {
        ResolvedFurnitureConfiguration resolved = resolveReference();
        FrontDoorGeometry geometry = resolved.getFrontDoorGeometry();

        assertNotNull(geometry);
        assertEquals(new BigDecimal("597"), geometry.getNominalWidthMm());
        assertEquals(new BigDecimal("796"), geometry.getNominalHeightMm());
        assertEquals(new BigDecimal("18"), geometry.getNominalThicknessMm());
        assertDecimal("2", geometry.getLeftOuterGapMm());
        assertDecimal("2", geometry.getRightOuterGapMm());
        assertDecimal("2", geometry.getInterDoorGapMm());
        assertDecimal("2", geometry.getTopGapMm());
        assertDecimal("2", geometry.getBottomGapMm());
        assertFalse(geometry.isFinalCutDimensionsApproved());
        assertEquals(
                FrontDoorMountingType.OVERLAY,
                geometry.getMountingType());
        assertEquals(
                FrontDoorMountingValidationStatus
                        .PENDING_MANUFACTURER_VALIDATION,
                geometry.getMountingValidationStatus());
        assertEquals(2, geometry.getDoors().size());

        FrontDoor left = geometry.getDoors().stream()
                .filter(door -> door.getSide() == FrontDoorSide.LEFT)
                .findFirst()
                .orElseThrow();
        FrontDoor right = geometry.getDoors().stream()
                .filter(door -> door.getSide() == FrontDoorSide.RIGHT)
                .findFirst()
                .orElseThrow();
        assertEquals("balcao-01-door-left", left.getId());
        assertEquals("balcao-01-door-right", right.getId());
        assertEquals(1, left.getQuantity());
        assertEquals(1, right.getQuantity());
        assertEquals("mdf-18", left.getMaterial().getId());
        assertEquals("mdf-18", right.getMaterial().getId());
        assertEquals(left.getNominalWidthMm(), right.getNominalWidthMm());
        assertEquals(left.getNominalHeightMm(), right.getNominalHeightMm());

        FrontDoorHingePreparation hinges = geometry.getHingePreparation();
        assertDecimal("35", hinges.getCupDiameterMm());
        assertDecimal("13", hinges.getCupDepthMm());
        assertEquals(
                FrontDoorHingePreparation.HingeCode.BLUM_71B3550,
                hinges.getHingeCode());
        assertEquals(
                FrontDoorHingePreparation.MountingPlateCode.BLUM_173L6100,
                hinges.getMountingPlateCode());
        assertEquals(110, hinges.getOpeningAngleDegrees());
        assertTrue(hinges.isDamped());
        assertEquals(3, hinges.getHypothesisCountPerDoor());
        assertDecimal("11", hinges.getFdMm());
        assertDecimal("5", hinges.getBMm());
        assertDecimal("0", hinges.getNominalHeightHMm());
        assertDecimal("8.5", hinges.getPhysicalPlateHeightMm());
        assertDecimal("-3", hinges.getVerticalAdjustmentMinimumMm());
        assertDecimal("3", hinges.getVerticalAdjustmentMaximumMm());
        assertDecimal("-2", hinges.getLateralAdjustmentMinimumMm());
        assertDecimal("2", hinges.getLateralAdjustmentMaximumMm());
        assertDecimal("-2", hinges.getDepthAdjustmentMinimumMm());
        assertDecimal("3", hinges.getDepthAdjustmentMaximumMm());
        assertDecimal("16", hinges.getNominalOverlayMm());
        assertDecimal("0.8", hinges.getMinimumReferenceGapMm());
        assertEquals(
                FrontDoorHingePreparation.MinimumReferenceGapScopeStatus
                        .PENDING_DOCUMENTED_SCOPE,
                hinges.getMinimumReferenceGapScopeStatus());
        assertDecimal("18", hinges.getDoorThicknessMm());
        assertFalse(hinges.isDrillingPositionsModeled());
        assertFalse(hinges.isManufacturingReady());
        assertEquals(
                FrontDoorHingePreparation.HingeCountStatus
                        .PENDING_REAL_DOOR_WEIGHT,
                hinges.getCountStatus());
        assertEquals(
                FrontDoorHingePreparation.DoorWeightStatus
                        .PENDING_REAL_DOOR_WEIGHT,
                hinges.getDoorWeightStatus());
        assertEquals(
                FrontDoorHingePreparation.HingePositionStatus
                        .PENDING_VERTICAL_DISTRIBUTION,
                hinges.getPositionStatus());
        assertEquals(
                FrontDoorHingePreparation.LowerHingeInterferenceStatus
                        .PENDING_BASE_AND_BLOCK_VALIDATION,
                hinges.getLowerHingeInterferenceStatus());
        assertEquals(
                FrontDoorHingePreparation.HoleReleaseStatus
                        .PENDING_TECHNICAL_DATA,
                hinges.getHoleReleaseStatus());
        assertEquals(
                FrontDoorHingePreparation.ManufacturingReleaseStatus
                        .BLOCKED_BY_PENDING_DATA,
                hinges.getManufacturingReleaseStatus());
    }

    @Test
    void rejectsInvalidFormulaAndVerticalAdjustmentLimits() {
        assertThrows(IllegalArgumentException.class,
                () -> new FrontDoorHingePreparation(
                        new BigDecimal("35"),
                        new BigDecimal("13"),
                        true,
                        3,
                        FrontDoorHingePreparation.HingeCountStatus
                                .PENDING_REAL_DOOR_WEIGHT,
                        FrontDoorHingePreparation.DoorWeightStatus
                                .PENDING_REAL_DOOR_WEIGHT,
                        FrontDoorHingePreparation.HingePositionStatus
                                .PENDING_VERTICAL_DISTRIBUTION,
                        FrontDoorHingePreparation
                                .LowerHingeInterferenceStatus
                                .PENDING_BASE_AND_BLOCK_VALIDATION,
                        FrontDoorHingePreparation.HoleReleaseStatus
                                .PENDING_TECHNICAL_DATA,
                        FrontDoorHingePreparation
                                .ManufacturingReleaseStatus
                                .BLOCKED_BY_PENDING_DATA,
                        new BigDecimal("10"),
                        new BigDecimal("5"),
                        new BigDecimal("0"),
                        new BigDecimal("8.5"),
                        new BigDecimal("-3"),
                        new BigDecimal("3"),
                        new BigDecimal("16"),
                        new BigDecimal("0.8"),
                        FrontDoorHingePreparation.MinimumReferenceGapScopeStatus
                                .PENDING_DOCUMENTED_SCOPE,
                        new BigDecimal("16"),
                        false));
        assertThrows(IllegalArgumentException.class,
                () -> new FrontDoorHingePreparation(
                        new BigDecimal("35"),
                        new BigDecimal("13"),
                        true,
                        3,
                        FrontDoorHingePreparation.HingeCountStatus
                                .PENDING_REAL_DOOR_WEIGHT,
                        FrontDoorHingePreparation.DoorWeightStatus
                                .PENDING_REAL_DOOR_WEIGHT,
                        FrontDoorHingePreparation.HingePositionStatus
                                .PENDING_VERTICAL_DISTRIBUTION,
                        FrontDoorHingePreparation
                                .LowerHingeInterferenceStatus
                                .PENDING_BASE_AND_BLOCK_VALIDATION,
                        FrontDoorHingePreparation.HoleReleaseStatus
                                .PENDING_TECHNICAL_DATA,
                        FrontDoorHingePreparation
                                .ManufacturingReleaseStatus
                                .BLOCKED_BY_PENDING_DATA,
                        new BigDecimal("11"),
                        new BigDecimal("5"),
                        new BigDecimal("0"),
                        new BigDecimal("8.5"),
                        new BigDecimal("1"),
                        new BigDecimal("3"),
                        new BigDecimal("16"),
                        new BigDecimal("0.8"),
                        FrontDoorHingePreparation.MinimumReferenceGapScopeStatus
                                .PENDING_DOCUMENTED_SCOPE,
                        new BigDecimal("18"),
                        false));
    }

    @Test
    void allowsManufacturingOnlyWhenDoorAndHingeRequirementsAreResolved() {
        FrontDoorHingePreparation approvedHinges =
                approvedHingePreparation();
        FrontDoorGeometry approvedGeometry =
                new FrontDoorGeometry(
                        new BigDecimal("1200"),
                        new BigDecimal("800"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        mdf18,
                        true,
                        FrontDoorMountingValidationStatus
                                .VALIDATED_MANUFACTURER_INSTALLATION,
                        approvedHinges);
        FurnitureTemplateVersion approvedVersion =
                approvedVersion("template-balcao-01-fully-approved");

        ResolvedFurnitureConfiguration resolved =
                new ResolvedFurnitureConfiguration(
                        template,
                        approvedVersion,
                        referenceConfiguration(),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        true,
                        null,
                        null,
                        null,
                        approvedGeometry);

        assertTrue(resolved.isManufacturingReady());
    }

    @Test
    void rejectsHingePreparationWithAnyTechnicalRequirementPending() {
        FrontDoorHingePreparation pendingCount =
                approvedHingePreparation(
                        FrontDoorHingePreparation.HingeCountStatus
                                .PENDING_REAL_DOOR_WEIGHT,
                        FrontDoorHingePreparation.DoorWeightStatus.VALIDATED,
                        FrontDoorHingePreparation.HingePositionStatus.VALIDATED,
                        FrontDoorHingePreparation
                                .LowerHingeInterferenceStatus.VALIDATED,
                        FrontDoorHingePreparation.HoleReleaseStatus.RELEASED,
                        FrontDoorHingePreparation
                                .ManufacturingReleaseStatus
                                .BLOCKED_BY_PENDING_DATA,
                        FrontDoorHingePreparation
                                .MinimumReferenceGapScopeStatus
                                .DOCUMENTED_SCOPE_VALIDATED);
        assertFalse(pendingCount.isManufacturingReady());

        FrontDoorHingePreparation pendingWeight =
                approvedHingePreparation(
                        FrontDoorHingePreparation.HingeCountStatus.VALIDATED,
                        FrontDoorHingePreparation.DoorWeightStatus
                                .PENDING_REAL_DOOR_WEIGHT,
                        FrontDoorHingePreparation.HingePositionStatus.VALIDATED,
                        FrontDoorHingePreparation
                                .LowerHingeInterferenceStatus.VALIDATED,
                        FrontDoorHingePreparation.HoleReleaseStatus.RELEASED,
                        FrontDoorHingePreparation
                                .ManufacturingReleaseStatus
                                .BLOCKED_BY_PENDING_DATA,
                        FrontDoorHingePreparation
                                .MinimumReferenceGapScopeStatus
                                .DOCUMENTED_SCOPE_VALIDATED);
        assertFalse(pendingWeight.isManufacturingReady());

        FrontDoorHingePreparation pendingHoles =
                approvedHingePreparation(
                        FrontDoorHingePreparation.HingeCountStatus.VALIDATED,
                        FrontDoorHingePreparation.DoorWeightStatus.VALIDATED,
                        FrontDoorHingePreparation.HingePositionStatus.VALIDATED,
                        FrontDoorHingePreparation
                                .LowerHingeInterferenceStatus.VALIDATED,
                        FrontDoorHingePreparation.HoleReleaseStatus
                                .PENDING_TECHNICAL_DATA,
                        FrontDoorHingePreparation
                                .ManufacturingReleaseStatus
                                .BLOCKED_BY_PENDING_DATA,
                        FrontDoorHingePreparation
                                .MinimumReferenceGapScopeStatus
                                .DOCUMENTED_SCOPE_VALIDATED);
        assertFalse(pendingHoles.isManufacturingReady());

        FrontDoorHingePreparation pendingPosition =
                approvedHingePreparation(
                        FrontDoorHingePreparation.HingeCountStatus.VALIDATED,
                        FrontDoorHingePreparation.DoorWeightStatus.VALIDATED,
                        FrontDoorHingePreparation.HingePositionStatus
                                .PENDING_VERTICAL_DISTRIBUTION,
                        FrontDoorHingePreparation
                                .LowerHingeInterferenceStatus.VALIDATED,
                        FrontDoorHingePreparation.HoleReleaseStatus.RELEASED,
                        FrontDoorHingePreparation
                                .ManufacturingReleaseStatus
                                .BLOCKED_BY_PENDING_DATA,
                        FrontDoorHingePreparation
                                .MinimumReferenceGapScopeStatus
                                .DOCUMENTED_SCOPE_VALIDATED);
        assertFalse(pendingPosition.isManufacturingReady());

        FrontDoorHingePreparation pendingLowerInterference =
                approvedHingePreparation(
                        FrontDoorHingePreparation.HingeCountStatus.VALIDATED,
                        FrontDoorHingePreparation.DoorWeightStatus.VALIDATED,
                        FrontDoorHingePreparation.HingePositionStatus.VALIDATED,
                        FrontDoorHingePreparation
                                .LowerHingeInterferenceStatus
                                .PENDING_BASE_AND_BLOCK_VALIDATION,
                        FrontDoorHingePreparation.HoleReleaseStatus.RELEASED,
                        FrontDoorHingePreparation
                                .ManufacturingReleaseStatus
                                .BLOCKED_BY_PENDING_DATA,
                        FrontDoorHingePreparation
                                .MinimumReferenceGapScopeStatus
                                .DOCUMENTED_SCOPE_VALIDATED);
        assertFalse(pendingLowerInterference.isManufacturingReady());

        FrontDoorHingePreparation pendingManufacturingRelease =
                approvedHingePreparation(
                        FrontDoorHingePreparation.HingeCountStatus.VALIDATED,
                        FrontDoorHingePreparation.DoorWeightStatus.VALIDATED,
                        FrontDoorHingePreparation.HingePositionStatus.VALIDATED,
                        FrontDoorHingePreparation
                                .LowerHingeInterferenceStatus.VALIDATED,
                        FrontDoorHingePreparation.HoleReleaseStatus.RELEASED,
                        FrontDoorHingePreparation
                                .ManufacturingReleaseStatus
                                .BLOCKED_BY_PENDING_DATA,
                        FrontDoorHingePreparation
                                .MinimumReferenceGapScopeStatus
                                .DOCUMENTED_SCOPE_VALIDATED);
        assertFalse(pendingManufacturingRelease.isManufacturingReady());

        FrontDoorHingePreparation pendingGapScope =
                approvedHingePreparation(
                        FrontDoorHingePreparation.HingeCountStatus.VALIDATED,
                        FrontDoorHingePreparation.DoorWeightStatus.VALIDATED,
                        FrontDoorHingePreparation.HingePositionStatus.VALIDATED,
                        FrontDoorHingePreparation
                                .LowerHingeInterferenceStatus.VALIDATED,
                        FrontDoorHingePreparation.HoleReleaseStatus.RELEASED,
                        FrontDoorHingePreparation
                                .ManufacturingReleaseStatus
                                .BLOCKED_BY_PENDING_DATA,
                        FrontDoorHingePreparation
                                .MinimumReferenceGapScopeStatus
                                .PENDING_DOCUMENTED_SCOPE);
        assertFalse(pendingGapScope.isManufacturingReady());
    }

    @Test
    void rejectsPositiveGateWhenDoorOrMountingApprovalIsIncomplete() {
        FrontDoorHingePreparation approvedHinges =
                approvedHingePreparation();
        assertThrows(IllegalArgumentException.class,
                () -> new FrontDoorGeometry(
                        new BigDecimal("1200"),
                        new BigDecimal("800"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        mdf18,
                        false,
                        FrontDoorMountingValidationStatus
                                .VALIDATED_MANUFACTURER_INSTALLATION,
                        approvedHinges));
        assertThrows(IllegalArgumentException.class,
                () -> new FrontDoorGeometry(
                        new BigDecimal("1200"),
                        new BigDecimal("800"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        mdf18,
                        true,
                        FrontDoorMountingValidationStatus
                                .PENDING_MANUFACTURER_VALIDATION,
                        approvedHinges));

        FrontDoorHingePreparation incompatibleHinges =
                approvedHingePreparation(new BigDecimal("16"));
        FrontDoorGeometry incompatibleGeometry =
                new FrontDoorGeometry(
                        new BigDecimal("1200"),
                        new BigDecimal("800"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        mdf18,
                        true,
                        FrontDoorMountingValidationStatus
                                .VALIDATED_MANUFACTURER_INSTALLATION,
                        incompatibleHinges);
        ResolvedFurnitureConfiguration incompatible =
                new ResolvedFurnitureConfiguration(
                        template,
                        approvedVersion("template-balcao-01-incompatible"),
                        referenceConfiguration(),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        true,
                        null,
                        null,
                        null,
                        incompatibleGeometry);

        assertFalse(incompatible.isManufacturingReady());
    }

    @Test
    void rejectsInvalidPreliminaryDoorDimensionsAndGaps() {
        assertThrows(IllegalArgumentException.class,
                () -> new FrontDoorGeometry(
                        new BigDecimal("1200"),
                        new BigDecimal("800"),
                        BigDecimal.ZERO,
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        mdf18));
        assertThrows(IllegalArgumentException.class,
                () -> new FrontDoorGeometry(
                        new BigDecimal("6"),
                        new BigDecimal("800"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        mdf18));
        assertThrows(IllegalArgumentException.class,
                () -> new FrontDoorGeometry(
                        new BigDecimal("1200"),
                        new BigDecimal("4"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        mdf18));
        assertThrows(IllegalArgumentException.class,
                () -> new FrontDoorGeometry(
                        new BigDecimal("1200"),
                        new BigDecimal("800"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new BigDecimal("2"),
                        new Material(
                                "mdf-18-invalid",
                                "MDF 18 mm",
                                "Madeira",
                                18,
                                2750,
                                1840,
                                200)));
        assertThrows(IllegalArgumentException.class,
                () -> new FrontDoor(
                        "balcao-01-door-invalid-thickness",
                        FrontDoorSide.LEFT,
                        "Porta frontal esquerda",
                        new BigDecimal("597"),
                        new BigDecimal("796"),
                        new BigDecimal("16"),
                        1,
                        mdf18));
    }

    @Test
    void protectsFrontDoorMaterialFromExternalMutation() {
        FrontDoor door = resolveReference()
                .getFrontDoorGeometry()
                .getDoors()
                .get(0);

        Material returnedMaterial = door.getMaterial();
        returnedMaterial.setName("MDF alterado externamente");
        returnedMaterial.setColor("Madeira");
        returnedMaterial.setThicknessMm(6);
        returnedMaterial.setPricePerSheet(1);

        assertEquals("MDF 18 mm", door.getMaterial().getName());
        assertEquals("Branco", door.getMaterial().getColor());
        assertEquals(18.0, door.getMaterial().getThicknessMm(), 0.000001);
        assertEquals(200.0, door.getMaterial().getPricePerSheet(), 0.000001);
    }

    @Test
    void resolvesFourSymmetricFeetAndReinforcementBlocks() {
        ResolvedFurnitureConfiguration resolved = resolveReference();
        FurnitureFootGeometry geometry = resolved.getFootGeometry();

        assertNotNull(geometry);
        assertEquals(4, geometry.getAssemblies().size());
        assertDecimal("28.5", geometry.getRearGrooveClearanceMm());
        assertDecimal("118", geometry.getBaseUpperFaceMm());
        assertDecimal("50", geometry.getFootSpecification().getWidthMm());
        assertDecimal("50", geometry.getFootSpecification().getDepthMm());
        assertDecimal("100", geometry.getFootSpecification().getHeightMm());
        assertDecimal("82", geometry.getBlockSpecification().getWidthMm());
        assertDecimal("50", geometry.getBlockSpecification().getDepthMm());
        assertDecimal("36", geometry.getBlockSpecification().getHeightMm());
        assertEquals(0, resolved.getConfiguration().getBodyHeightMm()
                .add(geometry.getFootSpecification().getHeightMm())
                .compareTo(resolved.getConfiguration().getExternalHeightMm()));
        assertDecimal("337",
                new BigDecimal("118")
                        .add(resolved.getFixedShelfPosition().getLowerFaceMm())
                        .subtract(new BigDecimal("154")));

        assertAssembly(geometry, FurnitureCorner.FRONT_LEFT,
                "50", "100", "50", "100",
                "18", "100", "50", "100");
        assertAssembly(geometry, FurnitureCorner.FRONT_RIGHT,
                "1100", "1150", "50", "100",
                "1100", "1182", "50", "100");
        assertAssembly(geometry, FurnitureCorner.REAR_LEFT,
                "50", "100", "450", "500",
                "18", "100", "450", "500");
        assertAssembly(geometry, FurnitureCorner.REAR_RIGHT,
                "1100", "1150", "450", "500",
                "1100", "1182", "450", "500");
        assertFalse(resolved.isManufacturingReady());
    }

    @Test
    void resolvesPreliminaryBackPanelAndChannelGeometry() {
        ResolvedFurnitureConfiguration resolved = resolveReference();
        BackPanelGeometry backGeometry = resolved.getBackPanelGeometry();
        Workpiece backPanel = workpiece(resolved, "balcao-01-back-panel");

        assertNotNull(backGeometry);
        assertEquals(new BigDecimal("1164"),
                backGeometry.getNominalWidthMm());
        assertEquals(new BigDecimal("764"),
                backGeometry.getNominalHeightMm());
        assertEquals(new BigDecimal("6"),
                backGeometry.getNominalThicknessMm());
        assertFalse(backGeometry.isFinalCutDimensionsApproved());
        assertTrue(backGeometry.isFixedShelfDepthRelationshipPending());

        assertEquals("mdf-6", backPanel.getMaterial().getId());
        assertEquals("Branco", backPanel.getMaterial().getColor());
        assertEquals(6.0, backPanel.getMaterial().getThicknessMm(), 0.000001);
        assertEquals(1164.0, backPanel.getLengthMm(), 0.000001);
        assertEquals(764.0, backPanel.getWidthMm(), 0.000001);
        assertEquals(1, backPanel.getQuantity());

        BackPanelChannelGeometry channel =
                backGeometry.getChannelGeometry();
        assertEquals(new BigDecimal("6.5"),
                channel.getNominalWidthMm());
        assertEquals(new BigDecimal("8"),
                channel.getNominalDepthMm());
        assertEquals(new BigDecimal("15"),
                channel.getRearEdgeOffsetMm());
        assertEquals(
                BackPanelChannelReference
                        .NEAREST_CHANNEL_EDGE_FROM_REAR_EDGE,
                channel.getOffsetReference());
        assertEquals(4, channel.getGrooveCount());
        assertEquals(
                List.of(
                        BackPanelChannelComponent.LEFT_SIDE,
                        BackPanelChannelComponent.RIGHT_SIDE,
                        BackPanelChannelComponent.TOP,
                        BackPanelChannelComponent.BASE),
                channel.getGrooveComponents());
    }

    @Test
    void absenceOfMdf6DoesNotCreateArtificialBackPanelOrCostPiece() {
        ResolvedFurnitureConfiguration resolved =
                new Balcao01FurnitureRuleSet(mdf18).resolve(
                        template,
                        preliminaryVersion,
                        referenceConfiguration());

        assertEquals(5, resolved.getWorkpieces().size());
        assertTrue(resolved.getWorkpieces().stream()
                .noneMatch(piece -> "balcao-01-back-panel".equals(piece.getId())));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.MDF6_MATERIAL_REQUIRED));
        assertTrue(resolved.getAssumptions().stream()
                .anyMatch(text -> text.contains("Material MDF6 não informado")
                        && text.contains("custo completo indisponível")));
        assertFalse(resolved.isManufacturingReady());
    }

    @Test
    void validatesOnlyMdf18WithEighteenMmAndWhiteFinish() {
        assertThrowsExactly(Balcao01MaterialIncompatibleException.class,
                () -> new Balcao01FurnitureRuleSet(
                        new Material("invalid-18", "MDF", "Branco", 15,
                                2750, 1840, 200)));
        assertThrowsExactly(Balcao01MaterialIncompatibleException.class,
                () -> new Balcao01FurnitureRuleSet(
                        new Material("invalid-18", "MDF", "Madeira", 18,
                                2750, 1840, 200)));
    }

    @Test
    void validatesOnlyMdf6WithSixMmAndWhiteFinish() {
        assertThrowsExactly(Balcao01MaterialIncompatibleException.class,
                () -> new Balcao01FurnitureRuleSet(
                        mdf18,
                        new Material(
                                "mdf-6-invalid",
                                "MDF 6 mm",
                                "Branco",
                                18,
                                2750,
                                1840,
                                120)));
        assertThrowsExactly(Balcao01MaterialIncompatibleException.class,
                () -> new Balcao01FurnitureRuleSet(
                        mdf18,
                        new Material(
                                "mdf-6-invalid",
                                "MDF 6 mm",
                                "Madeira",
                                6,
                                2750,
                                1840,
                                120)));
    }

    @Test
    void preservesFixedShelfDepthRelationshipAsPending() {
        ResolvedFurnitureConfiguration resolved = resolveReference();
        Workpiece shelf = workpiece(resolved, "balcao-01-fixed-shelf");

        assertEquals(550.0, shelf.getWidthMm(), 0.000001);
        assertTrue(resolved.getBackPanelGeometry()
                .isFixedShelfDepthRelationshipPending());
        assertTrue(resolved.getAssumptions().stream()
                .anyMatch(text -> text.contains(
                        "Profundidade da prateleira")
                        && text.contains("provisoriamente")));
    }

    @Test
    void representsCentralShelfPositionWithCalculatedFreeSpaces() {
        ResolvedFurnitureConfiguration resolved = resolveReference();
        FixedShelfPosition position = resolved.getFixedShelfPosition();

        assertNotNull(position);
        assertEquals(
                VerticalPositionReference.TOP_OF_INTERNAL_BASE,
                position.getReference());
        assertEquals(new BigDecimal("373"), position.getLowerFaceMm());
        assertEquals(new BigDecimal("391"), position.getUpperFaceMm());
        assertEquals(new BigDecimal("382"), position.getCenterMm());

        assertTrue(resolved.getAssumptions().stream()
                .anyMatch(text -> text.contains("373")));
        assertTrue(resolved.getAssumptions().stream()
                .anyMatch(text -> text.contains("391")));
        assertTrue(resolved.getAssumptions().stream()
                .anyMatch(text -> text.contains("382")));
        assertTrue(resolved.getAssumptions().stream()
                .anyMatch(text -> text.contains(
                        "face superior da base interna")));
    }

    @Test
    void derivesShelfPositionFromTopBaseAndShelfThickness() {
        FixedShelfPosition position = FixedShelfPosition.calculate(
                new BigDecimal("800"),
                new BigDecimal("18"),
                new BigDecimal("18"),
                new BigDecimal("18"));

        assertEquals(new BigDecimal("764"),
                new BigDecimal("800").subtract(new BigDecimal("18"))
                        .subtract(new BigDecimal("18")));
        assertEquals(new BigDecimal("373"), position.getLowerFaceMm());
        assertEquals(new BigDecimal("391"), position.getUpperFaceMm());
        assertEquals(new BigDecimal("382"), position.getCenterMm());
    }

    @Test
    void rejectsInconsistentFixedShelfPositionFaces() {
        assertThrows(IllegalArgumentException.class,
                () -> new FixedShelfPosition(
                        VerticalPositionReference.TOP_OF_INTERNAL_BASE,
                        new BigDecimal("373"),
                        new BigDecimal("390"),
                        new BigDecimal("382")));
    }

    @Test
    void derivesTopAndBaseWidthFromExternalWidthAndSideThickness() {
        FurnitureConfiguration configuration = referenceConfiguration();
        ResolvedFurnitureConfiguration resolved = resolveReference();

        double derivedWidth = configuration.getExternalWidthMm().doubleValue()
                - 2 * mdf18.getThicknessMm();
        Workpiece top = workpiece(resolved, "balcao-01-top");
        Workpiece base = workpiece(resolved, "balcao-01-base");

        assertEquals(1164.0, derivedWidth, 0.000001);
        assertEquals(derivedWidth, top.getLengthMm(), 0.000001);
        assertEquals(derivedWidth, base.getLengthMm(), 0.000001);
    }

    @Test
    void doesNotGeneratePendingUnimplementedPieces() {
        ResolvedFurnitureConfiguration resolved = resolveReference();

        assertTrue(resolved.getWorkpieces().stream()
                .noneMatch(piece -> piece.getName().toLowerCase()
                        .matches(".*(porta|pe|pé|reforço|dobradiça|puxador|parafuso).*")));
    }

    @Test
    void identifiesTechnicalDataPendingAndNeverMarksReferenceReadyForManufacturing() {
        ResolvedFurnitureConfiguration resolved = resolveReference();

        assertFalse(resolved.isManufacturingReady());
        assertFalse(resolved.getTemplateVersion().isManufacturingApproved());
        assertFalse(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.EXTERNAL_HEIGHT_COMPOSITION));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.FINAL_FRONT_DOOR_CUT_DIMENSIONS));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.FRONT_DOOR_OVERLAY_MOUNTING_VALIDATION));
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
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.PULL_HANDLES));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.FASTENERS_AND_HARDWARE));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.FOOT_FASTENERS_AND_PILOT_HOLES));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.FOOT_ADHESIVE));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.WOOD_SPECIES_AND_MOISTURE));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.LOWER_DOOR_HARDWARE_VALIDATION));
        assertTrue(resolved.getPendingTechnicalData().contains(
                FurniturePendingData.PHYSICAL_LOAD_TEST));
        assertTrue(resolved.getAssumptions().stream()
                .anyMatch(text -> text.contains("não estão liberadas")));
        assertTrue(resolved.getAssumptions().stream()
                .anyMatch(text -> text.contains("Profundidade da prateleira")
                        && text.contains("provisoriamente")));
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
                        List.of(
                                FurniturePendingData
                                        .FINAL_FRONT_DOOR_CUT_DIMENSIONS,
                                FurniturePendingData
                                        .FRONT_DOOR_OVERLAY_MOUNTING_VALIDATION),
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
    void hingePendenciesCannotBeContradictedByFavorableResolutionFlag() {
        FurnitureTemplateVersion approvedVersion =
                approvedVersion("template-balcao-01-hinge-gate");
        ResolvedFurnitureConfiguration resolved =
                new ResolvedFurnitureConfiguration(
                        template,
                        approvedVersion,
                        referenceConfiguration(),
                        List.of(),
                        List.of(),
                        List.of(
                                FurniturePendingData.HINGE_MODEL_AND_FIXINGS,
                                FurniturePendingData.LOWER_DOOR_HARDWARE_VALIDATION),
                        List.of(),
                        true);

        assertFalse(resolved.isManufacturingReady());

        ResolvedFurnitureConfiguration resolvedWithPreparedDoors =
                new ResolvedFurnitureConfiguration(
                        template,
                        approvedVersion,
                        referenceConfiguration(),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        true,
                        null,
                        null,
                        null,
                        resolveReference().getFrontDoorGeometry());

        assertFalse(resolvedWithPreparedDoors.isManufacturingReady());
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

    @Test
    void composesResolvedPiecesAndEstimatedDoorsForCommercialPricing() {
        ResolvedFurnitureConfiguration resolved = resolveReference();
        FurnitureCommercialCalculator calculator =
                new FurnitureCommercialCalculator(new PricingEngine());

        FurnitureCommercialComposition composition =
                calculator.calculate(resolved);

        assertEquals(resolved.getWorkpieces().size(),
                composition.getCalculatedLines().size());
        assertEquals(2, composition.getEstimatedLines().size());
        assertTrue(composition.isIncomplete());
        assertTrue(composition.getCalculatedSubtotal() > 0);
        assertTrue(composition.getEstimatedSubtotal() > 0);
        assertEquals(320,
                composition.getAreaBasedSheetPurchaseEstimate(),
                0.000001);
        assertEquals(0, composition.getNominalWasteFactorPercentage());
        assertFalse(composition.getAssumptions().isEmpty());
        assertTrue(composition.getHardwareUsages().isEmpty());
        assertFalse(resolved.isManufacturingReady());

        for (FurnitureCommercialLine line
                : composition.getCalculatedLines()) {
            assertEquals(
                    FurnitureTechnicalStatus.CALCULATED,
                    line.getTechnicalStatus());
            assertNotNull(line.getWorkpiece());
            Workpiece resolvedPiece = resolved.getWorkpieces().stream()
                    .filter(piece -> piece.getId().equals(line.getId()))
                    .findFirst()
                    .orElseThrow();
            assertSame(resolvedPiece, line.getWorkpiece());
        }

        for (FurnitureCommercialLine line
                : composition.getEstimatedLines()) {
            assertEquals(
                    FurnitureTechnicalStatus.ESTIMATED,
                    line.getTechnicalStatus());
            assertNotNull(line.getWorkpiece());
            assertEquals(new BigDecimal("18"),
                    new BigDecimal(Double.toString(
                            line.getWorkpiece().getMaterial().getThicknessMm()))
                            .stripTrailingZeros());
        }

        assertTrue(composition.getPendingLines().stream()
                .anyMatch(line -> line.getPendingData()
                        == FurniturePendingData.HINGE_MODEL_AND_FIXINGS));
    }

    @Test
    void composesMdf6WhenPresentAndWithoutArtificialMdf6WhenAbsent() {
        FurnitureCommercialCalculator calculator =
                new FurnitureCommercialCalculator(new PricingEngine());

        FurnitureCommercialComposition withMdf6 =
                calculator.calculate(resolveReference());
        assertTrue(withMdf6.getCalculatedLines().stream()
                .anyMatch(line -> "balcao-01-back-panel"
                        .equals(line.getId())));

        ResolvedFurnitureConfiguration withoutMdf6 =
                new Balcao01FurnitureRuleSet(mdf18).resolve(
                        template,
                        preliminaryVersion,
                        referenceConfiguration());
        FurnitureCommercialComposition withoutMdf6Composition =
                calculator.calculate(withoutMdf6);

        assertTrue(withoutMdf6Composition.getCalculatedLines().stream()
                .noneMatch(line -> "balcao-01-back-panel"
                        .equals(line.getId())));
        assertTrue(withoutMdf6Composition.getPendingLines().stream()
                .anyMatch(line -> line.getPendingData()
                        == FurniturePendingData.MDF6_MATERIAL_REQUIRED));
    }

    @Test
    void separatesPricePendingItemsFromCalculatedAndEstimatedSubtotals() {
        Material pendingMdf18 = new Material(
                "mdf-18-pending",
                "MDF 18 mm pendente",
                "Branco",
                18,
                2750,
                1840,
                0);
        ResolvedFurnitureConfiguration resolved =
                new Balcao01FurnitureRuleSet(pendingMdf18, mdf6).resolve(
                        template,
                        preliminaryVersion,
                        referenceConfiguration());
        FurnitureCommercialCalculator calculator =
                new FurnitureCommercialCalculator(new PricingEngine());

        FurnitureCommercialComposition composition =
                calculator.calculate(resolved);

        assertTrue(composition.getCalculatedLines().stream()
                .anyMatch(line -> line.getCommercialStatus()
                        == FurnitureCommercialStatus.PRICE_PENDING));
        assertTrue(composition.getEstimatedLines().stream()
                .anyMatch(line -> line.getCommercialStatus()
                        == FurnitureCommercialStatus.PRICE_PENDING));
        assertTrue(composition.isIncomplete());
        assertTrue(composition.getCalculatedSubtotal() >= 0);
        assertEquals(0, composition.getEstimatedSubtotal());
        assertEquals(120,
                composition.getAreaBasedSheetPurchaseEstimate(),
                0.000001);
        assertFalse(resolved.isManufacturingReady());
    }

    @Test
    void calculatesSolidVolumesAndKeepsCommercialCostPending() {
        FurnitureCommercialComposition composition =
                new com.woodlogix.core.service
                        .FurnitureCommercialCalculator(new com.woodlogix.core.service
                        .PricingEngine())
                        .calculate(resolveReference());

        assertEquals(2, composition.getSolidComponents().size());

        FurnitureSolidComponent feet = composition.getSolidComponents().stream()
                .filter(component -> "balcao-01-feet".equals(component.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(new BigInteger("250000"),
                feet.getUnitVolumeMm3());
        assertEquals(new BigInteger("1000000"),
                feet.getTotalVolumeMm3());
        assertEquals(4, feet.getQuantity());
        assertEquals(FurnitureTechnicalStatus.CALCULATED,
                feet.getTechnicalStatus());
        assertEquals(FurnitureCommercialStatus.PRICE_PENDING,
                feet.getCommercialStatus());

        FurnitureSolidComponent blocks = composition.getSolidComponents().stream()
                .filter(component -> "balcao-01-reinforcement-blocks"
                        .equals(component.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(new BigInteger("147600"),
                blocks.getUnitVolumeMm3());
        assertEquals(new BigInteger("590400"),
                blocks.getTotalVolumeMm3());
        assertEquals(4, blocks.getQuantity());

        assertEquals(new BigInteger("1590400"),
                composition.getSolidVolumeTotalMm3());
        assertDecimal("1590.4",
                composition.getSolidVolumeTotalCm3());
        assertDecimal("0.0015904",
                composition.getSolidVolumeTotalM3());
    }

    @Test
    void solidComponentsKeepCompositionIncompleteEvenWhenSheetsArePriced() {
        FurnitureCommercialComposition composition =
                new com.woodlogix.core.service
                        .FurnitureCommercialCalculator(new com.woodlogix.core.service
                        .PricingEngine())
                        .calculate(resolveReference());

        assertFalse(composition.getCalculatedLines().isEmpty());
        assertTrue(composition.getCalculatedLines().stream()
                .allMatch(line -> line.getCommercialStatus()
                        == FurnitureCommercialStatus.PRICED));
        assertTrue(composition.getCalculatedLines().stream()
                .noneMatch(line -> line.getCommercialStatus()
                        == FurnitureCommercialStatus.PRICE_PENDING));
        assertEquals(2, composition.getSolidComponents().size());
        assertTrue(composition.getSolidComponents().stream()
                .allMatch(component -> component.getCommercialStatus()
                        == FurnitureCommercialStatus.PRICE_PENDING));
        assertTrue(composition.isIncomplete());
    }

    @Test
    void derivesSolidQuantitiesFromFootAssemblies() {
        FurnitureCommercialComposition composition =
                new com.woodlogix.core.service
                        .FurnitureCommercialCalculator(new com.woodlogix.core.service
                        .PricingEngine())
                        .calculate(resolveReference());

        FurnitureFootGeometry footGeometry =
                resolveReference().getFootGeometry();
        assertEquals(4, footGeometry.getAssemblies().size());

        for (FurnitureSolidComponent component
                : composition.getSolidComponents()) {
            assertEquals(footGeometry.getAssemblies().size(),
                    component.getQuantity());
        }

        assertEquals(4,
                composition.getSolidComponents().stream()
                        .filter(component -> "balcao-01-feet"
                                .equals(component.getId()))
                        .findFirst()
                        .orElseThrow()
                        .getQuantity());
        assertEquals(4,
                composition.getSolidComponents().stream()
                        .filter(component -> "balcao-01-reinforcement-blocks"
                                .equals(component.getId()))
                        .findFirst()
                        .orElseThrow()
                        .getQuantity());
    }

    @Test
    void omitsSolidComponentsForResolvedConfigurationWithoutFootGeometry() {
        ResolvedFurnitureConfiguration resolved =
                new ResolvedFurnitureConfiguration(
                        template,
                        preliminaryVersion,
                        referenceConfiguration(),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        false);

        FurnitureCommercialComposition composition =
                new com.woodlogix.core.service
                        .FurnitureCommercialCalculator(new com.woodlogix.core.service
                        .PricingEngine())
                        .calculate(resolved);

        assertTrue(composition.getSolidComponents().isEmpty());
        assertEquals(BigInteger.ZERO,
                composition.getSolidVolumeTotalMm3());
    }

    @Test
    void rejectsInvalidSolidComponentDimensionsAndQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> new FurnitureSolidComponent(
                        "invalid",
                        "Componente inválido",
                        BigInteger.ZERO,
                        BigInteger.ONE,
                        BigInteger.ONE,
                        1,
                        FurnitureTechnicalStatus.CALCULATED,
                        FurnitureCommercialStatus.PRICE_PENDING));
        assertThrows(IllegalArgumentException.class,
                () -> new FurnitureSolidComponent(
                        "invalid",
                        "Componente inválido",
                        BigInteger.ONE,
                        BigInteger.ONE,
                        BigInteger.ONE,
                        0,
                        FurnitureTechnicalStatus.CALCULATED,
                        FurnitureCommercialStatus.PRICE_PENDING));
        assertThrows(IllegalArgumentException.class,
                () -> new FurnitureSolidComponent(
                        "invalid",
                        "Componente inválido",
                        BigInteger.ONE,
                        BigInteger.ONE,
                        BigInteger.ONE,
                        1,
                        FurnitureTechnicalStatus.ESTIMATED,
                        FurnitureCommercialStatus.PRICE_PENDING));
    }

    @Test
    void rejectsNotApplicableCommercialStatusOnPricedLines() {
        Workpiece workpiece = workpiece(resolveReference(),
                "balcao-01-left-side");

        assertThrows(IllegalArgumentException.class,
                () -> FurnitureCommercialLine.calculated(
                        "calculated",
                        "Calculated",
                        workpiece,
                        FurnitureCommercialStatus.NOT_APPLICABLE));
        assertThrows(IllegalArgumentException.class,
                () -> FurnitureCommercialLine.estimated(
                        "estimated",
                        "Estimated",
                        workpiece,
                        FurnitureCommercialStatus.NOT_APPLICABLE));
    }

    @Test
    void calculatesOneSharedSheetForCalculatedAndEstimatedMdf18() {
        Workpiece calculated = new Workpiece(
                "calculated-panel",
                "Painel calculado",
                2000,
                1400,
                1,
                mdf18,
                null,
                false,
                false,
                false,
                false);
        ResolvedFurnitureConfiguration resolved =
                resolvedWithWorkpiecesAndDoors(List.of(calculated));
        FurnitureCommercialComposition composition =
                new FurnitureCommercialCalculator(new PricingEngine())
                        .calculate(resolved);

        assertEquals(200,
                composition.getAreaBasedSheetPurchaseEstimate(),
                0.000001);
        assertTrue(composition.getCalculatedSubtotal() > 0);
        assertTrue(composition.getEstimatedSubtotal() > 0);
        assertTrue(composition.isIncomplete());
    }

    @Test
    void calculatesTwoSharedSheetsWhenCalculatedAndEstimatedAreaRequiresTwo() {
        Workpiece calculated = new Workpiece(
                "calculated-large-panels",
                "Paineis calculados",
                2500,
                1800,
                2,
                mdf18,
                null,
                false,
                false,
                false,
                false);
        ResolvedFurnitureConfiguration resolved =
                resolvedWithWorkpiecesAndDoors(List.of(calculated));
        FurnitureCommercialComposition composition =
                new FurnitureCommercialCalculator(new PricingEngine())
                        .calculate(resolved);

        assertEquals(400,
                composition.getAreaBasedSheetPurchaseEstimate(),
                0.000001);
        assertTrue(composition.getCalculatedSubtotal() > 0);
        assertTrue(composition.getEstimatedSubtotal() > 0);
    }

    private ResolvedFurnitureConfiguration resolveReference() {
        return new Balcao01FurnitureRuleSet(mdf18, mdf6).resolve(
                template,
                preliminaryVersion,
                referenceConfiguration());
    }

    private ResolvedFurnitureConfiguration resolvedWithWorkpiecesAndDoors(
            List<Workpiece> workpieces) {
        FrontDoorGeometry frontDoors = new FrontDoorGeometry(
                new BigDecimal("1200"),
                new BigDecimal("800"),
                new BigDecimal("2"),
                new BigDecimal("2"),
                new BigDecimal("2"),
                new BigDecimal("2"),
                new BigDecimal("2"),
                mdf18);
        return new ResolvedFurnitureConfiguration(
                template,
                preliminaryVersion,
                referenceConfiguration(),
                workpieces,
                List.of(),
                List.of(
                        FurniturePendingData.HINGE_MODEL_AND_FIXINGS),
                List.of("Composição comercial de teste"),
                false,
                null,
                null,
                null,
                frontDoors);
    }

    private FrontDoorHingePreparation approvedHingePreparation() {
        return approvedHingePreparation(new BigDecimal("18"));
    }

    private FrontDoorHingePreparation approvedHingePreparation(
            BigDecimal doorThicknessMm) {
        return new FrontDoorHingePreparation(
                new BigDecimal("35"),
                new BigDecimal("13"),
                true,
                3,
                FrontDoorHingePreparation.HingeCountStatus.VALIDATED,
                FrontDoorHingePreparation.DoorWeightStatus.VALIDATED,
                FrontDoorHingePreparation.HingePositionStatus.VALIDATED,
                FrontDoorHingePreparation
                        .LowerHingeInterferenceStatus.VALIDATED,
                FrontDoorHingePreparation.HoleReleaseStatus.RELEASED,
                FrontDoorHingePreparation
                        .ManufacturingReleaseStatus.RELEASED,
                new BigDecimal("11"),
                new BigDecimal("5"),
                new BigDecimal("0"),
                new BigDecimal("8.5"),
                new BigDecimal("-3"),
                new BigDecimal("3"),
                new BigDecimal("16"),
                new BigDecimal("0.8"),
                FrontDoorHingePreparation
                        .MinimumReferenceGapScopeStatus
                        .DOCUMENTED_SCOPE_VALIDATED,
                doorThicknessMm,
                false);
    }

    private FrontDoorHingePreparation approvedHingePreparation(
            FrontDoorHingePreparation.HingeCountStatus countStatus,
            FrontDoorHingePreparation.DoorWeightStatus doorWeightStatus,
            FrontDoorHingePreparation.HingePositionStatus positionStatus,
            FrontDoorHingePreparation.LowerHingeInterferenceStatus
                    lowerHingeInterferenceStatus,
            FrontDoorHingePreparation.HoleReleaseStatus holeReleaseStatus,
            FrontDoorHingePreparation.ManufacturingReleaseStatus
                    manufacturingReleaseStatus,
            FrontDoorHingePreparation.MinimumReferenceGapScopeStatus
                    minimumReferenceGapScopeStatus) {
        return new FrontDoorHingePreparation(
                new BigDecimal("35"),
                new BigDecimal("13"),
                true,
                3,
                countStatus,
                doorWeightStatus,
                positionStatus,
                lowerHingeInterferenceStatus,
                holeReleaseStatus,
                manufacturingReleaseStatus,
                new BigDecimal("11"),
                new BigDecimal("5"),
                new BigDecimal("0"),
                new BigDecimal("8.5"),
                new BigDecimal("-3"),
                new BigDecimal("3"),
                new BigDecimal("16"),
                new BigDecimal("0.8"),
                minimumReferenceGapScopeStatus,
                new BigDecimal("18"),
                false);
    }

    private void assertAssembly(
            FurnitureFootGeometry geometry,
            FurnitureCorner corner,
            String footMinX,
            String footMaxX,
            String footMinY,
            String footMaxY,
            String blockMinX,
            String blockMaxX,
            String blockMinY,
            String blockMaxY) {
        FurnitureFootAssembly assembly = geometry.getAssemblies().stream()
                .filter(item -> item.getCorner() == corner)
                .findFirst()
                .orElseThrow();
        assertDecimal(footMinX, assembly.getFoot().getMinimumXmm());
        assertDecimal(footMaxX, assembly.getFoot().getMaximumXmm());
        assertDecimal(footMinY, assembly.getFoot().getMinimumYmm());
        assertDecimal(footMaxY, assembly.getFoot().getMaximumYmm());
        assertDecimal(blockMinX, assembly.getBlock().getMinimumXmm());
        assertDecimal(blockMaxX, assembly.getBlock().getMaximumXmm());
        assertDecimal(blockMinY, assembly.getBlock().getMinimumYmm());
        assertDecimal(blockMaxY, assembly.getBlock().getMaximumYmm());
        assertDecimal("118", assembly.getBlock().getMinimumZmm());
        assertDecimal("154", assembly.getBlock().getMaximumZmm());
    }

    private void assertDecimal(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    private Workpiece workpiece(
            ResolvedFurnitureConfiguration resolved,
            String id) {
        return resolved.getWorkpieces().stream()
                .filter(piece -> piece.getId().equals(id))
                .findFirst()
                .orElseThrow();
    }

    private FurnitureConfiguration referenceConfiguration() {
        return Balcao01Template.REFERENCE_CONFIGURATION;
    }

    private FurnitureTemplateVersion approvedVersion(String versionId) {
        return new FurnitureTemplateVersion(
                new FurnitureTemplateVersionId(versionId),
                template.getTemplateId(),
                "approved",
                preliminaryVersion.getRuleSetId(),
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

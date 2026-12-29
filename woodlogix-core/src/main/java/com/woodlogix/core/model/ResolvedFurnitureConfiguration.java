package com.woodlogix.core.model;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
public final class ResolvedFurnitureConfiguration {
    private final FurnitureTemplate template;
    private final FurnitureTemplateVersion templateVersion;
    private final FurnitureConfiguration configuration;
    private final List<Workpiece> workpieces;
    private final List<HardwareUsage> hardwareUsages;
    private final List<FurniturePendingData> pendingTechnicalData;
    private final List<String> assumptions;
    private final boolean manufacturingReady;
    private final FixedShelfPosition fixedShelfPosition;
    private final BackPanelGeometry backPanelGeometry;
    private final FurnitureFootGeometry footGeometry;
    private final FrontDoorGeometry frontDoorGeometry;

    public ResolvedFurnitureConfiguration(
            FurnitureTemplate template,
            FurnitureTemplateVersion templateVersion,
            FurnitureConfiguration configuration,
            List<Workpiece> workpieces,
            List<HardwareUsage> hardwareUsages,
            List<FurniturePendingData> pendingTechnicalData,
            List<String> assumptions,
            boolean manufacturingReady) {
        this(
                template,
                templateVersion,
                configuration,
                workpieces,
                hardwareUsages,
                pendingTechnicalData,
                assumptions,
                manufacturingReady,
                null,
                null,
                null,
                null);
    }

    public ResolvedFurnitureConfiguration(
            FurnitureTemplate template,
            FurnitureTemplateVersion templateVersion,
            FurnitureConfiguration configuration,
            List<Workpiece> workpieces,
            List<HardwareUsage> hardwareUsages,
            List<FurniturePendingData> pendingTechnicalData,
            List<String> assumptions,
            boolean manufacturingReady,
            FixedShelfPosition fixedShelfPosition,
            BackPanelGeometry backPanelGeometry) {
        this(
                template,
                templateVersion,
                configuration,
                workpieces,
                hardwareUsages,
                pendingTechnicalData,
                assumptions,
                manufacturingReady,
                fixedShelfPosition,
                backPanelGeometry,
                null,
                null);
    }

    public ResolvedFurnitureConfiguration(
            FurnitureTemplate template,
            FurnitureTemplateVersion templateVersion,
            FurnitureConfiguration configuration,
            List<Workpiece> workpieces,
            List<HardwareUsage> hardwareUsages,
            List<FurniturePendingData> pendingTechnicalData,
            List<String> assumptions,
            boolean manufacturingReady,
            FixedShelfPosition fixedShelfPosition,
            BackPanelGeometry backPanelGeometry,
            FurnitureFootGeometry footGeometry) {
        this(
                template,
                templateVersion,
                configuration,
                workpieces,
                hardwareUsages,
                pendingTechnicalData,
                assumptions,
                manufacturingReady,
                fixedShelfPosition,
                backPanelGeometry,
                footGeometry,
                null);
    }

    public ResolvedFurnitureConfiguration(
            FurnitureTemplate template,
            FurnitureTemplateVersion templateVersion,
            FurnitureConfiguration configuration,
            List<Workpiece> workpieces,
            List<HardwareUsage> hardwareUsages,
            List<FurniturePendingData> pendingTechnicalData,
            List<String> assumptions,
            boolean manufacturingReady,
            FixedShelfPosition fixedShelfPosition,
            BackPanelGeometry backPanelGeometry,
            FurnitureFootGeometry footGeometry,
            FrontDoorGeometry frontDoorGeometry) {
        this.template = Objects.requireNonNull(template, "template must not be null");
        this.templateVersion = Objects.requireNonNull(
                templateVersion, "templateVersion must not be null");
        if (!template.getTemplateId().equals(templateVersion.getTemplateId())) {
            throw new IllegalArgumentException(
                    "Template version must belong to the template");
        }
        this.configuration = Objects.requireNonNull(
                configuration, "configuration must not be null");
        Objects.requireNonNull(workpieces, "workpieces must not be null");
        this.workpieces = copyWorkpieces(workpieces);
        Objects.requireNonNull(hardwareUsages, "hardwareUsages must not be null");
        this.hardwareUsages = copyHardwareUsages(hardwareUsages);
        Objects.requireNonNull(
                pendingTechnicalData, "pendingTechnicalData must not be null");
        this.pendingTechnicalData = List.copyOf(pendingTechnicalData);
        Objects.requireNonNull(assumptions, "assumptions must not be null");
        this.assumptions = List.copyOf(assumptions);
        this.fixedShelfPosition = fixedShelfPosition;
        this.backPanelGeometry = backPanelGeometry;
        this.footGeometry = footGeometry;
        this.frontDoorGeometry = frontDoorGeometry;
        this.manufacturingReady =
                templateVersion.isManufacturingApproved()
                        && this.pendingTechnicalData.isEmpty()
                        && manufacturingReady
                        && hingePreparationAllowsManufacturing();
    }

    private boolean hingePreparationAllowsManufacturing() {
        if (pendingTechnicalData.contains(
                FurniturePendingData.FINAL_FRONT_DOOR_CUT_DIMENSIONS)
                || pendingTechnicalData.contains(
                        FurniturePendingData.FRONT_DOOR_OVERLAY_MOUNTING_VALIDATION)
                || pendingTechnicalData.contains(
                        FurniturePendingData.HINGE_MODEL_AND_FIXINGS)
                || pendingTechnicalData.contains(
                        FurniturePendingData.LOWER_DOOR_HARDWARE_VALIDATION)) {
            return false;
        }
        if (frontDoorGeometry == null) {
            return true;
        }
        if (frontDoorGeometry.isFinalCutDimensionsApproved()
                || frontDoorGeometry.getMountingValidationStatus()
                != FrontDoorMountingValidationStatus
                        .PENDING_MANUFACTURER_VALIDATION) {
            return false;
        }
        FrontDoorHingePreparation hinges =
                frontDoorGeometry.getHingePreparation();
        if (hinges == null
                || hinges.isDrillingPositionsModeled()
                || hinges.isManufacturingReady()
                || hinges.getCountStatus()
                != FrontDoorHingePreparation.HingeCountStatus
                        .PENDING_REAL_DOOR_WEIGHT
                || hinges.getDoorWeightStatus()
                != FrontDoorHingePreparation.DoorWeightStatus
                        .PENDING_REAL_DOOR_WEIGHT
                || hinges.getPositionStatus()
                != FrontDoorHingePreparation.HingePositionStatus
                        .PENDING_VERTICAL_DISTRIBUTION
                || hinges.getLowerHingeInterferenceStatus()
                != FrontDoorHingePreparation.LowerHingeInterferenceStatus
                        .PENDING_BASE_AND_BLOCK_VALIDATION
                || hinges.getHoleReleaseStatus()
                != FrontDoorHingePreparation.HoleReleaseStatus
                        .PENDING_TECHNICAL_DATA
                || hinges.getManufacturingReleaseStatus()
                != FrontDoorHingePreparation.ManufacturingReleaseStatus
                        .BLOCKED_BY_PENDING_DATA
                || hinges.getMinimumReferenceGapScopeStatus()
                != FrontDoorHingePreparation
                        .MinimumReferenceGapScopeStatus
                        .PENDING_DOCUMENTED_SCOPE) {
            return false;
        }
        for (FrontDoor door : frontDoorGeometry.getDoors()) {
            if (door.getNominalThicknessMm()
                    .compareTo(hinges.getDoorThicknessMm()) != 0) {
                return false;
            }
        }
        return false;
    }

    private static List<Workpiece> copyWorkpieces(List<Workpiece> source) {
        List<Workpiece> copied = new ArrayList<>(source.size());
        for (Workpiece workpiece : source) {
            Objects.requireNonNull(workpiece, "workpieces must not contain null");
            copied.add(new Workpiece(
                    workpiece.getId(),
                    workpiece.getName(),
                    workpiece.getLengthMm(),
                    workpiece.getWidthMm(),
                    workpiece.getQuantity(),
                    copyMaterial(workpiece.getMaterial()),
                    copyEdgeBanding(workpiece.getEdgeBanding()),
                    workpiece.isEdgeTop(),
                    workpiece.isEdgeBottom(),
                    workpiece.isEdgeLeft(),
                    workpiece.isEdgeRight()));
        }
        return List.copyOf(copied);
    }

    private static Material copyMaterial(Material material) {
        Objects.requireNonNull(material, "workpiece material must not be null");
        return new Material(
                material.getId(),
                material.getName(),
                material.getColor(),
                material.getThicknessMm(),
                material.getLengthMm(),
                material.getWidthMm(),
                material.getPricePerSheet());
    }

    private static EdgeBanding copyEdgeBanding(EdgeBanding edgeBanding) {
        if (edgeBanding == null) {
            return null;
        }
        return new EdgeBanding(
                edgeBanding.getId(),
                edgeBanding.getName(),
                edgeBanding.getWidthMm(),
                edgeBanding.getPricePerLinearMeter());
    }

    private static List<HardwareUsage> copyHardwareUsages(
            List<HardwareUsage> source) {
        List<HardwareUsage> copied = new ArrayList<>(source.size());
        for (HardwareUsage usage : source) {
            Objects.requireNonNull(usage, "hardwareUsages must not contain null");
            Hardware hardware = usage.getHardware();
            Objects.requireNonNull(hardware, "hardware usage must have hardware");
            copied.add(new HardwareUsage(
                    new Hardware(
                            hardware.getId(),
                            hardware.getName(),
                            hardware.getUnit(),
                            hardware.getUnitPrice()),
                    usage.getQuantity()));
        }
        return List.copyOf(copied);
    }
}

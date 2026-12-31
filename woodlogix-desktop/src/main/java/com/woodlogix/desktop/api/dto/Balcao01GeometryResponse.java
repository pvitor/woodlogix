package com.woodlogix.desktop.api.dto;

import java.math.BigDecimal;
import java.util.List;

public record Balcao01GeometryResponse(
        FixedShelfPositionResponse fixedShelfPosition,
        BackPanelGeometryResponse backPanelGeometry,
        FootGeometryResponse footGeometry,
        FrontDoorGeometryResponse frontDoorGeometry) {

    public record FixedShelfPositionResponse(
            String reference,
            BigDecimal lowerFaceMm,
            BigDecimal upperFaceMm,
            BigDecimal centerMm) {
    }

    public record BackPanelGeometryResponse(
            BigDecimal nominalWidthMm,
            BigDecimal nominalHeightMm,
            BigDecimal nominalThicknessMm,
            BackPanelChannelGeometryResponse channelGeometry,
            boolean finalCutDimensionsApproved,
            boolean fixedShelfDepthRelationshipPending) {
    }

    public record BackPanelChannelGeometryResponse(
            BigDecimal nominalWidthMm,
            BigDecimal nominalDepthMm,
            BigDecimal rearEdgeOffsetMm,
            String offsetReference,
            int grooveCount,
            List<String> grooveComponents) {
    }

    public record FootGeometryResponse(
            FootSpecificationResponse footSpecification,
            BlockSpecificationResponse blockSpecification,
            List<FootAssemblyResponse> assemblies,
            BigDecimal externalWidthMm,
            BigDecimal externalDepthMm,
            BigDecimal sideThicknessMm,
            BigDecimal baseThicknessMm,
            BigDecimal baseUpperFaceMm,
            BigDecimal rearGrooveClearanceMm) {
    }

    public record FootSpecificationResponse(
            BigDecimal widthMm,
            BigDecimal depthMm,
            BigDecimal heightMm,
            BigDecimal externalSetbackMm) {
    }

    public record BlockSpecificationResponse(
            BigDecimal widthMm,
            BigDecimal depthMm,
            BigDecimal heightMm) {
    }

    public record FootAssemblyResponse(
            String corner,
            FootPlacementResponse foot,
            BlockPlacementResponse block) {
    }

    public record FootPlacementResponse(
            String corner,
            FootSpecificationResponse specification,
            BigDecimal minimumXmm,
            BigDecimal maximumXmm,
            BigDecimal minimumYmm,
            BigDecimal maximumYmm,
            BigDecimal minimumZmm,
            BigDecimal maximumZmm) {
    }

    public record BlockPlacementResponse(
            String corner,
            BlockSpecificationResponse specification,
            BigDecimal minimumXmm,
            BigDecimal maximumXmm,
            BigDecimal minimumYmm,
            BigDecimal maximumYmm,
            BigDecimal minimumZmm,
            BigDecimal maximumZmm) {
    }

    public record FrontDoorGeometryResponse(
            List<FrontDoorResponse> doors,
            BigDecimal nominalWidthMm,
            BigDecimal nominalHeightMm,
            BigDecimal nominalThicknessMm,
            BigDecimal leftOuterGapMm,
            BigDecimal rightOuterGapMm,
            BigDecimal interDoorGapMm,
            BigDecimal topGapMm,
            BigDecimal bottomGapMm,
            boolean finalCutDimensionsApproved,
            String mountingType,
            String mountingValidationStatus,
            HingePreparationResponse hingePreparation) {
    }

    public record FrontDoorResponse(
            String id,
            String side,
            String name,
            BigDecimal nominalWidthMm,
            BigDecimal nominalHeightMm,
            BigDecimal nominalThicknessMm,
            int quantity,
            MaterialResponse material) {
    }

    public record HingePreparationResponse(
            String hingeCode,
            String mountingPlateCode,
            int openingAngleDegrees,
            BigDecimal cupDiameterMm,
            BigDecimal cupDepthMm,
            boolean damped,
            int hypothesisCountPerDoor,
            String countStatus,
            String doorWeightStatus,
            String positionStatus,
            String lowerHingeInterferenceStatus,
            String holeReleaseStatus,
            String manufacturingReleaseStatus,
            BigDecimal fdMm,
            BigDecimal bMm,
            BigDecimal nominalHeightHMm,
            BigDecimal physicalPlateHeightMm,
            BigDecimal verticalAdjustmentMinimumMm,
            BigDecimal verticalAdjustmentMaximumMm,
            BigDecimal lateralAdjustmentMinimumMm,
            BigDecimal lateralAdjustmentMaximumMm,
            BigDecimal depthAdjustmentMinimumMm,
            BigDecimal depthAdjustmentMaximumMm,
            BigDecimal nominalOverlayMm,
            BigDecimal minimumReferenceGapMm,
            String minimumReferenceGapScopeStatus,
            BigDecimal doorThicknessMm,
            boolean drillingPositionsModeled,
            boolean manufacturingReady) {
    }
}

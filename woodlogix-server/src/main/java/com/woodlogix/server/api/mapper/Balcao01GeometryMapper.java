package com.woodlogix.server.api.mapper;

import com.woodlogix.core.model.BackPanelChannelGeometry;
import com.woodlogix.core.model.BackPanelGeometry;
import com.woodlogix.core.model.FixedShelfPosition;
import com.woodlogix.core.model.FrontDoor;
import com.woodlogix.core.model.FrontDoorGeometry;
import com.woodlogix.core.model.FrontDoorHingePreparation;
import com.woodlogix.core.model.FurnitureBlockPlacement;
import com.woodlogix.core.model.FurnitureBlockSpecification;
import com.woodlogix.core.model.FurnitureFootAssembly;
import com.woodlogix.core.model.FurnitureFootGeometry;
import com.woodlogix.core.model.FurnitureFootPlacement;
import com.woodlogix.core.model.FurnitureFootSpecification;
import com.woodlogix.core.model.Material;
import com.woodlogix.core.model.ResolvedFurnitureConfiguration;
import com.woodlogix.server.api.dto.Balcao01GeometryResponse;
import com.woodlogix.server.api.dto.MaterialResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;

@Component
public class Balcao01GeometryMapper {
    public Balcao01GeometryResponse toResponse(
            ResolvedFurnitureConfiguration resolved) {
        Objects.requireNonNull(resolved, "resolved must not be null");
        return new Balcao01GeometryResponse(
                toFixedShelfPosition(resolved.getFixedShelfPosition()),
                toBackPanelGeometry(resolved.getBackPanelGeometry()),
                toFootGeometry(resolved.getFootGeometry()),
                toFrontDoorGeometry(resolved.getFrontDoorGeometry()));
    }

    private Balcao01GeometryResponse.FixedShelfPositionResponse toFixedShelfPosition(
            FixedShelfPosition position) {
        if (position == null) {
            return null;
        }
        return new Balcao01GeometryResponse.FixedShelfPositionResponse(
                position.getReference().name(),
                position.getLowerFaceMm(),
                position.getUpperFaceMm(),
                position.getCenterMm());
    }

    private Balcao01GeometryResponse.BackPanelGeometryResponse toBackPanelGeometry(
            BackPanelGeometry geometry) {
        if (geometry == null) {
            return null;
        }
        return new Balcao01GeometryResponse.BackPanelGeometryResponse(
                geometry.getNominalWidthMm(),
                geometry.getNominalHeightMm(),
                geometry.getNominalThicknessMm(),
                toChannelGeometry(geometry.getChannelGeometry()),
                geometry.isFinalCutDimensionsApproved(),
                geometry.isFixedShelfDepthRelationshipPending());
    }

    private Balcao01GeometryResponse.BackPanelChannelGeometryResponse toChannelGeometry(
            BackPanelChannelGeometry geometry) {
        return new Balcao01GeometryResponse.BackPanelChannelGeometryResponse(
                geometry.getNominalWidthMm(),
                geometry.getNominalDepthMm(),
                geometry.getRearEdgeOffsetMm(),
                geometry.getOffsetReference().name(),
                geometry.getGrooveCount(),
                geometry.getGrooveComponents().stream()
                        .map(Enum::name)
                        .toList());
    }

    private Balcao01GeometryResponse.FootGeometryResponse toFootGeometry(
            FurnitureFootGeometry geometry) {
        if (geometry == null) {
            return null;
        }
        return new Balcao01GeometryResponse.FootGeometryResponse(
                toFootSpecification(geometry.getFootSpecification()),
                toBlockSpecification(geometry.getBlockSpecification()),
                geometry.getAssemblies().stream()
                        .map(this::toFootAssembly)
                        .toList(),
                geometry.getExternalWidthMm(),
                geometry.getExternalDepthMm(),
                geometry.getSideThicknessMm(),
                geometry.getBaseThicknessMm(),
                geometry.getBaseUpperFaceMm(),
                geometry.getRearGrooveClearanceMm());
    }

    private Balcao01GeometryResponse.FootSpecificationResponse toFootSpecification(
            FurnitureFootSpecification specification) {
        return new Balcao01GeometryResponse.FootSpecificationResponse(
                specification.getWidthMm(),
                specification.getDepthMm(),
                specification.getHeightMm(),
                specification.getExternalSetbackMm());
    }

    private Balcao01GeometryResponse.BlockSpecificationResponse toBlockSpecification(
            FurnitureBlockSpecification specification) {
        return new Balcao01GeometryResponse.BlockSpecificationResponse(
                specification.getWidthMm(),
                specification.getDepthMm(),
                specification.getHeightMm());
    }

    private Balcao01GeometryResponse.FootAssemblyResponse toFootAssembly(
            FurnitureFootAssembly assembly) {
        return new Balcao01GeometryResponse.FootAssemblyResponse(
                assembly.getCorner().name(),
                toFootPlacement(assembly.getFoot()),
                toBlockPlacement(assembly.getBlock()));
    }

    private Balcao01GeometryResponse.FootPlacementResponse toFootPlacement(
            FurnitureFootPlacement placement) {
        return new Balcao01GeometryResponse.FootPlacementResponse(
                placement.getCorner().name(),
                toFootSpecification(placement.getSpecification()),
                placement.getMinimumXmm(),
                placement.getMaximumXmm(),
                placement.getMinimumYmm(),
                placement.getMaximumYmm(),
                placement.getMinimumZmm(),
                placement.getMaximumZmm());
    }

    private Balcao01GeometryResponse.BlockPlacementResponse toBlockPlacement(
            FurnitureBlockPlacement placement) {
        return new Balcao01GeometryResponse.BlockPlacementResponse(
                placement.getCorner().name(),
                toBlockSpecification(placement.getSpecification()),
                placement.getMinimumXmm(),
                placement.getMaximumXmm(),
                placement.getMinimumYmm(),
                placement.getMaximumYmm(),
                placement.getMinimumZmm(),
                placement.getMaximumZmm());
    }

    private Balcao01GeometryResponse.FrontDoorGeometryResponse toFrontDoorGeometry(
            FrontDoorGeometry geometry) {
        if (geometry == null) {
            return null;
        }
        return new Balcao01GeometryResponse.FrontDoorGeometryResponse(
                geometry.getDoors().stream()
                        .map(this::toFrontDoor)
                        .toList(),
                geometry.getNominalWidthMm(),
                geometry.getNominalHeightMm(),
                geometry.getNominalThicknessMm(),
                geometry.getLeftOuterGapMm(),
                geometry.getRightOuterGapMm(),
                geometry.getInterDoorGapMm(),
                geometry.getTopGapMm(),
                geometry.getBottomGapMm(),
                geometry.isFinalCutDimensionsApproved(),
                geometry.getMountingType().name(),
                geometry.getMountingValidationStatus().name(),
                toHingePreparation(geometry.getHingePreparation()));
    }

    private Balcao01GeometryResponse.FrontDoorResponse toFrontDoor(FrontDoor door) {
        return new Balcao01GeometryResponse.FrontDoorResponse(
                door.getId(),
                door.getSide().name(),
                door.getName(),
                door.getNominalWidthMm(),
                door.getNominalHeightMm(),
                door.getNominalThicknessMm(),
                door.getQuantity(),
                toMaterial(door.getMaterial()));
    }

    MaterialResponse toMaterial(Material material) {
        BigDecimal pricePerSheet = material.isPricePending()
                ? null
                : BigDecimal.valueOf(material.getPricePerSheet());
        return new MaterialResponse(
                material.getId(),
                material.getName(),
                material.getColor(),
                BigDecimal.valueOf(material.getThicknessMm()),
                BigDecimal.valueOf(material.getLengthMm()),
                BigDecimal.valueOf(material.getWidthMm()),
                pricePerSheet);
    }

    private Balcao01GeometryResponse.HingePreparationResponse toHingePreparation(
            FrontDoorHingePreparation hinges) {
        if (hinges == null) {
            return null;
        }
        return new Balcao01GeometryResponse.HingePreparationResponse(
                hinges.getHingeCode().name(),
                hinges.getMountingPlateCode().name(),
                hinges.getOpeningAngleDegrees(),
                hinges.getCupDiameterMm(),
                hinges.getCupDepthMm(),
                hinges.isDamped(),
                hinges.getHypothesisCountPerDoor(),
                hinges.getCountStatus().name(),
                hinges.getDoorWeightStatus().name(),
                hinges.getPositionStatus().name(),
                hinges.getLowerHingeInterferenceStatus().name(),
                hinges.getHoleReleaseStatus().name(),
                hinges.getManufacturingReleaseStatus().name(),
                hinges.getFdMm(),
                hinges.getBMm(),
                hinges.getNominalHeightHMm(),
                hinges.getPhysicalPlateHeightMm(),
                hinges.getVerticalAdjustmentMinimumMm(),
                hinges.getVerticalAdjustmentMaximumMm(),
                hinges.getLateralAdjustmentMinimumMm(),
                hinges.getLateralAdjustmentMaximumMm(),
                hinges.getDepthAdjustmentMinimumMm(),
                hinges.getDepthAdjustmentMaximumMm(),
                hinges.getNominalOverlayMm(),
                hinges.getMinimumReferenceGapMm(),
                hinges.getMinimumReferenceGapScopeStatus().name(),
                hinges.getDoorThicknessMm(),
                hinges.isDrillingPositionsModeled(),
                hinges.isManufacturingReady());
    }
}

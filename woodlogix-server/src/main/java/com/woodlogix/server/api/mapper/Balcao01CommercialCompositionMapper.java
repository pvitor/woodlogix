package com.woodlogix.server.api.mapper;

import com.woodlogix.application.furniture.Balcao01FurnitureCompositionResult;
import com.woodlogix.core.model.FurnitureCommercialComposition;
import com.woodlogix.core.model.FurnitureCommercialLine;
import com.woodlogix.core.model.FurnitureConfiguration;
import com.woodlogix.core.model.FurnitureSolidComponent;
import com.woodlogix.core.model.FurnitureTemplate;
import com.woodlogix.core.model.FurnitureTemplateVersion;
import com.woodlogix.core.model.HardwareUsage;
import com.woodlogix.core.model.ResolvedFurnitureConfiguration;
import com.woodlogix.core.model.Workpiece;
import com.woodlogix.server.api.dto.Balcao01CommercialCompositionResponse;
import org.springframework.stereotype.Component;

@Component
public class Balcao01CommercialCompositionMapper {
    private final Balcao01GeometryMapper geometryMapper;

    public Balcao01CommercialCompositionMapper(Balcao01GeometryMapper geometryMapper) {
        this.geometryMapper = geometryMapper;
    }

    public Balcao01CommercialCompositionResponse toResponse(
            Balcao01FurnitureCompositionResult result) {
        ResolvedFurnitureConfiguration resolved = result.resolved();
        FurnitureTemplate template = resolved.getTemplate();
        FurnitureTemplateVersion version = resolved.getTemplateVersion();
        FurnitureConfiguration configuration = resolved.getConfiguration();
        FurnitureCommercialComposition composition = result.composition();

        return new Balcao01CommercialCompositionResponse(
                new Balcao01CommercialCompositionResponse.Resolved(
                        new Balcao01CommercialCompositionResponse.Template(
                                template.getTemplateId().getValue(),
                                template.getCode(), template.getName()),
                        new Balcao01CommercialCompositionResponse.TemplateVersion(
                                version.getVersionId().getValue(),
                                version.getTemplateId().getValue(),
                                version.getVersionCode(), version.getRuleSetId(),
                                version.isManufacturingApproved()),
                        new Balcao01CommercialCompositionResponse.Configuration(
                                configuration.getExternalWidthMm(),
                                configuration.getExternalDepthMm(),
                                configuration.getExternalHeightMm(),
                                configuration.getBodyHeightMm(),
                                configuration.getFootHeightMm(),
                                configuration.getDoorCount(),
                                configuration.getFixedShelfCount(),
                                configuration.getBackThicknessMm()),
                        geometryMapper.toResponse(resolved),
                        resolved.isManufacturingReady(),
                        resolved.getPendingTechnicalData().stream()
                                .map(Enum::name).toList(),
                        resolved.getAssumptions()),
                new Balcao01CommercialCompositionResponse.Composition(
                        composition.getCalculatedLines().stream()
                                .map(this::line).toList(),
                        composition.getEstimatedLines().stream()
                                .map(this::line).toList(),
                        composition.getPendingLines().stream()
                                .map(this::line).toList(),
                        composition.getHardwareUsages().stream()
                                .map(this::hardwareUsage).toList(),
                        composition.getSolidComponents().stream()
                                .map(this::solidComponent).toList(),
                        composition.getSolidVolumeTotalMm3().toString(),
                        composition.getSolidVolumeTotalCm3(),
                        composition.getSolidVolumeTotalM3(),
                        composition.getCalculatedSubtotal(),
                        composition.getEstimatedSubtotal(),
                        composition.getAreaBasedSheetPurchaseEstimate(),
                        composition.getNominalWasteFactorPercentage(),
                        composition.getAssumptions(),
                        composition.isIncomplete()));
    }

    private Balcao01CommercialCompositionResponse.Line line(
            FurnitureCommercialLine line) {
        return new Balcao01CommercialCompositionResponse.Line(
                line.getId(), line.getDescription(),
                line.getTechnicalStatus().name(),
                line.getCommercialStatus().name(),
                line.getWorkpiece() == null ? null : workpiece(line.getWorkpiece()),
                line.getPendingData() == null ? null : line.getPendingData().name());
    }

    private Balcao01CommercialCompositionResponse.Workpiece workpiece(Workpiece piece) {
        var material = piece.getMaterial();
        var edge = piece.getEdgeBanding();
        return new Balcao01CommercialCompositionResponse.Workpiece(
                piece.getId(), piece.getName(), piece.getLengthMm(),
                piece.getWidthMm(), piece.getQuantity(),
                geometryMapper.toMaterial(material),
                edge == null ? null : new Balcao01CommercialCompositionResponse.EdgeBanding(
                        edge.getId(), edge.getName(), edge.getWidthMm(),
                        edge.getPricePerLinearMeter()),
                piece.isEdgeTop(), piece.isEdgeBottom(),
                piece.isEdgeLeft(), piece.isEdgeRight());
    }

    private Balcao01CommercialCompositionResponse.HardwareUsage hardwareUsage(
            HardwareUsage usage) {
        var hardware = usage.getHardware();
        return new Balcao01CommercialCompositionResponse.HardwareUsage(
                new Balcao01CommercialCompositionResponse.Hardware(
                        hardware.getId(), hardware.getName(),
                        hardware.getUnit(), hardware.getUnitPrice()),
                usage.getQuantity());
    }

    private Balcao01CommercialCompositionResponse.SolidComponent solidComponent(
            FurnitureSolidComponent component) {
        return new Balcao01CommercialCompositionResponse.SolidComponent(
                component.getId(), component.getDescription(),
                component.getLengthMm().toString(), component.getWidthMm().toString(),
                component.getHeightMm().toString(),
                component.getQuantity(), component.getTechnicalStatus().name(),
                component.getCommercialStatus().name(),
                component.getUnitVolumeMm3().toString(),
                component.getTotalVolumeMm3().toString(),
                component.getTotalVolumeCm3(), component.getTotalVolumeM3());
    }
}

package com.woodlogix.desktop.api.dto;

import java.math.BigDecimal;
import java.util.List;

public record Balcao01CommercialCompositionResponse(
        Resolved resolved,
        Composition composition) {

    public record Resolved(
            Template template,
            TemplateVersion templateVersion,
            Configuration configuration,
            Balcao01GeometryResponse geometry,
            boolean manufacturingReady,
            List<String> pendingTechnicalData,
            List<String> assumptions) {
    }

    public record Template(String templateId, String code, String name) {
    }

    public record TemplateVersion(
            String versionId,
            String templateId,
            String versionCode,
            String ruleSetId,
            boolean manufacturingApproved) {
    }

    public record Configuration(
            BigDecimal externalWidthMm,
            BigDecimal externalDepthMm,
            BigDecimal externalHeightMm,
            BigDecimal bodyHeightMm,
            BigDecimal footHeightMm,
            int doorCount,
            int fixedShelfCount,
            BigDecimal backThicknessMm) {
    }

    public record Composition(
            List<Line> calculatedLines,
            List<Line> estimatedLines,
            List<Line> pendingLines,
            List<HardwareUsage> hardwareUsages,
            List<SolidComponent> solidComponents,
            String solidVolumeTotalMm3,
            BigDecimal solidVolumeTotalCm3,
            BigDecimal solidVolumeTotalM3,
            double calculatedSubtotal,
            double estimatedSubtotal,
            double areaBasedSheetPurchaseEstimate,
            double nominalWasteFactorPercentage,
            List<String> assumptions,
            boolean incomplete) {
    }

    public record Line(
            String id,
            String description,
            String technicalStatus,
            String commercialStatus,
            Workpiece workpiece,
            String pendingData) {
    }

    public record Workpiece(
            String id,
            String name,
            double lengthMm,
            double widthMm,
            int quantity,
            MaterialResponse material,
            EdgeBanding edgeBanding,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight) {
    }

    public record EdgeBanding(
            String id,
            String name,
            double widthMm,
            double pricePerLinearMeter) {
    }

    public record HardwareUsage(Hardware hardware, int quantity) {
    }

    public record Hardware(String id, String name, String unit, double unitPrice) {
    }

    public record SolidComponent(
            String id,
            String description,
            String lengthMm,
            String widthMm,
            String heightMm,
            int quantity,
            String technicalStatus,
            String commercialStatus,
            String unitVolumeMm3,
            String totalVolumeMm3,
            BigDecimal totalVolumeCm3,
            BigDecimal totalVolumeM3) {
    }
}

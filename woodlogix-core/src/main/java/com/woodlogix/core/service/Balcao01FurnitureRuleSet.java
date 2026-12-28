package com.woodlogix.core.service;

import com.woodlogix.core.model.FurnitureConfiguration;
import com.woodlogix.core.model.FurniturePendingData;
import com.woodlogix.core.model.FurnitureTemplate;
import com.woodlogix.core.model.FurnitureTemplateVersion;
import com.woodlogix.core.model.Material;
import com.woodlogix.core.model.ResolvedFurnitureConfiguration;
import com.woodlogix.core.model.Workpiece;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public final class Balcao01FurnitureRuleSet implements FurnitureRuleSet {
    public static final String RULE_SET_ID = "BALCAO-01-PREVIEW-1";

    private final Material mdf18Material;

    public Balcao01FurnitureRuleSet(Material mdf18Material) {
        this.mdf18Material = Objects.requireNonNull(
                mdf18Material, "mdf18Material must not be null");
        if (Double.compare(mdf18Material.getThicknessMm(), 18.0) != 0) {
            throw new IllegalArgumentException(
                    "mdf18Material must have 18 mm thickness");
        }
        if (!"Branco".equalsIgnoreCase(mdf18Material.getColor())
                && !"White".equalsIgnoreCase(mdf18Material.getColor())) {
            throw new IllegalArgumentException(
                    "mdf18Material must use the white finish");
        }
    }

    @Override
    public ResolvedFurnitureConfiguration resolve(
            FurnitureTemplate template,
            FurnitureTemplateVersion templateVersion,
            FurnitureConfiguration configuration) {
        Objects.requireNonNull(template, "template must not be null");
        Objects.requireNonNull(templateVersion, "templateVersion must not be null");
        Objects.requireNonNull(configuration, "configuration must not be null");
        if (!"BALCAO-01".equals(template.getCode())) {
            throw new IllegalArgumentException(
                    "This rule set applies only to BALCAO-01");
        }
        if (!template.getTemplateId().equals(templateVersion.getTemplateId())) {
            throw new IllegalArgumentException(
                    "Template version must belong to the template");
        }
        if (!RULE_SET_ID.equals(templateVersion.getRuleSetId())) {
            throw new IllegalArgumentException(
                    "Template version uses an incompatible rule set");
        }
        validateReferenceDimensions(configuration);

        double bodyHeight = configuration.getBodyHeightMm().doubleValue();
        double externalDepth = configuration.getExternalDepthMm().doubleValue();
        double panelWidthBetweenSides =
                calculateWidthBetweenSides(configuration);
        BigDecimal sideThickness = BigDecimal.valueOf(
                mdf18Material.getThicknessMm());
        BigDecimal internalHeight =
                configuration.getBodyHeightMm()
                        .subtract(sideThickness.multiply(BigDecimal.valueOf(2)));
        BigDecimal shelfThickness = sideThickness;
        BigDecimal freeSpaceAboveAndBelow =
                internalHeight.subtract(shelfThickness).divide(
                        BigDecimal.valueOf(2));
        BigDecimal shelfCenterHeight =
                freeSpaceAboveAndBelow
                        .add(shelfThickness.divide(BigDecimal.valueOf(2)));

        Workpiece leftSide = new Workpiece(
                "balcao-01-left-side",
                "Lateral esquerda",
                bodyHeight,
                externalDepth,
                1,
                mdf18Material,
                null,
                false,
                false,
                false,
                false);
        Workpiece rightSide = new Workpiece(
                "balcao-01-right-side",
                "Lateral direita",
                bodyHeight,
                externalDepth,
                1,
                mdf18Material,
                null,
                false,
                false,
                false,
                false);
        Workpiece top = new Workpiece(
                "balcao-01-top",
                "Tampo",
                panelWidthBetweenSides,
                externalDepth,
                1,
                mdf18Material,
                null,
                false,
                false,
                false,
                false);
        Workpiece base = new Workpiece(
                "balcao-01-base",
                "Base",
                panelWidthBetweenSides,
                externalDepth,
                1,
                mdf18Material,
                null,
                false,
                false,
                false,
                false);
        Workpiece fixedShelf = new Workpiece(
                "balcao-01-fixed-shelf",
                "Prateleira fixa",
                panelWidthBetweenSides,
                externalDepth,
                1,
                mdf18Material,
                null,
                false,
                false,
                false,
                false);

        return new ResolvedFurnitureConfiguration(
                template,
                templateVersion,
                configuration,
                List.of(leftSide, rightSide, top, base, fixedShelf),
                List.of(),
                List.of(
                        FurniturePendingData.PANEL_JOINERY_AND_REINFORCEMENTS,
                        FurniturePendingData.DOOR_DIMENSIONS_AND_OPENING,
                        FurniturePendingData.HINGE_MODEL_AND_FIXINGS,
                        FurniturePendingData.FIXED_SHELF_SUPPORT_AND_LOAD,
                        FurniturePendingData.BACK_PANEL_AND_CHANNEL_GEOMETRY,
                        FurniturePendingData.FOOT_SIZE_AND_FIXATION,
                        FurniturePendingData.PULL_HANDLES,
                        FurniturePendingData.FASTENERS_AND_HARDWARE,
                        FurniturePendingData.EDGE_BANDING_SELECTION),
                List.of(
                        "Geometria principal preliminar: laterais 800 x 550 mm e tampo/base 1164 x 550 mm.",
                        "Prateleira fixa centralizada provisoriamente em " + shelfCenterHeight + " mm da base interna.",
                        "Espaço livre interno provisório acima e abaixo da prateleira: " + freeSpaceAboveAndBelow + " mm.",
                        "Profundidade da prateleira mantida provisoriamente em " + externalDepth + " mm; fundo, ranhura e folga traseira ainda não definidos.",
                        "A composição externa 900 mm é mantida como 800 mm de corpo mais 100 mm de pés.",
                        "Peças, furações e ferragens não estão liberadas para fabricação."),
                false);
    }

    private double calculateWidthBetweenSides(
            FurnitureConfiguration configuration) {
        BigDecimal sideThickness = BigDecimal.valueOf(
                mdf18Material.getThicknessMm());
        BigDecimal panelWidth = configuration.getExternalWidthMm()
                .subtract(sideThickness.multiply(BigDecimal.valueOf(2)));
        if (panelWidth.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Width between sides must be positive");
        }
        return panelWidth.doubleValue();
    }

    private static void validateReferenceDimensions(
            FurnitureConfiguration configuration) {
        requireEquals(configuration.getExternalWidthMm(), "1200",
                "externalWidthMm");
        requireEquals(configuration.getExternalDepthMm(), "550",
                "externalDepthMm");
        requireEquals(configuration.getExternalHeightMm(), "900",
                "externalHeightMm");
        requireEquals(configuration.getBodyHeightMm(), "800", "bodyHeightMm");
        requireEquals(configuration.getFootHeightMm(), "100", "footHeightMm");
        if (configuration.getDoorCount() != 2) {
            throw new IllegalArgumentException(
                    "BALCAO-01 reference configuration requires two doors");
        }
        if (configuration.getFixedShelfCount() != 1) {
            throw new IllegalArgumentException(
                    "BALCAO-01 reference configuration requires one fixed shelf");
        }
        requireEquals(configuration.getBackThicknessMm(), "6",
                "backThicknessMm");
    }

    private static void requireEquals(
            BigDecimal actual,
            String expected,
            String field) {
        if (actual.compareTo(new BigDecimal(expected)) != 0) {
            throw new IllegalArgumentException(
                    field + " must equal " + expected + " mm for BALCAO-01");
        }
    }
}

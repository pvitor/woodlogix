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
        Workpiece preliminarySidePanels = new Workpiece(
                "balcao-01-preliminary-side-panels",
                "Laterais - geometria preliminar",
                bodyHeight,
                externalDepth,
                2,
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
                List.of(preliminarySidePanels),
                List.of(),
                List.of(
                        FurniturePendingData.PANEL_JOINERY_AND_REINFORCEMENTS,
                        FurniturePendingData.DOOR_DIMENSIONS_AND_OPENING,
                        FurniturePendingData.HINGE_MODEL_AND_FIXINGS,
                        FurniturePendingData.FIXED_SHELF_SUPPORT_AND_LOAD,
                        FurniturePendingData.BACK_PANEL_AND_CHANNEL_GEOMETRY,
                        FurniturePendingData.FOOT_SIZE_AND_FIXATION,
                        FurniturePendingData.EDGE_BANDING_SELECTION,
                        FurniturePendingData.EXTERNAL_HEIGHT_COMPOSITION),
                List.of(
                        "Geometria lateral preliminar: corpo 800 mm por profundidade externa 550 mm.",
                        "A composição externa 900 mm é mantida como 800 mm de corpo mais 100 mm de pés.",
                        "Peças, furações e ferragens não estão liberadas para fabricação."),
                false);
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

package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

@Getter
public final class FrontDoorGeometry {
    private static final BigDecimal TWO = new BigDecimal("2");
    private final List<FrontDoor> doors;
    private final BigDecimal nominalWidthMm;
    private final BigDecimal nominalHeightMm;
    private final BigDecimal nominalThicknessMm;
    private final BigDecimal leftOuterGapMm;
    private final BigDecimal rightOuterGapMm;
    private final BigDecimal interDoorGapMm;
    private final BigDecimal topGapMm;
    private final BigDecimal bottomGapMm;
    private final boolean finalCutDimensionsApproved;
    private final FrontDoorMountingType mountingType;
    private final FrontDoorMountingValidationStatus mountingValidationStatus;
    private final FrontDoorHingePreparation hingePreparation;

    public FrontDoorGeometry(
            BigDecimal externalWidthMm,
            BigDecimal bodyHeightMm,
            BigDecimal leftOuterGapMm,
            BigDecimal rightOuterGapMm,
            BigDecimal interDoorGapMm,
            BigDecimal topGapMm,
            BigDecimal bottomGapMm,
            Material mdf18Material) {
        this(
                externalWidthMm,
                bodyHeightMm,
                leftOuterGapMm,
                rightOuterGapMm,
                interDoorGapMm,
                topGapMm,
                bottomGapMm,
                mdf18Material,
                false,
                FrontDoorMountingValidationStatus
                        .PENDING_MANUFACTURER_VALIDATION,
                null);
    }

    public FrontDoorGeometry(
            BigDecimal externalWidthMm,
            BigDecimal bodyHeightMm,
            BigDecimal leftOuterGapMm,
            BigDecimal rightOuterGapMm,
            BigDecimal interDoorGapMm,
            BigDecimal topGapMm,
            BigDecimal bottomGapMm,
            Material mdf18Material,
            boolean finalCutDimensionsApproved,
            FrontDoorMountingValidationStatus mountingValidationStatus,
            FrontDoorHingePreparation hingePreparation) {
        BigDecimal externalWidth = requirePositive(
                externalWidthMm, "externalWidthMm");
        BigDecimal bodyHeight = requirePositive(bodyHeightMm, "bodyHeightMm");
        this.leftOuterGapMm = requirePositive(
                leftOuterGapMm, "leftOuterGapMm").stripTrailingZeros();
        this.rightOuterGapMm = requirePositive(
                rightOuterGapMm, "rightOuterGapMm").stripTrailingZeros();
        this.interDoorGapMm = requirePositive(
                interDoorGapMm, "interDoorGapMm").stripTrailingZeros();
        this.topGapMm = requirePositive(topGapMm, "topGapMm")
                .stripTrailingZeros();
        this.bottomGapMm = requirePositive(
                bottomGapMm, "bottomGapMm").stripTrailingZeros();

        Material material = Objects.requireNonNull(
                mdf18Material, "mdf18Material must not be null");
        if (Double.compare(material.getThicknessMm(), 18.0) != 0) {
            throw new IllegalArgumentException(
                    "Front doors must use 18 mm MDF");
        }
        if (!"Branco".equalsIgnoreCase(material.getColor())
                && !"White".equalsIgnoreCase(material.getColor())) {
            throw new IllegalArgumentException(
                    "Front doors must use the white MDF finish");
        }
        this.nominalThicknessMm = new BigDecimal(
                Double.toString(material.getThicknessMm())).stripTrailingZeros();

        BigDecimal doorWidthAvailable = externalWidth
                .subtract(leftOuterGapMm)
                .subtract(rightOuterGapMm)
                .subtract(interDoorGapMm);
        if (doorWidthAvailable.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Door width available must be positive");
        }
        this.nominalWidthMm = doorWidthAvailable
                .divide(TWO, 40, RoundingMode.HALF_UP)
                .stripTrailingZeros();
        if (nominalWidthMm.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Nominal door width must be positive");
        }

        BigDecimal nominalHeight = bodyHeight
                .subtract(topGapMm)
                .subtract(bottomGapMm);
        if (nominalHeight.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Nominal door height must be positive");
        }
        this.nominalHeightMm = nominalHeight.stripTrailingZeros();
        this.finalCutDimensionsApproved = finalCutDimensionsApproved;
        this.mountingType = FrontDoorMountingType.OVERLAY;
        this.mountingValidationStatus = Objects.requireNonNull(
                mountingValidationStatus,
                "mountingValidationStatus must not be null");
        this.doors = List.of(
                new FrontDoor(
                        "balcao-01-door-left",
                        FrontDoorSide.LEFT,
                        "Porta frontal esquerda",
                        nominalWidthMm,
                        nominalHeightMm,
                        nominalThicknessMm,
                        1,
                        material),
                new FrontDoor(
                        "balcao-01-door-right",
                        FrontDoorSide.RIGHT,
                        "Porta frontal direita",
                        nominalWidthMm,
                        nominalHeightMm,
                        nominalThicknessMm,
                        1,
                        material));
        this.hingePreparation = hingePreparation == null
                ? new FrontDoorHingePreparation(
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
                        FrontDoorHingePreparation.LowerHingeInterferenceStatus
                                .PENDING_BASE_AND_BLOCK_VALIDATION,
                        FrontDoorHingePreparation.HoleReleaseStatus
                                .PENDING_TECHNICAL_DATA,
                        FrontDoorHingePreparation.ManufacturingReleaseStatus
                                .BLOCKED_BY_PENDING_DATA,
                        new BigDecimal("11"),
                        new BigDecimal("5"),
                        new BigDecimal("0"),
                        new BigDecimal("8.5"),
                        new BigDecimal("-3"),
                        new BigDecimal("3"),
                        new BigDecimal("16"),
                        new BigDecimal("0.8"),
                        FrontDoorHingePreparation.MinimumReferenceGapScopeStatus
                                .PENDING_DOCUMENTED_SCOPE,
                        nominalThicknessMm,
                        false)
                : hingePreparation;
        if (finalCutDimensionsApproved
                        != (mountingValidationStatus
                                == FrontDoorMountingValidationStatus
                                        .VALIDATED_MANUFACTURER_INSTALLATION)) {
            throw new IllegalArgumentException(
                            "Final cut approval must match mounting validation");
        }
        if (finalCutDimensionsApproved
                        && !this.hingePreparation.isManufacturingReady()) {
            throw new IllegalArgumentException(
                            "Approved dimensions require resolved hinge preparation");
        }
    }

    private static BigDecimal requirePositive(
            BigDecimal value,
            String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value;
    }
}

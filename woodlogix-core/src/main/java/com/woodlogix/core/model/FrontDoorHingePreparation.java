package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.util.Objects;

@Getter
public final class FrontDoorHingePreparation {
    public enum HingeCode {
        BLUM_71B3550
    }

    public enum MountingPlateCode {
        BLUM_173L6100
    }

    public enum HingeCountStatus {
        PENDING_REAL_DOOR_WEIGHT,
        VALIDATED
    }

    public enum HingePositionStatus {
        PENDING_VERTICAL_DISTRIBUTION,
        VALIDATED
    }

    public enum LowerHingeInterferenceStatus {
        PENDING_BASE_AND_BLOCK_VALIDATION,
        VALIDATED
    }

    public enum DoorWeightStatus {
        PENDING_REAL_DOOR_WEIGHT,
        VALIDATED
    }

    public enum HoleReleaseStatus {
        PENDING_TECHNICAL_DATA,
        RELEASED
    }

    public enum ManufacturingReleaseStatus {
        BLOCKED_BY_PENDING_DATA,
        RELEASED
    }

    public enum MinimumReferenceGapScopeStatus {
        PENDING_DOCUMENTED_SCOPE,
        DOCUMENTED_SCOPE_VALIDATED
    }

    private final HingeCode hingeCode;
    private final MountingPlateCode mountingPlateCode;
    private final int openingAngleDegrees;
    private final BigDecimal cupDiameterMm;
    private final BigDecimal cupDepthMm;
    private final boolean damped;
    private final int hypothesisCountPerDoor;
    private final HingeCountStatus countStatus;
    private final DoorWeightStatus doorWeightStatus;
    private final HingePositionStatus positionStatus;
    private final LowerHingeInterferenceStatus lowerHingeInterferenceStatus;
    private final HoleReleaseStatus holeReleaseStatus;
    private final ManufacturingReleaseStatus manufacturingReleaseStatus;
    private final BigDecimal fdMm;
    private final BigDecimal bMm;
    private final BigDecimal nominalHeightHMm;
    private final BigDecimal physicalPlateHeightMm;
    private final BigDecimal verticalAdjustmentMinimumMm;
    private final BigDecimal verticalAdjustmentMaximumMm;
    private final BigDecimal lateralAdjustmentMinimumMm;
    private final BigDecimal lateralAdjustmentMaximumMm;
    private final BigDecimal depthAdjustmentMinimumMm;
    private final BigDecimal depthAdjustmentMaximumMm;
    private final BigDecimal nominalOverlayMm;
    private final BigDecimal minimumReferenceGapMm;
    private final MinimumReferenceGapScopeStatus minimumReferenceGapScopeStatus;
    private final BigDecimal doorThicknessMm;
    private final boolean drillingPositionsModeled;

    public FrontDoorHingePreparation(
            BigDecimal cupDiameterMm,
            BigDecimal cupDepthMm,
            boolean damped,
            int hypothesisCountPerDoor,
            HingeCountStatus countStatus,
            DoorWeightStatus doorWeightStatus,
            HingePositionStatus positionStatus,
            LowerHingeInterferenceStatus lowerHingeInterferenceStatus,
            HoleReleaseStatus holeReleaseStatus,
            ManufacturingReleaseStatus manufacturingReleaseStatus,
            BigDecimal fdMm,
            BigDecimal bMm,
            BigDecimal nominalHeightHMm,
            BigDecimal physicalPlateHeightMm,
            BigDecimal verticalAdjustmentMinimumMm,
            BigDecimal verticalAdjustmentMaximumMm,
            BigDecimal nominalOverlayMm,
            BigDecimal minimumReferenceGapMm,
            MinimumReferenceGapScopeStatus minimumReferenceGapScopeStatus,
            BigDecimal doorThicknessMm,
            boolean drillingPositionsModeled) {
        this.hingeCode = HingeCode.BLUM_71B3550;
        this.mountingPlateCode = MountingPlateCode.BLUM_173L6100;
        this.openingAngleDegrees = 110;
        this.cupDiameterMm = requirePositive(
                cupDiameterMm, "cupDiameterMm").stripTrailingZeros();
        this.cupDepthMm = requirePositive(
                cupDepthMm, "cupDepthMm").stripTrailingZeros();
        if (hypothesisCountPerDoor <= 0) {
            throw new IllegalArgumentException(
                    "hypothesisCountPerDoor must be positive");
        }
        this.damped = damped;
        this.hypothesisCountPerDoor = hypothesisCountPerDoor;
        this.countStatus = Objects.requireNonNull(
                countStatus, "countStatus must not be null");
        this.doorWeightStatus = Objects.requireNonNull(
                doorWeightStatus, "doorWeightStatus must not be null");
        this.positionStatus = Objects.requireNonNull(
                positionStatus, "positionStatus must not be null");
        this.lowerHingeInterferenceStatus = Objects.requireNonNull(
                lowerHingeInterferenceStatus,
                "lowerHingeInterferenceStatus must not be null");
        this.holeReleaseStatus = Objects.requireNonNull(
                holeReleaseStatus, "holeReleaseStatus must not be null");
        this.manufacturingReleaseStatus = Objects.requireNonNull(
                manufacturingReleaseStatus,
                "manufacturingReleaseStatus must not be null");
        this.fdMm = requirePositive(fdMm, "fdMm").stripTrailingZeros();
        this.bMm = requirePositive(bMm, "bMm").stripTrailingZeros();
        this.nominalHeightHMm = requireNonNegative(
                nominalHeightHMm, "nominalHeightHMm").stripTrailingZeros();
        this.physicalPlateHeightMm = requirePositive(
                physicalPlateHeightMm,
                "physicalPlateHeightMm").stripTrailingZeros();
        this.verticalAdjustmentMinimumMm = requireNonPositive(
                verticalAdjustmentMinimumMm,
                "verticalAdjustmentMinimumMm").stripTrailingZeros();
        this.verticalAdjustmentMaximumMm = requireNonNegative(
                verticalAdjustmentMaximumMm,
                "verticalAdjustmentMaximumMm").stripTrailingZeros();
        this.lateralAdjustmentMinimumMm = new BigDecimal("-2");
        this.lateralAdjustmentMaximumMm = new BigDecimal("2");
        this.depthAdjustmentMinimumMm = new BigDecimal("-2");
        this.depthAdjustmentMaximumMm = new BigDecimal("3");
        this.nominalOverlayMm = requirePositive(
                nominalOverlayMm, "nominalOverlayMm").stripTrailingZeros();
        this.minimumReferenceGapMm = requirePositive(
                minimumReferenceGapMm,
                "minimumReferenceGapMm").stripTrailingZeros();
        this.minimumReferenceGapScopeStatus = Objects.requireNonNull(
                minimumReferenceGapScopeStatus,
                "minimumReferenceGapScopeStatus must not be null");
        this.doorThicknessMm = requirePositive(
                doorThicknessMm,
                "doorThicknessMm").stripTrailingZeros();
        this.drillingPositionsModeled = drillingPositionsModeled;

        if (cupDiameterMm.compareTo(new BigDecimal("35")) != 0
                || cupDepthMm.compareTo(new BigDecimal("13")) != 0) {
            throw new IllegalArgumentException(
                    "Configuration must use Blum 71B3550 cup 35 mm by 13 mm");
        }
        if (!damped) {
            throw new IllegalArgumentException(
                    "Blum 71B3550 must use integrated BLUMOTION");
        }
        if (openingAngleDegrees != 110) {
            throw new IllegalArgumentException(
                    "Blum 71B3550 must use 110 degrees");
        }
        if (fdMm.add(bMm).subtract(nominalHeightHMm)
                .compareTo(nominalOverlayMm) != 0) {
            throw new IllegalArgumentException(
                    "FD plus B minus H must equal nominalOverlayMm");
        }
        if (physicalPlateHeightMm.compareTo(new BigDecimal("8.5")) != 0
                || nominalHeightHMm.compareTo(BigDecimal.ZERO) != 0
                || verticalAdjustmentMinimumMm.compareTo(new BigDecimal("-3")) != 0
                || verticalAdjustmentMaximumMm.compareTo(new BigDecimal("3")) != 0
                || bMm.compareTo(new BigDecimal("5")) != 0
                || fdMm.compareTo(new BigDecimal("11")) != 0
                || minimumReferenceGapMm.compareTo(new BigDecimal("0.8")) != 0) {
            throw new IllegalArgumentException(
                    "Configuration must match Blum 71B3550 and 173L6100 data");
        }
        if (drillingPositionsModeled) {
            throw new IllegalArgumentException(
                    "Drilling positions must not be modeled by this configuration");
        }
        if (manufacturingReleaseStatus
                == ManufacturingReleaseStatus.RELEASED
                && (!isTechnicalPreparationResolved()
                || holeReleaseStatus != HoleReleaseStatus.RELEASED
                || minimumReferenceGapScopeStatus
                        != MinimumReferenceGapScopeStatus
                                .DOCUMENTED_SCOPE_VALIDATED)) {
            throw new IllegalArgumentException(
                    "Manufacturing cannot be released before technical requirements are resolved");
        }
        if (holeReleaseStatus == HoleReleaseStatus.RELEASED
                && drillingPositionsModeled) {
            throw new IllegalArgumentException(
                    "Released holes require drilling positions to be resolved");
        }
    }

    public boolean isManufacturingReady() {
        return isTechnicalPreparationResolved()
                && holeReleaseStatus == HoleReleaseStatus.RELEASED
                && manufacturingReleaseStatus
                        == ManufacturingReleaseStatus.RELEASED
                && minimumReferenceGapScopeStatus
                        == MinimumReferenceGapScopeStatus
                                .DOCUMENTED_SCOPE_VALIDATED
                && !drillingPositionsModeled;
    }

    private boolean isTechnicalPreparationResolved() {
        return countStatus == HingeCountStatus.VALIDATED
                && doorWeightStatus == DoorWeightStatus.VALIDATED
                && positionStatus == HingePositionStatus.VALIDATED
                && lowerHingeInterferenceStatus
                        == LowerHingeInterferenceStatus.VALIDATED;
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

    private static BigDecimal requireNonNegative(
            BigDecimal value,
            String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() < 0) {
            throw new IllegalArgumentException(
                    field + " must not be negative");
        }
        return value;
    }

    private static BigDecimal requireNonPositive(
            BigDecimal value,
            String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() > 0) {
            throw new IllegalArgumentException(
                    field + " must not be positive");
        }
        return value;
    }
}

package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.util.Objects;

@Getter
public final class FrontDoorHingePreparation {
    public enum HingeCountStatus {
        HYPOTHESIS_NOT_VALIDATED
    }

    public enum HingePositionStatus {
        PENDING_TECHNICAL_DATA
    }

    public enum LowerHingeInterferenceStatus {
        PENDING_BASE_AND_BLOCK_VALIDATION
    }

    private final BigDecimal cupDiameterMm;
    private final boolean damped;
    private final int hypothesisCountPerDoor;
    private final HingeCountStatus countStatus;
    private final HingePositionStatus positionStatus;
    private final LowerHingeInterferenceStatus lowerHingeInterferenceStatus;

    public FrontDoorHingePreparation(
            BigDecimal cupDiameterMm,
            boolean damped,
            int hypothesisCountPerDoor,
            HingeCountStatus countStatus,
            HingePositionStatus positionStatus,
            LowerHingeInterferenceStatus lowerHingeInterferenceStatus) {
        this.cupDiameterMm = requirePositive(
                cupDiameterMm, "cupDiameterMm").stripTrailingZeros();
        if (hypothesisCountPerDoor <= 0) {
            throw new IllegalArgumentException(
                    "hypothesisCountPerDoor must be positive");
        }
        this.damped = damped;
        this.hypothesisCountPerDoor = hypothesisCountPerDoor;
        this.countStatus = Objects.requireNonNull(
                countStatus, "countStatus must not be null");
        this.positionStatus = Objects.requireNonNull(
                positionStatus, "positionStatus must not be null");
        this.lowerHingeInterferenceStatus = Objects.requireNonNull(
                lowerHingeInterferenceStatus,
                "lowerHingeInterferenceStatus must not be null");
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

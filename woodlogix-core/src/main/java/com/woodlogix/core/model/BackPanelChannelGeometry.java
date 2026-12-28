package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.util.Objects;

@Getter
public final class BackPanelChannelGeometry {
    private final BigDecimal nominalWidthMm;
    private final BigDecimal nominalDepthMm;
    private final BigDecimal rearEdgeOffsetMm;
    private final BackPanelChannelReference offsetReference;
    private final int grooveCount;

    public BackPanelChannelGeometry(
            BigDecimal nominalWidthMm,
            BigDecimal nominalDepthMm,
            BigDecimal rearEdgeOffsetMm,
            BackPanelChannelReference offsetReference,
            int grooveCount) {
        this.nominalWidthMm = requirePositive(
                nominalWidthMm, "nominalWidthMm").stripTrailingZeros();
        this.nominalDepthMm = requirePositive(
                nominalDepthMm, "nominalDepthMm").stripTrailingZeros();
        this.rearEdgeOffsetMm = requireNonNegative(
                rearEdgeOffsetMm, "rearEdgeOffsetMm").stripTrailingZeros();
        this.offsetReference = Objects.requireNonNull(
                offsetReference, "offsetReference must not be null");
        if (grooveCount != 4) {
            throw new IllegalArgumentException(
                    "The four corner grooves must be represented explicitly");
        }
        this.grooveCount = grooveCount;
    }

    private static BigDecimal requirePositive(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value;
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() < 0) {
            throw new IllegalArgumentException(
                    field + " must not be negative");
        }
        return value;
    }
}

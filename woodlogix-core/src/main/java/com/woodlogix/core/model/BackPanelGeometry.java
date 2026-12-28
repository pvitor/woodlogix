package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.util.Objects;

@Getter
public final class BackPanelGeometry {
    private final BigDecimal nominalWidthMm;
    private final BigDecimal nominalHeightMm;
    private final BigDecimal nominalThicknessMm;
    private final BackPanelChannelGeometry channelGeometry;
    private final boolean finalCutDimensionsApproved;
    private final boolean fixedShelfDepthRelationshipPending;

    public BackPanelGeometry(
            BigDecimal nominalWidthMm,
            BigDecimal nominalHeightMm,
            BigDecimal nominalThicknessMm,
            BackPanelChannelGeometry channelGeometry) {
        this.nominalWidthMm = requirePositive(
                nominalWidthMm, "nominalWidthMm").stripTrailingZeros();
        this.nominalHeightMm = requirePositive(
                nominalHeightMm, "nominalHeightMm").stripTrailingZeros();
        this.nominalThicknessMm = requirePositive(
                nominalThicknessMm, "nominalThicknessMm").stripTrailingZeros();
        this.channelGeometry = Objects.requireNonNull(
                channelGeometry, "channelGeometry must not be null");
        this.finalCutDimensionsApproved = false;
        this.fixedShelfDepthRelationshipPending = true;
    }

    private static BigDecimal requirePositive(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value;
    }
}

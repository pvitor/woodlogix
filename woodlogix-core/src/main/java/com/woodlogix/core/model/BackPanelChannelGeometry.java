package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Getter
public final class BackPanelChannelGeometry {
    private final BigDecimal nominalWidthMm;
    private final BigDecimal nominalDepthMm;
    private final BigDecimal rearEdgeOffsetMm;
    private final BackPanelChannelReference offsetReference;
    private final int grooveCount;
    private final List<BackPanelChannelComponent> grooveComponents;

    public BackPanelChannelGeometry(
            BigDecimal nominalWidthMm,
            BigDecimal nominalDepthMm,
            BigDecimal rearEdgeOffsetMm,
            BackPanelChannelReference offsetReference,
            int grooveCount) {
        this(
                nominalWidthMm,
                nominalDepthMm,
                rearEdgeOffsetMm,
                offsetReference,
                grooveCount,
                List.of(
                BackPanelChannelComponent.LEFT_SIDE,
                BackPanelChannelComponent.RIGHT_SIDE,
                BackPanelChannelComponent.TOP,
                BackPanelChannelComponent.BASE));
    }

    public BackPanelChannelGeometry(
            BigDecimal nominalWidthMm,
            BigDecimal nominalDepthMm,
            BigDecimal rearEdgeOffsetMm,
            BackPanelChannelReference offsetReference,
            int grooveCount,
            List<BackPanelChannelComponent> grooveComponents) {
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
                    "Four grooves must be represented explicitly");
        }
        Objects.requireNonNull(grooveComponents, "grooveComponents must not be null");
        if (!grooveComponents.equals(List.of(
                BackPanelChannelComponent.LEFT_SIDE,
                BackPanelChannelComponent.RIGHT_SIDE,
                BackPanelChannelComponent.TOP,
                BackPanelChannelComponent.BASE))) {
            throw new IllegalArgumentException(
                    "Groove components must identify left side, right side, top and base");
        }
        this.grooveCount = grooveCount;
        this.grooveComponents = List.copyOf(grooveComponents);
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

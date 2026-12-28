package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.util.Objects;

@Getter
public final class FurnitureBlockPlacement {
    private final FurnitureCorner corner;
    private final FurnitureBlockSpecification specification;
    private final BigDecimal minimumXmm;
    private final BigDecimal maximumXmm;
    private final BigDecimal minimumYmm;
    private final BigDecimal maximumYmm;
    private final BigDecimal minimumZmm;
    private final BigDecimal maximumZmm;

    public FurnitureBlockPlacement(
            FurnitureCorner corner,
            FurnitureBlockSpecification specification,
            BigDecimal minimumXmm,
            BigDecimal maximumXmm,
            BigDecimal minimumYmm,
            BigDecimal maximumYmm,
            BigDecimal minimumZmm,
            BigDecimal maximumZmm) {
        this.corner = Objects.requireNonNull(corner, "corner must not be null");
        this.specification = Objects.requireNonNull(
                specification, "specification must not be null");
        this.minimumXmm = requireNonNegative(minimumXmm, "minimumXmm")
                .stripTrailingZeros();
        this.maximumXmm = requireGreater(
                maximumXmm, minimumXmm, "maximumXmm", "minimumXmm")
                .stripTrailingZeros();
        this.minimumYmm = requireNonNegative(minimumYmm, "minimumYmm")
                .stripTrailingZeros();
        this.maximumYmm = requireGreater(
                maximumYmm, minimumYmm, "maximumYmm", "minimumYmm")
                .stripTrailingZeros();
        this.minimumZmm = requireNonNegative(minimumZmm, "minimumZmm")
                .stripTrailingZeros();
        this.maximumZmm = requireGreater(
                maximumZmm, minimumZmm, "maximumZmm", "minimumZmm")
                .stripTrailingZeros();
        requireDimension(
                maximumXmm.subtract(minimumXmm),
                specification.getWidthMm(),
                "block width");
        requireDimension(
                maximumYmm.subtract(minimumYmm),
                specification.getDepthMm(),
                "block depth");
        requireDimension(
                maximumZmm.subtract(minimumZmm),
                specification.getHeightMm(),
                "block height");
    }

    public boolean fullySupports(FurnitureFootPlacement foot) {
        Objects.requireNonNull(foot, "foot must not be null");
        return minimumXmm.compareTo(foot.getMinimumXmm()) <= 0
                && maximumXmm.compareTo(foot.getMaximumXmm()) >= 0
                && minimumYmm.compareTo(foot.getMinimumYmm()) <= 0
                && maximumYmm.compareTo(foot.getMaximumYmm()) >= 0;
    }

    private static BigDecimal requireGreater(
            BigDecimal maximum,
            BigDecimal minimum,
            String maximumField,
            String minimumField) {
        Objects.requireNonNull(maximum, maximumField + " must not be null");
        if (maximum.compareTo(minimum) <= 0) {
            throw new IllegalArgumentException(
                    maximumField + " must be greater than " + minimumField);
        }
        return maximum;
    }

    private static void requireDimension(
            BigDecimal actual,
            BigDecimal expected,
            String dimension) {
        if (actual.compareTo(expected) != 0) {
            throw new IllegalArgumentException(
                    dimension + " must match its specification");
        }
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() < 0) {
            throw new IllegalArgumentException(field + " must not be negative");
        }
        return value;
    }
}

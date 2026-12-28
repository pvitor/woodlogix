package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.util.Objects;

@Getter
public final class FurnitureFootPlacement {
    private final FurnitureCorner corner;
    private final FurnitureFootSpecification specification;
    private final BigDecimal minimumXmm;
    private final BigDecimal maximumXmm;
    private final BigDecimal minimumYmm;
    private final BigDecimal maximumYmm;
    private final BigDecimal minimumZmm;
    private final BigDecimal maximumZmm;

    public FurnitureFootPlacement(
            FurnitureCorner corner,
            FurnitureFootSpecification specification,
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
                "foot width");
        requireDimension(
                maximumYmm.subtract(minimumYmm),
                specification.getDepthMm(),
                "foot depth");
        requireDimension(
                maximumZmm.subtract(minimumZmm),
                specification.getHeightMm(),
                "foot height");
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

package com.woodlogix.core.model;

import lombok.Getter;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.Objects;

@Getter
@EqualsAndHashCode
public final class FurnitureFootSpecification {
    private final BigDecimal widthMm;
    private final BigDecimal depthMm;
    private final BigDecimal heightMm;
    private final BigDecimal externalSetbackMm;

    public FurnitureFootSpecification(
            BigDecimal widthMm,
            BigDecimal depthMm,
            BigDecimal heightMm,
            BigDecimal externalSetbackMm) {
        this.widthMm = requirePositive(widthMm, "widthMm").stripTrailingZeros();
        this.depthMm = requirePositive(depthMm, "depthMm").stripTrailingZeros();
        this.heightMm = requirePositive(heightMm, "heightMm").stripTrailingZeros();
        this.externalSetbackMm = requireNonNegative(
                externalSetbackMm, "externalSetbackMm").stripTrailingZeros();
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

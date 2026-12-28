package com.woodlogix.core.model;

import lombok.Getter;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.Objects;

@Getter
@EqualsAndHashCode
public final class FurnitureBlockSpecification {
    private final BigDecimal widthMm;
    private final BigDecimal depthMm;
    private final BigDecimal heightMm;

    public FurnitureBlockSpecification(
            BigDecimal widthMm,
            BigDecimal depthMm,
            BigDecimal heightMm) {
        this.widthMm = requirePositive(widthMm, "widthMm").stripTrailingZeros();
        this.depthMm = requirePositive(depthMm, "depthMm").stripTrailingZeros();
        this.heightMm = requirePositive(heightMm, "heightMm").stripTrailingZeros();
    }

    private static BigDecimal requirePositive(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value;
    }
}

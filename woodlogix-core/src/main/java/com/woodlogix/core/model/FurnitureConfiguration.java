package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.util.Objects;

@Getter
public final class FurnitureConfiguration {
    private final BigDecimal externalWidthMm;
    private final BigDecimal externalDepthMm;
    private final BigDecimal externalHeightMm;
    private final BigDecimal bodyHeightMm;
    private final BigDecimal footHeightMm;
    private final int doorCount;
    private final int fixedShelfCount;
    private final BigDecimal backThicknessMm;

    public FurnitureConfiguration(
            BigDecimal externalWidthMm,
            BigDecimal externalDepthMm,
            BigDecimal externalHeightMm,
            BigDecimal bodyHeightMm,
            BigDecimal footHeightMm,
            int doorCount,
            int fixedShelfCount,
            BigDecimal backThicknessMm) {
        this.externalWidthMm = requirePositive(
                externalWidthMm, "externalWidthMm");
        this.externalDepthMm = requirePositive(
                externalDepthMm, "externalDepthMm");
        this.externalHeightMm = requirePositive(
                externalHeightMm, "externalHeightMm");
        this.bodyHeightMm = requirePositive(bodyHeightMm, "bodyHeightMm");
        this.footHeightMm = requirePositive(footHeightMm, "footHeightMm");
        if (doorCount < 0) {
            throw new IllegalArgumentException("doorCount must not be negative");
        }
        this.doorCount = doorCount;
        if (fixedShelfCount < 0) {
            throw new IllegalArgumentException(
                    "fixedShelfCount must not be negative");
        }
        this.fixedShelfCount = fixedShelfCount;
        this.backThicknessMm = requirePositive(
                backThicknessMm, "backThicknessMm");
        if (bodyHeightMm.add(footHeightMm).compareTo(externalHeightMm) != 0) {
            throw new IllegalArgumentException(
                    "bodyHeightMm plus footHeightMm must equal externalHeightMm");
        }
    }

    private static BigDecimal requirePositive(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value;
    }
}

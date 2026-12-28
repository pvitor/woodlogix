package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Getter
public final class FixedShelfPosition {
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private final VerticalPositionReference reference;
    private final BigDecimal lowerFaceMm;
    private final BigDecimal upperFaceMm;
    private final BigDecimal centerMm;

    public FixedShelfPosition(
            VerticalPositionReference reference,
            BigDecimal lowerFaceMm,
            BigDecimal upperFaceMm,
            BigDecimal centerMm) {
        this.reference = Objects.requireNonNull(reference, "reference must not be null");
        this.lowerFaceMm = requireNonNegative(lowerFaceMm, "lowerFaceMm")
                .stripTrailingZeros();
        this.upperFaceMm = requirePositive(upperFaceMm, "upperFaceMm")
                .stripTrailingZeros();
        this.centerMm = requirePositive(centerMm, "centerMm")
                .stripTrailingZeros();
        if (upperFaceMm.compareTo(lowerFaceMm) <= 0) {
            throw new IllegalArgumentException(
                    "upperFaceMm must be greater than lowerFaceMm");
        }
        BigDecimal expectedCenter = lowerFaceMm
                .add(upperFaceMm)
                .divide(TWO, 40, RoundingMode.HALF_UP);
        if (expectedCenter.compareTo(centerMm) != 0) {
            throw new IllegalArgumentException(
                    "centerMm must equal the midpoint of lowerFaceMm and upperFaceMm");
        }
    }

    public static FixedShelfPosition calculate(
            BigDecimal bodyHeightMm,
            BigDecimal topThicknessMm,
            BigDecimal baseThicknessMm,
            BigDecimal shelfThicknessMm) {
        BigDecimal internalHeight = requirePositive(bodyHeightMm, "bodyHeightMm")
                .subtract(requirePositive(topThicknessMm, "topThicknessMm"))
                .subtract(requirePositive(baseThicknessMm, "baseThicknessMm"));
        if (internalHeight.signum() <= 0) {
            throw new IllegalArgumentException("internalHeightMm must be positive");
        }
        BigDecimal shelfThickness = requirePositive(
                shelfThicknessMm, "shelfThicknessMm");
        BigDecimal lowerFace = internalHeight.subtract(shelfThickness)
                .divide(TWO, 40, RoundingMode.HALF_UP);
        if (lowerFace.signum() < 0) {
            throw new IllegalArgumentException(
                    "shelfThicknessMm must not exceed internalHeightMm");
        }
        BigDecimal upperFace = lowerFace.add(shelfThickness);
        BigDecimal center = lowerFace.add(
                shelfThickness.divide(TWO, 40, RoundingMode.HALF_UP));
        return new FixedShelfPosition(
                VerticalPositionReference.TOP_OF_INTERNAL_BASE,
                lowerFace,
                upperFace,
                center);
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
            throw new IllegalArgumentException(field + " must not be negative");
        }
        return value;
    }
}

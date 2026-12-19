package com.woodlogix.application.standalone;

import java.math.BigDecimal;
import java.util.Objects;

public record StandaloneEstimateLineInput(
        String name,
        BigDecimal lengthMm,
        BigDecimal widthMm,
        int quantity,
        String materialId,
        String edgeBandingId,
        boolean edgeTop,
        boolean edgeBottom,
        boolean edgeLeft,
        boolean edgeRight
) {
    public StandaloneEstimateLineInput {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(lengthMm, "lengthMm must not be null");
        Objects.requireNonNull(widthMm, "widthMm must not be null");
        Objects.requireNonNull(materialId, "materialId must not be null");
    }
}

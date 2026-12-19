package com.woodlogix.application.standalone;

import com.woodlogix.core.model.StandaloneEstimateLineId;

import java.math.BigDecimal;
import java.util.Objects;

public record StandaloneEstimateLineInput(
        StandaloneEstimateLineId lineId,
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

    public StandaloneEstimateLineInput(
            String lineId,
            String name,
            BigDecimal lengthMm,
            BigDecimal widthMm,
            int quantity,
            String materialId,
            String edgeBandingId,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight) {
        this(lineId == null ? null : new StandaloneEstimateLineId(lineId),
                name, lengthMm, widthMm, quantity, materialId,
                edgeBandingId, edgeTop, edgeBottom, edgeLeft, edgeRight);
    }

    public StandaloneEstimateLineInput(
            String name,
            BigDecimal lengthMm,
            BigDecimal widthMm,
            int quantity,
            String materialId,
            String edgeBandingId,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight) {
        this((StandaloneEstimateLineId) null, name, lengthMm, widthMm, quantity, materialId,
                edgeBandingId, edgeTop, edgeBottom, edgeLeft, edgeRight);
    }
}

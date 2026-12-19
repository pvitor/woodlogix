package com.woodlogix.application.standalone;

import com.woodlogix.core.model.StandaloneEstimateLineId;

import java.math.BigDecimal;

public record StandaloneEstimateLineRow(
        StandaloneEstimateLineId id,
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
    public BigDecimal length() {
        return lengthMm;
    }

    public BigDecimal width() {
        return widthMm;
    }
}

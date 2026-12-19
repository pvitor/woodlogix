package com.woodlogix.desktop.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record StandaloneEstimateData(
        String id,
        String customerName,
        BigDecimal wasteFactor,
        BigDecimal estimatedHours,
        BigDecimal hourlyRate,
        BigDecimal machineRate,
        BigDecimal profitMargin,
        LocalDate expiresOn,
        List<LineData> lines,
        List<HardwareData> hardwares
) {
    public StandaloneEstimateData {
        lines = List.copyOf(Objects.requireNonNull(lines, "lines must not be null"));
        hardwares = List.copyOf(Objects.requireNonNull(
                hardwares, "hardwares must not be null"));
    }

    public record LineData(
            String id,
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
    }

    public record HardwareData(
            String hardwareId,
            int quantity
    ) {
    }
}

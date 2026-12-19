package com.woodlogix.desktop.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record StandaloneEstimatePdfSnapshot(
        String customerName,
        BigDecimal wasteFactor,
        BigDecimal estimatedHours,
        BigDecimal hourlyRate,
        BigDecimal machineRate,
        BigDecimal profitMargin,
        LocalDate expiresOn,
        List<Line> lines,
        List<Hardware> hardwares
) {
    public StandaloneEstimatePdfSnapshot {
        Objects.requireNonNull(wasteFactor, "wasteFactor must not be null");
        Objects.requireNonNull(estimatedHours, "estimatedHours must not be null");
        Objects.requireNonNull(hourlyRate, "hourlyRate must not be null");
        Objects.requireNonNull(machineRate, "machineRate must not be null");
        Objects.requireNonNull(profitMargin, "profitMargin must not be null");
        Objects.requireNonNull(expiresOn, "expiresOn must not be null");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines must not be null"));
        hardwares = List.copyOf(
                Objects.requireNonNull(hardwares, "hardwares must not be null"));
    }

    public record Line(
            String name,
            BigDecimal lengthMm,
            BigDecimal widthMm,
            int quantity,
            String materialId,
            String materialName,
            String materialColor,
            BigDecimal materialThicknessMm,
            BigDecimal sheetLengthMm,
            BigDecimal sheetWidthMm,
            BigDecimal pricePerSheet,
            String edgeBandingId,
            String edgeBandingName,
            BigDecimal edgeBandingWidthMm,
            BigDecimal edgeBandingPricePerMeter,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight
    ) {
    }

    public record Hardware(
            String hardwareId,
            String name,
            String unit,
            BigDecimal unitPrice,
            int quantity
    ) {
    }
}

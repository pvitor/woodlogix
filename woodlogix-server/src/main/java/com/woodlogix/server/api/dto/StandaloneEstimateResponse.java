package com.woodlogix.server.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record StandaloneEstimateResponse(
        String id,
        String customerName,
        BigDecimal wasteFactor,
        BigDecimal estimatedHours,
        BigDecimal hourlyRate,
        BigDecimal machineRate,
        BigDecimal profitMargin,
        LocalDate expiresOn,
        List<LineResponse> lines,
        List<HardwareResponse> hardwares
) {
    public StandaloneEstimateResponse {
        Objects.requireNonNull(id, "id must not be null");
        lines = List.copyOf(Objects.requireNonNull(
                lines, "lines must not be null"));
        hardwares = List.copyOf(Objects.requireNonNull(
                hardwares, "hardwares must not be null"));
    }

    public record LineResponse(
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

    public record HardwareResponse(
            String hardwareId,
            int quantity
    ) {
    }
}

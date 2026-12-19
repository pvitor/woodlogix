package com.woodlogix.application.standalone;

import com.woodlogix.core.model.StandaloneEstimateId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record StandaloneEstimateRow(
        StandaloneEstimateId id,
        String name,
        BigDecimal wasteFactor,
        BigDecimal estimatedHours,
        BigDecimal hourlyRate,
        BigDecimal machineRate,
        BigDecimal profitMargin,
        LocalDate expiresOn,
        List<StandaloneEstimateLineRow> lines,
        List<StandaloneEstimateHardwareRow> hardwares
) {
    public StandaloneEstimateRow {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(lines, "lines must not be null");
        Objects.requireNonNull(hardwares, "hardwares must not be null");
        lines = List.copyOf(lines);
        hardwares = List.copyOf(hardwares);
    }

    public String customerName() {
        return name;
    }
}

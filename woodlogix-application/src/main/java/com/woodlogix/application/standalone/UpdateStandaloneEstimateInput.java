package com.woodlogix.application.standalone;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record UpdateStandaloneEstimateInput(
        String customerName,
        BigDecimal wasteFactor,
        BigDecimal estimatedHours,
        BigDecimal hourlyRate,
        BigDecimal machineRate,
        BigDecimal profitMargin,
        LocalDate expiresOn,
        List<StandaloneEstimateLineInput> lines,
        List<StandaloneEstimateHardwareInput> hardwares
) {
    public UpdateStandaloneEstimateInput {
        Objects.requireNonNull(wasteFactor, "wasteFactor must not be null");
        Objects.requireNonNull(estimatedHours, "estimatedHours must not be null");
        Objects.requireNonNull(hourlyRate, "hourlyRate must not be null");
        Objects.requireNonNull(machineRate, "machineRate must not be null");
        Objects.requireNonNull(profitMargin, "profitMargin must not be null");
        Objects.requireNonNull(lines, "lines must not be null");
        Objects.requireNonNull(hardwares, "hardwares must not be null");
        lines = List.copyOf(lines);
        hardwares = List.copyOf(hardwares);
        for (StandaloneEstimateLineInput line : lines) {
            Objects.requireNonNull(line, "lines must not contain null");
        }
        for (StandaloneEstimateHardwareInput hardware : hardwares) {
            Objects.requireNonNull(hardware, "hardwares must not contain null");
        }
    }

    public String name() {
        return customerName;
    }
}

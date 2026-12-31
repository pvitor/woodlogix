package com.woodlogix.core.model;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
public final class FurnitureCommercialComposition {
    private final List<FurnitureCommercialLine> calculatedLines;
    private final List<FurnitureCommercialLine> estimatedLines;
    private final List<FurnitureCommercialLine> pendingLines;
    private final List<HardwareUsage> hardwareUsages;
    private final double calculatedSubtotal;
    private final double estimatedSubtotal;
    private final boolean incomplete;

    public FurnitureCommercialComposition(
            List<FurnitureCommercialLine> calculatedLines,
            List<FurnitureCommercialLine> estimatedLines,
            List<FurnitureCommercialLine> pendingLines,
            List<HardwareUsage> hardwareUsages,
            double calculatedSubtotal,
            double estimatedSubtotal,
            boolean incomplete) {
        this.calculatedLines = copyLines(
                calculatedLines, "calculatedLines");
        this.estimatedLines = copyLines(
                estimatedLines, "estimatedLines");
        this.pendingLines = copyLines(
                pendingLines, "pendingLines");
        Objects.requireNonNull(hardwareUsages, "hardwareUsages must not be null");
        List<HardwareUsage> copiedHardware = new ArrayList<>(hardwareUsages.size());
        for (HardwareUsage usage : hardwareUsages) {
            Objects.requireNonNull(
                    usage, "hardwareUsages must not contain null");
            copiedHardware.add(usage);
        }
        this.hardwareUsages = List.copyOf(copiedHardware);
        if (!Double.isFinite(calculatedSubtotal) || calculatedSubtotal < 0) {
            throw new IllegalArgumentException(
                    "calculatedSubtotal must be non-negative and finite");
        }
        if (!Double.isFinite(estimatedSubtotal) || estimatedSubtotal < 0) {
            throw new IllegalArgumentException(
                    "estimatedSubtotal must be non-negative and finite");
        }
        this.calculatedSubtotal = calculatedSubtotal;
        this.estimatedSubtotal = estimatedSubtotal;
        this.incomplete = incomplete;
    }

    public List<FurnitureCommercialLine> getLines() {
        List<FurnitureCommercialLine> lines =
                new ArrayList<>(calculatedLines.size()
                        + estimatedLines.size()
                        + pendingLines.size());
        lines.addAll(calculatedLines);
        lines.addAll(estimatedLines);
        lines.addAll(pendingLines);
        return List.copyOf(lines);
    }

    private static List<FurnitureCommercialLine> copyLines(
            List<FurnitureCommercialLine> lines,
            String fieldName) {
        Objects.requireNonNull(lines, fieldName + " must not be null");
        List<FurnitureCommercialLine> copied = new ArrayList<>(lines.size());
        for (FurnitureCommercialLine line : lines) {
            Objects.requireNonNull(
                    line, fieldName + " must not contain null");
            copied.add(line);
        }
        return List.copyOf(copied);
    }
}

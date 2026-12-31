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
    /**
     * Proportional material-area cost of calculated lines.
     * It is not an allocated share of the purchased sheet cost.
     */
    private final double calculatedSubtotal;
    /**
     * Proportional material-area cost of estimated lines.
     * It is not an allocated share of the purchased sheet cost.
     */
    private final double estimatedSubtotal;
    /**
     * Joint acquisition estimate for all priced sheets.
     * It uses total area and whole-sheet rounding without nesting,
     * cutting-plan optimization, orientation, kerf or losses.
     */
    private final double areaBasedSheetPurchaseEstimate;
    private final double nominalWasteFactorPercentage;
    private final List<String> assumptions;
    private final boolean incomplete;

    public FurnitureCommercialComposition(
            List<FurnitureCommercialLine> calculatedLines,
            List<FurnitureCommercialLine> estimatedLines,
            List<FurnitureCommercialLine> pendingLines,
            List<HardwareUsage> hardwareUsages,
            double calculatedSubtotal,
            double estimatedSubtotal,
            double areaBasedSheetPurchaseEstimate,
            double nominalWasteFactorPercentage,
            List<String> assumptions,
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
        if (!Double.isFinite(areaBasedSheetPurchaseEstimate)
                || areaBasedSheetPurchaseEstimate < 0) {
            throw new IllegalArgumentException(
                    "areaBasedSheetPurchaseEstimate must be non-negative and finite");
        }
        if (!Double.isFinite(nominalWasteFactorPercentage)
                || nominalWasteFactorPercentage < 0) {
            throw new IllegalArgumentException(
                    "nominalWasteFactorPercentage must be non-negative and finite");
        }
        Objects.requireNonNull(assumptions, "assumptions must not be null");
        List<String> copiedAssumptions = new ArrayList<>(assumptions.size());
        for (String assumption : assumptions) {
            Objects.requireNonNull(
                    assumption, "assumptions must not contain null");
            if (assumption.isBlank()) {
                throw new IllegalArgumentException(
                        "assumptions must not contain blank text");
            }
            copiedAssumptions.add(assumption);
        }
        this.calculatedSubtotal = calculatedSubtotal;
        this.estimatedSubtotal = estimatedSubtotal;
        this.areaBasedSheetPurchaseEstimate =
                areaBasedSheetPurchaseEstimate;
        this.nominalWasteFactorPercentage = nominalWasteFactorPercentage;
        this.assumptions = List.copyOf(copiedAssumptions);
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

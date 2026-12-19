package com.woodlogix.core.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class StandaloneEstimate {
    private final StandaloneEstimateId estimateId;
    private final String customerName;
    private final BigDecimal wasteFactor;
    private final BigDecimal estimatedHours;
    private final BigDecimal hourlyRate;
    private final BigDecimal machineRate;
    private final BigDecimal profitMargin;
    private final LocalDate expiresOn;
    private final List<StandaloneEstimateLine> lines;
    private final List<StandaloneEstimateHardware> hardwares;

    public StandaloneEstimate(
            StandaloneEstimateId estimateId,
            String customerName,
            BigDecimal wasteFactor,
            BigDecimal estimatedHours,
            BigDecimal hourlyRate,
            BigDecimal machineRate,
            BigDecimal profitMargin,
            LocalDate expiresOn,
            List<StandaloneEstimateLine> lines,
            List<StandaloneEstimateHardware> hardwares) {
        this.estimateId = Objects.requireNonNull(estimateId, "estimateId must not be null");
        this.customerName = requireOptionalText(customerName, "customerName");
        this.wasteFactor = requireNonNegative(wasteFactor, "wasteFactor");
        this.estimatedHours = requireNonNegative(estimatedHours, "estimatedHours");
        this.hourlyRate = requireNonNegative(hourlyRate, "hourlyRate");
        this.machineRate = requireNonNegative(machineRate, "machineRate");
        this.profitMargin = requireProfitMargin(profitMargin);
        this.expiresOn = Objects.requireNonNull(expiresOn, "expiresOn must not be null");
        this.lines = copyLines(lines);
        this.hardwares = copyHardwares(hardwares);
    }

    public static StandaloneEstimate create(
            StandaloneEstimateId estimateId,
            String customerName,
            BigDecimal wasteFactor,
            BigDecimal estimatedHours,
            BigDecimal hourlyRate,
            BigDecimal machineRate,
            BigDecimal profitMargin,
            LocalDate expiresOn,
            List<StandaloneEstimateLine> lines,
            List<StandaloneEstimateHardware> hardwares) {
        return restore(
                estimateId, customerName, wasteFactor, estimatedHours, hourlyRate,
                machineRate, profitMargin, expiresOn, lines, hardwares);
    }

    public static StandaloneEstimate create(
            String customerName,
            BigDecimal wasteFactor,
            BigDecimal estimatedHours,
            BigDecimal hourlyRate,
            BigDecimal machineRate,
            BigDecimal profitMargin,
            LocalDate expiresOn,
            List<StandaloneEstimateLine> lines,
            List<StandaloneEstimateHardware> hardwares) {
        return create(
                new StandaloneEstimateId(UUID.randomUUID().toString()),
                customerName, wasteFactor, estimatedHours, hourlyRate, machineRate,
                profitMargin, expiresOn, lines, hardwares);
    }

    public static StandaloneEstimate restore(
            StandaloneEstimateId estimateId,
            String customerName,
            BigDecimal wasteFactor,
            BigDecimal estimatedHours,
            BigDecimal hourlyRate,
            BigDecimal machineRate,
            BigDecimal profitMargin,
            LocalDate expiresOn,
            List<StandaloneEstimateLine> lines,
            List<StandaloneEstimateHardware> hardwares) {
        return new StandaloneEstimate(
                estimateId, customerName, wasteFactor, estimatedHours, hourlyRate,
                machineRate, profitMargin, expiresOn, lines, hardwares);
    }

    public StandaloneEstimateId getEstimateId() {
        return estimateId;
    }

    public StandaloneEstimateId getId() {
        return estimateId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getName() {
        return customerName;
    }

    public BigDecimal getWasteFactor() {
        return wasteFactor;
    }

    public BigDecimal getEstimatedHours() {
        return estimatedHours;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public BigDecimal getMachineRate() {
        return machineRate;
    }

    public BigDecimal getProfitMargin() {
        return profitMargin;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public List<StandaloneEstimateLine> getLines() {
        return lines;
    }

    public List<StandaloneEstimateLine> getPieces() {
        return lines;
    }

    public List<StandaloneEstimateHardware> getHardwares() {
        return hardwares;
    }

    public StandaloneEstimate replaceContent(
            String updatedCustomerName,
            BigDecimal updatedWasteFactor,
            BigDecimal updatedEstimatedHours,
            BigDecimal updatedHourlyRate,
            BigDecimal updatedMachineRate,
            BigDecimal updatedProfitMargin,
            List<StandaloneEstimateLine> updatedLines,
            List<StandaloneEstimateHardware> updatedHardwares) {
        StandaloneEstimate replacement = new StandaloneEstimate(
                estimateId, updatedCustomerName, updatedWasteFactor, updatedEstimatedHours,
                updatedHourlyRate, updatedMachineRate, updatedProfitMargin, expiresOn,
                updatedLines, updatedHardwares);
        return hasRealChange(replacement) ? replacement : this;
    }

    public StandaloneEstimate addLine(StandaloneEstimateLine line) {
        Objects.requireNonNull(line, "line must not be null");
        ensureUniqueLineId(line, lines);
        List<StandaloneEstimateLine> updated = new ArrayList<>(lines);
        updated.add(line);
        return copyWithLines(updated);
    }

    public StandaloneEstimate replaceLine(StandaloneEstimateLine line) {
        Objects.requireNonNull(line, "line must not be null");
        List<StandaloneEstimateLine> updated = new ArrayList<>(lines);
        int index = indexOf(line.getLineId(), updated);
        if (index < 0) {
            throw new IllegalArgumentException("Estimate line does not exist");
        }
        if (updated.get(index).equals(line)) {
            return this;
        }
        updated.set(index, line);
        return copyWithLines(updated);
    }

    public StandaloneEstimate removeLine(StandaloneEstimateLineId lineId) {
        Objects.requireNonNull(lineId, "lineId must not be null");
        List<StandaloneEstimateLine> updated = new ArrayList<>(lines);
        int index = indexOf(lineId, updated);
        if (index < 0) {
            throw new IllegalArgumentException("Estimate line does not exist");
        }
        updated.remove(index);
        return copyWithLines(updated);
    }

    public StandaloneEstimate replaceHardwares(
            List<StandaloneEstimateHardware> updatedHardwares) {
        List<StandaloneEstimateHardware> copied = copyHardwares(updatedHardwares);
        if (sameHardwares(copied, hardwares)) {
            return this;
        }
        return copyWithHardwares(copied);
    }

    public StandaloneEstimate replaceExpiresOn(LocalDate updatedExpiresOn) {
        Objects.requireNonNull(updatedExpiresOn, "expiresOn must not be null");
        if (expiresOn.equals(updatedExpiresOn)) {
            return this;
        }
        return copy(updatedExpiresOn);
    }

    public StandaloneEstimate withExpiresOn(LocalDate updatedExpiresOn) {
        return replaceExpiresOn(updatedExpiresOn);
    }

    public static LocalDate suggestedExpiresOn(LocalDate today) {
        Objects.requireNonNull(today, "today must not be null");
        return today.plusDays(15);
    }

    public boolean isExpired(LocalDate today) {
        Objects.requireNonNull(today, "today must not be null");
        return expiresOn.isBefore(today);
    }

    public boolean hasExpired(LocalDate today) {
        return isExpired(today);
    }

    public boolean hasRealChange(StandaloneEstimate other) {
        Objects.requireNonNull(other, "other must not be null");
        return !sameOptionalText(customerName, other.customerName)
                || !sameNumber(wasteFactor, other.wasteFactor)
                || !sameNumber(estimatedHours, other.estimatedHours)
                || !sameNumber(hourlyRate, other.hourlyRate)
                || !sameNumber(machineRate, other.machineRate)
                || !sameNumber(profitMargin, other.profitMargin)
                || !sameLines(lines, other.lines)
                || !sameHardwares(hardwares, other.hardwares);
    }

    public static boolean hasRealChange(
            StandaloneEstimate first, StandaloneEstimate second) {
        Objects.requireNonNull(first, "first must not be null");
        Objects.requireNonNull(second, "second must not be null");
        return first.hasRealChange(second);
    }

    private StandaloneEstimate copyWithLines(List<StandaloneEstimateLine> updatedLines) {
        return new StandaloneEstimate(
                estimateId, customerName, wasteFactor, estimatedHours, hourlyRate,
                machineRate, profitMargin, expiresOn, updatedLines, hardwares);
    }

    private StandaloneEstimate copyWithHardwares(
            List<StandaloneEstimateHardware> updatedHardwares) {
        return new StandaloneEstimate(
                estimateId, customerName, wasteFactor, estimatedHours, hourlyRate,
                machineRate, profitMargin, expiresOn, lines, updatedHardwares);
    }

    private StandaloneEstimate copy(LocalDate updatedExpiresOn) {
        return new StandaloneEstimate(
                estimateId, customerName, wasteFactor, estimatedHours, hourlyRate,
                machineRate, profitMargin, updatedExpiresOn, lines, hardwares);
    }

    private static List<StandaloneEstimateLine> copyLines(
            List<StandaloneEstimateLine> values) {
        Objects.requireNonNull(values, "lines must not be null");
        List<StandaloneEstimateLine> copied = new ArrayList<>(values.size());
        for (StandaloneEstimateLine line : values) {
            Objects.requireNonNull(line, "lines must not contain null");
            ensureUniqueLineId(line, copied);
            copied.add(line);
        }
        return List.copyOf(copied);
    }

    private static List<StandaloneEstimateHardware> copyHardwares(
            List<StandaloneEstimateHardware> values) {
        Objects.requireNonNull(values, "hardwares must not be null");
        List<StandaloneEstimateHardware> copied = new ArrayList<>(values.size());
        for (StandaloneEstimateHardware hardware : values) {
            Objects.requireNonNull(hardware, "hardwares must not contain null");
            copied.add(hardware);
        }
        return List.copyOf(copied);
    }

    private static void ensureUniqueLineId(
            StandaloneEstimateLine line, List<StandaloneEstimateLine> existing) {
        if (indexOf(line.getLineId(), existing) >= 0) {
            throw new IllegalArgumentException("Estimate line IDs must be unique");
        }
    }

    private static int indexOf(
            StandaloneEstimateLineId lineId, List<StandaloneEstimateLine> values) {
        for (int index = 0; index < values.size(); index++) {
            if (values.get(index).getLineId().equals(lineId)) {
                return index;
            }
        }
        return -1;
    }

    private static boolean sameLines(
            List<StandaloneEstimateLine> first,
            List<StandaloneEstimateLine> second) {
        if (first.size() != second.size()) {
            return false;
        }
        for (int index = 0; index < first.size(); index++) {
            if (!first.get(index).equals(second.get(index))) {
                return false;
            }
        }
        return true;
    }

    private static boolean sameHardwares(
            List<StandaloneEstimateHardware> first,
            List<StandaloneEstimateHardware> second) {
        if (first.size() != second.size()) {
            return false;
        }
        boolean[] matched = new boolean[second.size()];
        for (StandaloneEstimateHardware hardware : first) {
            int match = -1;
            for (int index = 0; index < second.size(); index++) {
                if (!matched[index] && hardware.equals(second.get(index))) {
                    match = index;
                    break;
                }
            }
            if (match < 0) {
                return false;
            }
            matched[match] = true;
        }
        return true;
    }

    private static boolean sameNumber(BigDecimal first, BigDecimal second) {
        return first.compareTo(second) == 0;
    }

    private static boolean sameOptionalText(String first, String second) {
        return Objects.equals(first, second);
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() < 0) {
            throw new IllegalArgumentException(field + " must not be negative");
        }
        return value;
    }

    private static BigDecimal requireProfitMargin(BigDecimal value) {
        Objects.requireNonNull(value, "profitMargin must not be null");
        if (value.signum() < 0
                || value.compareTo(BigDecimal.valueOf(100)) >= 0) {
            throw new IllegalArgumentException(
                    "profitMargin must be non-negative and less than 100");
        }
        return value;
    }

    private static String requireOptionalText(String value, String field) {
        if (value == null) {
            return null;
        }
        return requireText(value, field);
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}

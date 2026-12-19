package com.woodlogix.application.standalone;

import com.woodlogix.application.edgebanding.EdgeBandingCatalogPort;
import com.woodlogix.application.hardware.HardwareCatalogPort;
import com.woodlogix.application.material.MaterialCatalogPort;
import com.woodlogix.application.transaction.TransactionPort;
import com.woodlogix.core.model.StandaloneEstimate;
import com.woodlogix.core.model.StandaloneEstimateHardware;
import com.woodlogix.core.model.StandaloneEstimateId;
import com.woodlogix.core.model.StandaloneEstimateLine;
import com.woodlogix.core.model.StandaloneEstimateLineId;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class StandaloneEstimateManagement {
    private final StandaloneEstimatePersistencePort estimates;
    private final MaterialCatalogPort materials;
    private final EdgeBandingCatalogPort edgeBandings;
    private final HardwareCatalogPort hardwares;
    private final TransactionPort transactions;
    private final Clock clock;

    public StandaloneEstimateManagement(
            StandaloneEstimatePersistencePort estimates,
            MaterialCatalogPort materials,
            EdgeBandingCatalogPort edgeBandings,
            HardwareCatalogPort hardwares,
            TransactionPort transactions,
            Clock clock) {
        this.estimates = Objects.requireNonNull(estimates);
        this.materials = Objects.requireNonNull(materials);
        this.edgeBandings = Objects.requireNonNull(edgeBandings);
        this.hardwares = Objects.requireNonNull(hardwares);
        this.transactions = Objects.requireNonNull(transactions);
        this.clock = Objects.requireNonNull(clock);
    }

    public StandaloneEstimateRecord create(CreateStandaloneEstimateInput input) {
        Objects.requireNonNull(input, "input must not be null");
        return transactions.executeWithResult(() -> {
            validateInputReferences(input.lines(), input.hardwares());
            validateInput(input.lines(), input.hardwares());
            LocalDate today = LocalDate.now(clock);
            LocalDate expiresOn = input.expiresOn() == null ? today.plusDays(15) : input.expiresOn();
            StandaloneEstimate estimate = new StandaloneEstimate(
                    new StandaloneEstimateId(UUID.randomUUID().toString()),
                    input.customerName(),
                    input.wasteFactor(),
                    input.estimatedHours(),
                    input.hourlyRate(),
                    input.machineRate(),
                    input.profitMargin(),
                    expiresOn,
                    toLines(input.lines()),
                    toHardwares(input.hardwares()));
            return estimates.saveNew(estimate);
        });
    }

    public List<StandaloneEstimateRow> findAllValid() {
        LocalDate today = LocalDate.now(clock);
        return transactions.executeReadOnly(() -> estimates.findAllValid(today).stream()
                .map(record -> record.estimate())
                .filter(estimate -> !estimate.getExpiresOn().isBefore(today))
                .map(this::toRow)
                .toList());
    }

    public StandaloneEstimateRecord findById(StandaloneEstimateId id) {
        Objects.requireNonNull(id, "id must not be null");
        LocalDate today = LocalDate.now(clock);
        return transactions.executeReadOnly(() -> {
            StandaloneEstimateRecord record = estimates.findById(id)
                    .orElseThrow(StandaloneEstimateNotFoundException::new);
            rejectExpired(record.estimate(), today);
            return record;
        });
    }

    public StandaloneEstimateRecord update(
            StandaloneEstimateId id,
            UpdateStandaloneEstimateInput input) {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(input, "input must not be null");
        LocalDate today = LocalDate.now(clock);
        return transactions.executeWithResult(() -> {
            StandaloneEstimate current = estimates.findById(id)
                    .orElseThrow(StandaloneEstimateNotFoundException::new)
                    .estimate();
            rejectExpired(current, today);
            validateInputReferences(input.lines(), input.hardwares());
            validateInput(input.lines(), input.hardwares());

            StandaloneEstimate received = new StandaloneEstimate(
                    current.getId(),
                    input.customerName(),
                    input.wasteFactor(),
                    input.estimatedHours(),
                    input.hourlyRate(),
                    input.machineRate(),
                    input.profitMargin(),
                    current.getExpiresOn(),
                    toLines(input.lines(), current.getLines()),
                    toHardwares(input.hardwares()));

            if (!current.hasRealChange(received)) {
                return new StandaloneEstimateRecord(current);
            }

            LocalDate expiresOn = input.expiresOn() == null
                    ? today.plusDays(15)
                    : input.expiresOn();
            StandaloneEstimate renewed = new StandaloneEstimate(
                    current.getId(),
                    input.customerName(),
                    input.wasteFactor(),
                    input.estimatedHours(),
                    input.hourlyRate(),
                    input.machineRate(),
                    input.profitMargin(),
                    expiresOn,
                    received.getLines(),
                    toHardwares(input.hardwares()));
            return estimates.update(renewed);
        });
    }

    public void delete(StandaloneEstimateId id) {
        Objects.requireNonNull(id, "id must not be null");
        transactions.execute(() -> {
            if (!estimates.deleteById(id)) {
                throw new StandaloneEstimateNotFoundException();
            }
        });
    }

    public int deleteExpired() {
        LocalDate today = LocalDate.now(clock);
        return transactions.executeWithResult(() -> estimates.deleteExpired(today));
    }

    public LocalDate suggestedExpiresOn() {
        return StandaloneEstimate.suggestedExpiresOn(LocalDate.now(clock));
    }

    private void validateInput(
            List<StandaloneEstimateLineInput> lines,
            List<StandaloneEstimateHardwareInput> hardwares) {
        for (StandaloneEstimateLineInput line : lines) {
            if (line.name().isBlank()) {
                throw new IllegalArgumentException("line name must not be blank");
            }
            if (line.lengthMm().signum() <= 0 || line.widthMm().signum() <= 0) {
                throw new IllegalArgumentException("line dimensions must be positive");
            }
            if (line.quantity() <= 0) {
                throw new IllegalArgumentException("line quantity must be positive");
            }
        }
        for (StandaloneEstimateHardwareInput hardware : hardwares) {
            if (hardware.quantity() <= 0) {
                throw new IllegalArgumentException("hardware quantity must be positive");
            }
        }
    }

    private void validateInputReferences(
            List<StandaloneEstimateLineInput> lines,
            List<StandaloneEstimateHardwareInput> hardwareInputs) {
        for (StandaloneEstimateLineInput line : lines) {
            if (!materials.exists(line.materialId())) {
                throw new StandaloneEstimateReferenceNotFoundException(
                        "Material not found: " + line.materialId());
            }
            if ((line.edgeTop() || line.edgeBottom()
                    || line.edgeLeft() || line.edgeRight())
                    && (line.edgeBandingId() == null
                    || line.edgeBandingId().isBlank())) {
                throw new StandaloneEstimateReferenceNotFoundException(
                        "Edge banding is required");
            }
            if (line.edgeBandingId() != null
                    && !line.edgeBandingId().isBlank()
                    && !edgeBandings.exists(line.edgeBandingId())) {
                throw new StandaloneEstimateReferenceNotFoundException(
                        "Edge banding not found: " + line.edgeBandingId());
            }
        }
        for (StandaloneEstimateHardwareInput hardware : hardwareInputs) {
            if (!hardwares.exists(hardware.hardwareId())) {
                throw new StandaloneEstimateReferenceNotFoundException(
                        "Hardware not found: " + hardware.hardwareId());
            }
        }
    }

    private List<StandaloneEstimateLine> toLines(List<StandaloneEstimateLineInput> inputs) {
        List<StandaloneEstimateLine> lines = new ArrayList<>();
        for (StandaloneEstimateLineInput input : inputs) {
            lines.add(new StandaloneEstimateLine(
                    new StandaloneEstimateLineId(UUID.randomUUID().toString()),
                    input.name(),
                    input.lengthMm(),
                    input.widthMm(),
                    input.quantity(),
                    input.materialId(),
                    input.edgeBandingId(),
                    input.edgeTop(),
                    input.edgeBottom(),
                    input.edgeLeft(),
                    input.edgeRight()));
        }
        return List.copyOf(lines);
    }

    private List<StandaloneEstimateLine> toLines(
            List<StandaloneEstimateLineInput> inputs,
            List<StandaloneEstimateLine> existingLines) {
        List<StandaloneEstimateLine> lines = new ArrayList<>();
        for (StandaloneEstimateLineInput input : inputs) {
            StandaloneEstimateLineId lineId;
            if (input.lineId() == null) {
                lineId = new StandaloneEstimateLineId(UUID.randomUUID().toString());
            } else {
                if (input.lineId().getValue().isBlank()) {
                    throw new IllegalArgumentException("lineId must not be blank");
                }
                StandaloneEstimateLine existing = findExistingLine(
                        existingLines, input.lineId());
                if (existing == null) {
                    throw new IllegalArgumentException("Estimate line does not exist");
                }
                lineId = existing.getLineId();
            }
            lines.add(new StandaloneEstimateLine(
                    lineId,
                    input.name(),
                    input.lengthMm(),
                    input.widthMm(),
                    input.quantity(),
                    input.materialId(),
                    input.edgeBandingId(),
                    input.edgeTop(),
                    input.edgeBottom(),
                    input.edgeLeft(),
                    input.edgeRight()));
        }
        return List.copyOf(lines);
    }

    private StandaloneEstimateLine findExistingLine(
            List<StandaloneEstimateLine> existingLines,
            StandaloneEstimateLineId lineId) {
        for (StandaloneEstimateLine line : existingLines) {
            if (line.getLineId().equals(lineId)) {
                return line;
            }
        }
        return null;
    }

    private static List<StandaloneEstimateHardware> toHardwares(
            List<StandaloneEstimateHardwareInput> inputs) {
        List<StandaloneEstimateHardware> result = new ArrayList<>();
        for (StandaloneEstimateHardwareInput input : inputs) {
            result.add(new StandaloneEstimateHardware(
                    input.hardwareId(), input.quantity()));
        }
        return List.copyOf(result);
    }

    private void rejectExpired(StandaloneEstimate estimate, LocalDate today) {
        if (estimate.isExpired(today)) {
            throw new StandaloneEstimateExpiredException();
        }
    }

    private StandaloneEstimateRow toRow(StandaloneEstimate estimate) {
        List<StandaloneEstimateLineRow> lineRows = new ArrayList<>();
        for (StandaloneEstimateLine line : estimate.getLines()) {
            lineRows.add(new StandaloneEstimateLineRow(
                    line.getLineId(),
                    line.getName(),
                    line.getLength(),
                    line.getWidth(),
                    line.getQuantity(),
                    line.getMaterialId(),
                    line.getEdgeBandingId(),
                    line.isEdgeTop(),
                    line.isEdgeBottom(),
                    line.isEdgeLeft(),
                    line.isEdgeRight()));
        }
        List<StandaloneEstimateHardwareRow> hardwareRows = new ArrayList<>();
        for (StandaloneEstimateHardware hardware : estimate.getHardwares()) {
            hardwareRows.add(new StandaloneEstimateHardwareRow(
                    hardware.getHardwareId(), hardware.getQuantity()));
        }
        return new StandaloneEstimateRow(
                estimate.getId(),
                estimate.getCustomerName(),
                estimate.getWasteFactor(),
                estimate.getEstimatedHours(),
                estimate.getHourlyRate(),
                estimate.getMachineRate(),
                estimate.getProfitMargin(),
                estimate.getExpiresOn(),
                List.copyOf(lineRows),
                List.copyOf(hardwareRows));
    }
}

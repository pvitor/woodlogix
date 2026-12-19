package com.woodlogix.server.persistence;

import com.woodlogix.application.standalone.StandaloneEstimateNotFoundException;
import com.woodlogix.application.standalone.StandaloneEstimatePersistencePort;
import com.woodlogix.application.standalone.StandaloneEstimateRecord;
import com.woodlogix.application.standalone.StandaloneEstimateReferenceNotFoundException;
import com.woodlogix.core.model.StandaloneEstimate;
import com.woodlogix.core.model.StandaloneEstimateHardware;
import com.woodlogix.core.model.StandaloneEstimateId;
import com.woodlogix.core.model.StandaloneEstimateLine;
import com.woodlogix.core.model.StandaloneEstimateLineId;
import com.woodlogix.server.persistence.entity.EdgeBandingEntity;
import com.woodlogix.server.persistence.entity.HardwareEntity;
import com.woodlogix.server.persistence.entity.MaterialEntity;
import com.woodlogix.server.persistence.entity.StandaloneEstimateEntity;
import com.woodlogix.server.persistence.entity.StandaloneEstimateHardwareEntity;
import com.woodlogix.server.persistence.entity.StandaloneEstimateLineEntity;
import com.woodlogix.server.persistence.repository.EdgeBandingRepository;
import com.woodlogix.server.persistence.repository.HardwareRepository;
import com.woodlogix.server.persistence.repository.MaterialRepository;
import com.woodlogix.server.persistence.repository.StandaloneEstimateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Transactional
public class StandaloneEstimatePersistenceAdapter
        implements StandaloneEstimatePersistencePort {
    private final StandaloneEstimateRepository estimates;
    private final MaterialRepository materials;
    private final EdgeBandingRepository edgeBandings;
    private final HardwareRepository hardwares;

    @Override
    public StandaloneEstimateRecord saveNew(StandaloneEstimate estimate) {
        if (estimates.existsById(estimate.getId().getValue())) {
            throw new IllegalStateException(
                    "Standalone estimate already exists: " + estimate.getId());
        }
        StandaloneEstimateEntity entity = new StandaloneEstimateEntity(
                estimate.getId().getValue(),
                estimate.getCustomerName(),
                estimate.getWasteFactor(),
                estimate.getEstimatedHours(),
                estimate.getHourlyRate(),
                estimate.getMachineRate(),
                estimate.getProfitMargin(),
                estimate.getExpiresOn());
        replaceChildren(entity, estimate);
        return toRecord(estimates.saveAndFlush(entity));
    }

    @Override
    public StandaloneEstimateRecord update(StandaloneEstimate estimate) {
        StandaloneEstimateEntity entity = estimates.findById(
                        estimate.getId().getValue())
                .orElseThrow(StandaloneEstimateNotFoundException::new);
        entity.update(
                estimate.getCustomerName(),
                estimate.getWasteFactor(),
                estimate.getEstimatedHours(),
                estimate.getHourlyRate(),
                estimate.getMachineRate(),
                estimate.getProfitMargin(),
                estimate.getExpiresOn());
        entity.stageLinePositionsForReplacement();
        estimates.flush();
        replaceChildren(entity, estimate);
        return toRecord(estimates.saveAndFlush(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StandaloneEstimateRecord> findById(StandaloneEstimateId id) {
        return estimates.findById(id.getValue()).map(this::toRecord);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StandaloneEstimateRecord> findAllValid(LocalDate today) {
        return estimates
                .findByExpiresOnGreaterThanEqualOrderByExpiresOnAscIdAsc(today)
                .stream()
                .map(this::toRecord)
                .toList();
    }

    @Override
    public boolean deleteById(StandaloneEstimateId id) {
        Optional<StandaloneEstimateEntity> entity = estimates.findById(id.getValue());
        if (entity.isEmpty()) {
            return false;
        }
        estimates.delete(entity.get());
        estimates.flush();
        return true;
    }

    @Override
    public int deleteExpired(LocalDate today) {
        return estimates.deleteExpired(today);
    }

    private void replaceChildren(
            StandaloneEstimateEntity entity, StandaloneEstimate estimate) {
        List<StandaloneEstimateLineEntity> lines = new ArrayList<>();
        List<StandaloneEstimateLine> domainLines = estimate.getLines();
        for (int position = 0; position < domainLines.size(); position++) {
            lines.add(toEntity(domainLines.get(position), position));
        }
        List<StandaloneEstimateHardwareEntity> hardwareUsages = estimate.getHardwares()
                .stream()
                .map(this::toEntity)
                .toList();
        entity.replaceLines(lines);
        entity.replaceHardwares(hardwareUsages);
    }

    private StandaloneEstimateLineEntity toEntity(
            StandaloneEstimateLine line, int position) {
        MaterialEntity material = materials.findById(line.getMaterialId())
                .orElseThrow(() -> new StandaloneEstimateReferenceNotFoundException(
                        "Material not found: " + line.getMaterialId()));
        EdgeBandingEntity edgeBanding = line.getEdgeBandingId() == null
                ? null
                : edgeBandings.findById(line.getEdgeBandingId())
                .orElseThrow(() -> new StandaloneEstimateReferenceNotFoundException(
                        "Edge banding not found: " + line.getEdgeBandingId()));
        return new StandaloneEstimateLineEntity(
                line.getLineId().getValue(),
                position,
                line.getName(),
                line.getLength(),
                line.getWidth(),
                line.getQuantity(),
                material,
                edgeBanding,
                line.isEdgeTop(),
                line.isEdgeBottom(),
                line.isEdgeLeft(),
                line.isEdgeRight());
    }

    private StandaloneEstimateHardwareEntity toEntity(
            StandaloneEstimateHardware hardware) {
        HardwareEntity entity = hardwares.findById(hardware.getHardwareId())
                .orElseThrow(() -> new StandaloneEstimateReferenceNotFoundException(
                        "Hardware not found: " + hardware.getHardwareId()));
        return new StandaloneEstimateHardwareEntity(entity, hardware.getQuantity());
    }

    private StandaloneEstimateRecord toRecord(StandaloneEstimateEntity entity) {
        List<StandaloneEstimateLineEntity> lines = entity.getLines().stream()
                .sorted(Comparator.comparingInt(StandaloneEstimateLineEntity::getPosition))
                .toList();
        List<StandaloneEstimateLine> domainLines = new ArrayList<>();
        for (int index = 0; index < lines.size(); index++) {
            StandaloneEstimateLineEntity line = lines.get(index);
            if (line.getPosition() != index) {
                throw new IllegalStateException(
                        "Standalone estimate line positions must be contiguous");
            }
            domainLines.add(toLineDomain(line));
        }
        List<StandaloneEstimateHardware> domainHardwares = entity.getHardwares().stream()
                .map(StandaloneEstimatePersistenceAdapter::toHardwareDomain)
                .toList();
        return new StandaloneEstimateRecord(new StandaloneEstimate(
                new StandaloneEstimateId(entity.getId()),
                entity.getCustomerName(),
                entity.getWasteFactor(),
                entity.getEstimatedHours(),
                entity.getHourlyRate(),
                entity.getMachineRate(),
                entity.getProfitMargin(),
                entity.getExpiresOn(),
                domainLines,
                domainHardwares));
    }

    private static StandaloneEstimateLine toLineDomain(StandaloneEstimateLineEntity entity) {
        return new StandaloneEstimateLine(
                new StandaloneEstimateLineId(entity.getId()),
                entity.getName(),
                entity.getLengthMm(),
                entity.getWidthMm(),
                entity.getQuantity(),
                entity.getMaterial().getId(),
                entity.getEdgeBanding() == null ? null : entity.getEdgeBanding().getId(),
                entity.isEdgeTop(),
                entity.isEdgeBottom(),
                entity.isEdgeLeft(),
                entity.isEdgeRight());
    }

    private static StandaloneEstimateHardware toHardwareDomain(
            StandaloneEstimateHardwareEntity entity) {
        return new StandaloneEstimateHardware(
                entity.getHardware().getId(), entity.getQuantity());
    }
}

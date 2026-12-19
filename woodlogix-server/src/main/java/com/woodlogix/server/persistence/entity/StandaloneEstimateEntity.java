package com.woodlogix.server.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "standalone_estimates")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StandaloneEstimateEntity {
    @Id
    @Column(nullable = false, length = 100)
    private String id;

    @Column(name = "customer_name")
    private String customerName;

    @Convert(converter = ProposalBigDecimalConverter.class)
    @Column(name = "waste_factor", nullable = false, columnDefinition = "TEXT")
    private BigDecimal wasteFactor;

    @Convert(converter = ProposalBigDecimalConverter.class)
    @Column(name = "estimated_hours", nullable = false, columnDefinition = "TEXT")
    private BigDecimal estimatedHours;

    @Convert(converter = ProposalBigDecimalConverter.class)
    @Column(name = "hourly_rate", nullable = false, columnDefinition = "TEXT")
    private BigDecimal hourlyRate;

    @Convert(converter = ProposalBigDecimalConverter.class)
    @Column(name = "machine_rate", nullable = false, columnDefinition = "TEXT")
    private BigDecimal machineRate;

    @Convert(converter = ProposalBigDecimalConverter.class)
    @Column(name = "profit_margin", nullable = false, columnDefinition = "TEXT")
    private BigDecimal profitMargin;

    @Column(name = "expires_on", nullable = false)
    private LocalDate expiresOn;

    @OneToMany(
            mappedBy = "estimate",
            cascade = CascadeType.ALL,
            orphanRemoval = true)
    @OrderBy("position ASC")
    private List<StandaloneEstimateLineEntity> lines = new ArrayList<>();

    @OneToMany(
            mappedBy = "estimate",
            cascade = CascadeType.ALL,
            orphanRemoval = true)
    @OrderBy("id ASC")
    private List<StandaloneEstimateHardwareEntity> hardwares = new ArrayList<>();

    public StandaloneEstimateEntity(
            String id,
            String customerName,
            BigDecimal wasteFactor,
            BigDecimal estimatedHours,
            BigDecimal hourlyRate,
            BigDecimal machineRate,
            BigDecimal profitMargin,
            LocalDate expiresOn) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        update(
                customerName, wasteFactor, estimatedHours,
                hourlyRate, machineRate, profitMargin, expiresOn);
    }

    public void update(
            String customerName,
            BigDecimal wasteFactor,
            BigDecimal estimatedHours,
            BigDecimal hourlyRate,
            BigDecimal machineRate,
            BigDecimal profitMargin,
            LocalDate expiresOn) {
        this.customerName = customerName;
        this.wasteFactor = Objects.requireNonNull(
                wasteFactor, "wasteFactor must not be null");
        this.estimatedHours = Objects.requireNonNull(
                estimatedHours, "estimatedHours must not be null");
        this.hourlyRate = Objects.requireNonNull(
                hourlyRate, "hourlyRate must not be null");
        this.machineRate = Objects.requireNonNull(
                machineRate, "machineRate must not be null");
        this.profitMargin = Objects.requireNonNull(
                profitMargin, "profitMargin must not be null");
        this.expiresOn = Objects.requireNonNull(
                expiresOn, "expiresOn must not be null");
    }

    public void replaceLines(List<StandaloneEstimateLineEntity> replacements) {
        Objects.requireNonNull(replacements, "replacements must not be null");
        Set<String> replacementIds = replacements.stream()
                .map(StandaloneEstimateLineEntity::getId)
                .collect(Collectors.toSet());
        lines.removeIf(line -> !replacementIds.contains(line.getId()));

        Map<String, StandaloneEstimateLineEntity> existing = new HashMap<>();
        for (StandaloneEstimateLineEntity line : lines) {
            existing.put(line.getId(), line);
        }
        for (StandaloneEstimateLineEntity replacement : replacements) {
            StandaloneEstimateLineEntity current = existing.get(replacement.getId());
            if (current == null) {
                replacement.attachTo(this);
                lines.add(replacement);
            } else {
                current.updateFrom(replacement);
            }
        }
    }

    public void stageLinePositionsForReplacement() {
        int offset = lines.size() + 1;
        for (int index = 0; index < lines.size(); index++) {
            lines.get(index).moveToPosition(offset + index);
        }
    }

    public void replaceHardwares(List<StandaloneEstimateHardwareEntity> replacements) {
        Objects.requireNonNull(replacements, "replacements must not be null");
        hardwares.clear();
        for (StandaloneEstimateHardwareEntity hardware : replacements) {
            hardware.attachTo(this);
            hardwares.add(hardware);
        }
    }
}

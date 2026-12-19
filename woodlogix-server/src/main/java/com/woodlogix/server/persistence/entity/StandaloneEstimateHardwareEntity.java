package com.woodlogix.server.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "standalone_estimate_hardwares")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StandaloneEstimateHardwareEntity {
    @Id
    @Column(nullable = false, length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estimate_id", nullable = false)
    private StandaloneEstimateEntity estimate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hardware_id", nullable = false)
    private HardwareEntity hardware;

    @Column(nullable = false)
    private int quantity;

    public StandaloneEstimateHardwareEntity(HardwareEntity hardware, int quantity) {
        this.id = UUID.randomUUID().toString();
        this.hardware = Objects.requireNonNull(hardware, "hardware must not be null");
        this.quantity = quantity;
    }

    void attachTo(StandaloneEstimateEntity estimate) {
        this.estimate = Objects.requireNonNull(estimate, "estimate must not be null");
    }
}

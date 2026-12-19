package com.woodlogix.server.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Objects;

@Entity
@Table(name = "standalone_estimate_lines")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StandaloneEstimateLineEntity {
    @Id
    @Column(nullable = false, length = 100)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estimate_id", nullable = false)
    private StandaloneEstimateEntity estimate;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private String name;

    @Convert(converter = ProposalBigDecimalConverter.class)
    @Column(name = "length_mm", nullable = false, columnDefinition = "TEXT")
    private BigDecimal lengthMm;

    @Convert(converter = ProposalBigDecimalConverter.class)
    @Column(name = "width_mm", nullable = false, columnDefinition = "TEXT")
    private BigDecimal widthMm;

    @Column(nullable = false)
    private int quantity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private MaterialEntity material;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "edge_banding_id")
    private EdgeBandingEntity edgeBanding;

    @Column(name = "edge_top", nullable = false)
    private boolean edgeTop;

    @Column(name = "edge_bottom", nullable = false)
    private boolean edgeBottom;

    @Column(name = "edge_left", nullable = false)
    private boolean edgeLeft;

    @Column(name = "edge_right", nullable = false)
    private boolean edgeRight;

    public StandaloneEstimateLineEntity(
            String id,
            int position,
            String name,
            BigDecimal lengthMm,
            BigDecimal widthMm,
            int quantity,
            MaterialEntity material,
            EdgeBandingEntity edgeBanding,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        update(
                position, name, lengthMm, widthMm, quantity, material, edgeBanding,
                edgeTop, edgeBottom, edgeLeft, edgeRight);
    }

    void attachTo(StandaloneEstimateEntity estimate) {
        this.estimate = Objects.requireNonNull(estimate, "estimate must not be null");
    }

    void updateFrom(StandaloneEstimateLineEntity replacement) {
        update(
                replacement.position,
                replacement.name,
                replacement.lengthMm,
                replacement.widthMm,
                replacement.quantity,
                replacement.material,
                replacement.edgeBanding,
                replacement.edgeTop,
                replacement.edgeBottom,
                replacement.edgeLeft,
                replacement.edgeRight);
    }

    void moveToPosition(int position) {
        this.position = position;
    }

    private void update(
            int position,
            String name,
            BigDecimal lengthMm,
            BigDecimal widthMm,
            int quantity,
            MaterialEntity material,
            EdgeBandingEntity edgeBanding,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight) {
        this.position = position;
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.lengthMm = Objects.requireNonNull(lengthMm, "lengthMm must not be null");
        this.widthMm = Objects.requireNonNull(widthMm, "widthMm must not be null");
        this.quantity = quantity;
        this.material = Objects.requireNonNull(material, "material must not be null");
        this.edgeBanding = edgeBanding;
        this.edgeTop = edgeTop;
        this.edgeBottom = edgeBottom;
        this.edgeLeft = edgeLeft;
        this.edgeRight = edgeRight;
    }
}

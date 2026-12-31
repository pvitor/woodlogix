package com.woodlogix.core.model;

import lombok.Getter;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Objects;

@Getter
public final class FurnitureSolidComponent {
    private final String id;
    private final String description;
    private final BigInteger lengthMm;
    private final BigInteger widthMm;
    private final BigInteger heightMm;
    private final int quantity;
    private final FurnitureTechnicalStatus technicalStatus;
    private final FurnitureCommercialStatus commercialStatus;

    public FurnitureSolidComponent(
            String id,
            String description,
            BigInteger lengthMm,
            BigInteger widthMm,
            BigInteger heightMm,
            int quantity,
            FurnitureTechnicalStatus technicalStatus,
            FurnitureCommercialStatus commercialStatus) {
        this.id = requireText(id, "id");
        this.description = requireText(description, "description");
        this.lengthMm = requirePositive(lengthMm, "lengthMm");
        this.widthMm = requirePositive(widthMm, "widthMm");
        this.heightMm = requirePositive(heightMm, "heightMm");
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        this.quantity = quantity;
        this.technicalStatus = Objects.requireNonNull(
                technicalStatus, "technicalStatus must not be null");
        this.commercialStatus = Objects.requireNonNull(
                commercialStatus, "commercialStatus must not be null");
        if (technicalStatus != FurnitureTechnicalStatus.CALCULATED) {
            throw new IllegalArgumentException(
                    "Solid component volume must be calculated");
        }
        if (commercialStatus != FurnitureCommercialStatus.PRICE_PENDING) {
            throw new IllegalArgumentException(
                    "Solid component cost must remain price pending");
        }
    }

    public BigInteger getUnitVolumeMm3() {
        return lengthMm.multiply(widthMm).multiply(heightMm);
    }

    public BigInteger getTotalVolumeMm3() {
        return getUnitVolumeMm3().multiply(BigInteger.valueOf(quantity));
    }

    public BigDecimal getTotalVolumeCm3() {
        return new BigDecimal(getTotalVolumeMm3())
                .divide(BigDecimal.valueOf(1000));
    }

    public BigDecimal getTotalVolumeM3() {
        return new BigDecimal(getTotalVolumeMm3())
                .divide(BigDecimal.valueOf(1_000_000_000L));
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    private static BigInteger requirePositive(
            BigInteger value,
            String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value;
    }
}

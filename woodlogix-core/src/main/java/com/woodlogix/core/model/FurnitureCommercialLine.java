package com.woodlogix.core.model;

import lombok.Getter;

import java.util.Objects;

@Getter
public final class FurnitureCommercialLine {
    private final String id;
    private final String description;
    private final FurnitureTechnicalStatus technicalStatus;
    private final FurnitureCommercialStatus commercialStatus;
    private final Workpiece workpiece;
    private final FurniturePendingData pendingData;

    private FurnitureCommercialLine(
            String id,
            String description,
            FurnitureTechnicalStatus technicalStatus,
            FurnitureCommercialStatus commercialStatus,
            Workpiece workpiece,
            FurniturePendingData pendingData) {
        this.id = requireText(id, "id");
        this.description = requireText(description, "description");
        this.technicalStatus = Objects.requireNonNull(
                technicalStatus, "technicalStatus must not be null");
        this.commercialStatus = Objects.requireNonNull(
                commercialStatus, "commercialStatus must not be null");
        if (technicalStatus == FurnitureTechnicalStatus.PENDING) {
            this.pendingData = Objects.requireNonNull(
                    pendingData, "pendingData must not be null");
            this.workpiece = null;
            if (commercialStatus != FurnitureCommercialStatus.NOT_APPLICABLE) {
                throw new IllegalArgumentException(
                        "Pending technical lines must not have commercial cost");
            }
        } else {
            this.pendingData = null;
            this.workpiece = Objects.requireNonNull(
                    workpiece, "workpiece must not be null");
            if (commercialStatus == FurnitureCommercialStatus.NOT_APPLICABLE) {
                throw new IllegalArgumentException(
                        "Calculated and estimated lines must have commercial applicability");
            }
        }
    }

    public static FurnitureCommercialLine calculated(
            String id,
            String description,
            Workpiece workpiece,
            FurnitureCommercialStatus commercialStatus) {
        return new FurnitureCommercialLine(
                id,
                description,
                FurnitureTechnicalStatus.CALCULATED,
                commercialStatus,
                workpiece,
                null);
    }

    public static FurnitureCommercialLine estimated(
            String id,
            String description,
            Workpiece workpiece,
            FurnitureCommercialStatus commercialStatus) {
        return new FurnitureCommercialLine(
                id,
                description,
                FurnitureTechnicalStatus.ESTIMATED,
                commercialStatus,
                workpiece,
                null);
    }

    public static FurnitureCommercialLine pending(
            FurniturePendingData pendingData) {
        return new FurnitureCommercialLine(
                pendingData.name(),
                pendingData.name(),
                FurnitureTechnicalStatus.PENDING,
                FurnitureCommercialStatus.NOT_APPLICABLE,
                null,
                pendingData);
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}

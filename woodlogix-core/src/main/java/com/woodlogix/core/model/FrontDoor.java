package com.woodlogix.core.model;

import java.math.BigDecimal;
import java.util.Objects;

public final class FrontDoor {
    private final String id;
    private final FrontDoorSide side;
    private final String name;
    private final BigDecimal nominalWidthMm;
    private final BigDecimal nominalHeightMm;
    private final BigDecimal nominalThicknessMm;
    private final int quantity;
    private final Material material;

    public FrontDoor(
            String id,
            FrontDoorSide side,
            String name,
            BigDecimal nominalWidthMm,
            BigDecimal nominalHeightMm,
            BigDecimal nominalThicknessMm,
            int quantity,
            Material material) {
        this.id = requireText(id, "id");
        this.side = Objects.requireNonNull(side, "side must not be null");
        this.name = requireText(name, "name");
        this.nominalWidthMm = requirePositive(
                nominalWidthMm, "nominalWidthMm").stripTrailingZeros();
        this.nominalHeightMm = requirePositive(
                nominalHeightMm, "nominalHeightMm").stripTrailingZeros();
        this.nominalThicknessMm = requirePositive(
                nominalThicknessMm, "nominalThicknessMm").stripTrailingZeros();
        Material copiedMaterial = copyMaterial(Objects.requireNonNull(
                material, "material must not be null"));
        if (nominalThicknessMm.compareTo(
                new BigDecimal(Double.toString(
                        copiedMaterial.getThicknessMm())).stripTrailingZeros()) != 0) {
            throw new IllegalArgumentException(
                    "nominalThicknessMm must match material thickness");
        }
        if (quantity != 1) {
            throw new IllegalArgumentException(
                    "A preliminary front door quantity must equal 1");
        }
        this.quantity = quantity;
        this.material = copiedMaterial;
    }

    public String getId() {
        return id;
    }

    public FrontDoorSide getSide() {
        return side;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getNominalWidthMm() {
        return nominalWidthMm;
    }

    public BigDecimal getNominalHeightMm() {
        return nominalHeightMm;
    }

    public BigDecimal getNominalThicknessMm() {
        return nominalThicknessMm;
    }

    public int getQuantity() {
        return quantity;
    }

    public Material getMaterial() {
        return copyMaterial(material);
    }

    private static Material copyMaterial(Material material) {
        return new Material(
                material.getId(),
                material.getName(),
                material.getColor(),
                material.getThicknessMm(),
                material.getLengthMm(),
                material.getWidthMm(),
                material.getPricePerSheet());
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    private static BigDecimal requirePositive(
            BigDecimal value,
            String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value;
    }
}

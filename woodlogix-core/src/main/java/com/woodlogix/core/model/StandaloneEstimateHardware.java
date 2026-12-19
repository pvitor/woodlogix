package com.woodlogix.core.model;

import java.math.BigDecimal;
import java.util.Objects;

public final class StandaloneEstimateHardware {
    private final String hardwareId;
    private final int quantity;

    public StandaloneEstimateHardware(String hardwareId, int quantity) {
        this.hardwareId = requireText(hardwareId, "hardwareId");
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        this.quantity = quantity;
    }

    public StandaloneEstimateHardware(String hardwareId, BigDecimal quantity) {
        this(hardwareId, requireIntegerQuantity(quantity));
    }

    public String getHardwareId() {
        return hardwareId;
    }

    public int getQuantity() {
        return quantity;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof StandaloneEstimateHardware hardware
                && hardwareId.equals(hardware.hardwareId)
                && quantity == hardware.quantity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(hardwareId, quantity);
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    private static int requireIntegerQuantity(BigDecimal value) {
        Objects.requireNonNull(value, "quantity must not be null");
        if (value.signum() <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        try {
            return value.intValueExact();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "quantity must be a positive integer", exception);
        }
    }
}

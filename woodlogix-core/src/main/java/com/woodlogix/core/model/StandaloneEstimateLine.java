package com.woodlogix.core.model;

import java.math.BigDecimal;
import java.util.Objects;

public final class StandaloneEstimateLine {
    private final StandaloneEstimateLineId lineId;
    private final String name;
    private final BigDecimal length;
    private final BigDecimal width;
    private final int quantity;
    private final String materialId;
    private final String edgeBandingId;
    private final boolean edgeTop;
    private final boolean edgeBottom;
    private final boolean edgeLeft;
    private final boolean edgeRight;

    public StandaloneEstimateLine(
            StandaloneEstimateLineId lineId,
            String name,
            BigDecimal length,
            BigDecimal width,
            int quantity,
            String materialId,
            String edgeBandingId,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight) {
        this.lineId = Objects.requireNonNull(lineId, "lineId must not be null");
        this.name = requireText(name, "name");
        this.length = requirePositive(length, "length");
        this.width = requirePositive(width, "width");
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        this.quantity = quantity;
        this.materialId = requireText(materialId, "materialId");
        this.edgeBandingId = requireOptionalText(edgeBandingId, "edgeBandingId");
        this.edgeTop = edgeTop;
        this.edgeBottom = edgeBottom;
        this.edgeLeft = edgeLeft;
        this.edgeRight = edgeRight;
        if ((edgeTop || edgeBottom || edgeLeft || edgeRight)
                && edgeBandingId == null) {
            throw new IllegalArgumentException(
                    "edgeBandingId is required when an edge is selected");
        }
    }

    public StandaloneEstimateLine(
            StandaloneEstimateLineId lineId,
            String name,
            BigDecimal length,
            BigDecimal width,
            BigDecimal quantity,
            String materialId,
            String edgeBandingId,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight) {
        this(
                lineId, name, length, width, requireIntegerQuantity(quantity),
                materialId, edgeBandingId, edgeTop, edgeBottom, edgeLeft, edgeRight);
    }

    public StandaloneEstimateLineId getLineId() {
        return lineId;
    }

    public StandaloneEstimateLineId getId() {
        return lineId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getLength() {
        return length;
    }

    public BigDecimal getLengthMm() {
        return length;
    }

    public BigDecimal getWidth() {
        return width;
    }

    public BigDecimal getWidthMm() {
        return width;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getMaterialId() {
        return materialId;
    }

    public String getEdgeBandingId() {
        return edgeBandingId;
    }

    public boolean isEdgeTop() {
        return edgeTop;
    }

    public boolean isEdgeBottom() {
        return edgeBottom;
    }

    public boolean isEdgeLeft() {
        return edgeLeft;
    }

    public boolean isEdgeRight() {
        return edgeRight;
    }

    public boolean getEdgeTop() {
        return edgeTop;
    }

    public boolean getEdgeBottom() {
        return edgeBottom;
    }

    public boolean getEdgeLeft() {
        return edgeLeft;
    }

    public boolean getEdgeRight() {
        return edgeRight;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof StandaloneEstimateLine line)) {
            return false;
        }
        return lineId.equals(line.lineId)
                && name.equals(line.name)
                && length.compareTo(line.length) == 0
                && width.compareTo(line.width) == 0
                && quantity == line.quantity
                && materialId.equals(line.materialId)
                && Objects.equals(edgeBandingId, line.edgeBandingId)
                && edgeTop == line.edgeTop
                && edgeBottom == line.edgeBottom
                && edgeLeft == line.edgeLeft
                && edgeRight == line.edgeRight;
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                lineId, name, length.stripTrailingZeros(), width.stripTrailingZeros(),
                quantity, materialId, edgeBandingId, edgeTop, edgeBottom, edgeLeft, edgeRight);
    }

    private static BigDecimal requirePositive(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value;
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    private static String requireOptionalText(String value, String field) {
        if (value == null) {
            return null;
        }
        return requireText(value, field);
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

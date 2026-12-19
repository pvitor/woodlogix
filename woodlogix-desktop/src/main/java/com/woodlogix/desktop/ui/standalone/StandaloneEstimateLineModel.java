package com.woodlogix.desktop.ui.standalone;

import com.woodlogix.application.edgebanding.EdgeBandingRow;
import com.woodlogix.application.material.MaterialRow;

import java.math.BigDecimal;
import java.util.UUID;

final class StandaloneEstimateLineModel {
    private final String localId;
    private final String lineId;
    private final String name;
    private final BigDecimal lengthMm;
    private final BigDecimal widthMm;
    private final int quantity;
    private final MaterialRow material;
    private final EdgeBandingRow edgeBanding;
    private final boolean edgeTop;
    private final boolean edgeBottom;
    private final boolean edgeLeft;
    private final boolean edgeRight;

    StandaloneEstimateLineModel(
            String lineId,
            String name,
            BigDecimal lengthMm,
            BigDecimal widthMm,
            int quantity,
            MaterialRow material,
            EdgeBandingRow edgeBanding,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight
    ) {
        this.lineId = lineId;
        this.name = name;
        this.lengthMm = lengthMm;
        this.widthMm = widthMm;
        this.quantity = quantity;
        this.material = material;
        this.edgeBanding = edgeBanding;
        this.edgeTop = edgeTop;
        this.edgeBottom = edgeBottom;
        this.edgeLeft = edgeLeft;
        this.edgeRight = edgeRight;
        this.localId = UUID.randomUUID().toString();
    }

    StandaloneEstimateLineModel withLocalIdFrom(StandaloneEstimateLineModel previous) {
        return new StandaloneEstimateLineModel(
                lineId, name, lengthMm, widthMm, quantity, material, edgeBanding,
                edgeTop, edgeBottom, edgeLeft, edgeRight,
                previous.localId);
    }

    private StandaloneEstimateLineModel(
            String lineId,
            String name,
            BigDecimal lengthMm,
            BigDecimal widthMm,
            int quantity,
            MaterialRow material,
            EdgeBandingRow edgeBanding,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight,
            String localId
    ) {
        this.lineId = lineId;
        this.name = name;
        this.lengthMm = lengthMm;
        this.widthMm = widthMm;
        this.quantity = quantity;
        this.material = material;
        this.edgeBanding = edgeBanding;
        this.edgeTop = edgeTop;
        this.edgeBottom = edgeBottom;
        this.edgeLeft = edgeLeft;
        this.edgeRight = edgeRight;
        this.localId = localId;
    }

    String getLocalId() {
        return localId;
    }

    String getLineId() {
        return lineId;
    }

    String getName() {
        return name;
    }

    BigDecimal getLengthMm() {
        return lengthMm;
    }

    BigDecimal getWidthMm() {
        return widthMm;
    }

    int getQuantity() {
        return quantity;
    }

    MaterialRow getMaterial() {
        return material;
    }

    EdgeBandingRow getEdgeBanding() {
        return edgeBanding;
    }

    boolean isEdgeTop() {
        return edgeTop;
    }

    boolean isEdgeBottom() {
        return edgeBottom;
    }

    boolean isEdgeLeft() {
        return edgeLeft;
    }

    boolean isEdgeRight() {
        return edgeRight;
    }
}

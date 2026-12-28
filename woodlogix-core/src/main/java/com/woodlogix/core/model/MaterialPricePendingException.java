package com.woodlogix.core.model;

import java.util.List;
import java.util.Objects;

public final class MaterialPricePendingException extends IllegalArgumentException {
    private final List<String> materialIds;

    public MaterialPricePendingException(List<String> materialIds) {
        super("Material prices are pending");
        this.materialIds = List.copyOf(
                Objects.requireNonNull(materialIds, "materialIds must not be null"));
    }

    public List<String> getMaterialIds() {
        return materialIds;
    }
}

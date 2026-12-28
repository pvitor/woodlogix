package com.woodlogix.core.model;

import java.util.Objects;

public final class FurnitureTemplateId {
    private final String value;

    public FurnitureTemplateId(String value) {
        Objects.requireNonNull(value, "value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Furniture template id must not be blank");
        }
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FurnitureTemplateId templateId
                && value.equals(templateId.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value;
    }
}

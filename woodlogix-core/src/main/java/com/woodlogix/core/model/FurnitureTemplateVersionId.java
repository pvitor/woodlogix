package com.woodlogix.core.model;

import java.util.Objects;

public final class FurnitureTemplateVersionId {
    private final String value;

    public FurnitureTemplateVersionId(String value) {
        Objects.requireNonNull(value, "value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(
                    "Furniture template version id must not be blank");
        }
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FurnitureTemplateVersionId versionId
                && value.equals(versionId.value);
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

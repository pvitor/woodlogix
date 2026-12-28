package com.woodlogix.core.model;

import lombok.Getter;

import java.util.Objects;

@Getter
public final class FurnitureTemplate {
    private final FurnitureTemplateId templateId;
    private final String code;
    private final String name;

    public FurnitureTemplate(
            FurnitureTemplateId templateId,
            String code,
            String name) {
        this.templateId = Objects.requireNonNull(
                templateId, "templateId must not be null");
        this.code = requireText(code, "code");
        this.name = requireText(name, "name");
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}

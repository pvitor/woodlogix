package com.woodlogix.core.model;

import java.util.Objects;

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

    public FurnitureTemplateId getTemplateId() {
        return templateId;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}

package com.woodlogix.core.model;

import java.util.Objects;

public final class FurnitureTemplateVersion {
    private final FurnitureTemplateVersionId versionId;
    private final FurnitureTemplateId templateId;
    private final String versionCode;
    private final String ruleSetId;
    private final boolean manufacturingApproved;

    public FurnitureTemplateVersion(
            FurnitureTemplateVersionId versionId,
            FurnitureTemplateId templateId,
            String versionCode,
            String ruleSetId,
            boolean manufacturingApproved) {
        this.versionId = Objects.requireNonNull(
                versionId, "versionId must not be null");
        this.templateId = Objects.requireNonNull(
                templateId, "templateId must not be null");
        this.versionCode = requireText(versionCode, "versionCode");
        this.ruleSetId = requireText(ruleSetId, "ruleSetId");
        this.manufacturingApproved = manufacturingApproved;
    }

    public FurnitureTemplateVersionId getVersionId() {
        return versionId;
    }

    public FurnitureTemplateId getTemplateId() {
        return templateId;
    }

    public String getVersionCode() {
        return versionCode;
    }

    public String getRuleSetId() {
        return ruleSetId;
    }

    public boolean isManufacturingApproved() {
        return manufacturingApproved;
    }

    public boolean isPreliminary() {
        return !manufacturingApproved;
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}

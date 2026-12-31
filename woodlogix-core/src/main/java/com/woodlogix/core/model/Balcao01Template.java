package com.woodlogix.core.model;

public final class Balcao01Template {
    public static final String RULE_SET_ID = "BALCAO-01-PREVIEW-1";

    public static final FurnitureTemplate TEMPLATE = new FurnitureTemplate(
            new FurnitureTemplateId("template-balcao-01"),
            "BALCAO-01",
            "Balcão 01");

    public static final FurnitureTemplateVersion PRELIMINARY_VERSION =
            new FurnitureTemplateVersion(
                    new FurnitureTemplateVersionId("template-balcao-01-v1"),
                    TEMPLATE.getTemplateId(),
                    "1-preliminary",
                    RULE_SET_ID,
                    false);

    private Balcao01Template() {
    }
}

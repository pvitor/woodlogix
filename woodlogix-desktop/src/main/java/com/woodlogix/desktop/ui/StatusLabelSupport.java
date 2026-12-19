package com.woodlogix.desktop.ui;

import javafx.scene.control.Labeled;

public final class StatusLabelSupport {
    public static final String SUCCESS_STYLE = "status-success";
    public static final String ERROR_STYLE = "status-error";
    public static final String WARNING_STYLE = "status-warning";

    private StatusLabelSupport() {
    }

    public static void setNeutral(Labeled label, String text) {
        setStatus(label, text, null);
    }

    public static void setSuccess(Labeled label, String text) {
        setStatus(label, text, SUCCESS_STYLE);
    }

    public static void setError(Labeled label, String text) {
        setStatus(label, text, ERROR_STYLE);
    }

    public static void setWarning(Labeled label, String text) {
        setStatus(label, text, WARNING_STYLE);
    }

    public static void setStatus(Labeled label, String text, String statusStyle) {
        removeStatusStyles(label);
        if (statusStyle != null) {
            label.getStyleClass().add(statusStyle);
        }
        label.setText(text);
    }

    public static void clearStatus(Labeled label) {
        removeStatusStyles(label);
    }

    private static void removeStatusStyles(Labeled label) {
        label.getStyleClass().removeAll(SUCCESS_STYLE, ERROR_STYLE, WARNING_STYLE);
    }
}

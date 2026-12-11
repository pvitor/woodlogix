package com.woodlogix.desktop.ui;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiTaskRunnerTest {
    @BeforeAll
    static void startJavaFx() throws Exception {
        JavaFxTestSupport.start();
    }

    @Test
    void createsInformationAlertWithInformationTypeAndStyle() throws Exception {
        Alert alert = fx(() -> UiTaskRunner.createInformationAlert(
                "Header", "Message", messages()));

        assertEquals(Alert.AlertType.INFORMATION, alert.getAlertType());
        assertEquals("Header", alert.getHeaderText());
        assertTrue(alert.getDialogPane().getStyleClass().contains("dialog-information"));
        assertTrue(alert.getDialogPane().getStyleClass().contains("woodlogix-dialog"));
    }

    @Test
    void createsErrorAlertWithErrorTypeAndStyle() throws Exception {
        Alert alert = fx(() -> UiTaskRunner.createErrorAlert(
                "Header", "Message", messages()));

        assertEquals(Alert.AlertType.ERROR, alert.getAlertType());
        assertEquals("Header", alert.getHeaderText());
        assertTrue(alert.getDialogPane().getStyleClass().contains("dialog-error"));
        assertTrue(alert.getDialogPane().getStyleClass().contains("woodlogix-dialog"));
    }

    @Test
    void createsWarningAlertWithWarningTypeAndStyle() throws Exception {
        Alert alert = fx(() -> UiTaskRunner.createWarningAlert(
                "Header", "Message", messages()));

        assertEquals(Alert.AlertType.WARNING, alert.getAlertType());
        assertEquals("Header", alert.getHeaderText());
        assertTrue(alert.getDialogPane().getStyleClass().contains("dialog-warning"));
        assertTrue(alert.getDialogPane().getStyleClass().contains("woodlogix-dialog"));
    }

    private static ResourceBundle messages() {
        return ResourceBundle.getBundle(
                "com.woodlogix.desktop.i18n.messages", Locale.US);
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(20, TimeUnit.SECONDS);
    }
}

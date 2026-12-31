package com.woodlogix.desktop.ui;

import com.woodlogix.desktop.ui.pricing.PricingController;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

class MainViewControllerTest {
    private final MainViewController controller = new MainViewController(
            mock(ConfigurableApplicationContext.class));

    @Test
    void skipsRefreshOnlyForFirstCustomerAndEnvironmentOpening() {
        assertFalse(shouldRefresh("client/customer-view.fxml", false));
        assertFalse(shouldRefresh("environment/environment-view.fxml", false));
        assertFalse(shouldRefresh(
                "standalone/standalone-estimate-view.fxml", false));
        assertTrue(shouldRefresh("client/customer-view.fxml", true));
        assertTrue(shouldRefresh("environment/environment-view.fxml", true));
    }

    @Test
    void preservesFirstOpeningRefreshForOtherViews() {
        assertTrue(shouldRefresh("dashboard/dashboard-view.fxml", false));
        assertTrue(shouldRefresh("pricing/pricing-view.fxml", false));
        assertTrue(shouldRefresh("pricing/material-view.fxml", false));
        assertTrue(shouldRefresh("kanban/kanban-view.fxml", false));
        assertTrue(shouldRefresh(
                "standalone/standalone-estimate-view.fxml", true));
    }

    @Test
    void checksStandaloneDirtyStateBeforeClosingWindow() {
        com.woodlogix.desktop.ui.standalone.StandaloneEstimateController standalone =
                mock(com.woodlogix.desktop.ui.standalone.StandaloneEstimateController.class);
        when(standalone.confirmLeaveIfUnsaved()).thenReturn(false);
        ReflectionTestUtils.setField(
                controller, "currentViewPath",
                "standalone/standalone-estimate-view.fxml");
        ReflectionTestUtils.setField(
                controller, "standaloneEstimateController", standalone);

        boolean allowed = (boolean) ReflectionTestUtils.invokeMethod(
                controller, "confirmCurrentViewClose");

        assertFalse(allowed);
        verify(standalone).confirmLeaveIfUnsaved();
    }

    @Test
    void invalidatesCompositionOnlyWhenLeavingPricingIsConfirmed() throws Exception {
        JavaFxTestSupport.start();
        PricingController pricing = mock(PricingController.class);
        when(pricing.confirmLeaveIfUnsaved()).thenReturn(false, true);
        FutureTask<Void> task = new FutureTask<>(() -> {
            ReflectionTestUtils.setField(controller, "currentViewPath", "pricing/pricing-view.fxml");
            ReflectionTestUtils.setField(controller, "pricingController", pricing);
            ReflectionTestUtils.setField(controller, "messages",
                    ResourceBundle.getBundle("com.woodlogix.desktop.i18n.messages", Locale.US));
            ReflectionTestUtils.setField(controller, "contentHost", new StackPane());
            ReflectionTestUtils.setField(controller, "sectionLabel", new Label());
            for (String field : new String[]{"dashboardButton", "customersButton",
                    "environmentsButton", "materialsButton", "pricingButton",
                    "standaloneEstimateButton", "pipelineButton"}) {
                ReflectionTestUtils.setField(controller, field, new Button());
            }
            @SuppressWarnings("unchecked")
            Map<String, Node> cache = (Map<String, Node>)
                    ReflectionTestUtils.getField(controller, "viewCache");
            cache.put("dashboard/dashboard-view.fxml", new StackPane());
            Button selected = (Button) ReflectionTestUtils.getField(controller, "dashboardButton");

            ReflectionTestUtils.invokeMethod(controller, "navigate",
                    "dashboard/dashboard-view.fxml", "nav.dashboard", selected);
            verify(pricing, never()).invalidateComposition();
            ReflectionTestUtils.invokeMethod(controller, "navigate",
                    "dashboard/dashboard-view.fxml", "nav.dashboard", selected);
            verify(pricing, times(1)).invalidateComposition();
            return null;
        });
        Platform.runLater(task);
        task.get(20, TimeUnit.SECONDS);
    }

    private boolean shouldRefresh(String viewPath, boolean viewAlreadyExists) {
        return (boolean) ReflectionTestUtils.invokeMethod(
                controller,
                "shouldRefreshAfterNavigation",
                viewPath,
                viewAlreadyExists);
    }
}

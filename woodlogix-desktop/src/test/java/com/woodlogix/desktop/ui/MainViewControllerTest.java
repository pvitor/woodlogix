package com.woodlogix.desktop.ui;

import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class MainViewControllerTest {
    private final MainViewController controller = new MainViewController(
            mock(ConfigurableApplicationContext.class));

    @Test
    void skipsRefreshOnlyForFirstCustomerAndEnvironmentOpening() {
        assertFalse(shouldRefresh("client/customer-view.fxml", false));
        assertFalse(shouldRefresh("environment/environment-view.fxml", false));
        assertTrue(shouldRefresh("client/customer-view.fxml", true));
        assertTrue(shouldRefresh("environment/environment-view.fxml", true));
    }

    @Test
    void preservesFirstOpeningRefreshForOtherViews() {
        assertTrue(shouldRefresh("dashboard/dashboard-view.fxml", false));
        assertTrue(shouldRefresh("pricing/pricing-view.fxml", false));
        assertTrue(shouldRefresh("pricing/material-view.fxml", false));
        assertTrue(shouldRefresh("kanban/kanban-view.fxml", false));
    }

    private boolean shouldRefresh(String viewPath, boolean viewAlreadyExists) {
        return (boolean) ReflectionTestUtils.invokeMethod(
                controller,
                "shouldRefreshAfterNavigation",
                viewPath,
                viewAlreadyExists);
    }
}

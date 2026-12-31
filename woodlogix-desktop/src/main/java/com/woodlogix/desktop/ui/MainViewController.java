package com.woodlogix.desktop.ui;

import com.woodlogix.desktop.ui.dashboard.DashboardController;
import com.woodlogix.desktop.ui.client.CustomerController;
import com.woodlogix.desktop.ui.environment.EnvironmentController;
import com.woodlogix.desktop.ui.pricing.PricingController;
import com.woodlogix.desktop.ui.standalone.StandaloneEstimateController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;

@Component
public class MainViewController implements Initializable {
    private static final Logger LOGGER = LoggerFactory.getLogger(MainViewController.class);
    private static final String CUSTOMER_VIEW_PATH = "client/customer-view.fxml";
    private static final String ENVIRONMENT_VIEW_PATH = "environment/environment-view.fxml";
    private static final String PRICING_VIEW_PATH = "pricing/pricing-view.fxml";
    private static final String STANDALONE_ESTIMATE_VIEW_PATH =
            "standalone/standalone-estimate-view.fxml";

    private final ConfigurableApplicationContext applicationContext;
    private final Map<String, Node> viewCache = new HashMap<>();
    private final Map<String, Runnable> viewRefreshers = new HashMap<>();
    private CustomerController customerController;
    private EnvironmentController environmentController;
    private PricingController pricingController;
    private StandaloneEstimateController standaloneEstimateController;
    private String currentViewPath;
    private ResourceBundle messages;
    private Stage hostWindow;

    @FXML private StackPane contentHost;
    @FXML private Label sectionLabel;
    @FXML private Button dashboardButton;
    @FXML private Button customersButton;
    @FXML private Button environmentsButton;
    @FXML private Button materialsButton;
    @FXML private Button pricingButton;
    @FXML private Button standaloneEstimateButton;
    @FXML private Button pipelineButton;

    public MainViewController(ConfigurableApplicationContext applicationContext) {
        this.applicationContext = Objects.requireNonNull(applicationContext);
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        messages = resources;
        showDashboard();
        Platform.runLater(this::installCloseHandler);
    }

    @FXML
    private void showDashboard() {
        navigate("dashboard/dashboard-view.fxml", "nav.dashboard", dashboardButton);
    }

    @FXML
    private void showCustomers() {
        navigate("client/customer-view.fxml", "tab.customers", customersButton);
    }

    @FXML
    private void showEnvironments() {
        navigate("environment/environment-view.fxml", "environment.section", environmentsButton);
    }

    @FXML
    private void showMaterials() {
        navigate("pricing/material-view.fxml", "tab.materials", materialsButton);
    }

    @FXML
    private void showPricing() {
        navigate("pricing/pricing-view.fxml", "tab.pricing", pricingButton);
    }

    @FXML
    private void showStandaloneEstimate() {
        navigate(STANDALONE_ESTIMATE_VIEW_PATH,
                "nav.standalone-estimate", standaloneEstimateButton);
    }

    @FXML
    private void showPipeline() {
        navigate("kanban/kanban-view.fxml", "tab.pipeline", pipelineButton);
    }

    private static boolean shouldRefreshAfterNavigation(
            String viewPath,
            boolean viewAlreadyExists
    ) {
        if (viewAlreadyExists) {
            return true;
        }
        return !CUSTOMER_VIEW_PATH.equals(viewPath)
                && !ENVIRONMENT_VIEW_PATH.equals(viewPath)
                && !STANDALONE_ESTIMATE_VIEW_PATH.equals(viewPath);
    }

    private void installCloseHandler() {
        if (hostWindow != null || contentHost.getScene() == null
                || !(contentHost.getScene().getWindow() instanceof Stage stage)) {
            return;
        }
        hostWindow = stage;
        hostWindow.addEventFilter(
                WindowEvent.WINDOW_CLOSE_REQUEST, this::protectStandaloneEstimateOnClose);
    }

    private void protectStandaloneEstimateOnClose(WindowEvent event) {
        if (!confirmCurrentViewClose()) {
            event.consume();
        }
    }

    private boolean confirmCurrentViewClose() {
        return !STANDALONE_ESTIMATE_VIEW_PATH.equals(currentViewPath)
                || standaloneEstimateController == null
                || standaloneEstimateController.confirmLeaveIfUnsaved();
    }

    private void navigate(String viewPath, String titleKey, Button selectedButton) {
        try {
            if (PRICING_VIEW_PATH.equals(currentViewPath)
                    && !PRICING_VIEW_PATH.equals(viewPath)
                    && pricingController != null
                    && !pricingController.confirmLeaveIfUnsaved()) {
                return;
            }
            if (STANDALONE_ESTIMATE_VIEW_PATH.equals(currentViewPath)
                    && !STANDALONE_ESTIMATE_VIEW_PATH.equals(viewPath)
                    && standaloneEstimateController != null
                    && !standaloneEstimateController.confirmLeaveIfUnsaved()) {
                return;
            }
            if (PRICING_VIEW_PATH.equals(currentViewPath)
                    && !PRICING_VIEW_PATH.equals(viewPath)
                    && pricingController != null) {
                pricingController.invalidateComposition();
            }
            if (CUSTOMER_VIEW_PATH.equals(currentViewPath)
                    && !CUSTOMER_VIEW_PATH.equals(viewPath)
                    && customerController != null) {
                customerController.invalidateOperations();
            }
            if (ENVIRONMENT_VIEW_PATH.equals(currentViewPath)
                    && !ENVIRONMENT_VIEW_PATH.equals(viewPath)
                    && environmentController != null) {
                environmentController.invalidateOperations();
            }
            if (STANDALONE_ESTIMATE_VIEW_PATH.equals(currentViewPath)
                    && !STANDALONE_ESTIMATE_VIEW_PATH.equals(viewPath)
                    && standaloneEstimateController != null) {
                standaloneEstimateController.invalidateOperations();
            }
            boolean viewAlreadyExists = viewCache.containsKey(viewPath);
            Node view = viewCache.computeIfAbsent(viewPath, this::loadView);
            contentHost.getChildren().setAll(view);
            if (viewAlreadyExists
                    && CUSTOMER_VIEW_PATH.equals(viewPath)
                    && customerController != null) {
                customerController.invalidateOperations();
            }
            if (shouldRefreshAfterNavigation(viewPath, viewAlreadyExists)) {
                viewRefreshers.getOrDefault(viewPath, () -> { }).run();
            }
            currentViewPath = viewPath;
            sectionLabel.setText(messages.getString(titleKey));
            updateNavigationSelection(selectedButton);
        } catch (RuntimeException exception) {
            LOGGER.error("Could not load application view {}", viewPath, exception);
            Label error = new Label(messages.getString("error.view-load"));
            error.getStyleClass().add("validation-error");
            contentHost.getChildren().setAll(error);
            sectionLabel.setText(messages.getString(titleKey));
        }
    }

    private Node loadView(String viewPath) {
        try {
            URL viewUrl = getClass().getResource("/com/woodlogix/desktop/ui/" + viewPath);
            if (viewUrl == null) {
                throw new IOException("View resource was not found: " + viewPath);
            }
            FXMLLoader loader = new FXMLLoader(viewUrl, messages);
            loader.setControllerFactory(applicationContext::getBean);
            Node view = loader.load();
            if (loader.getController() instanceof DashboardController dashboardController) {
                dashboardController.setNavigationHandler(this::navigateFromDashboard);
                viewRefreshers.put(viewPath, dashboardController::refreshData);
            }
            if (loader.getController() instanceof CustomerController customerController) {
                this.customerController = customerController;
                viewRefreshers.put(viewPath, customerController::refreshCustomers);
            }
            if (loader.getController() instanceof EnvironmentController environmentController) {
                this.environmentController = environmentController;
                viewRefreshers.put(viewPath, environmentController::refreshCustomers);
            }
            if (loader.getController() instanceof PricingController pricingController) {
                this.pricingController = pricingController;
                viewRefreshers.put(viewPath, pricingController::refreshCatalogs);
            }
            if (loader.getController()
                    instanceof StandaloneEstimateController standaloneEstimateController) {
                this.standaloneEstimateController = standaloneEstimateController;
                viewRefreshers.put(viewPath, standaloneEstimateController::refreshData);
            }
            return view;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load view " + viewPath, exception);
        }
    }

    private void navigateFromDashboard(String destination) {
        switch (destination) {
            case "customers" -> showCustomers();
            case "environments" -> showEnvironments();
            case "pricing" -> showPricing();
            case "standalone-estimate" -> showStandaloneEstimate();
            case "materials" -> showMaterials();
            case "pipeline" -> showPipeline();
            default -> LOGGER.warn("Ignoring unknown dashboard destination");
        }
    }

    private void updateNavigationSelection(Button selectedButton) {
        List.of(dashboardButton, customersButton, environmentsButton,
                        materialsButton, pricingButton, standaloneEstimateButton, pipelineButton)
                .forEach(button -> button.getStyleClass().remove("navigation-button-selected"));
        selectedButton.getStyleClass().add("navigation-button-selected");
    }
}

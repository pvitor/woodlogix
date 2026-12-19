package com.woodlogix.desktop.ui.client;

import com.woodlogix.desktop.service.CustomerData;
import com.woodlogix.application.customer.CustomerRow;
import com.woodlogix.desktop.service.CustomerService;
import com.woodlogix.desktop.ui.UiTaskRunner;
import com.woodlogix.desktop.ui.StatusLabelSupport;
import javafx.animation.PauseTransition;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.shape.SVGPath;
import org.springframework.stereotype.Component;
import javafx.util.Duration;

import java.net.URL;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

@Component
public class CustomerController implements Initializable {
    private final CustomerService customerService;
    private final UiTaskRunner taskRunner;
    private final PauseTransition searchDebounce = new PauseTransition(Duration.millis(250));
    private ResourceBundle messages;
    private String editingCustomerId;
    private long operationGeneration;
    private long formGeneration;

    @FXML private Label statusLabel;
    @FXML private TextField searchField;
    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField addressField;
    @FXML private Button saveButton;
    @FXML private Button cancelButton;
    @FXML private Label validationLabel;
    @FXML private HBox deletionBlockedAlert;
    @FXML private TableView<CustomerRow> customerTable;
    @FXML private TableColumn<CustomerRow, String> nameColumn;
    @FXML private TableColumn<CustomerRow, String> phoneColumn;
    @FXML private TableColumn<CustomerRow, String> emailColumn;
    @FXML private TableColumn<CustomerRow, String> addressColumn;
    @FXML private TableColumn<CustomerRow, Void> actionsColumn;

    public CustomerController(CustomerService customerService, UiTaskRunner taskRunner) {
        this.customerService = Objects.requireNonNull(customerService);
        this.taskRunner = Objects.requireNonNull(taskRunner);
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        messages = resources;
        hideDeletionBlockedAlert();
        searchField.textProperty().addListener((observable, oldValue, newValue) ->
                searchDebounce.playFromStart());
        searchDebounce.setOnFinished(event -> searchCustomers());
        phoneField.setTextFormatter(new javafx.scene.control.TextFormatter<>(phoneFilter()));
        nameField.textProperty().addListener((observable, oldValue, newValue) -> {
            invalidateFormAfterUserEdit(oldValue, newValue);
            validate();
        });
        phoneField.textProperty().addListener((observable, oldValue, newValue) -> {
            invalidateFormAfterUserEdit(oldValue, newValue);
            validate();
        });
        emailField.textProperty().addListener((observable, oldValue, newValue) -> {
            invalidateFormAfterUserEdit(oldValue, newValue);
            validate();
        });
        addressField.textProperty().addListener((observable, oldValue, newValue) ->
                invalidateFormAfterUserEdit(oldValue, newValue));
        nameColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().fullName()));
        phoneColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().phone()));
        emailColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().email()));
        addressColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().address()));
        actionsColumn.setCellFactory(column -> createActionsCell(
                this::edit, this::confirmDelete));
        customerTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        actionsColumn.setMinWidth(88.0);
        actionsColumn.setPrefWidth(100.0);
        validate();
        loadCustomers();
    }

    @FXML
    private void saveCustomer() {
        hideDeletionBlockedAlert();
        String customerId = editingCustomerId;
        CustomerData data = new CustomerData(nameField.getText().trim(),
                blankToNull(phoneField.getText()), blankToNull(emailField.getText()),
                blankToNull(addressField.getText()));
        long generation = operationGeneration;
        long saveFormGeneration = formGeneration;
        taskRunner.execute(() -> customerId == null
                        ? customerService.create(data) : customerService.update(customerId, data),
                messages, customer -> {
                    if (generation != operationGeneration) {
                        return;
                    }
                    searchCustomers(false);
                    if (saveFormGeneration != formGeneration) {
                        StatusLabelSupport.setSuccess(statusLabel, text(customerId == null
                                ? "status.customer-created" : "status.customer-updated"));
                        return;
                    }
                    clearForm();
                    StatusLabelSupport.setSuccess(statusLabel, text(customerId == null
                            ? "status.customer-created" : "status.customer-updated"));
                }, message -> {
                    if (generation == operationGeneration
                            && saveFormGeneration == formGeneration) {
                        StatusLabelSupport.setError(statusLabel, message);
                    }
                });
    }

    @FXML
    private void cancelEdit() {
        formGeneration++;
        clearStatus();
        hideDeletionBlockedAlert();
        clearForm();
    }

    private void loadCustomers() {
        loadCustomers(true);
    }

    private void loadCustomers(boolean reportSyncStatus) {
        hideDeletionBlockedAlert();
        String query = searchField.getText();
        long generation = operationGeneration;
        taskRunner.execute(() -> customerService.search(query), messages, customers -> {
            if (generation != operationGeneration) {
                return;
            }
            if (Objects.equals(query, searchField.getText())) {
                customerTable.setItems(FXCollections.observableArrayList(customers));
                if (reportSyncStatus) {
                    StatusLabelSupport.setSuccess(statusLabel, text("status.synced"));
                }
            }
        }, message -> {
            if (generation == operationGeneration) {
                StatusLabelSupport.setError(statusLabel, message);
            }
        });
    }

    private void searchCustomers() {
        searchCustomers(true);
    }

    private void searchCustomers(boolean reportSyncStatus) {
        loadCustomers(reportSyncStatus);
    }

    public void refreshCustomers() {
        searchDebounce.stop();
        hideDeletionBlockedAlert();
        clearStatus();
        invalidateOperations();
        loadCustomers(false);
    }

    public void invalidateCustomerOperations() {
        invalidateOperations();
    }

    public void invalidateOperations() {
        operationGeneration++;
        searchDebounce.stop();
        hideDeletionBlockedAlert();
    }

    private void edit(CustomerRow customer) {
        formGeneration++;
        clearStatus();
        hideDeletionBlockedAlert();
        editingCustomerId = customer.id();
        nameField.setText(customer.fullName());
        phoneField.setText(customer.phone());
        emailField.setText(customer.email());
        addressField.setText(customer.address());
        saveButton.setText(text("customer.update-button"));
        cancelButton.setVisible(true);
        cancelButton.setManaged(true);
        nameField.requestFocus();
    }

    private void confirmDelete(CustomerRow customer) {
        hideDeletionBlockedAlert();
        long generation = operationGeneration;
        taskRunner.executeQuiet(() -> customerService.getDeletionStatus(customer.id()),
                messages,
                status -> {
                    if (generation != operationGeneration) {
                        return;
                    }
                    if (status.hasEnvironments() || status.hasProjects()) {
                        showDeletionBlockedAlert();
                        return;
                    }
                    if (!UiTaskRunner.confirm(
                            format("dialog.confirm-delete-customer", customer.fullName()),
                            messages)) {
                        return;
                    }
                    long deleteGeneration = operationGeneration;
                    taskRunner.executeQuiet(() -> {
                        customerService.delete(customer.id());
                        return null;
                    }, messages, ignored -> {
                        if (deleteGeneration != operationGeneration) {
                            return;
                        }
                        if (customer.id().equals(editingCustomerId)) {
                            clearForm();
                        }
                        StatusLabelSupport.setSuccess(statusLabel,
                                text("status.customer-deleted"));
                        searchCustomers(false);
                    }, message -> {
                        if (deleteGeneration == operationGeneration) {
                            StatusLabelSupport.setError(statusLabel, message);
                        }
                    });
                },
                message -> {
                    if (generation == operationGeneration) {
                        StatusLabelSupport.setError(statusLabel, message);
                    }
                });
    }

    private <T> TableCell<T, Void> createActionsCell(
            Consumer<T> editAction, Consumer<T> deleteAction
    ) {
        return new TableCell<>() {
                private final Button editButton = actionButton(
                        "tooltip.action-edit",
                        "M3 11 L10.8 3.2 L13.8 6.2 L6 14 H3 Z M9.8 4.2 L12.8 7.2");
                private final Button deleteButton = actionButton(
                        "tooltip.action-delete",
                        "M2 4 H14 M5 4 V2 H11 V4 M4 5 L5 14 H11 L12 5 M6.5 7 V12 M9.5 7 V12");
                private final HBox buttons = new HBox(6, editButton, deleteButton);
                {
                    setAlignment(Pos.CENTER);
                    editButton.getStyleClass().add("btn-edit");
                    deleteButton.getStyleClass().add("btn-delete");
                    buttons.setAlignment(Pos.CENTER);
                editButton.setOnAction(event -> {
                    T row = getTableRow().getItem();
                    if (row != null) editAction.accept(row);
                });
                deleteButton.setOnAction(event -> {
                    T row = getTableRow().getItem();
                    if (row != null) deleteAction.accept(row);
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : buttons);
            }
        };
    }

    private Button actionButton(String accessibleTextKey, String iconPath) {
        Button button = new Button();
        SVGPath icon = new SVGPath();
        icon.setContent(iconPath);
        icon.getStyleClass().add("table-action-icon");
        button.setGraphic(icon);
        button.setAccessibleText(text(accessibleTextKey));
        button.setTooltip(new Tooltip(text(accessibleTextKey)));
        return button;
    }

    private void validate() {
        String phone = phoneField.getText();
        String email = emailField.getText();
        String message = "";
        if (!isBlank(phone) && !phone.matches("[0-9()\\-]{6,20}")
                || !isBlank(phone) && phone.chars().filter(Character::isDigit).count() < 6) {
            message = text("validation.phone");
        }
        if (!isBlank(email) && !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            message = message.isEmpty() ? text("validation.email")
                    : message + " " + text("validation.email");
        }
        validationLabel.setText(message);
        validationLabel.setVisible(!message.isEmpty());
        validationLabel.setManaged(!message.isEmpty());
        saveButton.setDisable(isBlank(nameField.getText())
                || (!isBlank(phone) && (!phone.matches("[0-9()\\-]{6,20}")
                || phone.chars().filter(Character::isDigit).count() < 6))
                || (!isBlank(email) && !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")));
    }

    private void showDeletionBlockedAlert() {
        deletionBlockedAlert.setVisible(true);
        deletionBlockedAlert.setManaged(true);
    }

    @FXML
    private void hideDeletionBlockedAlert() {
        deletionBlockedAlert.setVisible(false);
        deletionBlockedAlert.setManaged(false);
    }

    private void invalidateFormAfterUserEdit(String oldValue, String newValue) {
        if (!Objects.equals(oldValue, newValue)) {
            formGeneration++;
        }
    }

    private void clearForm() {
        editingCustomerId = null;
        nameField.clear();
        phoneField.clear();
        emailField.clear();
        addressField.clear();
        saveButton.setText(text("customer.register-button"));
        cancelButton.setVisible(false);
        cancelButton.setManaged(false);
        validate();
    }

    private void clearStatus() {
        StatusLabelSupport.clearStatus(statusLabel);
        statusLabel.setText("");
    }

    private String text(String key) {
        return messages.getString(key);
    }

    private String format(String key, Object... args) {
        return java.text.MessageFormat.format(text(key), args);
    }

    private static UnaryOperator<javafx.scene.control.TextFormatter.Change> phoneFilter() {
        return change -> change.getControlNewText().matches("[0-9()\\-]{0,20}")
                ? change : null;
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

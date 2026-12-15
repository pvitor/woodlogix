package com.woodlogix.desktop.ui.client;

import com.woodlogix.application.customer.CustomerRow;
import com.woodlogix.application.customer.CustomerDeletionStatus;
import com.woodlogix.desktop.service.CustomerData;
import com.woodlogix.desktop.service.CustomerService;
import com.woodlogix.desktop.ui.JavaFxTestSupport;
import com.woodlogix.desktop.ui.StatusLabelSupport;
import com.woodlogix.desktop.ui.UiTaskRunner;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Callable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

class CustomerControllerHttpTest {
    @BeforeAll
    static void startJavaFx() throws Exception {
        JavaFxTestSupport.start();
    }

    @Test
    void refreshesTableAfterSuccessfulHttpCreate() throws Exception {
        CustomerService service = mock(CustomerService.class);
        CustomerRow created = new CustomerRow(
                "server-id", "Ada Lovelace", null, null, null);
        when(service.search("Ada")).thenReturn(List.of(created));
        when(service.create(new CustomerData("Ada Lovelace", null, null, null)))
                .thenReturn(created);
        SynchronousUiTaskRunner runner = new SynchronousUiTaskRunner();
        CustomerController controller = loadController(service, runner);

        fx(() -> {
            textField(controller, "searchField").setText("Ada");
            textField(controller, "nameField").setText("Ada Lovelace");
            ReflectionTestUtils.invokeMethod(controller, "saveCustomer");
            return null;
        });

        verify(service).create(new CustomerData("Ada Lovelace", null, null, null));
        verify(service).search("Ada");
        assertEquals(List.of(created), table(controller).getItems());
        assertEquals("Customer registered.", status(controller).getText());
        assertEquals("Ada", textField(controller, "searchField").getText());
    }

    @Test
    void cancelEditClearsFormAndStatus() throws Exception {
        CustomerService service = mock(CustomerService.class);
        CustomerRow customer = new CustomerRow(
                "customer-id", "Ada Lovelace", "11999999999",
                "ada@example.test", "Street");
        when(service.search("")).thenReturn(List.of(customer));
        CustomerController controller = loadController(
                service, new SynchronousUiTaskRunner());

        fx(() -> {
            StatusLabelSupport.setError(status(controller), "previous failure");
            ReflectionTestUtils.invokeMethod(controller, "edit", customer);
            textField(controller, "nameField").setText("Changed");
            ReflectionTestUtils.invokeMethod(controller, "cancelEdit");
            return null;
        });

        assertEquals("", textField(controller, "nameField").getText());
        assertEquals("", textField(controller, "phoneField").getText());
        assertEquals("", textField(controller, "emailField").getText());
        assertEquals("", textField(controller, "addressField").getText());
        assertEquals("", status(controller).getText());
        assertNull(ReflectionTestUtils.getField(controller, "editingCustomerId"));
        assertFalse(((Button) ReflectionTestUtils.getField(
                controller, "cancelButton")).isVisible());
    }

    @Test
    void startingAnotherEditClearsOldStatusAndProtectsFieldsFromLateSave() throws Exception {
        CustomerService service = mock(CustomerService.class);
        CustomerRow first = new CustomerRow(
                "first-id", "Ada Lovelace", null, null, null);
        CustomerRow second = new CustomerRow(
                "second-id", "Grace Hopper", null, null, null);
        ControlledUiTaskRunner runner = new ControlledUiTaskRunner();
        CustomerController controller = loadController(service, runner);

        fx(() -> {
            runner.lastExecute().succeed(List.of());
            ReflectionTestUtils.invokeMethod(controller, "edit", first);
            StatusLabelSupport.setError(status(controller), "previous failure");
            textField(controller, "nameField").setText("Ada Lovelace");
            ReflectionTestUtils.invokeMethod(controller, "saveCustomer");
            PendingOperation<?> save = runner.lastExecute();
            ReflectionTestUtils.invokeMethod(controller, "edit", second);

            assertEquals("", status(controller).getText());
            assertEquals("Grace Hopper", textField(controller, "nameField").getText());
            save.succeed(first);
            PendingOperation<?> reload = runner.lastExecute();
            reload.succeed(List.of(first, second));
            return null;
        });

        assertEquals("Grace Hopper", textField(controller, "nameField").getText());
        assertEquals("second-id",
                ReflectionTestUtils.getField(controller, "editingCustomerId"));
    }

    @Test
    void fieldChangeAfterSaveDoesNotGetClearedByLateSaveCallback() throws Exception {
        CustomerService service = mock(CustomerService.class);
        CustomerRow original = new CustomerRow(
                "customer-id", "Ada Lovelace", null, null, null);
        CustomerRow submitted = new CustomerRow(
                "customer-id", "Ada Lovelace", null, null, null);
        ControlledUiTaskRunner runner = new ControlledUiTaskRunner();
        CustomerController controller = loadController(service, runner);

        fx(() -> {
            runner.lastExecute().succeed(List.of());
            ReflectionTestUtils.invokeMethod(controller, "edit", original);
            textField(controller, "phoneField").setText("11999999999");
            ReflectionTestUtils.invokeMethod(controller, "saveCustomer");
            PendingOperation<?> save = runner.lastExecute();

            textField(controller, "addressField").setText("New Street");
            save.succeed(submitted);
            PendingOperation<?> reload = runner.lastExecute();
            reload.succeed(List.of(submitted));
            return null;
        });

        assertEquals("11999999999",
                textField(controller, "phoneField").getText());
        assertEquals("New Street",
                textField(controller, "addressField").getText());
        assertEquals("customer-id",
                ReflectionTestUtils.getField(controller, "editingCustomerId"));
        assertEquals("Customer updated.", status(controller).getText());
    }

    @Test
    void reportsHttpFailureWithoutShowingSuccess() throws Exception {
        CustomerService service = mock(CustomerService.class);
        when(service.search("")).thenReturn(List.of());
        when(service.create(new CustomerData("Ada Lovelace", null, null, null)))
                .thenThrow(new RuntimeException("server unavailable"));
        CustomerController controller = loadController(service, new SynchronousUiTaskRunner());

        fx(() -> {
            textField(controller, "nameField").setText("Ada Lovelace");
            ReflectionTestUtils.invokeMethod(controller, "saveCustomer");
            return null;
        });

        assertEquals("server unavailable", status(controller).getText());
    }

    @Test
    void refreshesTableWithPreservedSearchAfterSuccessfulHttpUpdate() throws Exception {
        CustomerService service = mock(CustomerService.class);
        CustomerRow original = new CustomerRow(
                "server-id", "Ada Lovelace", null, null, null);
        CustomerRow updated = new CustomerRow(
                "server-id", "Ada Byron", null, null, null);
        when(service.search("Ada")).thenReturn(List.of(updated));
        when(service.update("server-id",
                new CustomerData("Ada Byron", null, null, null)))
                .thenReturn(updated);
        CustomerController controller = loadController(
                service, new SynchronousUiTaskRunner());

        fx(() -> {
            textField(controller, "searchField").setText("Ada");
            ReflectionTestUtils.invokeMethod(controller, "edit", original);
            textField(controller, "nameField").setText("Ada Byron");
            ReflectionTestUtils.invokeMethod(controller, "saveCustomer");
            return null;
        });

        verify(service).update("server-id",
                new CustomerData("Ada Byron", null, null, null));
        verify(service).search("Ada");
        assertEquals(List.of(updated), table(controller).getItems());
        assertEquals("Ada", textField(controller, "searchField").getText());
        assertEquals("Customer updated.", status(controller).getText());
    }

    @Test
    void blocksDeleteBeforeConfirmationWhenDeletionStatusHasLinks() throws Exception {
        CustomerService service = mock(CustomerService.class);
        CustomerRow customer = new CustomerRow(
                "customer-id", "Ada Lovelace", null, null, null);
        when(service.getDeletionStatus("customer-id"))
                .thenReturn(new CustomerDeletionStatus(true, false));
        CustomerController controller = loadController(service, new SynchronousUiTaskRunner());

        fx(() -> {
            ReflectionTestUtils.invokeMethod(controller, "confirmDelete", customer);
            return null;
        });

        verify(service, never()).delete("customer-id");
        javafx.scene.layout.HBox alert = (javafx.scene.layout.HBox)
                ReflectionTestUtils.getField(controller, "deletionBlockedAlert");
        assertTrue(alert.isVisible());
        assertTrue(alert.isManaged());
    }

    @Test
    void blocksDeleteBeforeConfirmationWhenDeletionStatusFails() throws Exception {
        CustomerService service = mock(CustomerService.class);
        CustomerRow customer = new CustomerRow(
                "customer-id", "Ada Lovelace", null, null, null);
        when(service.getDeletionStatus("customer-id"))
                .thenThrow(new RuntimeException("server unavailable"));
        CustomerController controller = loadController(service, new SynchronousUiTaskRunner());

        fx(() -> {
            ReflectionTestUtils.invokeMethod(controller, "confirmDelete", customer);
            return null;
        });

        verify(service, never()).delete("customer-id");
        assertEquals("server unavailable", status(controller).getText());
    }

    @Test
    void closeButtonHidesDeletionBlockedAlert() throws Exception {
        CustomerService service = mock(CustomerService.class);
        CustomerController controller = loadController(
                service, new SynchronousUiTaskRunner());

        fx(() -> {
            ReflectionTestUtils.invokeMethod(controller, "showDeletionBlockedAlert");
            javafx.scene.layout.HBox alert = (javafx.scene.layout.HBox)
                    ReflectionTestUtils.getField(controller, "deletionBlockedAlert");
            Button closeButton = alert.getChildren().stream()
                    .filter(Button.class::isInstance)
                    .map(Button.class::cast)
                    .findFirst()
                    .orElseThrow();
            assertNotNull(closeButton.getTooltip());
            closeButton.fire();
            return null;
        });

        javafx.scene.layout.HBox alert = (javafx.scene.layout.HBox)
                ReflectionTestUtils.getField(controller, "deletionBlockedAlert");
        assertFalse(alert.isVisible());
        assertFalse(alert.isManaged());
    }

    @Test
    void refreshCustomersPreservesEditingFormValidationSearchAndTable() throws Exception {
        CustomerService service = mock(CustomerService.class);
        CustomerRow editing = new CustomerRow(
                "customer-id", "Ada Lovelace", null, null, null);
        CustomerRow refreshed = new CustomerRow(
                "new-id", "Ada Lovelace", "11999999999", null, null);
        when(service.search("Ada")).thenReturn(List.of(refreshed));
        CustomerController controller = loadController(service, new SynchronousUiTaskRunner());

        fx(() -> {
            textField(controller, "searchField").setText("Ada");
            ReflectionTestUtils.invokeMethod(controller, "edit", editing);
            textField(controller, "emailField").setText("invalid");
            StatusLabelSupport.setSuccess(status(controller), "previous success");
            ReflectionTestUtils.invokeMethod(controller, "showDeletionBlockedAlert");
            controller.refreshCustomers();
            return null;
        });

        assertEquals("Ada Lovelace", textField(controller, "nameField").getText());
        assertEquals("", textField(controller, "phoneField").getText());
        assertEquals("invalid", textField(controller, "emailField").getText());
        assertEquals("", textField(controller, "addressField").getText());
        assertEquals("Ada", textField(controller, "searchField").getText());
        assertEquals(List.of(refreshed), table(controller).getItems());
        assertEquals("Enter a valid email address with @ and a domain (example: name@example.com).",
                ((Label) ReflectionTestUtils.getField(
                controller, "validationLabel")).getText());
        javafx.scene.layout.HBox alert = (javafx.scene.layout.HBox)
                ReflectionTestUtils.getField(controller, "deletionBlockedAlert");
        assertFalse(alert.isVisible());
        assertFalse(alert.isManaged());
        assertEquals("customer-id",
                ReflectionTestUtils.getField(controller, "editingCustomerId"));
        assertEquals("", status(controller).getText());
        verify(service).search("Ada");
    }

    @Test
    void ignoresLateListLoadAfterLeavingCustomers() throws Exception {
        CustomerService service = mock(CustomerService.class);
        ControlledUiTaskRunner runner = new ControlledUiTaskRunner();
        CustomerController controller = loadController(service, runner);
        CustomerRow late = new CustomerRow(
                "late-id", "Late Customer", null, null, null);

        fx(() -> {
            controller.invalidateCustomerOperations();
            runner.lastExecute().succeed(List.of(late));
            return null;
        });

        assertTrue(table(controller).getItems().isEmpty());
    }

    @Test
    void ignoresLateDeletionStatusAfterLeavingCustomers() throws Exception {
        CustomerService service = mock(CustomerService.class);
        CustomerRow customer = new CustomerRow(
                "customer-id", "Ada Lovelace", null, null, null);
        when(service.getDeletionStatus("customer-id"))
                .thenReturn(new CustomerDeletionStatus(true, false));
        ControlledUiTaskRunner runner = new ControlledUiTaskRunner();
        CustomerController controller = loadController(service, runner);
        runner.lastExecute().succeed(List.of());

        fx(() -> {
            ReflectionTestUtils.invokeMethod(controller, "confirmDelete", customer);
            controller.invalidateCustomerOperations();
            runner.lastExecuteQuiet().succeed(
                    new CustomerDeletionStatus(true, false));
            return null;
        });

        javafx.scene.layout.HBox alert = (javafx.scene.layout.HBox)
                ReflectionTestUtils.getField(controller, "deletionBlockedAlert");
        assertFalse(alert.isVisible());
        assertFalse(alert.isManaged());
        verify(service, never()).delete("customer-id");
    }

    @Test
    void returnInvalidatesOldOperationsAndReloadsPreservedSearch() throws Exception {
        CustomerService service = mock(CustomerService.class);
        CustomerRow refreshed = new CustomerRow(
                "new-id", "Ada Lovelace", "11999999999", null, null);
        ControlledUiTaskRunner runner = new ControlledUiTaskRunner();
        CustomerController controller = loadController(service, runner);
        runner.lastExecute().succeed(List.of());

        fx(() -> {
            textField(controller, "searchField").setText("Ada");
            controller.invalidateCustomerOperations();
            PendingOperation<?> stale = runner.lastExecute();
            controller.refreshCustomers();
            PendingOperation<?> current = runner.lastExecute();
            stale.succeed(List.of(new CustomerRow(
                    "stale-id", "Stale", null, null, null)));
            current.succeed(List.of(refreshed));
            return null;
        });

        assertEquals("Ada", textField(controller, "searchField").getText());
        assertEquals(List.of(refreshed), table(controller).getItems());
    }

    private static CustomerController loadController(
            CustomerService service,
            UiTaskRunner runner
    ) throws Exception {
        CustomerController controller = new CustomerController(service, runner);
        FXMLLoader loader = new FXMLLoader(
                CustomerControllerHttpTest.class.getResource("customer-view.fxml"),
                ResourceBundle.getBundle(
                        "com.woodlogix.desktop.i18n.messages", Locale.US));
        loader.setControllerFactory(type -> controller);
        fx(() -> {
            loader.load();
            return null;
        });
        return controller;
    }

    @SuppressWarnings("unchecked")
    private static javafx.scene.control.TextField textField(
            CustomerController controller,
            String field
    ) {
        return (javafx.scene.control.TextField) ReflectionTestUtils.getField(controller, field);
    }

    @SuppressWarnings("unchecked")
    private static TableView<CustomerRow> table(CustomerController controller) {
        return (TableView<CustomerRow>) ReflectionTestUtils.getField(controller, "customerTable");
    }

    private static Label status(CustomerController controller) {
        return (Label) ReflectionTestUtils.getField(controller, "statusLabel");
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(20, TimeUnit.SECONDS);
    }

    private static final class SynchronousUiTaskRunner extends UiTaskRunner {
        @Override
        public <T> void execute(
                Callable<T> operation,
                ResourceBundle messages,
                Consumer<T> onSuccess,
                Consumer<String> onFailure
        ) {
            try {
                onSuccess.accept(operation.call());
            } catch (Exception exception) {
                onFailure.accept(exception.getMessage());
            }
        }

        @Override
        public <T> void executeQuiet(
                Callable<T> operation,
                ResourceBundle messages,
                Consumer<T> onSuccess,
                Consumer<String> onFailure
        ) {
            try {
                onSuccess.accept(operation.call());
            } catch (Exception exception) {
                onFailure.accept(exception.getMessage());
            }
        }
    }

    private static final class ControlledUiTaskRunner extends UiTaskRunner {
        private final Deque<PendingOperation<?>> executeOperations = new ArrayDeque<>();
        private final Deque<PendingOperation<?>> quietOperations = new ArrayDeque<>();

        @Override
        public <T> void execute(
                Callable<T> operation,
                ResourceBundle messages,
                Consumer<T> onSuccess,
                Consumer<String> onFailure
        ) {
            executeOperations.add(new PendingOperation<>(
                    operation, onSuccess, onFailure));
        }

        @Override
        public <T> void executeQuiet(
                Callable<T> operation,
                ResourceBundle messages,
                Consumer<T> onSuccess,
                Consumer<String> onFailure
        ) {
            quietOperations.add(new PendingOperation<>(
                    operation, onSuccess, onFailure));
        }

        private PendingOperation<?> lastExecute() {
            return executeOperations.peekLast();
        }

        private PendingOperation<?> lastExecuteQuiet() {
            return quietOperations.peekLast();
        }
    }

    private static final class PendingOperation<T> {
        private final Callable<T> operation;
        private final Consumer<T> onSuccess;
        private final Consumer<String> onFailure;

        private PendingOperation(
                Callable<T> operation,
                Consumer<T> onSuccess,
                Consumer<String> onFailure
        ) {
            this.operation = operation;
            this.onSuccess = onSuccess;
            this.onFailure = onFailure;
        }

        @SuppressWarnings("unchecked")
        private void succeed(Object value) {
            onSuccess.accept((T) value);
        }
    }
}

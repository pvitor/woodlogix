package com.woodlogix.desktop.ui.environment;

import com.woodlogix.application.customer.CustomerRow;
import com.woodlogix.application.environment.EnvironmentRow;
import com.woodlogix.core.enums.RoomType;
import com.woodlogix.desktop.service.CustomerService;
import com.woodlogix.desktop.service.RemoteEnvironmentService;
import com.woodlogix.desktop.ui.JavaFxTestSupport;
import com.woodlogix.desktop.ui.StatusLabelSupport;
import com.woodlogix.desktop.ui.UiTaskRunner;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EnvironmentControllerHttpTest {
    private static final CustomerRow CUSTOMER =
            new CustomerRow("server-customer", "Ada Lovelace", null, null, null);
    private static final EnvironmentRow ENVIRONMENT =
            new EnvironmentRow("server-environment", "server-customer",
                    "Ada Lovelace", "Kitchen");

    @BeforeAll
    static void startJavaFx() throws Exception {
        JavaFxTestSupport.start();
    }

    @Test
    void loadsCustomersAndEnvironmentsFromRemoteServices() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        when(customers.findByName("")).thenReturn(List.of(CUSTOMER));
        when(environments.findAll()).thenReturn(List.of(ENVIRONMENT));
        EnvironmentController controller = loadController(customers, environments);

        assertEquals("server-customer", combo(controller).getItems().get(0).id());
        assertEquals(List.of("server-customer"),
                table(controller).getItems().stream()
                        .map(EnvironmentCustomerRow::customerId).toList());
        verify(customers).findByName("");
        verify(environments).findAll();
    }

    @Test
    void loadsMockupCopyAndEmptyStateInAllLanguages() throws Exception {
        ResourceBundle portuguese = ResourceBundle.getBundle(
                "com.woodlogix.desktop.i18n.messages", Locale.forLanguageTag("pt-BR"));
        ResourceBundle english = ResourceBundle.getBundle(
                "com.woodlogix.desktop.i18n.messages", Locale.US);
        ResourceBundle spanish = ResourceBundle.getBundle(
                "com.woodlogix.desktop.i18n.messages", Locale.forLanguageTag("es-ES"));

        assertEquals("Ambientes dos clientes",
                portuguese.getString("environment.section"));
        assertEquals("Cadastrar ambientes",
                portuguese.getString("environment.form-title"));
        assertEquals("Por que cadastrar ambientes?",
                portuguese.getString("environment.why-title"));
        assertEquals("Ambientes cadastrados",
                portuguese.getString("environment.list-title"));

        assertEquals("Customer environments",
                english.getString("environment.section"));
        assertEquals("Register environments",
                english.getString("environment.form-title"));
        assertEquals("Why register environments?",
                english.getString("environment.why-title"));

        assertEquals("Ambientes de los clientes",
                spanish.getString("environment.section"));
        assertEquals("Registrar ambientes",
                spanish.getString("environment.form-title"));
        assertEquals("¿Por qué registrar ambientes?",
                spanish.getString("environment.why-title"));

        EnvironmentController controller = loadController(
                mock(CustomerService.class),
                mock(RemoteEnvironmentService.class));
        TableView<EnvironmentCustomerRow> environmentTable = table(controller);
        assertTrue(environmentTable.getPlaceholder() instanceof Label);
        assertEquals("No environments registered. Select a customer and add rooms.",
                ((Label) environmentTable.getPlaceholder()).getText());
    }

    @Test
    void createsAndReplacesUsingRemoteCustomerAndEnvironmentIds() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        when(customers.findByName("")).thenReturn(List.of(CUSTOMER));
        when(environments.findAll()).thenReturn(List.of(ENVIRONMENT));
        when(environments.createForCustomer("server-customer",
                List.of(RoomType.KITCHEN), null)).thenReturn(List.of(ENVIRONMENT));
        when(environments.replaceCustomerEnvironments("server-customer",
                List.of("KITCHEN"))).thenReturn(List.of(ENVIRONMENT));
        EnvironmentController controller = loadController(customers, environments);

        fx(() -> {
            combo(controller).getSelectionModel().select(CUSTOMER);
            checkboxes(controller).get(RoomType.KITCHEN).setSelected(true);
            ReflectionTestUtils.invokeMethod(controller, "saveEnvironment");
            combo(controller).getSelectionModel().select(CUSTOMER);
            ReflectionTestUtils.setField(controller, "editingCustomerId", "server-customer");
            checkboxes(controller).get(RoomType.KITCHEN).setSelected(true);
            ReflectionTestUtils.invokeMethod(controller, "saveEnvironment");
            return null;
        });

        verify(environments).createForCustomer("server-customer",
                List.of(RoomType.KITCHEN), null);
        verify(environments).replaceCustomerEnvironments("server-customer",
                List.of("KITCHEN"));
        assertEquals("Environment updated.", status(controller).getText());
    }

    @Test
    void explainsDisabledSaveStateAsCustomerAndRoomsChange() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        when(customers.findByName("")).thenReturn(List.of(CUSTOMER));
        when(environments.findAll()).thenReturn(List.of(ENVIRONMENT));
        EnvironmentController controller = loadController(customers, environments);

        fx(() -> {
            assertEquals("Select a customer.", validation(controller).getText());
            assertTrue(validation(controller).isVisible());
            assertTrue(saveButton(controller).isDisabled());
            assertTrue(roomsStep(controller).isDisabled());
            assertTrue(addCustomRoomButton(controller).isDisabled());

            combo(controller).getSelectionModel().select(CUSTOMER);
            assertEquals("Select at least one room.",
                    validation(controller).getText());
            assertTrue(validation(controller).isVisible());
            assertTrue(saveButton(controller).isDisabled());
            assertTrue(!roomsStep(controller).isDisabled());
            assertTrue(!addCustomRoomButton(controller).isDisabled());

            checkboxes(controller).get(RoomType.KITCHEN).setSelected(true);
            assertEquals("", validation(controller).getText());
            assertTrue(!validation(controller).isVisible());
            assertTrue(!saveButton(controller).isDisabled());
            return null;
        });
    }

    @Test
    void customRoomActionShowsAndHidesTheTextField() throws Exception {
        EnvironmentController controller = loadController(
                mock(CustomerService.class), mock(RemoteEnvironmentService.class));

        fx(() -> {
            combo(controller).getSelectionModel().select(CUSTOMER);
            assertTrue(!customRoomEntry(controller).isVisible());

            ReflectionTestUtils.invokeMethod(controller, "showCustomRoomEntry");
            assertTrue(customRoomEntry(controller).isVisible());
            assertTrue(customRoomEntry(controller).isManaged());

            ReflectionTestUtils.invokeMethod(controller, "hideCustomRoomEntry");
            assertTrue(!customRoomEntry(controller).isVisible());
            assertTrue(!customRoomEntry(controller).isManaged());
            return null;
        });
    }

    @Test
    void clearsRoomRequirementWhileEditingExistingEnvironment() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        when(customers.findByName("")).thenReturn(List.of(CUSTOMER));
        when(environments.findAll()).thenReturn(List.of(ENVIRONMENT));
        EnvironmentController controller = loadController(customers, environments);

        fx(() -> {
            combo(controller).getSelectionModel().select(CUSTOMER);
            ReflectionTestUtils.setField(controller, "editingCustomerId", "server-customer");
            checkboxes(controller).values().forEach(checkBox ->
                    checkBox.setSelected(false));
            ReflectionTestUtils.invokeMethod(controller, "validate");

            assertEquals("", validation(controller).getText());
            assertTrue(!validation(controller).isVisible());
            assertTrue(!saveButton(controller).isDisabled());
            return null;
        });
    }

    @Test
    void tableHeightFollowsRecordCountWithoutGrowingForEmptyOrFewRows() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        when(customers.findByName("")).thenReturn(List.of(CUSTOMER));
        when(environments.findAll()).thenReturn(List.of(ENVIRONMENT));
        EnvironmentController controller = loadController(customers, environments);

        fx(() -> {
            TableView<EnvironmentCustomerRow> environmentTable = table(controller);
            assertTrue(environmentTable.getPrefHeight() <= 360.0);

            environmentTable.setItems(javafx.collections.FXCollections.observableArrayList());
            ReflectionTestUtils.invokeMethod(controller, "updateEnvironmentTableHeight");
            assertEquals(180.0, environmentTable.getPrefHeight());

            environmentTable.setItems(javafx.collections.FXCollections.observableArrayList(
                    new EnvironmentCustomerRow(
                            "server-customer", "Ada Lovelace", List.of("Kitchen")),
                    new EnvironmentCustomerRow(
                            "server-customer-2", "Grace Hopper", List.of("Office")),
                    new EnvironmentCustomerRow(
                            "server-customer-3", "Marie Curie", List.of("Studio"))));
            ReflectionTestUtils.invokeMethod(controller, "updateEnvironmentTableHeight");
            assertEquals(258.0, environmentTable.getPrefHeight());

            environmentTable.getItems().addAll(List.of(
                    new EnvironmentCustomerRow("4", "Customer 4", List.of("Room")),
                    new EnvironmentCustomerRow("5", "Customer 5", List.of("Room")),
                    new EnvironmentCustomerRow("6", "Customer 6", List.of("Room")),
                    new EnvironmentCustomerRow("7", "Customer 7", List.of("Room")),
                    new EnvironmentCustomerRow("8", "Customer 8", List.of("Room")),
                    new EnvironmentCustomerRow("9", "Customer 9", List.of("Room")),
                    new EnvironmentCustomerRow("10", "Customer 10", List.of("Room")),
                    new EnvironmentCustomerRow("11", "Customer 11", List.of("Room")),
                    new EnvironmentCustomerRow("12", "Customer 12", List.of("Room"))));
            ReflectionTestUtils.invokeMethod(controller, "updateEnvironmentTableHeight");
            assertEquals(924.0, environmentTable.getPrefHeight());
            return null;
        });
    }

    @Test
    void preservesVisibleRowsWhenRemoteCreationFails() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        when(customers.findByName("")).thenReturn(List.of(CUSTOMER));
        when(environments.findAll()).thenReturn(List.of(ENVIRONMENT));
        when(environments.createForCustomer("server-customer",
                List.of(RoomType.KITCHEN), null))
                .thenThrow(new RuntimeException("server unavailable"));
        EnvironmentController controller = loadController(customers, environments);

        List<EnvironmentCustomerRow> before = List.copyOf(table(controller).getItems());
        fx(() -> {
            combo(controller).getSelectionModel().select(CUSTOMER);
            checkboxes(controller).get(RoomType.KITCHEN).setSelected(true);
            ReflectionTestUtils.invokeMethod(controller, "saveEnvironment");
            return null;
        });

        assertEquals(before, table(controller).getItems());
        assertEquals("server unavailable", status(controller).getText());
    }

    @Test
    void fieldChangeWhileCreateIsPendingPreventsLateSaveFromClearingForm() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        ControlledUiTaskRunner runner = new ControlledUiTaskRunner();
        EnvironmentController controller = loadController(customers, environments, runner);

        fx(() -> {
            runner.succeedNext(List.of(CUSTOMER));
            runner.succeedNext(List.of(ENVIRONMENT));
            combo(controller).getItems().setAll(CUSTOMER);
            combo(controller).getSelectionModel().select(CUSTOMER);
            checkboxes(controller).get(RoomType.KITCHEN).setSelected(true);
            ReflectionTestUtils.invokeMethod(controller, "saveEnvironment");

            ReflectionTestUtils.invokeMethod(controller, "showCustomRoomEntry");
            customRoomField(controller).setText("Garage");
            PendingOperation<?> save = runner.pendingExecute();
            save.succeed(List.of(ENVIRONMENT));
            runner.pendingExecute().succeed(List.of(ENVIRONMENT));
            return null;
        });

        assertEquals(CUSTOMER, combo(controller).getValue());
        assertTrue(checkboxes(controller).get(RoomType.KITCHEN).isSelected());
        assertEquals("Garage", customRoomField(controller).getText());
        assertEquals("Environment registered.", status(controller).getText());
    }

    @Test
    void fieldChangeWhileUpdateIsPendingPreventsLateSaveFromClearingForm() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        ControlledUiTaskRunner runner = new ControlledUiTaskRunner();
        EnvironmentController controller = loadController(customers, environments, runner);

        fx(() -> {
            runner.succeedNext(List.of(CUSTOMER));
            runner.succeedNext(List.of(ENVIRONMENT));
            combo(controller).getItems().setAll(CUSTOMER);
            combo(controller).getSelectionModel().select(CUSTOMER);
            ReflectionTestUtils.setField(controller, "editingCustomerId",
                    "server-customer");
            checkboxes(controller).get(RoomType.KITCHEN).setSelected(true);
            ReflectionTestUtils.invokeMethod(controller, "saveEnvironment");

            checkboxes(controller).get(RoomType.HOME_OFFICE).setSelected(true);
            PendingOperation<?> update = runner.pendingExecute();
            update.succeed(List.of(ENVIRONMENT));
            runner.pendingExecute().succeed(List.of(ENVIRONMENT));
            return null;
        });

        assertEquals(CUSTOMER, combo(controller).getValue());
        assertTrue(checkboxes(controller).get(RoomType.KITCHEN).isSelected());
        assertTrue(checkboxes(controller).get(RoomType.HOME_OFFICE).isSelected());
        assertEquals("Environment updated.", status(controller).getText());
    }

    @Test
    void fieldChangeWhileCreateIsPendingStillDisplaysFailure() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        ControlledUiTaskRunner runner = new ControlledUiTaskRunner();
        EnvironmentController controller = loadController(customers, environments, runner);

        fx(() -> {
            runner.succeedNext(List.of(CUSTOMER));
            runner.succeedNext(List.of(ENVIRONMENT));
            combo(controller).getItems().setAll(CUSTOMER);
            combo(controller).getSelectionModel().select(CUSTOMER);
            checkboxes(controller).get(RoomType.KITCHEN).setSelected(true);
            ReflectionTestUtils.invokeMethod(controller, "saveEnvironment");

            checkboxes(controller).get(RoomType.HOME_OFFICE).setSelected(true);
            runner.pendingExecute().fail("server unavailable");
            return null;
        });

        assertTrue(checkboxes(controller).get(RoomType.KITCHEN).isSelected());
        assertTrue(checkboxes(controller).get(RoomType.HOME_OFFICE).isSelected());
        assertEquals(CUSTOMER, combo(controller).getValue());
        assertEquals("server unavailable", status(controller).getText());
    }

    @Test
    void cancellationWhileEditIsPendingPreventsLateEditCallback() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        ControlledUiTaskRunner runner = new ControlledUiTaskRunner();
        EnvironmentController controller = loadController(customers, environments, runner);

        fx(() -> {
            runner.succeedNext(List.of(CUSTOMER));
            runner.succeedNext(List.of(ENVIRONMENT));
            EnvironmentCustomerRow row = new EnvironmentCustomerRow(
                    "server-customer", "Ada Lovelace", List.of("Kitchen"));
            ReflectionTestUtils.invokeMethod(controller, "edit", row);
            ReflectionTestUtils.invokeMethod(controller, "cancelEdit");
            runner.pendingExecute().succeed(List.of(CUSTOMER));
            return null;
        });

        assertNull(combo(controller).getValue());
        assertFalse(cancelButton(controller).isVisible());
        assertEquals("", status(controller).getText());
        assertTrue(checkboxes(controller).values().stream()
                .noneMatch(CheckBox::isSelected));
    }

    @Test
    void newerEditCallbackWinsOverOlderEditQuery() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        ControlledUiTaskRunner runner = new ControlledUiTaskRunner();
        EnvironmentController controller = loadController(customers, environments, runner);

        CustomerRow first = CUSTOMER;
        CustomerRow second = new CustomerRow(
                "server-customer-2", "Grace Hopper", null, null, null);

        fx(() -> {
            runner.succeedNext(List.of(first, second));
            runner.succeedNext(List.of(ENVIRONMENT));
            ReflectionTestUtils.invokeMethod(controller, "edit",
                    new EnvironmentCustomerRow(
                            "server-customer", "Ada Lovelace", List.of("Kitchen")));
            PendingOperation<?> oldEdit = runner.pendingExecute();
            ReflectionTestUtils.invokeMethod(controller, "edit",
                    new EnvironmentCustomerRow(
                            "server-customer-2", "Grace Hopper", List.of("Office")));
            PendingOperation<?> newEdit = runner.pendingExecute();
            oldEdit.succeed(List.of(first, second));
            newEdit.succeed(List.of(first, second));
            return null;
        });

        assertEquals("server-customer-2", combo(controller).getValue().id());
        assertTrue(combo(controller).getEditor().getText().equals("Grace Hopper"));
        assertFalse(checkboxes(controller).get(RoomType.KITCHEN).isSelected());
    }

    @Test
    void ignoredStaleEnvironmentReloadDoesNotReplaceLatestRows() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        ControlledUiTaskRunner runner = new ControlledUiTaskRunner();
        EnvironmentController controller = loadController(customers, environments, runner);

        EnvironmentCustomerRow stale = new EnvironmentCustomerRow(
                "stale", "Stale", List.of("Kitchen"));
        EnvironmentCustomerRow latest = new EnvironmentCustomerRow(
                "latest", "Latest", List.of("Office"));

        fx(() -> {
            runner.succeedNext(List.of(CUSTOMER));
            runner.succeedNext(List.of());
            ReflectionTestUtils.invokeMethod(controller, "loadEnvironments");
            PendingOperation<?> oldReload = runner.pendingExecute();
            ReflectionTestUtils.invokeMethod(controller, "loadEnvironments");
            PendingOperation<?> newReload = runner.pendingExecute();
            oldReload.succeed(List.of(
                    new EnvironmentRow("stale", "stale", "Stale", "Kitchen")));
            newReload.succeed(List.of(
                    new EnvironmentRow("latest", "latest", "Latest", "Office")));
            return null;
        });

        assertEquals(List.of(latest), table(controller).getItems());
        assertFalse(table(controller).getItems().contains(stale));
    }

    @Test
    void refreshCustomersReloadsCustomerAndEnvironmentLists() throws Exception {
        CustomerService customers = mock(CustomerService.class);
        RemoteEnvironmentService environments = mock(RemoteEnvironmentService.class);
        CustomerRow refreshed = new CustomerRow(
                "server-customer", "Ada Byron", null, null, null);
        when(customers.findByName("")).thenReturn(
                List.of(CUSTOMER), List.of(refreshed));
        when(environments.findAll()).thenReturn(List.of(ENVIRONMENT));
        EnvironmentController controller = loadController(customers, environments);

        fx(() -> {
            combo(controller).getSelectionModel().select(CUSTOMER);
            ReflectionTestUtils.invokeMethod(controller, "showCustomRoomEntry");
            customRoomField(controller).setText("Garage");
            StatusLabelSupport.setSuccess(status(controller),
                    "previous success");
            controller.refreshCustomers();
            return null;
        });

        assertEquals(List.of(refreshed), combo(controller).getItems());
        assertEquals("server-customer", combo(controller).getValue().id());
        assertEquals("Ada Byron", combo(controller).getValue().fullName());
        assertEquals("Garage", customRoomField(controller).getText());
        assertEquals("", status(controller).getText());
        verify(customers, org.mockito.Mockito.times(2)).findByName("");
    }

    private static EnvironmentController loadController(
            CustomerService customers,
            RemoteEnvironmentService environments
    ) throws Exception {
        return loadController(customers, environments, new SynchronousUiTaskRunner());
    }

    private static EnvironmentController loadController(
            CustomerService customers,
            RemoteEnvironmentService environments,
            UiTaskRunner runner
    ) throws Exception {
        EnvironmentController controller = new EnvironmentController(
                customers, environments, runner);
        FXMLLoader loader = new FXMLLoader(
                EnvironmentControllerHttpTest.class.getResource("environment-view.fxml"),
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
    private static ComboBox<CustomerRow> combo(EnvironmentController controller) {
        return (ComboBox<CustomerRow>) ReflectionTestUtils.getField(
                controller, "customerComboBox");
    }

    @SuppressWarnings("unchecked")
    private static TableView<EnvironmentCustomerRow> table(
            EnvironmentController controller
    ) {
        return (TableView<EnvironmentCustomerRow>) ReflectionTestUtils.getField(
                controller, "environmentTable");
    }

    @SuppressWarnings("unchecked")
    private static Map<RoomType, CheckBox> checkboxes(EnvironmentController controller) {
        return (Map<RoomType, CheckBox>) ReflectionTestUtils.getField(
                controller, "roomTypeCheckBoxes");
    }

    private static Label status(EnvironmentController controller) {
        return (Label) ReflectionTestUtils.getField(controller, "statusLabel");
    }

    private static Label validation(EnvironmentController controller) {
        return (Label) ReflectionTestUtils.getField(controller, "validationLabel");
    }

    private static Button saveButton(EnvironmentController controller) {
        return (Button) ReflectionTestUtils.getField(controller, "saveButton");
    }

    private static VBox roomsStep(EnvironmentController controller) {
        return (VBox) ReflectionTestUtils.getField(controller, "roomsStep");
    }

    private static Button addCustomRoomButton(EnvironmentController controller) {
        return (Button) ReflectionTestUtils.getField(controller, "addCustomRoomButton");
    }

    private static VBox customRoomEntry(EnvironmentController controller) {
        return (VBox) ReflectionTestUtils.getField(controller, "customRoomEntry");
    }

    private static javafx.scene.control.TextField customRoomField(
            EnvironmentController controller
    ) {
        return (javafx.scene.control.TextField)
                ReflectionTestUtils.getField(controller, "customRoomField");
    }

    private static Button cancelButton(EnvironmentController controller) {
        return (Button) ReflectionTestUtils.getField(controller, "cancelButton");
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
    }

    private static final class ControlledUiTaskRunner extends UiTaskRunner {
        private final Deque<PendingOperation<?>> operations = new ArrayDeque<>();

        @Override
        public <T> void execute(
                Callable<T> operation,
                ResourceBundle messages,
                Consumer<T> onSuccess,
                Consumer<String> onFailure
        ) {
            operations.add(new PendingOperation<>(operation, onSuccess, onFailure));
        }

        private void succeedNext(Object value) {
            pendingExecute().succeed(value);
        }

        private PendingOperation<?> pendingExecute() {
            PendingOperation<?> operation = operations.pollFirst();
            if (operation == null) {
                throw new AssertionError("No pending UI operation");
            }
            return operation;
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

        private void fail(String message) {
            onFailure.accept(message);
        }
    }
}

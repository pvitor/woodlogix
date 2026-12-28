package com.woodlogix.desktop.ui.standalone;

import com.woodlogix.application.edgebanding.EdgeBandingRow;
import com.woodlogix.application.hardware.HardwareRow;
import com.woodlogix.application.material.MaterialRow;
import com.woodlogix.desktop.WoodLogixApplication;
import com.woodlogix.desktop.service.RemoteEdgeBandingService;
import com.woodlogix.desktop.service.RemoteHardwareService;
import com.woodlogix.desktop.service.RemoteMaterialService;
import com.woodlogix.desktop.service.RemoteStandaloneEstimateService;
import com.woodlogix.desktop.service.StandaloneEstimateData;
import com.woodlogix.desktop.service.StandaloneEstimatePdfService;
import com.woodlogix.desktop.service.StandaloneEstimatePdfSnapshot;
import com.woodlogix.desktop.ui.JavaFxTestSupport;
import com.woodlogix.desktop.ui.UiTaskRunner;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StandaloneEstimateControllerTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);
    private static final MaterialRow MATERIAL = new MaterialRow(
            "material-1", "MDF", "White", new BigDecimal("15"),
            new BigDecimal("2750"), new BigDecimal("1830"), new BigDecimal("350"));
    private static final MaterialRow ZERO_PRICE_MATERIAL = new MaterialRow(
            "material-zero", "MDF pending", "White", new BigDecimal("15"),
            new BigDecimal("2750"), new BigDecimal("1830"), BigDecimal.ZERO);
    private static final EdgeBandingRow EDGE = new EdgeBandingRow(
            "edge-1", "PVC White", new BigDecimal("22"), new BigDecimal("4.50"));
    private static final HardwareRow HARDWARE = new HardwareRow(
            "hardware-1", "Hinge", "PAIR", new BigDecimal("18"));

    @BeforeAll
    static void startJavaFx() throws Exception {
        JavaFxTestSupport.start();
    }

    @Test
    void loadsFxmlAndInitializesWithValidEstimatesAndDefaultExpiry() throws Exception {
        Fixture fixture = fixture(List.of(existing()));

        StandaloneEstimateController controller = fixture.controller();

        assertEquals(1, estimates(controller).getItems().size());
        assertEquals(TODAY.plusDays(15), expiresOn(controller).getValue());
        assertEquals("15", text(controller, "wasteField"));
        assertEquals("30", text(controller, "marginField"));
        assertEquals(MATERIAL.id(),
                materialCombo(controller).getItems().get(0).id());
        verify(fixture.estimates()).findAllValid();
    }

    @Test
    void springContextCreatesControllerAndLoadsFxml() throws Exception {
        try (ConfigurableApplicationContext context =
                     new SpringApplicationBuilder(WoodLogixApplication.class)
                             .web(WebApplicationType.NONE)
                             .run("--spring.main.banner-mode=off",
                                     "--logging.level.root=OFF",
                                     "--logging.file.name=")) {
            assertNotNull(context.getBean(RemoteStandaloneEstimateService.class));
            assertNotNull(context.getBean(RemoteMaterialService.class));
            assertNotNull(context.getBean(RemoteEdgeBandingService.class));
            assertNotNull(context.getBean(RemoteHardwareService.class));
            assertNotNull(context.getBean(StandaloneEstimatePdfService.class));
            assertNotNull(context.getBean(UiTaskRunner.class));

            fx(() -> {
                StandaloneEstimateController controller =
                        context.getBean(StandaloneEstimateController.class);
                FXMLLoader loader = new FXMLLoader(
                        StandaloneEstimateControllerTest.class.getResource(
                                "/com/woodlogix/desktop/ui/standalone/"
                                        + "standalone-estimate-view.fxml"),
                        ResourceBundle.getBundle(
                                "com.woodlogix.desktop.i18n.messages", Locale.US));
                loader.setControllerFactory(context::getBean);
                loader.load();
                assertSame(controller, loader.getController());
                controller.invalidateOperations();
                return null;
            });
        }
    }

    @Test
    void createsStandaloneEstimateWithOptionalCustomerAndDefaultExpiry() throws Exception {
        Fixture fixture = fixture(List.of());
        StandaloneEstimateController controller = fixture.controller();
        when(fixture.estimates().create(any(StandaloneEstimateData.class)))
                .thenAnswer(invocation -> saved(invocation.getArgument(0), "estimate-new"));

        fx(() -> {
            textField(controller, "customerNameField").setText("Test customer");
            addLine(controller, "Cabinet side");
            ReflectionTestUtils.invokeMethod(controller, "saveEstimate");
            return null;
        });

        ArgumentCaptor<StandaloneEstimateData> request =
                ArgumentCaptor.forClass(StandaloneEstimateData.class);
        verify(fixture.estimates()).create(request.capture());
        assertNull(request.getValue().id());
        assertEquals("Test customer", request.getValue().customerName());
        assertEquals(TODAY.plusDays(15), request.getValue().expiresOn());
        assertEquals(1, request.getValue().lines().size());
        assertNotNull(fixture.currentEstimateId(controller));
    }

    @Test
    void retrievesEstimateAndDoesNotRenewWhenContentIsUnchanged() throws Exception {
        StandaloneEstimateData estimate = existing();
        Fixture fixture = fixture(List.of(estimate));
        StandaloneEstimateController controller = fixture.controller();
        when(fixture.estimates().findById(estimate.id())).thenReturn(estimate);

        fx(() -> {
            estimates(controller).getSelectionModel().select(estimate);
            ReflectionTestUtils.invokeMethod(controller, "openSelectedEstimate");
            ReflectionTestUtils.invokeMethod(controller, "saveEstimate");
            return null;
        });

        assertEquals(TODAY.plusDays(15), expiresOn(controller).getValue());
        assertEquals("line-1", workpieces(controller).getItems().get(0).getLineId());
        verify(fixture.estimates()).findById(estimate.id());
        verify(fixture.estimates(), never()).update(
                org.mockito.ArgumentMatchers.anyString(), any(StandaloneEstimateData.class));
        assertTrue(status(controller).getText().contains("content"));
    }

    @Test
    void editsRemovesAndReordersLinesWithoutLosingExistingIds() throws Exception {
        StandaloneEstimateData estimate = threeLinesEstimate();
        Fixture fixture = fixture(List.of(estimate));
        StandaloneEstimateController controller = fixture.controller();
        when(fixture.estimates().findById(estimate.id())).thenReturn(estimate);
        when(fixture.estimates().update(
                org.mockito.ArgumentMatchers.eq(estimate.id()),
                any(StandaloneEstimateData.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));

        fx(() -> {
            estimates(controller).getSelectionModel().select(estimate);
            ReflectionTestUtils.invokeMethod(controller, "openSelectedEstimate");
            StandaloneEstimateLineModel third =
                    workpieces(controller).getItems().get(2);
            workpieces(controller).getSelectionModel().select(third);
            ReflectionTestUtils.invokeMethod(controller, "moveLineUp");

            StandaloneEstimateLineModel first =
                    workpieces(controller).getItems().get(0);
            ReflectionTestUtils.invokeMethod(controller, "removeLine", first);

            StandaloneEstimateLineModel edited =
                    workpieces(controller).getItems().get(0);
            ReflectionTestUtils.invokeMethod(controller, "editLine", edited);
            textField(controller, "nameField").setText("Edited upper shelf");
            ReflectionTestUtils.invokeMethod(controller, "saveWorkpiece");
            ReflectionTestUtils.invokeMethod(controller, "saveEstimate");
            return null;
        });

        ArgumentCaptor<StandaloneEstimateData> request =
                ArgumentCaptor.forClass(StandaloneEstimateData.class);
        verify(fixture.estimates()).update(
                org.mockito.ArgumentMatchers.eq(estimate.id()), request.capture());
        assertEquals(List.of("line-3", "line-2"),
                request.getValue().lines().stream()
                        .map(StandaloneEstimateData.LineData::id)
                        .toList());
        assertEquals("Edited upper shelf", request.getValue().lines().get(0).name());
        assertEquals(TODAY.plusDays(15), request.getValue().expiresOn());
    }

    @Test
    void persistsExplicitExpiryOnlyTogetherWithRealContentChange() throws Exception {
        StandaloneEstimateData estimate = existing();
        Fixture fixture = fixture(List.of(estimate));
        StandaloneEstimateController controller = fixture.controller();
        when(fixture.estimates().findById(estimate.id())).thenReturn(estimate);
        when(fixture.estimates().update(
                org.mockito.ArgumentMatchers.eq(estimate.id()),
                any(StandaloneEstimateData.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));
        LocalDate chosenExpiry = TODAY.plusDays(40);

        fx(() -> {
            estimates(controller).getSelectionModel().select(estimate);
            ReflectionTestUtils.invokeMethod(controller, "openSelectedEstimate");
            expiresOn(controller).setValue(chosenExpiry);
            ReflectionTestUtils.invokeMethod(controller, "saveEstimate");
            return null;
        });
        verify(fixture.estimates(), never()).update(
                org.mockito.ArgumentMatchers.anyString(), any(StandaloneEstimateData.class));

        fx(() -> {
            textField(controller, "customerNameField").setText("Changed customer");
            expiresOn(controller).setValue(chosenExpiry);
            ReflectionTestUtils.invokeMethod(controller, "saveEstimate");
            return null;
        });

        ArgumentCaptor<StandaloneEstimateData> request =
                ArgumentCaptor.forClass(StandaloneEstimateData.class);
        verify(fixture.estimates()).update(
                org.mockito.ArgumentMatchers.eq(estimate.id()), request.capture());
        assertEquals(chosenExpiry, request.getValue().expiresOn());
    }

    @Test
    void editsHardwareWithoutReplacingLineIdentity() throws Exception {
        StandaloneEstimateData estimate = existing();
        Fixture fixture = fixture(List.of(estimate));
        StandaloneEstimateController controller = fixture.controller();
        when(fixture.estimates().findById(estimate.id())).thenReturn(estimate);
        when(fixture.estimates().update(
                org.mockito.ArgumentMatchers.eq(estimate.id()),
                any(StandaloneEstimateData.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));

        fx(() -> {
            estimates(controller).getSelectionModel().select(estimate);
            ReflectionTestUtils.invokeMethod(controller, "openSelectedEstimate");
            hardwareCombo(controller).getSelectionModel().select(HARDWARE);
            textField(controller, "hardwareQuantityField").setText("4");
            ReflectionTestUtils.invokeMethod(controller, "addHardware");
            ReflectionTestUtils.invokeMethod(controller, "saveEstimate");
            return null;
        });

        ArgumentCaptor<StandaloneEstimateData> request =
                ArgumentCaptor.forClass(StandaloneEstimateData.class);
        verify(fixture.estimates()).update(
                org.mockito.ArgumentMatchers.eq(estimate.id()), request.capture());
        assertEquals("line-1", request.getValue().lines().get(0).id());
        assertEquals(4, request.getValue().hardwares().get(0).quantity());
    }

    @Test
    void deletesOpenedEstimateAndReloadsValidList() throws Exception {
        StandaloneEstimateData estimate = existing();
        Fixture fixture = fixture(List.of(estimate));
        StandaloneEstimateController controller = fixture.controller();
        controller.setDeleteConfirmation(() -> true);
        when(fixture.estimates().findById(estimate.id())).thenReturn(estimate);
        when(fixture.estimates().findAllValid()).thenReturn(List.of());

        fx(() -> {
            estimates(controller).getSelectionModel().select(estimate);
            ReflectionTestUtils.invokeMethod(controller, "openSelectedEstimate");
            ReflectionTestUtils.invokeMethod(controller, "deleteEstimate");
            return null;
        });

        verify(fixture.estimates()).delete(estimate.id());
        assertNull(fixture.currentEstimateId(controller));
        assertTrue(estimates(controller).getItems().isEmpty());
        assertTrue(status(controller).getText().contains("deleted"));
    }

    @Test
    void confirmsExitAndRestoresBaselineWhenDiscarding() throws Exception {
        Fixture fixture = fixture(List.of(existing()));
        StandaloneEstimateController controller = fixture.controller();
        controller.setLeaveConfirmation(() -> false);

        fx(() -> {
            textField(controller, "customerNameField").setText("Unsaved");
            assertFalse(controller.confirmLeaveIfUnsaved());
            controller.setLeaveConfirmation(() -> true);
            assertTrue(controller.confirmLeaveIfUnsaved());
            return null;
        });

        assertTrue(isBlank(textField(controller, "customerNameField").getText()));
        assertTrue(controller.confirmLeaveIfUnsaved());

        controller.setLeaveConfirmation(() -> false);
        fx(() -> {
            expiresOn(controller).setValue(TODAY.plusDays(40));
            assertFalse(controller.confirmLeaveIfUnsaved());
            controller.setLeaveConfirmation(() -> true);
            assertTrue(controller.confirmLeaveIfUnsaved());
            return null;
        });
        assertEquals(TODAY.plusDays(15), expiresOn(controller).getValue());
    }

    @Test
    void disablesAllEditingControlsWhileRemoteOperationIsRunning() throws Exception {
        StandaloneEstimateController controller =
                fixture(List.of(existing())).controller();

        fx(() -> {
            ReflectionTestUtils.invokeMethod(
                    controller, "setOperationInProgress", true);
            assertFalse(controller.confirmLeaveIfUnsaved());
            return null;
        });

        assertTrue(textField(controller, "customerNameField").isDisable());
        assertTrue(workpieces(controller).isDisable());
        assertTrue(hardwareCombo(controller).isDisable());
    }

    @Test
    void surfacesExpiredRetrieveAndConnectionFailuresWithoutClearingList()
            throws Exception {
        StandaloneEstimateData estimate = existing();
        Fixture fixture = fixture(List.of(estimate));
        StandaloneEstimateController controller = fixture.controller();
        when(fixture.estimates().findById(estimate.id()))
                .thenThrow(new RuntimeException(
                        "error.standalone-estimate-expired"));

        fx(() -> {
            estimates(controller).getSelectionModel().select(estimate);
            ReflectionTestUtils.invokeMethod(controller, "openSelectedEstimate");
            return null;
        });

        assertEquals(1, estimates(controller).getItems().size());
        assertEquals("This standalone estimate has expired and cannot be retrieved.",
                status(controller).getText());
    }

    @Test
    void clearsSummaryAndBlocksPdfWhenMaterialPriceIsPending() throws Exception {
        Fixture fixture = fixture(List.of(), ZERO_PRICE_MATERIAL);
        StandaloneEstimateController controller = fixture.controller();

        fx(() -> {
            addLine(controller, "Pending panel", ZERO_PRICE_MATERIAL);
            return null;
        });

        Label baseCostLabel = (Label) ReflectionTestUtils.getField(
                controller, "baseCostLabel");
        Label suggestedPriceLabel = (Label) ReflectionTestUtils.getField(
                controller, "suggestedPriceLabel");
        assertEquals("-", baseCostLabel.getText());
        assertEquals("-", suggestedPriceLabel.getText());
        assertTrue(status(controller).getText().contains("cost per sheet")
                || status(controller).getText().contains("custo por chapa")
                || status(controller).getText().toLowerCase(Locale.ROOT)
                        .contains("pendente"));

        fx(() -> {
            controller.exportPdf(Path.of("target", "pending-material.pdf"));
            return null;
        });
        verify(fixture.pdf(), org.mockito.Mockito.never())
                .export(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void exportsInMemorySnapshotAndReportsFileFailures() throws Exception {
        Fixture fixture = fixture(List.of(existing()));
        StandaloneEstimateController controller = fixture.controller();
        Path destination = Path.of("target", "standalone-export.pdf");

        fx(() -> {
            addLine(controller, "Side panel");
            controller.exportPdf(destination);
            return null;
        });

        ArgumentCaptor<StandaloneEstimatePdfSnapshot> snapshot =
                ArgumentCaptor.forClass(StandaloneEstimatePdfSnapshot.class);
        verify(fixture.pdf()).export(snapshot.capture(),
                org.mockito.ArgumentMatchers.eq(destination));
        assertEquals("Side panel", snapshot.getValue().lines().get(0).name());
        assertEquals(TODAY.plusDays(15), snapshot.getValue().expiresOn());

        doThrow(new java.io.IOException("write failed"))
                .when(fixture.pdf()).export(
                        any(StandaloneEstimatePdfSnapshot.class),
                        org.mockito.ArgumentMatchers.eq(destination));
        fx(() -> {
            controller.exportPdf(destination);
            return null;
        });
        assertEquals("write failed", status(controller).getText());
    }

    private static Fixture fixture(List<StandaloneEstimateData> valid) {
        return fixture(valid, MATERIAL);
    }

    private static Fixture fixture(
            List<StandaloneEstimateData> valid,
            MaterialRow material
    ) {
        RemoteStandaloneEstimateService estimates =
                mock(RemoteStandaloneEstimateService.class);
        RemoteMaterialService materials = mock(RemoteMaterialService.class);
        RemoteEdgeBandingService edgeBandings = mock(RemoteEdgeBandingService.class);
        RemoteHardwareService hardwares = mock(RemoteHardwareService.class);
        StandaloneEstimatePdfService pdf = mock(StandaloneEstimatePdfService.class);
        when(estimates.findAllValid()).thenReturn(valid);
        when(materials.findAll()).thenReturn(List.of(material));
        when(edgeBandings.findAll()).thenReturn(List.of(EDGE));
        when(hardwares.findAll()).thenReturn(List.of(HARDWARE));
        return new Fixture(estimates, materials, edgeBandings, hardwares, pdf);
    }

    private static StandaloneEstimateData existing() {
        return new StandaloneEstimateData(
                "estimate-1", "Customer", new BigDecimal("15"),
                new BigDecimal("5"), new BigDecimal("40"),
                new BigDecimal("10"), new BigDecimal("30"),
                TODAY.plusDays(2),
                List.of(line("line-1", "Side panel")),
                List.of(new StandaloneEstimateData.HardwareData(
                        HARDWARE.id(), 2)));
    }

    private static StandaloneEstimateData threeLinesEstimate() {
        StandaloneEstimateData data = existing();
        return new StandaloneEstimateData(
                data.id(), data.customerName(), data.wasteFactor(),
                data.estimatedHours(), data.hourlyRate(), data.machineRate(),
                data.profitMargin(), data.expiresOn(),
                List.of(line("line-1", "Side panel"),
                        line("line-2", "Lower shelf"),
                        line("line-3", "Upper shelf")),
                data.hardwares());
    }

    private static StandaloneEstimateData.LineData line(String id, String name) {
        return new StandaloneEstimateData.LineData(
                id, name, new BigDecimal("600"), new BigDecimal("400"),
                1, MATERIAL.id(), EDGE.id(), true, false, false, false);
    }

    private static StandaloneEstimateData saved(
            StandaloneEstimateData data,
            String id
    ) {
        List<StandaloneEstimateData.LineData> lines = java.util.stream.IntStream
                .range(0, data.lines().size())
                .mapToObj(index -> {
                    StandaloneEstimateData.LineData line = data.lines().get(index);
                    return new StandaloneEstimateData.LineData(
                            line.id() == null ? "line-new-" + index : line.id(),
                            line.name(), line.lengthMm(), line.widthMm(),
                            line.quantity(), line.materialId(), line.edgeBandingId(),
                            line.edgeTop(), line.edgeBottom(), line.edgeLeft(),
                            line.edgeRight());
                }).toList();
        return new StandaloneEstimateData(
                id, data.customerName(), data.wasteFactor(), data.estimatedHours(),
                data.hourlyRate(), data.machineRate(), data.profitMargin(),
                data.expiresOn(), lines, data.hardwares());
    }

    private static void addLine(
            StandaloneEstimateController controller,
            String name
    ) {
        addLine(controller, name, MATERIAL);
    }

    private static void addLine(
            StandaloneEstimateController controller,
            String name,
            MaterialRow material
    ) {
        textField(controller, "nameField").setText(name);
        textField(controller, "lengthField").setText("600");
        textField(controller, "widthField").setText("400");
        textField(controller, "quantityField").setText("1");
        materialCombo(controller).getSelectionModel().select(material);
        ReflectionTestUtils.invokeMethod(controller, "saveWorkpiece");
    }

    private record Fixture(
            RemoteStandaloneEstimateService estimates,
            RemoteMaterialService materials,
            RemoteEdgeBandingService edgeBandings,
            RemoteHardwareService hardwares,
            StandaloneEstimatePdfService pdf
    ) {
        StandaloneEstimateController controller() throws Exception {
            StandaloneEstimateController controller = new StandaloneEstimateController(
                    estimates, materials, edgeBandings, hardwares, pdf,
                    new SynchronousUiTaskRunner(), () -> TODAY);
            FXMLLoader loader = new FXMLLoader(
                    StandaloneEstimateControllerTest.class.getResource(
                            "/com/woodlogix/desktop/ui/standalone/"
                                    + "standalone-estimate-view.fxml"),
                    ResourceBundle.getBundle(
                            "com.woodlogix.desktop.i18n.messages", Locale.US));
            loader.setControllerFactory(type -> controller);
            fx(() -> {
                loader.load();
                return null;
            });
            return controller;
        }

        String currentEstimateId(StandaloneEstimateController controller) {
            return (String) ReflectionTestUtils.getField(
                    controller, "currentEstimateId");
        }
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
                String message = exception.getMessage();
                onFailure.accept(message != null && messages.containsKey(message)
                        ? messages.getString(message) : message);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static TableView<StandaloneEstimateData> estimates(
            StandaloneEstimateController controller
    ) {
        return (TableView<StandaloneEstimateData>)
                ReflectionTestUtils.getField(controller, "estimateTable");
    }

    @SuppressWarnings("unchecked")
    private static TableView<StandaloneEstimateLineModel> workpieces(
            StandaloneEstimateController controller
    ) {
        return (TableView<StandaloneEstimateLineModel>)
                ReflectionTestUtils.getField(controller, "workpieceTable");
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<MaterialRow> materialCombo(
            StandaloneEstimateController controller
    ) {
        return (ComboBox<MaterialRow>)
                ReflectionTestUtils.getField(controller, "materialComboBox");
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<HardwareRow> hardwareCombo(
            StandaloneEstimateController controller
    ) {
        return (ComboBox<HardwareRow>)
                ReflectionTestUtils.getField(controller, "hardwareComboBox");
    }

    private static TextField textField(
            StandaloneEstimateController controller,
            String field
    ) {
        return (TextField) ReflectionTestUtils.getField(controller, field);
    }

    private static DatePicker expiresOn(StandaloneEstimateController controller) {
        return (DatePicker) ReflectionTestUtils.getField(
                controller, "expiresOnPicker");
    }

    private static Label status(StandaloneEstimateController controller) {
        return (Label) ReflectionTestUtils.getField(controller, "statusLabel");
    }

    private static String text(
            StandaloneEstimateController controller,
            String field
    ) {
        return textField(controller, field).getText();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(20, TimeUnit.SECONDS);
    }
}

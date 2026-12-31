package com.woodlogix.desktop.ui.pricing;

import com.woodlogix.application.edgebanding.EdgeBandingRow;
import com.woodlogix.application.hardware.HardwareRow;
import com.woodlogix.application.material.MaterialRow;
import com.woodlogix.application.sales.SalesProjectRow;
import com.woodlogix.application.workpiece.ProjectWorkpieceRow;
import com.woodlogix.core.enums.SalesStage;
import com.woodlogix.core.model.HardwareUsage;
import com.woodlogix.desktop.service.*;
import com.woodlogix.desktop.api.client.Balcao01CommercialCompositionApiClient;
import com.woodlogix.desktop.ui.JavaFxTestSupport;
import com.woodlogix.desktop.ui.StatusLabelSupport;
import com.woodlogix.desktop.ui.UiTaskRunner;
import javafx.application.Platform;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.stage.WindowEvent;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.function.BooleanSupplier;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PricingControllerMaterialTest {
    private final RemoteSalesPipelineService pipeline =
            mock(RemoteSalesPipelineService.class);
    private final RemoteProjectWorkpieceService pieces =
            mock(RemoteProjectWorkpieceService.class);
    private final RemoteEstimateDraftService drafts =
            mock(RemoteEstimateDraftService.class);
    private UiTaskRunner runner;
    private PricingController controller;
    private final MaterialRow original = new MaterialRow("material", "MDF", "White",
            bd("18"), bd("1000"), bd("1000"), bd("100"));
    private final MaterialRow changed = new MaterialRow("material", "MDF", "White",
            bd("18"), bd("1000"), bd("1000"), bd("250"));
    private final EdgeBandingRow edge = new EdgeBandingRow("edge", "PVC", bd("22"), bd("2.50"));
    private final EdgeBandingRow edgeChanged = new EdgeBandingRow("edge", "PVC", bd("22"), bd("9.00"));

    @Test
    void refreshCatalogsUsesRemoteSalesPipelineService() throws Exception {
        when(pipeline.findPipeline()).thenReturn(Map.of(
                SalesStage.CONTACT,
                List.of(new SalesProjectRow(
                        "project", "Project", "Customer", null, null,
                        "Kitchen", bd("100"), SalesStage.CONTACT))));

        fx(() -> {
            ReflectionTestUtils.invokeMethod(controller, "refreshCatalogs");
            return null;
        });

        verify(pipeline, timeout(5000)).findPipeline();
        assertEquals(1, projectCombo().getItems().size());
    }

    @BeforeAll
    static void startJavaFx() throws Exception {
        JavaFxTestSupport.start();
    }

    @BeforeEach
    void setUp() throws Exception {
        runner = new UiTaskRunner();
        fx(() -> {
            controller = new PricingController(pipeline, pieces,
                    mock(RemoteMaterialService.class), mock(RemoteEdgeBandingService.class),
                    mock(RemoteHardwareService.class), drafts, runner);
            var loader = new FXMLLoader(getClass().getResource("pricing-view.fxml"),
                    ResourceBundle.getBundle("com.woodlogix.desktop.i18n.messages", Locale.US));
            loader.setControllerFactory(type -> type == PricingController.class ? controller
                    : new Balcao01CompositionController(
                            mock(Balcao01CommercialCompositionApiClient.class), runner));
            loader.load();
            ReflectionTestUtils.setField(controller, "materials", List.of(original));
            materialCombo().getItems().setAll(original);
            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> true);
            ReflectionTestUtils.setField(
                    controller,
                    "standaloneWorkpieceConfirmation",
                    (BooleanSupplier) () -> true);
            ReflectionTestUtils.setField(
                    controller,
                    "projectContextConfirmation",
                    (BooleanSupplier) () -> true);
            return null;
        });
    }

    @Test
    void clearsProjectSummaryWhenMaterialPriceIsZero() throws Exception {
        MaterialRow pending = new MaterialRow(
                "material-zero", "MDF pending", "White",
                bd("18"), bd("2750"), bd("1840"), BigDecimal.ZERO);
        fx(() -> {
            ReflectionTestUtils.setField(controller, "materials", List.of(pending));
            materialCombo().getItems().setAll(pending);
            materialCombo().getSelectionModel().select(pending);
            fillForm();
            ReflectionTestUtils.invokeMethod(controller, "saveWorkpiece");
            return null;
        });

        Label baseCost = (Label) ReflectionTestUtils.getField(
                controller, "baseCostLabel");
        Label suggestedPrice = (Label) ReflectionTestUtils.getField(
                controller, "suggestedPriceLabel");
        assertEquals("—", baseCost.getText());
        assertEquals("—", suggestedPrice.getText());
        assertTrue(statusLabel().getText().toLowerCase(Locale.ROOT)
                .contains("cost") || statusLabel().getText().toLowerCase(Locale.ROOT)
                .contains("custo"));
    }

    @Test
    void draftStatusMovesThroughPendingSavingSuccessAndFailure() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            field("wasteField").setText("20");
            assertEquals("Changes pending", draftStatus().getText());
            assertFalse(draftStatus().getStyleClass().contains("status-success"));
            assertFalse(draftStatus().getStyleClass().contains("status-error"));

            ReflectionTestUtils.invokeMethod(controller, "saveDraft");
            assertEquals("Saving draft...", draftStatus().getText());
            assertFalse(draftStatus().getStyleClass().contains("status-error"));
            PendingOperation<?> success = controlled.lastOperation();
            success.succeed();
            assertEquals("Estimate draft saved automatically.",
                    draftStatus().getText());
            assertTrue(draftStatus().getStyleClass().contains("status-success"));

            ReflectionTestUtils.invokeMethod(controller, "saveDraft");
            assertEquals("Saving draft...", draftStatus().getText());
            controlled.lastOperation().fail("server unavailable");
            assertEquals("Draft was not saved", draftStatus().getText());
            assertTrue(draftStatus().getStyleClass().contains("status-error"));

            field("hoursField").setText("3");
            assertEquals("Changes pending", draftStatus().getText());
            return null;
        });
    }

    @Test
    void invalidDraftInvalidatesOldSaveCallback() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            field("wasteField").setText("20");
            ReflectionTestUtils.invokeMethod(controller, "saveDraft");
            PendingOperation<?> oldSave = controlled.lastOperation();

            field("marginField").setText("100");
            ReflectionTestUtils.invokeMethod(controller, "saveDraft");

            oldSave.succeed();
            assertEquals("Draft was not saved", draftStatus().getText());
            return null;
        });
    }

    @Test
    void oldDraftHttpFailureDoesNotReplaceRecentFunctionalStatus() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            field("wasteField").setText("20");
            ReflectionTestUtils.invokeMethod(controller, "saveDraft");
            PendingOperation<?> oldSave = controlled.lastOperation();

            StatusLabelSupport.setSuccess(statusLabel(), "Piece added.");
            field("wasteField").setText("25");
            PauseTransition timer = (PauseTransition) ReflectionTestUtils
                    .getField(controller, "draftSaveTimer");
            timer.stop();
            oldSave.fail("old failure");
            ReflectionTestUtils.invokeMethod(controller, "saveDraft");
            PendingOperation<?> newSave = controlled.lastOperation();

            newSave.fail("new failure");
            assertEquals("new failure", statusLabel().getText());
            assertEquals("new failure", statusLabel().getText());
            assertEquals("Draft was not saved", draftStatus().getText());
            return null;
        });
    }

    @Test
    void manualSaveStopsPendingDebounceBeforeStartingOneOperation() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            field("wasteField").setText("20");
            PauseTransition timer = (PauseTransition) ReflectionTestUtils
                    .getField(controller, "draftSaveTimer");
            assertEquals(Animation.Status.RUNNING, timer.getStatus());

            ReflectionTestUtils.invokeMethod(controller, "saveDraft");
            assertEquals(Animation.Status.STOPPED, timer.getStatus());
            assertEquals("Saving draft...", draftStatus().getText());
            assertEquals(1, controlled.operationCount());
            return null;
        });
    }

    @Test
    void oldDraftCallbackDoesNotKeepInProgressAndNewEditResavesAfterSwapFailure()
            throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        final PendingOperation<?>[] oldSaveHolder = new PendingOperation<?>[1];
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);

            field("wasteField").setText("15");
            ReflectionTestUtils.invokeMethod(controller, "saveDraft");
            assertTrue((boolean) ReflectionTestUtils.getField(
                    controller, "draftSaveInProgress"));
            oldSaveHolder[0] = controlled.lastOperation();

            field("wasteField").setText("20");
            assertEquals("Changes pending", draftStatus().getText());

            projectCombo().getSelectionModel().select(second);
            return null;
        });

        fx(() -> {
            oldSaveHolder[0].succeed();
            assertFalse((boolean) ReflectionTestUtils.getField(
                    controller, "draftSaveInProgress"));
            return null;
        });
        PendingOperation<?> loadOperation = controlled.lastOperation();
        loadOperation.fail("server unavailable");

        fx(() -> {
            assertEquals("first", projectCombo().getValue().id());
            assertEquals("Changes pending", draftStatus().getText());
            PauseTransition timer = (PauseTransition) ReflectionTestUtils
                    .getField(controller, "draftSaveTimer");
            assertEquals(Animation.Status.RUNNING, timer.getStatus());
            return null;
        });

        fx(() -> {
            PauseTransition timer = (PauseTransition) ReflectionTestUtils
                    .getField(controller, "draftSaveTimer");
            assertEquals(Animation.Status.RUNNING, timer.getStatus());
            return null;
        });

        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (controlled.operationCount() < 3
                && System.nanoTime() < deadline) {
            Thread.sleep(20);
        }
        assertEquals(3, controlled.operationCount());
        PendingOperation<?> latestSave = controlled.lastOperation();
        fx(() -> {
            assertNotSame(oldSaveHolder[0], latestSave);
            EstimateDraftData latestDraft =
                    (EstimateDraftData) ReflectionTestUtils.invokeMethod(
                            controller, "buildDraftData");
            assertEquals(new BigDecimal("20"),
                    latestDraft.wasteFactor());
            return null;
        });
    }

    @Test
    void pendingDraftSaveRestartsAfterProjectLoadFailure() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            field("wasteField").setText("20");
            assertEquals("Changes pending", draftStatus().getText());

            PauseTransition timer = (PauseTransition) ReflectionTestUtils
                    .getField(controller, "draftSaveTimer");
            assertEquals(Animation.Status.RUNNING, timer.getStatus());

            projectCombo().getSelectionModel().select(second);
            return null;
        });

        fx(() -> {
            PauseTransition timer = (PauseTransition) ReflectionTestUtils
                    .getField(controller, "draftSaveTimer");
            assertEquals(Animation.Status.STOPPED, timer.getStatus());
            return null;
        });
        PendingOperation<?> loadOperation = controlled.lastOperation();
        loadOperation.fail("server unavailable");

        fx(() -> {
            assertEquals("Changes pending", draftStatus().getText());
            PauseTransition timer = (PauseTransition) ReflectionTestUtils
                    .getField(controller, "draftSaveTimer");
            assertEquals(Animation.Status.RUNNING, timer.getStatus());
            assertFalse(draftStatus().getStyleClass().contains("status-error"));
            assertEquals(1, controlled.operationCount());
            return null;
        });
    }

    @Test
    void refreshCatalogsKeepsSavingStateUntilDraftSaveSucceeds() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            ReflectionTestUtils.setField(controller, "draftLoaded", true);
            ReflectionTestUtils.invokeMethod(controller, "refreshCatalogs");
            assertEquals("Saving draft...", draftStatus().getText());
            assertFalse(draftStatus().getStyleClass().contains("status-success"));
            controlled.operationAt(0).succeed();
            assertEquals("Estimate draft saved automatically.",
                    draftStatus().getText());
            assertTrue(draftStatus().getStyleClass().contains("status-success"));
            return null;
        });
    }

    @Test
    void closeFailureKeepsWindowAndCanRetrySaving() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            Stage stage = new Stage();
            stage.show();
            ReflectionTestUtils.setField(controller, "hostWindow", stage);
            ReflectionTestUtils.invokeMethod(
                    controller,
                    "saveBeforeClose",
                    new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
            PendingOperation<?> closeSave = controlled.lastOperation();
            closeSave.fail("server unavailable");

            assertTrue(stage.isShowing());
            assertFalse((boolean) ReflectionTestUtils.getField(
                    controller, "closeSaveInProgress"));
            assertEquals("Draft was not saved", draftStatus().getText());
            assertFalse((boolean) ReflectionTestUtils.getField(
                    controller, "closeRequested"));

            ReflectionTestUtils.invokeMethod(
                    controller,
                    "saveBeforeClose",
                    new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
            PendingOperation<?> retrySave = controlled.lastOperation();
            retrySave.succeed();

            assertFalse((boolean) ReflectionTestUtils.getField(
                    controller, "closeRequested"));
            assertFalse(stage.isShowing());
            return null;
        });
    }

    @Test
    void oldDraftCallbackDoesNotReplaceNewerDraftState() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            field("wasteField").setText("20");
            ReflectionTestUtils.invokeMethod(controller, "saveDraft");
            PendingOperation<?> oldSave = controlled.lastOperation();

            field("wasteField").setText("25");
            oldSave.succeed();
            PauseTransition timer = (PauseTransition) ReflectionTestUtils
                    .getField(controller, "draftSaveTimer");
            timer.stop();
            ReflectionTestUtils.invokeMethod(controller, "saveDraft");
            PendingOperation<?> newSave = controlled.lastOperation();

            newSave.succeed();
            assertEquals("Estimate draft saved automatically.",
                    draftStatus().getText());

            oldSave.fail("old failure");
            assertEquals("Estimate draft saved automatically.",
                    draftStatus().getText());
            return null;
        });
    }

    @Test
    void invalidDraftDataDoesNotShowSuccessAndPreservesFunctionalStatus() throws Exception {
        fx(() -> {
            field("marginField").setText("100");
            StatusLabelSupport.setSuccess(statusLabel(), "Piece added.");
            ReflectionTestUtils.invokeMethod(controller, "saveDraft");
            assertEquals("Draft was not saved", draftStatus().getText());
            assertEquals("Piece added.", statusLabel().getText());
            return null;
        });
    }

    @Test
    void hardwareChangesBecomeDirtyAndCanBeDiscardedOrPreserved() throws Exception {
        fx(() -> {
            HardwareRow hinge = new HardwareRow(
                    "hinge", "Hinge", "PAIR", bd("25"));
            ReflectionTestUtils.setField(controller, "hardwares", List.of(hinge));
            hardwareCombo().getItems().setAll(hinge);
            hardwareCombo().getSelectionModel().select(hinge);
            hardwareQuantity().setText("2");
            ReflectionTestUtils.invokeMethod(controller, "addHardware");

            assertTrue((boolean) ReflectionTestUtils.getField(
                    controller, "hardwareUsagesDirty"));
            @SuppressWarnings("unchecked")
            List<HardwareUsage> usages = (List<HardwareUsage>)
                    ReflectionTestUtils.getField(controller, "hardwareUsages");
            assertEquals(2, usages.get(0).getQuantity());

            hardwareCombo().getSelectionModel().select(hinge);
            hardwareQuantity().setText("3");
            ReflectionTestUtils.invokeMethod(controller, "addHardware");
            assertEquals(5, usages.get(0).getQuantity());

            ReflectionTestUtils.invokeMethod(controller, "removeHardware",
                    usages.get(0));
            assertTrue(usages.isEmpty());
            assertTrue((boolean) ReflectionTestUtils.getField(
                    controller, "hardwareUsagesDirty"));
            return null;
        });
    }

    @Test
    void restoredHardwareDraftClearsPendingState() throws Exception {
        fx(() -> {
            HardwareRow hinge = new HardwareRow(
                    "hinge", "Hinge", "PAIR", bd("25"));
            ReflectionTestUtils.setField(controller, "hardwares", List.of(hinge));
            var saved = new EstimateDraftData(null, bd("1"), bd("2"), bd("3"),
                    bd("4"), bd("5"), List.of(),
                    List.of(new EstimateDraftData.EstimateDraftHardwareData(
                            "hinge", 2)));
            ReflectionTestUtils.invokeMethod(controller, "restoreDraft", saved);
            assertFalse((boolean) ReflectionTestUtils.getField(
                    controller, "hardwareUsagesDirty"));
            return null;
        });
    }

    @Test
    void oldHardwareSaveCallbackDoesNotClearNewerHardwareChanges() throws Exception {
        fx(() -> {
            ReflectionTestUtils.setField(
                    controller, "hardwareUsagesDirty", true);
            ReflectionTestUtils.setField(
                    controller, "hardwareSaveGeneration", 1L);
            ReflectionTestUtils.invokeMethod(
                    controller, "markHardwareDraftSaved", 1L);
            assertFalse((boolean) ReflectionTestUtils.getField(
                    controller, "hardwareUsagesDirty"));

            ReflectionTestUtils.setField(
                    controller, "hardwareUsagesDirty", true);
            ReflectionTestUtils.setField(
                    controller, "hardwareSaveGeneration", 2L);
            ReflectionTestUtils.invokeMethod(
                    controller, "markHardwareDraftSaved", 1L);
            assertTrue((boolean) ReflectionTestUtils.getField(
                    controller, "hardwareUsagesDirty"));
            return null;
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        fx(() -> {
            ((PauseTransition) ReflectionTestUtils.getField(controller, "draftSaveTimer")).stop();
            return null;
        });
        runner.shutdown();
    }

    @Test
    void createsAndEditsStandalonePieceAndKeepsInMemoryMaterialSnapshot() throws Exception {
        fx(() -> {
            materialCombo().getSelectionModel().select(original);
            fillForm();
            ReflectionTestUtils.invokeMethod(controller, "saveWorkpiece");
            var piece = table().getItems().get(0);
            assertNull(piece.getProjectWorkpieceId());
            assertEquals(original, piece.getMaterial());
            var draft = (EstimateDraftData) ReflectionTestUtils.invokeMethod(controller, "buildDraftData");
            assertNotNull(draft);
            assertEquals(original.id(), draft.workpieces().get(0).materialId());
            ReflectionTestUtils.setField(controller, "materials", List.of(changed));
            materialCombo().getItems().setAll(changed);
            ReflectionTestUtils.invokeMethod(controller, "editWorkpiece", piece);
            assertEquals(changed, materialCombo().getValue());
            assertEquals(bd("100"), piece.getMaterial().pricePerSheet());
            var core = (com.woodlogix.core.model.Workpiece)
                    ReflectionTestUtils.invokeMethod(controller, "toCore", piece);
            assertNotNull(core);
            assertEquals(100.0, core.getMaterial().getPricePerSheet());
            return null;
        });
        verify(drafts, timeout(5000).atLeastOnce()).saveActiveDraft(argThat(data ->
                data.projectId() == null && data.workpieces().size() == 1
                        && data.workpieces().get(0).projectWorkpieceId() == null
                        && data.workpieces().get(0).materialId().equals("material")));
    }

    @Test
    void restoresDraftUsingCurrentCatalogAndPreservesProjectAndMaterialIds() throws Exception {
        fx(() -> {
            ReflectionTestUtils.setField(controller, "materials", List.of(changed));
            materialCombo().getItems().setAll(changed);
            var project = new SalesProjectRow("project", "P", "C", null, null, "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(project);
            var saved = new EstimateDraftData("project", bd("1"), bd("2"), bd("3"), bd("4"), bd("5"),
                    List.of(new EstimateDraftData.EstimateDraftWorkpieceData("piece", "Panel", bd("100"),
                            bd("200"), 2, "material", null, false, false, false, false)), List.of());
            ReflectionTestUtils.invokeMethod(controller, "restoreDraft", saved);
            var piece = table().getItems().get(0);
            assertEquals("piece", piece.getProjectWorkpieceId());
            assertEquals(changed, piece.getMaterial());
            var result = (EstimateDraftData) ReflectionTestUtils.invokeMethod(controller, "buildDraftData");
            assertNotNull(result);
            assertEquals("project", result.projectId());
            assertEquals("piece", result.workpieces().get(0).projectWorkpieceId());
            assertEquals("material", result.workpieces().get(0).materialId());
            var standalone = new EstimateDraftData(null, bd("1"), bd("2"), bd("3"), bd("4"), bd("5"),
                    List.of(new EstimateDraftData.EstimateDraftWorkpieceData(null, "Standalone", bd("100"),
                            bd("200"), 1, "material", null, false, false, false, false)), List.of());
            ReflectionTestUtils.invokeMethod(controller, "restoreDraft", standalone);
            assertNull(table().getItems().get(0).getProjectWorkpieceId());
            assertEquals(changed, table().getItems().get(0).getMaterial());
            return null;
        });
    }

    @Test
    void savesProjectPieceAndMapsMaterialOutsideFxThread() throws Exception {
        var projectPiece = new ProjectWorkpieceRow("piece", "project", "Panel", bd("100"),
                bd("200"), 2, original, null, false, false, false, false);
        when(pieces.create(any())).thenAnswer(invocation -> {
            assertFalse(Platform.isFxApplicationThread());
            ProjectWorkpieceData data = invocation.getArgument(0);
            assertEquals("project", data.projectId());
            assertEquals("material", data.materialId());
            return projectPiece;
        });
        fx(() -> {
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getItems().setAll(new SalesProjectRow("project", "P", "C", null, null,
                    "", bd("0"), SalesStage.CONTACT));
            projectCombo().getSelectionModel().select(0);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            materialCombo().getSelectionModel().select(original);
            fillForm();
            ReflectionTestUtils.invokeMethod(controller, "saveWorkpiece");
            return null;
        });
        verify(drafts, timeout(5000).atLeastOnce()).saveActiveDraft(argThat(data ->
                "project".equals(data.projectId()) && data.workpieces().size() == 1
                        && "piece".equals(data.workpieces().get(0).projectWorkpieceId())
                        && "material".equals(data.workpieces().get(0).materialId())));
        verify(pieces, timeout(5000)).create(any());
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (fx(() -> table().getItems().isEmpty()) && System.nanoTime() < deadline) Thread.sleep(20);
        fx(() -> {
            assertEquals(1, table().getItems().size());
            assertEquals("piece", table().getItems().get(0).getProjectWorkpieceId());
            assertEquals(original, table().getItems().get(0).getMaterial());
            var data = (EstimateDraftData) ReflectionTestUtils.invokeMethod(controller, "buildDraftData");
            assertNotNull(data);
            assertEquals("piece", data.workpieces().get(0).projectWorkpieceId());
            assertEquals("material", data.workpieces().get(0).materialId());
            return null;
        });
    }

    @Test
    void keepsEdgeBandingForPiecesWithAndWithoutItAndUsesCurrentCatalogOnRestore() throws Exception {
        fx(() -> {
            ReflectionTestUtils.setField(controller, "edgeBandings", List.of(edge));
            edgeCombo().getItems().setAll(edge);
            materialCombo().getSelectionModel().select(original);
            edgeCombo().getSelectionModel().select(edge);
            check("topEdgeCheckBox").setSelected(true);
            fillForm();
            ReflectionTestUtils.invokeMethod(controller, "saveWorkpiece");
            materialCombo().getSelectionModel().select(original);
            fillForm();
            ReflectionTestUtils.invokeMethod(controller, "saveWorkpiece");
            assertEquals(2, table().getItems().size());
            var withEdge = table().getItems().get(0);
            var withoutEdge = table().getItems().get(1);
            assertEquals(edge, withEdge.getEdgeBanding());
            assertTrue(withEdge.isEdgeTop());
            assertNull(withoutEdge.getEdgeBanding());
            var draft = (EstimateDraftData) ReflectionTestUtils.invokeMethod(controller, "buildDraftData");
            assertNotNull(draft);
            assertEquals("edge", draft.workpieces().get(0).edgeBandingId());
            assertNull(draft.workpieces().get(1).edgeBandingId());

            ReflectionTestUtils.invokeMethod(controller, "editWorkpiece", withEdge);
            assertEquals(edge, edgeCombo().getValue());
            ReflectionTestUtils.invokeMethod(controller, "editWorkpiece", withoutEdge);
            assertNull(edgeCombo().getValue());
            var core = (com.woodlogix.core.model.Workpiece)
                    ReflectionTestUtils.invokeMethod(controller, "toCore", withEdge);
            assertNotNull(core);
            assertEquals(2.5, core.getEdgeBanding().getPricePerLinearMeter());

            ReflectionTestUtils.setField(controller, "edgeBandings", List.of(edgeChanged));
            edgeCombo().getItems().setAll(edgeChanged);
            var saved = new EstimateDraftData(null, bd("1"), bd("2"), bd("3"), bd("4"), bd("5"),
                    List.of(new EstimateDraftData.EstimateDraftWorkpieceData(null, "With", bd("100"),
                                    bd("200"), 1, "material", "edge", true, false, false, false),
                            new EstimateDraftData.EstimateDraftWorkpieceData(null, "Without", bd("100"),
                                    bd("200"), 1, "material", null, false, false, false, false)), List.of());
            ReflectionTestUtils.invokeMethod(controller, "restoreDraft", saved);
            assertEquals(edgeChanged, table().getItems().get(0).getEdgeBanding());
            assertNull(table().getItems().get(1).getEdgeBanding());
            var restored = (EstimateDraftData) ReflectionTestUtils.invokeMethod(controller, "buildDraftData");
            assertNotNull(restored);
            assertEquals("edge", restored.workpieces().get(0).edgeBandingId());
            assertNull(restored.workpieces().get(1).edgeBandingId());
            return null;
        });
    }

    @Test
    void restoresHardwareUsageUsingCurrentCatalogValue() throws Exception {
        fx(() -> {
            var currentHardware = new HardwareRow("hinge", "Current hinge", "PAIR", bd("25"));
            ReflectionTestUtils.setField(controller, "hardwares", List.of(currentHardware));
            var saved = new EstimateDraftData(null, bd("1"), bd("2"), bd("3"), bd("4"), bd("5"),
                    List.of(), List.of(new EstimateDraftData.EstimateDraftHardwareData("hinge", 2)));

            ReflectionTestUtils.invokeMethod(controller, "restoreDraft", saved);

            @SuppressWarnings("unchecked")
            var usages = (List<HardwareUsage>) ReflectionTestUtils.getField(
                    controller, "hardwareUsages");
            assertEquals(1, usages.size());
            assertEquals("Current hinge", usages.get(0).getHardware().getName());
            assertEquals(25.0, usages.get(0).getHardware().getUnitPrice());
            assertEquals(2, usages.get(0).getQuantity());
            return null;
        });
    }

    @Test
    void mapsProjectPieceEdgeBandingOnlyWhenPresent() {
        var withEdge = new ProjectWorkpieceRow("piece", "project", "Panel", bd("100"),
                bd("200"), 1, original, edge, true, false, false, false);
        var withoutEdge = new ProjectWorkpieceRow("piece-2", "project", "Shelf", bd("100"),
                bd("200"), 1, original, null, false, false, false, false);
        assertEquals(edge, PricingWorkpiece.fromProject(withEdge).getEdgeBanding());
        assertNull(PricingWorkpiece.fromProject(withoutEdge).getEdgeBanding());
    }

    @Test
    void persistedWorkpieceCannotBeRemovedAndRemainsInTable() throws Exception {
        fx(() -> {
            PricingWorkpiece persisted = new PricingWorkpiece(
                    "piece-1", "Panel", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false);
            table().getItems().setAll(persisted);

            ReflectionTestUtils.invokeMethod(controller, "removeWorkpiece", persisted);

            assertEquals(List.of(persisted), table().getItems());
            assertEquals(text("error.workpiece-delete-unavailable"),
                    ((javafx.scene.control.Label) ReflectionTestUtils.getField(
                            controller, "statusLabel")).getText());
            return null;
        });
        verify(pieces, never()).findAll();
        verify(pieces, never()).findByProject(any());
    }

    @Test
    void standaloneWorkpieceCanStillBeRemoved() throws Exception {
        fx(() -> {
            PricingWorkpiece standalone = new PricingWorkpiece(
                    null, "Panel", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false);
            table().getItems().setAll(standalone);

            ReflectionTestUtils.invokeMethod(controller, "removeWorkpiece", standalone);

            assertTrue(table().getItems().isEmpty());
            assertEquals(text("status.workpiece-deleted"),
                    ((javafx.scene.control.Label) ReflectionTestUtils.getField(
                            controller, "statusLabel")).getText());
            return null;
        });
    }

    @Test
    void actionButtonsComposeForPersistedAndStandaloneReuse() throws Exception {
        fx(() -> {
            PricingWorkpiece persisted = new PricingWorkpiece(
                    "piece-1", "Persisted panel", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false);
            PricingWorkpiece standalone = new PricingWorkpiece(
                    null, "Standalone panel", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false);
            HBox buttons = new HBox(5);
            Button editButton = new Button("Edit");
            Button deleteButton = new Button("Delete");

            PricingController.configureActionButtons(
                    buttons, editButton, deleteButton, persisted);
            assertEquals(List.of(editButton), buttons.getChildren());

            PricingController.configureActionButtons(
                    buttons, editButton, deleteButton, standalone);
            assertEquals(List.of(editButton, deleteButton), buttons.getChildren());

            PricingController.configureActionButtons(
                    buttons, editButton, deleteButton, persisted);
            assertEquals(List.of(editButton), buttons.getChildren());
            return null;
        });
    }

    @Test
    void preserveAndDiscardUnsavedPieceWhenChangingProject() throws Exception {
        when(pieces.findByProject("second")).thenReturn(List.of());
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            fillForm();

            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> false);
            projectCombo().getSelectionModel().select(second);
            return null;
        });

        fx(() -> {
            assertEquals("first", projectCombo().getValue().id());
            assertEquals("Panel", field("nameField").getText());
            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> true);
            return null;
        });

        fx(() -> {
            assertEquals("first", projectCombo().getValue().id());
            assertEquals("Panel", field("nameField").getText());
            projectCombo().getSelectionModel().select(
                    projectCombo().getItems().stream()
                            .filter(project -> "second".equals(project.id()))
                            .findFirst().orElseThrow());
            return null;
        });

        verify(pieces, timeout(5000)).findByProject("second");
        fx(() -> {
            assertEquals("second", projectCombo().getValue().id());
            assertEquals("", field("nameField").getText());
            return null;
        });
    }

    @Test
    void changingProjectCancelsWhenStandalonePieceWouldBeDiscarded() throws Exception {
        int[] confirmations = {0};
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            PricingWorkpiece standalone = new PricingWorkpiece(
                    null, "Standalone", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false);
            table().getItems().setAll(standalone);

            ReflectionTestUtils.setField(
                    controller,
                    "standaloneWorkpieceConfirmation",
                    (BooleanSupplier) () -> {
                        confirmations[0]++;
                        return false;
                    });

            projectCombo().getSelectionModel().select(second);
            return null;
        });
        fx(() -> {
            assertEquals("first", projectCombo().getValue().id());
            assertEquals(1, table().getItems().size());
            assertEquals(1, confirmations[0]);
            return null;
        });
    }

    @Test
    void listenerDoesNotOpenConfirmationSynchronously() throws Exception {
        int[] confirmations = {0};
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            table().getItems().setAll(new PricingWorkpiece(
                    null, "Standalone", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false));
            ReflectionTestUtils.setField(
                    controller,
                    "standaloneWorkpieceConfirmation",
                    (BooleanSupplier) () -> {
                        confirmations[0]++;
                        return false;
                    });

            projectCombo().getSelectionModel().select(second);
            assertEquals(0, confirmations[0]);
            return null;
        });

        fx(() -> {
            assertEquals(1, confirmations[0]);
            assertEquals("first", projectCombo().getValue().id());
            return null;
        });
    }

    @Test
    void changingProjectConfirmsAndLoadsNewProjectBeforeSavingDraft() throws Exception {
        SalesProjectRow first = new SalesProjectRow(
                "first", "First", "Customer", null, null,
                "", bd("0"), SalesStage.CONTACT);
        SalesProjectRow second = new SalesProjectRow(
                "second", "Second", "Customer", null, null,
                "", bd("0"), SalesStage.CONTACT);
        ProjectWorkpieceRow secondPiece = new ProjectWorkpieceRow(
                "second-piece", "second", "Second panel", bd("300"), bd("400"), 2,
                original, null, false, false, false, false);
        when(pieces.findByProject("second")).thenReturn(List.of(secondPiece));
        int[] confirmations = {0};

        fx(() -> {
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            table().getItems().setAll(new PricingWorkpiece(
                    null, "Standalone", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false));
            fillForm();
            ReflectionTestUtils.setField(
                    controller,
                    "projectContextConfirmation",
                    (BooleanSupplier) () -> {
                        confirmations[0]++;
                        return true;
                    });
            projectCombo().getSelectionModel().select(second);
            return null;
        });

        fx(() -> {
            assertEquals(1, confirmations[0]);
            return null;
        });

        verify(pieces, timeout(5000)).findByProject("second");
        verify(drafts, timeout(5000)).saveActiveDraft(argThat(data ->
                "second".equals(data.projectId())
                        && data.workpieces().size() == 1
                        && "second-piece".equals(
                                data.workpieces().get(0).projectWorkpieceId())));

        fx(() -> {
            assertEquals(second, projectCombo().getValue());
            assertEquals("second-piece", table().getItems().get(0)
                    .getProjectWorkpieceId());
            assertEquals("Second panel", table().getItems().get(0).getName());
            return null;
        });
    }

    @Test
    void combinedContextUsesCombinedConfirmationAndCancellationPreservesEverything()
            throws Exception {
        int[] standaloneConfirmations = {0};
        int[] unsavedConfirmations = {0};
        int[] combinedConfirmations = {0};
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);

            PricingWorkpiece standalone = new PricingWorkpiece(
                    null, "Standalone", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false);
            table().getItems().setAll(standalone);
            fillForm();
            HardwareRow hinge = new HardwareRow(
                    "hinge", "Hinge", "PAIR", bd("25"));
            ReflectionTestUtils.setField(controller, "hardwares", List.of(hinge));
            hardwareCombo().getItems().setAll(hinge);
            hardwareCombo().getSelectionModel().select(hinge);
            hardwareQuantity().setText("2");
            ReflectionTestUtils.invokeMethod(controller, "addHardware");

            ReflectionTestUtils.setField(
                    controller,
                    "standaloneWorkpieceConfirmation",
                    (BooleanSupplier) () -> {
                        standaloneConfirmations[0]++;
                        return true;
                    });
            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> {
                        unsavedConfirmations[0]++;
                        return true;
                    });
            ReflectionTestUtils.setField(
                    controller,
                    "projectContextConfirmation",
                    (BooleanSupplier) () -> {
                        combinedConfirmations[0]++;
                        return false;
                    });

            projectCombo().getSelectionModel().select(second);
            return null;
        });
        fx(() -> {
            SalesProjectRow first = projectCombo().getItems().stream()
                    .filter(project -> "first".equals(project.id()))
                    .findFirst().orElseThrow();
            assertEquals(first, projectCombo().getValue());
            assertEquals(1, table().getItems().size());
            assertEquals("Panel", field("nameField").getText());
            assertEquals("100", field("lengthField").getText());
            assertEquals("200", field("widthField").getText());
            assertEquals("2", field("quantityField").getText());
            assertEquals(1, combinedConfirmations[0]);
            assertEquals(0, standaloneConfirmations[0]);
            assertEquals(0, unsavedConfirmations[0]);
            assertEquals(1,
                    ((List<HardwareUsage>) ReflectionTestUtils.getField(
                            controller, "hardwareUsages")).size());
            assertTrue(text("dialog.confirm-discard-project-context").contains("standalone pieces"));
            assertTrue(text("dialog.confirm-discard-project-context").contains("hardware"));
            return null;
        });
    }

    @Test
    void firstProjectLoadFailureClearsSelectionAndRestoresLoadingState() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first);
            projectCombo().getSelectionModel().select(first);
            return null;
        });

        fx(() -> null);
        PendingOperation<?> loadOperation = controlled.lastOperation();
        fx(() -> {
            assertEquals("first", projectCombo().getValue().id());
            assertTrue(projectCombo().isDisabled());
            assertTrue((boolean) ReflectionTestUtils.getField(
                    controller, "projectWorkpiecesLoading"));
            return null;
        });

        loadOperation.fail("server unavailable");

        fx(() -> {
            assertNull(projectCombo().getValue());
            assertFalse(projectCombo().isDisabled());
            assertFalse((boolean) ReflectionTestUtils.getField(
                    controller, "projectWorkpiecesLoading"));
            assertEquals("server unavailable", statusLabel().getText());
            return null;
        });
    }

    @Test
    void firstProjectLoadFailurePreservesStandalonePiece() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first);
            ReflectionTestUtils.setField(
                    controller,
                    "standaloneWorkpieceConfirmation",
                    (BooleanSupplier) () -> true);
            table().getItems().setAll(new PricingWorkpiece(
                    null, "Standalone", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false));
            projectCombo().getSelectionModel().select(first);
            return null;
        });

        fx(() -> null);
        controlled.lastOperation().fail("server unavailable");

        fx(() -> {
            assertNull(projectCombo().getValue());
            assertEquals(1, table().getItems().size());
            assertEquals("Standalone", table().getItems().get(0).getName());
            assertEquals("server unavailable", statusLabel().getText());
            return null;
        });
    }

    @Test
    void firstProjectLoadFailurePreservesFormAndHardware() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first);
            ReflectionTestUtils.setField(
                    controller,
                    "projectContextConfirmation",
                    (BooleanSupplier) () -> true);
            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> true);
            fillForm();
            HardwareRow hinge = new HardwareRow(
                    "hinge", "Hinge", "PAIR", bd("25"));
            ReflectionTestUtils.setField(controller, "hardwares", List.of(hinge));
            hardwareCombo().getItems().setAll(hinge);
            hardwareCombo().getSelectionModel().select(hinge);
            hardwareQuantity().setText("2");
            ReflectionTestUtils.invokeMethod(controller, "addHardware");
            projectCombo().getSelectionModel().select(first);
            return null;
        });

        fx(() -> null);
        controlled.lastOperation().fail("server unavailable");

        fx(() -> {
            assertNull(projectCombo().getValue());
            assertEquals("Panel", field("nameField").getText());
            assertEquals("100", field("lengthField").getText());
            assertEquals("200", field("widthField").getText());
            assertEquals(1,
                    ((List<HardwareUsage>) ReflectionTestUtils.getField(
                            controller, "hardwareUsages")).size());
            assertEquals(2,
                    ((List<HardwareUsage>) ReflectionTestUtils.getField(
                            controller, "hardwareUsages")).get(0).getQuantity());
            return null;
        });
    }

    @Test
    void obsoleteFirstProjectLoadFailureDoesNotAlterNewerContext() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second);
            table().getItems().setAll(new PricingWorkpiece(
                    null, "Standalone", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false));
            ReflectionTestUtils.setField(
                    controller,
                    "standaloneWorkpieceConfirmation",
                    (BooleanSupplier) () -> true);
            projectCombo().getSelectionModel().select(first);
            return null;
        });

        fx(() -> null);
        PendingOperation<?> oldLoad = controlled.lastOperation();
        fx(() -> {
            ReflectionTestUtils.setField(
                    controller,
                    "projectWorkpiecesLoadGeneration",
                    ((long) ReflectionTestUtils.getField(
                            controller, "projectWorkpiecesLoadGeneration")) + 1);
            ReflectionTestUtils.setField(
                    controller, "projectWorkpiecesLoading", false);
            projectCombo().setDisable(false);
            ReflectionTestUtils.setField(
                    controller, "projectSwitchTarget", null);
            projectCombo().getSelectionModel().clearSelection();
            StatusLabelSupport.setSuccess(statusLabel(), "Newer context.");
            table().getItems().setAll(new PricingWorkpiece(
                    null, "New standalone", bd("300"), bd("400"), 2,
                    original, null, false, false, false, false));
            return null;
        });

        oldLoad.fail("old failure");

        fx(() -> {
            assertNull(projectCombo().getValue());
            assertEquals("Newer context.", statusLabel().getText());
            assertEquals("New standalone", table().getItems().get(0).getName());
            assertFalse((boolean) ReflectionTestUtils.getField(
                    controller, "projectWorkpiecesLoading"));
            return null;
        });
    }

    @Test
    void successfulFirstProjectLoadContinuesNormally() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first);
            projectCombo().getSelectionModel().select(first);
            return null;
        });

        fx(() -> null);
        controlled.lastOperation().succeedValue(List.of(new PricingWorkpiece(
                "first-piece", "First panel", bd("300"), bd("400"), 2,
                original, null, false, false, false, false)));

        fx(() -> {
            assertEquals("first", projectCombo().getValue().id());
            assertFalse(projectCombo().isDisabled());
            assertFalse((boolean) ReflectionTestUtils.getField(
                    controller, "projectWorkpiecesLoading"));
            assertEquals("First panel", table().getItems().get(0).getName());
            return null;
        });
    }

    @Test
    void loadingFailureRestoresPreviousProjectTableFormHardwareAndDraft() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            PricingWorkpiece standalone = new PricingWorkpiece(
                    null, "Standalone", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false);
            table().getItems().setAll(standalone);
            fillForm();
            field("wasteField").setText("12");
            HardwareRow hinge = new HardwareRow(
                    "hinge", "Hinge", "PAIR", bd("25"));
            ReflectionTestUtils.setField(controller, "hardwares", List.of(hinge));
            hardwareCombo().getItems().setAll(hinge);
            hardwareCombo().getSelectionModel().select(hinge);
            hardwareQuantity().setText("2");
            ReflectionTestUtils.invokeMethod(controller, "addHardware");
            ReflectionTestUtils.invokeMethod(controller, "saveDraft");
            controlled.lastOperation();
            return null;
        });

        PendingOperation<?> initialDraftSave = controlled.lastOperation();
        fx(() -> {
            initialDraftSave.succeed();
            ReflectionTestUtils.setField(
                    controller,
                    "projectContextConfirmation",
                    (BooleanSupplier) () -> true);
            SalesProjectRow second = projectCombo().getItems().stream()
                    .filter(project -> "second".equals(project.id()))
                    .findFirst().orElse(null);
            if (second == null) {
                projectCombo().getItems().add(new SalesProjectRow(
                        "second", "Second", "Customer", null, null,
                        "", bd("0"), SalesStage.CONTACT));
            }
            projectCombo().getSelectionModel().select(
                    projectCombo().getItems().stream()
                            .filter(project -> "second".equals(project.id()))
                            .findFirst().orElseThrow());
            return null;
        });

        fx(() -> null);
        PendingOperation<?> loadOperation = controlled.lastOperation();
        loadOperation.fail("server unavailable");

        fx(() -> {
            assertEquals("first", projectCombo().getValue().id());
            assertEquals("Standalone",
                    table().getItems().get(0).getName());
            assertEquals("Panel", field("nameField").getText());
            assertEquals("100", field("lengthField").getText());
            assertEquals("200", field("widthField").getText());
            assertEquals("12", field("wasteField").getText());
            assertEquals(1,
                    ((List<HardwareUsage>) ReflectionTestUtils.getField(
                            controller, "hardwareUsages")).size());
            assertEquals(2,
                    ((List<HardwareUsage>) ReflectionTestUtils.getField(
                            controller, "hardwareUsages")).get(0).getQuantity());
            EstimateDraftData draft =
                    (EstimateDraftData) ReflectionTestUtils.invokeMethod(
                            controller, "buildDraftData");
            assertEquals("first", draft.projectId());
            assertEquals("Standalone",
                    draft.workpieces().get(0).name());
            return null;
        });
        verify(drafts, never()).saveActiveDraft(any());
    }

    @Test
    void loadingSuccessUsesNewProjectAndNewProjectPiecesInDraft() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            table().getItems().setAll(new PricingWorkpiece(
                    null, "Standalone", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false));
            fillForm();
            ReflectionTestUtils.setField(
                    controller,
                    "projectContextConfirmation",
                    (BooleanSupplier) () -> true);
            projectCombo().getSelectionModel().select(second);
            return null;
        });

        fx(() -> null);
        PendingOperation<?> loadOperation = controlled.lastOperation();
        List<PricingWorkpiece> loaded = List.of(new PricingWorkpiece(
                "second-piece", "Second panel", bd("300"), bd("400"), 2,
                original, null, false, false, false, false));
        loadOperation.succeedValue(loaded);

        fx(() -> {
            assertEquals("second", projectCombo().getValue().id());
            assertEquals("second-piece",
                    table().getItems().get(0).getProjectWorkpieceId());
            assertEquals("Second panel",
                    table().getItems().get(0).getName());
            assertEquals("", field("nameField").getText());
            assertTrue(((List<HardwareUsage>) ReflectionTestUtils.getField(
                    controller, "hardwareUsages")).isEmpty());
            EstimateDraftData draft =
                    (EstimateDraftData) ReflectionTestUtils.invokeMethod(
                            controller, "buildDraftData");
            assertEquals("second", draft.projectId());
            assertEquals("second-piece",
                    draft.workpieces().get(0).projectWorkpieceId());
            return null;
        });
    }

    @Test
    void obsoleteLoadCompletionDoesNotReplaceNewerContext() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow third = new SalesProjectRow(
                    "third", "Third", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second, third);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            return null;
        });

        fx(() -> {
            projectCombo().getSelectionModel().select(
                    projectCombo().getItems().stream()
                            .filter(project -> "second".equals(project.id()))
                            .findFirst().orElseThrow());
            return null;
        });
        fx(() -> null);
        PendingOperation<?> activeLoad = controlled.lastOperation();
        int operationCount = controlled.operationCount();

        fx(() -> {
            projectCombo().getSelectionModel().select(
                    projectCombo().getItems().stream()
                            .filter(project -> "third".equals(project.id()))
                            .findFirst().orElseThrow());
            assertEquals(operationCount, controlled.operationCount());
            return null;
        });

        fx(() -> {
            assertEquals("second", projectCombo().getValue().id());
            assertTrue(projectCombo().isDisabled());
            return null;
        });

        activeLoad.succeedValue(List.of(new PricingWorkpiece(
                "second-piece", "Newest", bd("300"), bd("400"), 2,
                original, null, false, false, false, false)));

        fx(() -> {
            assertEquals("second", projectCombo().getValue().id());
            assertEquals("second-piece",
                    table().getItems().get(0).getProjectWorkpieceId());
            assertEquals("Newest", table().getItems().get(0).getName());
            return null;
        });
    }

    @Test
    void changingProjectWithoutStandalonePiecesDoesNotConfirm() throws Exception {
        SalesProjectRow first = new SalesProjectRow(
                "first", "First", "Customer", null, null,
                "", bd("0"), SalesStage.CONTACT);
        SalesProjectRow second = new SalesProjectRow(
                "second", "Second", "Customer", null, null,
                "", bd("0"), SalesStage.CONTACT);
        when(pieces.findByProject("second")).thenReturn(List.of());

        fx(() -> {
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            table().getItems().setAll(new PricingWorkpiece(
                    "persisted-piece", "Persisted", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false));
            int[] confirmations = {0};
            ReflectionTestUtils.setField(
                    controller,
                    "standaloneWorkpieceConfirmation",
                    (BooleanSupplier) () -> {
                        confirmations[0]++;
                        return false;
                    });
            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> {
                        confirmations[0]++;
                        return false;
                    });

            projectCombo().getSelectionModel().select(second);
            assertEquals(0, confirmations[0]);
            return null;
        });

        verify(pieces, timeout(5000)).findByProject("second");
    }

    @Test
    void projectComboIsDisabledAndProgrammaticSwapDoesNotStartSecondLoad() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow third = new SalesProjectRow(
                    "third", "Third", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second, third);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            table().getItems().setAll();

            projectCombo().getSelectionModel().select(second);
            return null;
        });

        fx(() -> {
            assertEquals("second", projectCombo().getValue().id());
            assertTrue(projectCombo().isDisabled());
            int countBefore = controlled.operationCount();
            projectCombo().getSelectionModel().select(
                    projectCombo().getItems().stream()
                            .filter(project -> "third".equals(project.id()))
                            .findFirst().orElseThrow());
            assertEquals(countBefore, controlled.operationCount());
            return null;
        });
    }

    @Test
    void obsoleteScheduledSelectionRestoreDoesNotOverrideNewerOperation() throws Exception {
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow third = new SalesProjectRow(
                    "third", "Third", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second, third);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            ReflectionTestUtils.setField(controller, "projectWorkpiecesLoading", true);

            ReflectionTestUtils.setField(controller, "projectSwitchTarget", second);
            ReflectionTestUtils.setField(
                    controller, "projectWorkpiecesLoadGeneration", 10L);
            ReflectionTestUtils.invokeMethod(
                    controller,
                    "scheduleProjectSelectionRestore",
                    10L,
                    second,
                    first);

            ReflectionTestUtils.setField(controller, "projectSwitchTarget", third);
            ReflectionTestUtils.setField(
                    controller, "projectWorkpiecesLoadGeneration", 11L);
            ReflectionTestUtils.invokeMethod(
                    controller,
                    "scheduleProjectSelectionRestore",
                    11L,
                    third,
                    first);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            return null;
        });

        fx(() -> {
            assertEquals("third", projectCombo().getValue().id());
            return null;
        });
    }

    @Test
    void projectComboIsReenabledAndNewContextAppliedAfterSuccessfulLoad() throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);

            projectCombo().getSelectionModel().select(second);
            return null;
        });

        fx(() -> {
            assertTrue(projectCombo().isDisabled());
            return null;
        });
        PendingOperation<?> load = controlled.lastOperation();
        load.succeedValue(List.of(new PricingWorkpiece(
                "second-piece", "Second panel", bd("300"), bd("400"), 2,
                original, null, false, false, false, false)));

        fx(() -> {
            assertFalse(projectCombo().isDisabled());
            assertEquals("second", projectCombo().getValue().id());
            assertEquals("second-piece",
                    table().getItems().get(0).getProjectWorkpieceId());
            EstimateDraftData draft =
                    (EstimateDraftData) ReflectionTestUtils.invokeMethod(
                            controller, "buildDraftData");
            assertEquals("second", draft.projectId());
            assertEquals("second-piece",
                    draft.workpieces().get(0).projectWorkpieceId());
            return null;
        });
    }

    @Test
    void projectComboIsReenabledAndOriginalContextRestoredAfterLoadFailure()
            throws Exception {
        ControlledUiTaskRunner controlled = new ControlledUiTaskRunner();
        loadControllerWithRunner(controlled);
        fx(() -> {
            SalesProjectRow first = new SalesProjectRow(
                    "first", "First", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            SalesProjectRow second = new SalesProjectRow(
                    "second", "Second", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);

            PricingWorkpiece standalone = new PricingWorkpiece(
                    null, "Standalone", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false);
            table().getItems().setAll(standalone);
            fillForm();
            HardwareRow hinge = new HardwareRow(
                    "hinge", "Hinge", "PAIR", bd("25"));
            ReflectionTestUtils.setField(controller, "hardwares", List.of(hinge));
            hardwareCombo().getItems().setAll(hinge);
            hardwareCombo().getSelectionModel().select(hinge);
            hardwareQuantity().setText("2");
            ReflectionTestUtils.invokeMethod(controller, "addHardware");
            ReflectionTestUtils.setField(
                    controller,
                    "projectContextConfirmation",
                    (BooleanSupplier) () -> true);

            projectCombo().getSelectionModel().select(second);
            return null;
        });

        fx(() -> {
            assertTrue(projectCombo().isDisabled());
            return null;
        });
        controlled.lastOperation().fail("server unavailable");

        fx(() -> {
            assertFalse(projectCombo().isDisabled());
            assertEquals("first", projectCombo().getValue().id());
            assertEquals("Standalone",
                    table().getItems().get(0).getName());
            assertEquals("Panel", field("nameField").getText());
            assertEquals("100", field("lengthField").getText());
            assertEquals("200", field("widthField").getText());
            assertEquals(2,
                    ((List<HardwareUsage>) ReflectionTestUtils.getField(
                            controller, "hardwareUsages")).get(0).getQuantity());
            EstimateDraftData draft =
                    (EstimateDraftData) ReflectionTestUtils.invokeMethod(
                            controller, "buildDraftData");
            assertEquals("first", draft.projectId());
            assertEquals("Standalone",
                    draft.workpieces().get(0).name());
            return null;
        });
    }

    @Test
    void standaloneModePreservesCopiesWithoutDeletingPersistedPieces() throws Exception {
        SalesProjectRow project = new SalesProjectRow(
                "project", "Project", "Customer", null, null,
                "", bd("0"), SalesStage.CONTACT);

        fx(() -> {
            projectCombo().getItems().setAll(project);
            projectCombo().getSelectionModel().select(project);
            PricingWorkpiece persisted = new PricingWorkpiece(
                    "persisted-piece", "Persisted", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false);
            PricingWorkpiece standalone = new PricingWorkpiece(
                    null, "Standalone", bd("300"), bd("400"), 2,
                    original, null, false, false, false, false);
            table().getItems().setAll(persisted, standalone);

            ReflectionTestUtils.invokeMethod(controller, "clearProjectLink");

            assertNull(projectCombo().getValue());
            assertEquals(2, table().getItems().size());
            assertTrue(table().getItems().stream()
                    .allMatch(piece -> piece.getProjectWorkpieceId() == null));
            assertEquals("Persisted", table().getItems().get(0).getName());
            assertEquals("Standalone", table().getItems().get(1).getName());
            return null;
        });

        verify(pieces, never()).update(any(), any());
        verify(drafts, timeout(5000)).saveActiveDraft(argThat(data ->
                data.projectId() == null
                        && data.workpieces().size() == 2
                        && data.workpieces().stream().allMatch(
                                piece -> piece.projectWorkpieceId() == null)));
    }

    @Test
    void obsoleteProjectLoadCannotReplaceNewestProjectData() throws Exception {
        SalesProjectRow first = new SalesProjectRow(
                "first", "First", "Customer", null, null,
                "", bd("0"), SalesStage.CONTACT);
        SalesProjectRow second = new SalesProjectRow(
                "second", "Second", "Customer", null, null,
                "", bd("0"), SalesStage.CONTACT);
        ProjectWorkpieceRow secondPiece = new ProjectWorkpieceRow(
                "second-piece", "second", "Newest", bd("300"), bd("400"), 1,
                original, null, false, false, false, false);
        when(pieces.findByProject("second")).thenReturn(List.of(secondPiece));

        fx(() -> {
            projectCombo().getItems().setAll(first, second);
            ReflectionTestUtils.setField(controller, "restoringDraft", true);
            projectCombo().getSelectionModel().select(first);
            ReflectionTestUtils.setField(controller, "restoringDraft", false);
            projectCombo().getSelectionModel().select(second);
            return null;
        });

        verify(pieces, timeout(5000)).findByProject("second");
        fx(() -> {
            assertEquals(second, projectCombo().getValue());
            assertEquals("second-piece", table().getItems().get(0)
                    .getProjectWorkpieceId());
            assertEquals("Newest", table().getItems().get(0).getName());
            return null;
        });
    }

    @Test
    void choosingStandaloneWithPendingHardwareDoesNotConfirmAndPreservesHardware() throws Exception {
        fx(() -> {
            SalesProjectRow project = new SalesProjectRow(
                    "project", "Project", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(project);
            projectCombo().getSelectionModel().select(project);

            HardwareRow hinge = new HardwareRow(
                    "hinge", "Hinge", "PAIR", bd("25"));
            ReflectionTestUtils.setField(controller, "hardwares", List.of(hinge));
            hardwareCombo().getItems().setAll(hinge);
            hardwareCombo().getSelectionModel().select(hinge);
            hardwareQuantity().setText("2");
            ReflectionTestUtils.invokeMethod(controller, "addHardware");

            int[] confirmationCalls = {0};
            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> {
                        confirmationCalls[0]++;
                        return false;
                    });

            ReflectionTestUtils.invokeMethod(controller, "clearProjectLink");

            assertEquals(0, confirmationCalls[0]);
            assertNull(projectCombo().getValue());
            @SuppressWarnings("unchecked")
            List<HardwareUsage> usages = (List<HardwareUsage>)
                    ReflectionTestUtils.getField(controller, "hardwareUsages");
            assertEquals(1, usages.size());
            assertEquals("hinge", usages.get(0).getHardware().getId());
            assertEquals(2, usages.get(0).getQuantity());
            return null;
        });

        verify(drafts, timeout(5000).atLeastOnce()).saveActiveDraft(any());
    }

    @Test
    void preserveAndDiscardUnsavedPieceWhenChoosingStandalone() throws Exception {
        fx(() -> {
            SalesProjectRow project = new SalesProjectRow(
                    "project", "Project", "Customer", null, null,
                    "", bd("0"), SalesStage.CONTACT);
            projectCombo().getItems().setAll(project);
            projectCombo().getSelectionModel().select(project);
            fillForm();

            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> false);
            ReflectionTestUtils.invokeMethod(controller, "clearProjectLink");
            assertEquals(project, projectCombo().getValue());
            assertEquals("Panel", field("nameField").getText());

            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> true);
            ReflectionTestUtils.invokeMethod(controller, "clearProjectLink");
            assertNull(projectCombo().getValue());
            assertEquals("", field("nameField").getText());
            return null;
        });
    }

    @Test
    void preserveUnsavedPieceWhenWindowCloseIsCancelled() throws Exception {
        fx(() -> {
            fillForm();
            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> false);
            ReflectionTestUtils.setField(controller, "closeSaveInProgress", false);
            ReflectionTestUtils.invokeMethod(
                    controller,
                    "saveBeforeClose",
                    new WindowEvent(null, WindowEvent.WINDOW_CLOSE_REQUEST));
            assertEquals("Panel", field("nameField").getText());
            assertFalse((boolean) ReflectionTestUtils.getField(
                    controller, "closeSaveInProgress"));
            return null;
        });
    }

    @Test
    void preserveAndDiscardUnsavedPieceWhenLeavingPricing() throws Exception {
        fx(() -> {
            fillForm();

            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> false);
            assertFalse((boolean) ReflectionTestUtils.invokeMethod(
                    controller, "confirmLeaveIfUnsaved"));
            assertEquals("Panel", field("nameField").getText());

            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> true);
            assertTrue((boolean) ReflectionTestUtils.invokeMethod(
                    controller, "confirmLeaveIfUnsaved"));
            assertEquals("", field("nameField").getText());
            return null;
        });
    }

    @Test
    void emptyFormContinuesWithoutConfirmationAndAddedTableRowsRemain() throws Exception {
        fx(() -> {
            PricingWorkpiece existing = new PricingWorkpiece(
                    null, "Existing", bd("100"), bd("200"), 1,
                    original, null, false, false, false, false);
            table().getItems().setAll(existing);
            ReflectionTestUtils.setField(
                    controller,
                    "unsavedWorkpieceConfirmation",
                    (BooleanSupplier) () -> false);

            assertTrue((boolean) ReflectionTestUtils.invokeMethod(
                    controller, "confirmLeaveIfUnsaved"));
            assertEquals(List.of(existing), table().getItems());
            return null;
        });
    }

    private void fillForm() {
        field("nameField").setText("Panel");
        field("lengthField").setText("100");
        field("widthField").setText("200");
        field("quantityField").setText("2");
    }

    private TextField field(String name) { return (TextField) ReflectionTestUtils.getField(controller, name); }
    private TextField hardwareQuantity() {
        return (TextField) ReflectionTestUtils.getField(controller, "hardwareQuantityField");
    }

    private Label draftStatus() {
        return (Label) ReflectionTestUtils.getField(controller, "draftStatusLabel");
    }

    private Label statusLabel() {
        return (Label) ReflectionTestUtils.getField(controller, "statusLabel");
    }

    private void loadControllerWithRunner(UiTaskRunner testRunner) throws Exception {
        fx(() -> {
            controller = new PricingController(pipeline, pieces,
                    mock(RemoteMaterialService.class), mock(RemoteEdgeBandingService.class),
                    mock(RemoteHardwareService.class), drafts, testRunner);
            var loader = new FXMLLoader(getClass().getResource("pricing-view.fxml"),
                    ResourceBundle.getBundle("com.woodlogix.desktop.i18n.messages", Locale.US));
            loader.setControllerFactory(type -> type == PricingController.class ? controller
                    : new Balcao01CompositionController(
                            mock(Balcao01CommercialCompositionApiClient.class), testRunner));
            loader.load();
            ReflectionTestUtils.setField(controller, "materials", List.of(original));
            materialCombo().getItems().setAll(original);
            return null;
        });
    }
    private CheckBox check(String name) { return (CheckBox) ReflectionTestUtils.getField(controller, name); }
    @SuppressWarnings("unchecked")
    private ComboBox<EdgeBandingRow> edgeCombo() { return (ComboBox<EdgeBandingRow>) ReflectionTestUtils.getField(controller, "edgeBandingComboBox"); }
    @SuppressWarnings("unchecked")
    private ComboBox<MaterialRow> materialCombo() { return (ComboBox<MaterialRow>) ReflectionTestUtils.getField(controller, "materialComboBox"); }
    @SuppressWarnings("unchecked")
    private ComboBox<HardwareRow> hardwareCombo() {
        return (ComboBox<HardwareRow>) ReflectionTestUtils.getField(controller, "hardwareComboBox");
    }
    @SuppressWarnings("unchecked")
    private ComboBox<SalesProjectRow> projectCombo() { return (ComboBox<SalesProjectRow>) ReflectionTestUtils.getField(controller, "projectComboBox"); }
    @SuppressWarnings("unchecked")
    private TableView<PricingWorkpiece> table() { return (TableView<PricingWorkpiece>) ReflectionTestUtils.getField(controller, "workpieceTable"); }
    private static BigDecimal bd(String value) { return new BigDecimal(value); }
    private String text(String key) {
        return ((ResourceBundle) ReflectionTestUtils.getField(controller, "messages"))
                .getString(key);
    }
    private static <T> T fx(java.util.concurrent.Callable<T> operation) throws Exception {
        var task = new FutureTask<>(operation);
        Platform.runLater(task);
        return task.get(20, TimeUnit.SECONDS);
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
            operations.add(new PendingOperation<>(onSuccess, onFailure));
        }

        private PendingOperation<?> lastOperation() {
            PendingOperation<?> operation = operations.peekLast();
            if (operation == null) {
                throw new AssertionError("No pending UI operation");
            }
            return operation;
        }

        private int operationCount() {
            return operations.size();
        }

        private PendingOperation<?> operationAt(int index) {
            if (index < 0 || index >= operations.size()) {
                throw new AssertionError("No UI operation at index " + index);
            }
            return new ArrayList<>(operations).get(index);
        }
    }

    private static final class PendingOperation<T> {
        private final Consumer<T> onSuccess;
        private final Consumer<String> onFailure;

        private PendingOperation(
                Consumer<T> onSuccess,
                Consumer<String> onFailure
        ) {
            this.onSuccess = onSuccess;
            this.onFailure = onFailure;
        }

        @SuppressWarnings("unchecked")
        private void succeed() {
            onSuccess.accept((T) null);
        }

        @SuppressWarnings("unchecked")
        private void succeedValue(Object value) {
            onSuccess.accept((T) value);
        }

        private void fail(String message) {
            onFailure.accept(message);
        }
    }
}

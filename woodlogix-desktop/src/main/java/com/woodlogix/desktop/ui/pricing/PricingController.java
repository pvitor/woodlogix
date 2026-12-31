package com.woodlogix.desktop.ui.pricing;

import com.woodlogix.core.model.EdgeBanding;
import com.woodlogix.core.model.Hardware;
import com.woodlogix.core.model.HardwareUsage;
import com.woodlogix.core.model.Material;
import com.woodlogix.core.model.MaterialPricePendingException;
import com.woodlogix.core.model.Workpiece;
import com.woodlogix.core.service.PricingEngine;
import com.woodlogix.application.edgebanding.EdgeBandingRow;
import com.woodlogix.application.hardware.HardwareRow;
import com.woodlogix.application.material.MaterialRow;
import com.woodlogix.application.sales.SalesProjectRow;
import com.woodlogix.desktop.service.RemoteEdgeBandingService;
import com.woodlogix.desktop.service.EstimateDraftData;
import com.woodlogix.desktop.service.RemoteEstimateDraftService;
import com.woodlogix.desktop.service.RemoteHardwareService;
import com.woodlogix.desktop.service.RemoteMaterialService;
import com.woodlogix.desktop.service.ProjectWorkpieceData;
import com.woodlogix.desktop.service.RemoteProjectWorkpieceService;
import com.woodlogix.desktop.service.RemoteSalesPipelineService;
import com.woodlogix.desktop.ui.UiTaskRunner;
import com.woodlogix.desktop.ui.StatusLabelSupport;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.animation.PauseTransition;
import javafx.animation.Animation;
import javafx.collections.FXCollections;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.util.StringConverter;
import javafx.util.Duration;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URL;
import java.text.MessageFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

@Component
@Lazy
public class PricingController implements Initializable {
    private static final String EDIT_ICON_PATH =
            "M3 11.5 L10.8 3.7 C11.5 3 12.6 3 13.3 3.7 C14 4.4 14 5.5 "
                    + "13.3 6.2 L5.5 14 H3 Z M9.8 4.7 L12.3 7.2";
    private static final String DELETE_ICON_PATH =
            "M2 4 H14 M6 4 V2 H10 V4 M4 4 L4.8 14 H11.2 L12 4 "
                    + "M6.5 6 V12 M9.5 6 V12";

    private final RemoteSalesPipelineService salesPipelineService;
    private final RemoteProjectWorkpieceService workpieceService;
    private final RemoteMaterialService materialService;
    private final RemoteEdgeBandingService edgeBandingService;
    private final RemoteHardwareService hardwareService;
    private final RemoteEstimateDraftService estimateDraftService;
    private final UiTaskRunner taskRunner;
    private final PricingEngine pricingEngine = new PricingEngine();
    private final List<HardwareUsage> hardwareUsages = new ArrayList<>();
    private final List<HardwareUsage> hardwareUsagesBaseline = new ArrayList<>();
    private final PauseTransition draftSaveTimer = new PauseTransition(Duration.millis(400));

    private ResourceBundle messages;
    private String editingWorkpieceId;
    private boolean restoringDraft;
    private boolean draftLoaded;
    private boolean closeSaveInProgress;
    private boolean closeRequested;
    private boolean projectWorkpiecesLoading;
    private long projectWorkpiecesLoadGeneration;
    private SalesProjectRow projectSwitchTarget;
    private ProjectSwitchSnapshot pendingProjectSwitchSnapshot;
    private long projectSwitchDecisionGeneration;
    private boolean projectSwitchDecisionPending;
    private SalesProjectRow projectSwitchDecisionTarget;
    private SalesProjectRow projectSwitchDecisionPrevious;
    private boolean hardwareUsagesDirty;
    private long hardwareSaveGeneration;
    private long draftSaveGeneration;
    private boolean draftSaveInProgress;
    private long draftSaveInProgressGeneration;
    private DraftSaveStatus draftSaveStatus = DraftSaveStatus.SAVED;
    private BooleanSupplier unsavedWorkpieceConfirmation = this::confirmDiscardUnsavedWorkpiece;
    private BooleanSupplier standaloneWorkpieceConfirmation =
            this::confirmDiscardStandaloneWorkpieces;
    private BooleanSupplier projectContextConfirmation =
            this::confirmDiscardProjectContext;
    private Stage hostWindow;
    private List<MaterialRow> materials = List.of();
    private List<EdgeBandingRow> edgeBandings = List.of();
    private List<HardwareRow> hardwares = List.of();

    @FXML private ComboBox<SalesProjectRow> projectComboBox;
    @FXML private ComboBox<MaterialRow> materialComboBox;
    @FXML private ComboBox<EdgeBandingRow> edgeBandingComboBox;
    @FXML private ComboBox<HardwareRow> hardwareComboBox;
    @FXML private TextField nameField;
    @FXML private TextField lengthField;
    @FXML private TextField widthField;
    @FXML private TextField quantityField;
    @FXML private TextField wasteField;
    @FXML private TextField hoursField;
    @FXML private TextField laborRateField;
    @FXML private TextField machineRateField;
    @FXML private TextField marginField;
    @FXML private TextField hardwareQuantityField;
    @FXML private CheckBox topEdgeCheckBox;
    @FXML private CheckBox bottomEdgeCheckBox;
    @FXML private CheckBox leftEdgeCheckBox;
    @FXML private CheckBox rightEdgeCheckBox;
    @FXML private Button cancelEditButton;
    @FXML private Button addWorkpieceButton;
    @FXML private VBox workpieceForm;
    @FXML private Label editingIndicator;
    @FXML private TableView<PricingWorkpiece> workpieceTable;
    @FXML private TableColumn<PricingWorkpiece, String> workpieceNameColumn;
    @FXML private TableColumn<PricingWorkpiece, String> dimensionsColumn;
    @FXML private TableColumn<PricingWorkpiece, String> quantityColumn;
    @FXML private TableColumn<PricingWorkpiece, String> materialColumn;
    @FXML private TableColumn<PricingWorkpiece, Void> actionsColumn;
    @FXML private VBox hardwareSummary;
    @FXML private Label sheetCountLabel;
    @FXML private Label edgeMetersLabel;
    @FXML private Label materialCostLabel;
    @FXML private Label edgeCostLabel;
    @FXML private Label hardwareCostLabel;
    @FXML private Label laborCostLabel;
    @FXML private Label baseCostLabel;
    @FXML private Label suggestedPriceLabel;
    @FXML private Label profitLabel;
    @FXML private Label statusLabel;
    @FXML private Label draftStatusLabel;
    @FXML private Balcao01CompositionController balcaoPanelController;

    private enum DraftSaveStatus {
        PENDING,
        SAVING,
        SAVED,
        FAILED
    }

    public PricingController(
            RemoteSalesPipelineService salesPipelineService,
            RemoteProjectWorkpieceService workpieceService,
            RemoteMaterialService materialService,
            RemoteEdgeBandingService edgeBandingService,
            RemoteHardwareService hardwareService,
            RemoteEstimateDraftService estimateDraftService,
            UiTaskRunner taskRunner
    ) {
        this.salesPipelineService = Objects.requireNonNull(salesPipelineService);
        this.workpieceService = Objects.requireNonNull(workpieceService);
        this.materialService = Objects.requireNonNull(materialService);
        this.edgeBandingService = Objects.requireNonNull(edgeBandingService);
        this.hardwareService = Objects.requireNonNull(hardwareService);
        this.estimateDraftService = Objects.requireNonNull(estimateDraftService);
        this.taskRunner = Objects.requireNonNull(taskRunner);
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        messages = resources;
        configureComboBoxes();
        configureWorkpieceTable();
        projectComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (restoringDraft) {
                return;
            }
            if (projectWorkpiecesLoading && !restoringDraft) {
                scheduleProjectSelectionRestore(
                        projectWorkpiecesLoadGeneration,
                        projectSwitchTarget,
                        oldValue);
                return;
            }
            if (projectSwitchDecisionPending) {
                projectSwitchDecisionGeneration++;
                SalesProjectRow restoreTarget =
                        projectSwitchDecisionTarget != null
                                ? projectSwitchDecisionTarget
                                : projectSwitchDecisionPrevious;
                scheduleProjectSelectionRestore(
                        projectWorkpiecesLoadGeneration,
                        restoreTarget,
                        projectSwitchDecisionPrevious);
                return;
            }
            if (!restoringDraft && !sameProject(oldValue, newValue)) {
                boolean hasDiscardableStandalonePieces = hasStandaloneWorkpieces();
                boolean hasDiscardableFormOrHardware = hasUnsavedWorkpieceContent();
                scheduleProjectSwitchDecision(
                        oldValue,
                        newValue,
                        hasDiscardableStandalonePieces,
                        hasDiscardableFormOrHardware);
            }
        });
        setDefault(wasteField, "15");
        setDefault(hoursField, "0");
        setDefault(laborRateField, "0");
        setDefault(machineRateField, "0");
        setDefault(marginField, "30");
        for (TextField field : List.of(wasteField, hoursField, laborRateField,
                machineRateField, marginField)) {
            field.textProperty().addListener((observable, oldValue, newValue) -> {
                updateSummary();
                scheduleDraftSave();
            });
        }
        draftSaveTimer.setOnFinished(event -> saveDraft());
        updateSummary();
        Platform.runLater(this::installCloseHandler);
    }

    public void refreshCatalogs() {
        balcaoPanelController.invalidate();
        boolean restoreSavedDraft = !draftLoaded;
        if (draftLoaded) {
            draftSaveTimer.stop();
            saveDraft();
        }
        String selectedProjectId = projectComboBox.getValue() == null
                ? null : projectComboBox.getValue().id();
        taskRunner.execute(() -> new PricingViewData(
                        salesPipelineService.findPipeline().values().stream()
                                .flatMap(List::stream).toList(),
                        materialService.findAll(),
                        edgeBandingService.findAll(),
                        hardwareService.findAll(),
                        estimateDraftService.findActiveDraft()),
                messages, data -> applyViewData(data, selectedProjectId, restoreSavedDraft),
                message -> StatusLabelSupport.setError(statusLabel, message));
    }

    @FXML
    private void clearProjectLink() {
        if (hasUnsavedWorkpieceOrEditingContent()
                && !unsavedWorkpieceConfirmation.getAsBoolean()) {
            return;
        }
        projectWorkpiecesLoadGeneration++;
        projectWorkpiecesLoading = false;
        projectComboBox.setDisable(false);
        projectSwitchTarget = null;
        pendingProjectSwitchSnapshot = null;
        clearForm();
        List<PricingWorkpiece> standaloneWorkpieces =
                workpieceTable.getItems().stream()
                        .map(item -> new PricingWorkpiece(null, item.getName(),
                                item.getLengthMm(), item.getWidthMm(), item.getQuantity(),
                                item.getMaterial(), item.getEdgeBanding(), item.isEdgeTop(),
                                item.isEdgeBottom(), item.isEdgeLeft(), item.isEdgeRight()))
                        .toList();
        restoringDraft = true;
        try {
            projectComboBox.getSelectionModel().clearSelection();
            workpieceTable.setItems(FXCollections.observableArrayList(standaloneWorkpieces));
        } finally {
            restoringDraft = false;
        }
        projectWorkpiecesLoading = false;
        saveDraft();
        updateSummary();
    }

    private void configureComboBoxes() {
        projectComboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(SalesProjectRow project) {
                return project == null ? "" : project.projectName() + " · "
                        + project.customerName();
            }

            @Override
            public SalesProjectRow fromString(String value) {
                return projectComboBox.getItems().stream()
                        .filter(project -> toString(project).equalsIgnoreCase(value))
                        .findFirst().orElse(null);
            }
        });
        projectComboBox.setCellFactory(list -> cell(projectComboBox.getConverter()));
        projectComboBox.setButtonCell(cell(projectComboBox.getConverter()));
        materialComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(MaterialRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : materialName(item));
            }
        });
        materialComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(MaterialRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : materialName(item));
            }
        });
        edgeBandingComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(EdgeBandingRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : edgeBandingName(item));
            }
        });
        edgeBandingComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(EdgeBandingRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : edgeBandingName(item));
            }
        });
        hardwareComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(HardwareRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : hardwareName(item));
            }
        });
        hardwareComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(HardwareRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : hardwareName(item));
            }
        });
    }

    private void configureWorkpieceTable() {
        workpieceNameColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getName()));
        dimensionsColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatDimension(cell.getValue().getLengthMm()) + " × "
                        + formatDimension(cell.getValue().getWidthMm()) + " mm"));
        quantityColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(Integer.toString(cell.getValue().getQuantity())));
        materialColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                materialName(cell.getValue().getMaterial())));
        actionsColumn.setCellFactory(column -> createActionsCell(
                this::editWorkpiece, this::confirmDeleteWorkpiece));
    }

    @FXML
    private void saveWorkpiece() {
        SalesProjectRow project = projectComboBox.getValue();
        BigDecimal length = decimal(lengthField);
        BigDecimal width = decimal(widthField);
        Integer quantity = integer(quantityField);
        MaterialRow material = materialComboBox.getValue();
        boolean hasEdges = topEdgeCheckBox.isSelected() || bottomEdgeCheckBox.isSelected()
                || leftEdgeCheckBox.isSelected() || rightEdgeCheckBox.isSelected();
        EdgeBandingRow edgeBanding = edgeBandingComboBox.getValue();
        if (isBlank(nameField.getText()) || length == null || width == null
                || length.signum() <= 0 || width.signum() <= 0
                || quantity == null || quantity <= 0 || material == null
                || hasEdges && edgeBanding == null) {
            showValidation("validation.workpiece-required");
            return;
        }
        PricingWorkpiece editing = workpieceTable.getItems().stream()
                .filter(item -> item.getId().equals(editingWorkpieceId))
                .findFirst().orElse(null);
        if (project == null || editing != null && editing.getProjectWorkpieceId() == null) {
            PricingWorkpiece saved = new PricingWorkpiece(null,
                    nameField.getText().trim(), length, width, quantity, material,
                    edgeBanding, topEdgeCheckBox.isSelected(), bottomEdgeCheckBox.isSelected(),
                    leftEdgeCheckBox.isSelected(), rightEdgeCheckBox.isSelected());
            if (editing == null) {
                workpieceTable.getItems().add(saved);
            } else {
                int index = workpieceTable.getItems().indexOf(editing);
                workpieceTable.getItems().set(index, saved);
            }
            clearForm();
            saveDraft();
            updateSummary();
            if (hasPendingMaterialPriceInWorkpieces()) {
                StatusLabelSupport.setWarning(statusLabel,
                        text("pricing.material-price-pending"));
            } else {
                StatusLabelSupport.setSuccess(statusLabel, text(editing == null
                        ? "status.workpiece-created" : "status.workpiece-updated"));
            }
            return;
        }

        String projectWorkpieceId = editing == null
                ? null : editing.getProjectWorkpieceId();
        ProjectWorkpieceData data = new ProjectWorkpieceData(
                project.id(), nameField.getText().trim(), length, width, quantity,
                material.id(), edgeBanding == null ? null : edgeBanding.id(),
                topEdgeCheckBox.isSelected(), bottomEdgeCheckBox.isSelected(),
                leftEdgeCheckBox.isSelected(), rightEdgeCheckBox.isSelected());
        taskRunner.execute(() -> PricingWorkpiece.fromProject(projectWorkpieceId == null
                        ? workpieceService.create(data)
                        : workpieceService.update(projectWorkpieceId, data)),
                messages, saved -> {
                    if (editing == null) {
                        workpieceTable.getItems().add(saved);
                    } else {
                        int index = workpieceTable.getItems().indexOf(editing);
                        workpieceTable.getItems().set(index, saved);
                    }
                    clearForm();
                    saveDraft();
                    updateSummary();
                    if (hasPendingMaterialPriceInWorkpieces()) {
                        StatusLabelSupport.setWarning(statusLabel,
                                text("pricing.material-price-pending"));
                    } else {
                        StatusLabelSupport.setSuccess(statusLabel, text(editing == null
                                ? "status.workpiece-created" : "status.workpiece-updated"));
                    }
                }, message -> StatusLabelSupport.setError(statusLabel, message));
    }

    @FXML
    private void cancelEdit() {
        clearForm();
    }

    @FXML
    private void addHardware() {
        HardwareRow selectedHardware = hardwareComboBox.getValue();
        Integer selectedQuantity = integer(hardwareQuantityField);
        if (selectedHardware == null || selectedQuantity == null || selectedQuantity <= 0) {
            showValidation("validation.hardware-usage-required");
            return;
        }
        Hardware selected = toCore(selectedHardware);
        HardwareUsage existing = hardwareUsages.stream()
                .filter(usage -> usage.getHardware().getId().equals(selected.getId()))
                .findFirst().orElse(null);
        if (existing == null) {
            hardwareUsages.add(new HardwareUsage(selected, selectedQuantity));
        } else {
            existing.setQuantity(existing.getQuantity() + selectedQuantity);
        }
        hardwareUsagesDirty = true;
        hardwareSaveGeneration++;
        hardwareQuantityField.clear();
        hardwareComboBox.getSelectionModel().clearSelection();
        renderHardwareSummary();
        saveDraft();
        updateSummary();
    }

    private void applyViewData(
            PricingViewData data,
            String selectedProjectId,
            boolean restoreSavedDraft
    ) {
        String selectedMaterialId = materialComboBox.getValue() == null
                ? null : materialComboBox.getValue().id();
        String selectedEdgeBandingId = edgeBandingComboBox.getValue() == null
                ? null : edgeBandingComboBox.getValue().id();
        String selectedHardwareId = hardwareComboBox.getValue() == null
                ? null : hardwareComboBox.getValue().id();
        restoringDraft = true;
        try {
            projectComboBox.setItems(FXCollections.observableArrayList(data.projects()));
            projectComboBox.getItems().stream()
                    .filter(project -> project.id().equals(selectedProjectId))
                    .findFirst().ifPresent(projectComboBox.getSelectionModel()::select);
            materials = List.copyOf(data.materials());
            balcaoPanelController.setMaterials(materials);
            materialComboBox.setItems(FXCollections.observableArrayList(materials));
            selectById(materials, selectedMaterialId, MaterialRow::id,
                    materialComboBox);
            edgeBandings = List.copyOf(data.edgeBandings());
            edgeBandingComboBox.setItems(FXCollections.observableArrayList(edgeBandings));
            selectById(edgeBandings, selectedEdgeBandingId, EdgeBandingRow::id,
                    edgeBandingComboBox);
            hardwares = List.copyOf(data.hardwares());
            hardwareComboBox.setItems(FXCollections.observableArrayList(hardwares));
            selectById(hardwares, selectedHardwareId, HardwareRow::id,
                    hardwareComboBox);
        } finally {
            restoringDraft = false;
        }

        if (restoreSavedDraft && data.draft().isPresent()) {
            restoreDraft(data.draft().orElseThrow());
            draftLoaded = true;
        } else if (restoreSavedDraft && projectComboBox.getValue() != null) {
            loadWorkpieces(projectComboBox.getValue());
            draftLoaded = true;
        } else if (restoreSavedDraft) {
            workpieceTable.getItems().clear();
            updateSummary();
            if (data.projects().isEmpty()) {
                StatusLabelSupport.setWarning(statusLabel, text("status.no-projects"));
            }
            draftLoaded = true;
        } else {
            updateSummary();
        }
    }

    private <T> void selectById(
            List<T> items,
            String selectedId,
            java.util.function.Function<T, String> idFunction,
            ComboBox<T> comboBox
    ) {
        items.stream().filter(item -> Objects.equals(idFunction.apply(item), selectedId))
                .findFirst().ifPresent(comboBox.getSelectionModel()::select);
    }

    private void restoreDraft(EstimateDraftData draft) {
        restoringDraft = true;
        try {
            projectComboBox.getSelectionModel().clearSelection();
            if (draft.projectId() != null) {
                projectComboBox.getItems().stream()
                        .filter(project -> project.id().equals(draft.projectId()))
                        .findFirst().ifPresent(projectComboBox.getSelectionModel()::select);
            }
            wasteField.setText(draft.wasteFactor().toPlainString());
            hoursField.setText(draft.estimatedHours().toPlainString());
            laborRateField.setText(draft.hourlyRate().toPlainString());
            machineRateField.setText(draft.machineRate().toPlainString());
            marginField.setText(draft.profitMargin().toPlainString());

            List<PricingWorkpiece> workpieces = draft.workpieces().stream()
                    .map(item -> new PricingWorkpiece(
                            item.projectWorkpieceId(), item.name(), item.lengthMm(),
                            item.widthMm(), item.quantity(), findMaterial(item.materialId()),
                            findEdgeBanding(item.edgeBandingId()), item.edgeTop(),
                            item.edgeBottom(), item.edgeLeft(), item.edgeRight()))
                    .toList();
            workpieceTable.setItems(FXCollections.observableArrayList(workpieces));

            hardwareUsages.clear();
            draft.hardwares().forEach(item -> {
                HardwareRow hardware = hardwares.stream()
                        .filter(candidate -> candidate.id().equals(item.hardwareId()))
                        .findFirst().orElseThrow(() ->
                                new IllegalStateException("Draft hardware is no longer available"));
                hardwareUsages.add(new HardwareUsage(toCore(hardware), item.quantity()));
            });
            hardwareUsagesDirty = false;
            hardwareSaveGeneration++;
            snapshotHardwareUsages();
            renderHardwareSummary();
            updateSummary();
            StatusLabelSupport.setSuccess(statusLabel, text("status.draft-restored"));
            setDraftStatusSaved();
        } finally {
            restoringDraft = false;
        }
    }

    private void scheduleDraftSave() {
        if (!restoringDraft) {
            setDraftStatusPending();
            draftSaveTimer.playFromStart();
        }
    }

    private void setDraftStatusPending() {
        draftSaveGeneration++;
        draftSaveStatus = DraftSaveStatus.PENDING;
        StatusLabelSupport.setNeutral(draftStatusLabel,
                text("status.draft-pending"));
    }

    private void setDraftStatusSaving() {
        draftSaveStatus = DraftSaveStatus.SAVING;
        StatusLabelSupport.setNeutral(draftStatusLabel,
                text("status.draft-saving"));
    }

    private void setDraftStatusSaved() {
        draftSaveStatus = DraftSaveStatus.SAVED;
        StatusLabelSupport.setSuccess(draftStatusLabel,
                text("status.draft-saved"));
    }

    private void setDraftStatusFailed() {
        draftSaveStatus = DraftSaveStatus.FAILED;
        StatusLabelSupport.setError(draftStatusLabel,
                text("status.draft-not-saved"));
    }

    @FXML
    private void saveDraftNow() {
        draftSaveTimer.stop();
        saveDraft(null, null, true);
    }

    private void saveDraft() {
        saveDraft(null, null, false);
    }

    private void saveDraft(Runnable onSuccess, Runnable onFailure, boolean reportInvalidData) {
        if (restoringDraft) {
            return;
        }
        draftSaveTimer.stop();
        EstimateDraftData data = buildDraftData();
        if (data == null) {
            draftSaveGeneration++;
            draftSaveInProgress = false;
            setDraftStatusFailed();
            if (reportInvalidData) {
                StatusLabelSupport.setError(statusLabel, text("error.pricing-input"));
            }
            if (onFailure != null) {
                onFailure.run();
            }
            return;
        }
        if (draftSaveInProgress) {
            setDraftStatusPending();
            draftSaveTimer.playFromStart();
            return;
        }
        draftSaveGeneration++;
        long saveGeneration = draftSaveGeneration;
        long hardwareGeneration = hardwareSaveGeneration;
        draftSaveInProgress = true;
        draftSaveInProgressGeneration = saveGeneration;
        setDraftStatusSaving();
        taskRunner.execute(() -> {
            estimateDraftService.saveActiveDraft(data);
            return null;
        }, messages, ignored -> {
            markHardwareDraftSaved(hardwareGeneration);
            if (saveGeneration == draftSaveInProgressGeneration) {
                draftSaveInProgress = false;
            }
            if (saveGeneration == draftSaveGeneration) {
                setDraftStatusSaved();
            }
            if (onSuccess != null) {
                onSuccess.run();
            }
        }, message -> {
            if (saveGeneration == draftSaveInProgressGeneration) {
                draftSaveInProgress = false;
            }
            if (saveGeneration == draftSaveGeneration) {
                setDraftStatusFailed();
                StatusLabelSupport.setError(statusLabel, message);
            }
            if (onFailure != null) {
                onFailure.run();
            }
        });
    }

    private EstimateDraftData buildDraftData() {
        BigDecimal waste = decimal(wasteField);
        BigDecimal hours = decimal(hoursField);
        BigDecimal laborRate = decimal(laborRateField);
        BigDecimal machineRate = decimal(machineRateField);
        BigDecimal margin = decimal(marginField);
        if (!isNonNegative(waste) || !isNonNegative(hours) || !isNonNegative(laborRate)
                || !isNonNegative(machineRate) || !isNonNegative(margin)
                || margin.compareTo(new BigDecimal("100")) >= 0) {
            return null;
        }
        return new EstimateDraftData(
                projectComboBox.getValue() == null ? null : projectComboBox.getValue().id(),
                waste, hours, laborRate, machineRate, margin,
                workpieceTable.getItems().stream().map(item ->
                        new EstimateDraftData.EstimateDraftWorkpieceData(
                                item.getProjectWorkpieceId(), item.getName(),
                                item.getLengthMm(), item.getWidthMm(), item.getQuantity(),
                                item.getMaterial().id(),
                                item.getEdgeBanding() == null ? null
                                        : item.getEdgeBanding().id(),
                                item.isEdgeTop(), item.isEdgeBottom(),
                                item.isEdgeLeft(), item.isEdgeRight()))
                        .toList(),
                hardwareUsages.stream().map(usage ->
                        new EstimateDraftData.EstimateDraftHardwareData(
                                usage.getHardware().getId(), usage.getQuantity()))
                        .toList());
    }

    private void installCloseHandler() {
        if (hostWindow != null || workpieceTable.getScene() == null
                || !(workpieceTable.getScene().getWindow() instanceof Stage stage)) {
            return;
        }
        hostWindow = stage;
        hostWindow.addEventFilter(WindowEvent.WINDOW_CLOSE_REQUEST, this::saveBeforeClose);
    }

    private void saveBeforeClose(WindowEvent event) {
        event.consume();
        if (closeSaveInProgress) {
            return;
        }
        if (hasUnsavedWorkpieceContent()
                && !unsavedWorkpieceConfirmation.getAsBoolean()) {
            closeSaveInProgress = false;
            closeRequested = false;
            return;
        }
        if (hasUnsavedWorkpieceContent()) {
            if (hardwareUsagesDirty) {
                restoreHardwareUsagesBaseline();
            }
            clearForm();
        }
        closeSaveInProgress = true;
        closeRequested = true;
        draftSaveTimer.stop();
        if (projectWorkpiecesLoading) {
            return;
        }
        finishCloseSave();
    }

    private void finishCloseSave() {
        closeSaveInProgress = true;
        saveDraft(() -> {
            closeRequested = false;
            hostWindow.hide();
        }, () -> {
            closeRequested = false;
            closeSaveInProgress = false;
        }, true);
    }

    private MaterialRow findMaterial(String id) {
        return materials.stream().filter(material -> material.id().equals(id))
                .findFirst().orElseThrow(() ->
                        new IllegalStateException("Draft material is no longer available"));
    }

    private EdgeBandingRow findEdgeBanding(String id) {
        if (id == null) {
            return null;
        }
        return edgeBandings.stream().filter(edge -> edge.id().equals(id))
                .findFirst().orElseThrow(() ->
                        new IllegalStateException("Draft edge banding is no longer available"));
    }

    private static boolean isNonNegative(BigDecimal value) {
        return value != null && value.signum() >= 0;
    }

    private static void setDefault(TextField field, String value) {
        if (field.getText() == null || field.getText().isBlank()) {
            field.setText(value);
        }
    }

    private record PricingViewData(
            List<SalesProjectRow> projects,
            List<MaterialRow> materials,
            List<EdgeBandingRow> edgeBandings,
            List<HardwareRow> hardwares,
            java.util.Optional<EstimateDraftData> draft
    ) {
    }

    private void beginProjectSwitch(SalesProjectRow previousProject, SalesProjectRow newProject) {
        if (projectWorkpiecesLoading) {
            return;
        }
        ProjectSwitchSnapshot snapshot = captureProjectSwitchSnapshot(previousProject);
        pendingProjectSwitchSnapshot = snapshot;
        projectSwitchTarget = newProject;
        draftSaveTimer.stop();
        projectWorkpiecesLoading = true;
        projectComboBox.setDisable(true);
        long loadGeneration = ++projectWorkpiecesLoadGeneration;
        taskRunner.execute(() -> workpieceService.findByProject(newProject.id()).stream()
                        .map(PricingWorkpiece::fromProject).toList(),
                messages,
                workpieces -> {
                    if (loadGeneration != projectWorkpiecesLoadGeneration) {
                        return;
                    }
                    restoringDraft = true;
                    try {
                        if (!sameProject(projectComboBox.getValue(), newProject)) {
                            projectComboBox.getSelectionModel().select(newProject);
                        }
                    } finally {
                        restoringDraft = false;
                    }
                    projectWorkpiecesLoading = false;
                    projectComboBox.setDisable(false);
                    projectSwitchTarget = null;
                    pendingProjectSwitchSnapshot = null;
                    if (hardwareUsagesDirty) {
                        restoreHardwareUsagesBaseline();
                    }
                    clearForm();
                    hardwareUsages.clear();
                    renderHardwareSummary();
                    workpieceTable.setItems(FXCollections.observableArrayList(workpieces));
                    StatusLabelSupport.setSuccess(statusLabel, text("status.synced"));
                    saveDraft();
                    updateSummary();
                    if (closeRequested) {
                        finishCloseSave();
                    }
                },
                message -> {
                    if (loadGeneration != projectWorkpiecesLoadGeneration) {
                        return;
                    }
                    projectWorkpiecesLoading = false;
                    restoreProjectSwitchSnapshot(snapshot);
                    resumeDraftSaveAfterProjectSwitch(snapshot);
                    projectComboBox.setDisable(false);
                    projectSwitchTarget = null;
                    pendingProjectSwitchSnapshot = null;
                    StatusLabelSupport.setError(statusLabel, message);
                });
    }

    private ProjectSwitchSnapshot captureProjectSwitchSnapshot(
            SalesProjectRow previousProject
    ) {
        List<PricingWorkpiece> workpieces =
                List.copyOf(workpieceTable.getItems());
        List<HardwareUsage> hardwareUsagesSnapshot =
                hardwareUsages.stream()
                        .map(usage -> new HardwareUsage(
                                usage.getHardware(), usage.getQuantity()))
                        .toList();
        List<HardwareUsage> hardwareBaselineSnapshot =
                hardwareUsagesBaseline.stream()
                        .map(usage -> new HardwareUsage(
                                usage.getHardware(), usage.getQuantity()))
                        .toList();
        return new ProjectSwitchSnapshot(
                previousProject,
                workpieces,
                hardwareUsagesSnapshot,
                hardwareBaselineSnapshot,
                hardwareUsagesDirty,
                hardwareSaveGeneration,
                draftSaveStatus,
                draftSaveTimer.getStatus() == Animation.Status.RUNNING,
                nameField.getText(),
                lengthField.getText(),
                widthField.getText(),
                quantityField.getText(),
                wasteField.getText(),
                hoursField.getText(),
                laborRateField.getText(),
                machineRateField.getText(),
                marginField.getText(),
                hardwareQuantityField.getText(),
                editingWorkpieceId,
                materialComboBox.getValue(),
                edgeBandingComboBox.getValue(),
                hardwareComboBox.getValue(),
                topEdgeCheckBox.isSelected(),
                bottomEdgeCheckBox.isSelected(),
                leftEdgeCheckBox.isSelected(),
                rightEdgeCheckBox.isSelected(),
                draftStatusLabel.getText());
    }

    private void restoreProjectSwitchSnapshot(ProjectSwitchSnapshot snapshot) {
        restoringDraft = true;
        try {
            if (snapshot.previousProject() != null) {
                if (projectComboBox.getValue() == null
                        || !sameProject(projectComboBox.getValue(),
                                snapshot.previousProject())) {
                    projectComboBox.getSelectionModel()
                            .select(snapshot.previousProject());
                }
            } else {
                projectComboBox.getSelectionModel().clearSelection();
            }
            workpieceTable.setItems(FXCollections.observableArrayList(
                    snapshot.workpieces()));
            nameField.setText(snapshot.name());
            lengthField.setText(snapshot.length());
            widthField.setText(snapshot.width());
            quantityField.setText(snapshot.quantity());
            wasteField.setText(snapshot.waste());
            hoursField.setText(snapshot.hours());
            laborRateField.setText(snapshot.laborRate());
            machineRateField.setText(snapshot.machineRate());
            marginField.setText(snapshot.margin());
            hardwareQuantityField.setText(snapshot.hardwareQuantity());
            editingWorkpieceId = snapshot.editingWorkpieceId();
            selectComboValue(materialComboBox, snapshot.material());
            selectComboValue(edgeBandingComboBox, snapshot.edgeBanding());
            selectComboValue(hardwareComboBox, snapshot.hardware());
            topEdgeCheckBox.setSelected(snapshot.topEdge());
            bottomEdgeCheckBox.setSelected(snapshot.bottomEdge());
            leftEdgeCheckBox.setSelected(snapshot.leftEdge());
            rightEdgeCheckBox.setSelected(snapshot.rightEdge());

            hardwareUsages.clear();
            snapshot.hardwareUsages().forEach(usage ->
                    hardwareUsages.add(new HardwareUsage(
                            usage.getHardware(), usage.getQuantity())));
            hardwareUsagesBaseline.clear();
            snapshot.hardwareBaseline().forEach(usage ->
                    hardwareUsagesBaseline.add(new HardwareUsage(
                            usage.getHardware(), usage.getQuantity())));
            hardwareUsagesDirty = snapshot.hardwareUsagesDirty();
            hardwareSaveGeneration = snapshot.hardwareSaveGeneration();
            renderHardwareSummary();
            updateEditingIndicator();
            updateSummary();
            setRestoredDraftStatus(snapshot.draftSaveStatus());
        } finally {
            restoringDraft = false;
        }
    }

    private void setRestoredDraftStatus(DraftSaveStatus status) {
        switch (status) {
            case PENDING -> {
                draftSaveStatus = DraftSaveStatus.PENDING;
                StatusLabelSupport.setNeutral(draftStatusLabel,
                        text("status.draft-pending"));
            }
            case SAVING -> {
                draftSaveStatus = DraftSaveStatus.SAVING;
                StatusLabelSupport.setNeutral(draftStatusLabel,
                        text("status.draft-saving"));
            }
            case SAVED -> {
                draftSaveStatus = DraftSaveStatus.SAVED;
                StatusLabelSupport.setSuccess(draftStatusLabel,
                        text("status.draft-saved"));
            }
            case FAILED -> {
                draftSaveStatus = DraftSaveStatus.FAILED;
                StatusLabelSupport.setError(draftStatusLabel,
                        text("status.draft-not-saved"));
            }
        }
    }

    private void resumeDraftSaveAfterProjectSwitch(ProjectSwitchSnapshot snapshot) {
        if (!snapshot.draftSaveTimerPending()) {
            return;
        }
        setDraftStatusPending();
        draftSaveTimer.playFromStart();
    }

    private <T> void selectComboValue(ComboBox<T> comboBox, T value) {
        if (value == null) {
            comboBox.getSelectionModel().clearSelection();
        } else {
            comboBox.getSelectionModel().select(value);
        }
    }

    private void scheduleProjectSelectionRestore(
            long loadGeneration,
            SalesProjectRow target,
            SalesProjectRow fallback
    ) {
        Platform.runLater(() -> {
            if (loadGeneration != projectWorkpiecesLoadGeneration
                    || !projectWorkpiecesLoading
                    || restoringDraft) {
                return;
            }
            SalesProjectRow projectToSelect =
                    target != null ? target : fallback;
            restoringDraft = true;
            try {
                if (projectToSelect == null) {
                    projectComboBox.getSelectionModel().clearSelection();
                } else if (!sameProject(projectComboBox.getValue(), projectToSelect)) {
                    projectComboBox.getSelectionModel().select(projectToSelect);
                }
            } finally {
                restoringDraft = false;
            }
        });
    }

    private void scheduleProjectSwitchDecision(
            SalesProjectRow previousProject,
            SalesProjectRow chosenProject,
            boolean hasStandaloneWorkpieces,
            boolean hasFormOrHardwareChanges
    ) {
        long decisionGeneration = ++projectSwitchDecisionGeneration;
        Platform.runLater(() -> {
            if (decisionGeneration != projectSwitchDecisionGeneration
                    || projectSwitchDecisionPending
                    || projectWorkpiecesLoading
                    || restoringDraft) {
                return;
            }
            if (!sameProject(projectComboBox.getValue(), chosenProject)) {
                return;
            }

            projectSwitchDecisionTarget = chosenProject;
            projectSwitchDecisionPrevious = previousProject;

            boolean hasChanges =
                    hasStandaloneWorkpieces || hasFormOrHardwareChanges;
            if (!hasChanges) {
                completeConfirmedProjectSwitch(previousProject, chosenProject);
                return;
            }

            projectSwitchDecisionPending = true;
            projectComboBox.setDisable(true);
            boolean confirmed = confirmProjectSwitch(
                    hasStandaloneWorkpieces,
                    hasFormOrHardwareChanges);
            projectSwitchDecisionPending = false;
            projectSwitchDecisionTarget = null;
            projectSwitchDecisionPrevious = null;

            if (decisionGeneration != projectSwitchDecisionGeneration
                    || !sameProject(projectComboBox.getValue(), chosenProject)) {
                projectComboBox.setDisable(false);
                restoreCancelledProjectSelection(previousProject);
                return;
            }

            if (!confirmed) {
                projectComboBox.setDisable(false);
                restoreCancelledProjectSelection(previousProject);
                return;
            }
            completeConfirmedProjectSwitch(previousProject, chosenProject);
        });
    }

    private void restoreCancelledProjectSelection(SalesProjectRow previousProject) {
        restoringDraft = true;
        try {
            if (previousProject == null) {
                projectComboBox.getSelectionModel().clearSelection();
            } else if (!sameProject(projectComboBox.getValue(), previousProject)) {
                projectComboBox.getSelectionModel().select(previousProject);
            }
        } finally {
            restoringDraft = false;
        }
    }

    private void completeConfirmedProjectSwitch(
            SalesProjectRow previousProject,
            SalesProjectRow chosenProject
    ) {
        if (chosenProject == null) {
            projectWorkpiecesLoadGeneration++;
            projectWorkpiecesLoading = false;
            projectComboBox.setDisable(false);
            if (hardwareUsagesDirty) {
                restoreHardwareUsagesBaseline();
            }
            clearForm();
            hardwareUsages.clear();
            renderHardwareSummary();
            workpieceTable.setItems(FXCollections.observableArrayList(
                    workpieceTable.getItems().stream()
                            .map(item -> new PricingWorkpiece(null,
                                    item.getName(), item.getLengthMm(),
                                    item.getWidthMm(), item.getQuantity(),
                                    item.getMaterial(), item.getEdgeBanding(),
                                    item.isEdgeTop(), item.isEdgeBottom(),
                                    item.isEdgeLeft(), item.isEdgeRight()))
                            .toList()));
            saveDraft();
            updateSummary();
            return;
        }
        if (previousProject == null) {
            loadWorkpieces(chosenProject, true);
        } else {
            beginProjectSwitch(previousProject, chosenProject);
        }
        updateSummary();
    }

    private void updateEditingIndicator() {
        if (editingWorkpieceId == null) {
            workpieceForm.getStyleClass().remove("editing");
            editingIndicator.setVisible(false);
            editingIndicator.setManaged(false);
            cancelEditButton.setVisible(false);
            cancelEditButton.setManaged(false);
            addWorkpieceButton.setText(text("pricing.add-workpiece"));
        } else {
            workpieceForm.getStyleClass().add("editing");
            editingIndicator.setVisible(true);
            editingIndicator.setManaged(true);
            cancelEditButton.setVisible(true);
            cancelEditButton.setManaged(true);
            addWorkpieceButton.setText(text("pricing.update-workpiece"));
        }
    }

    private record ProjectSwitchSnapshot(
            SalesProjectRow previousProject,
            List<PricingWorkpiece> workpieces,
            List<HardwareUsage> hardwareUsages,
            List<HardwareUsage> hardwareBaseline,
            boolean hardwareUsagesDirty,
            long hardwareSaveGeneration,
            DraftSaveStatus draftSaveStatus,
            boolean draftSaveTimerPending,
            String name,
            String length,
            String width,
            String quantity,
            String waste,
            String hours,
            String laborRate,
            String machineRate,
            String margin,
            String hardwareQuantity,
            String editingWorkpieceId,
            MaterialRow material,
            EdgeBandingRow edgeBanding,
            HardwareRow hardware,
            boolean topEdge,
            boolean bottomEdge,
            boolean leftEdge,
            boolean rightEdge,
            String draftStatusText
    ) {
    }

    private void loadWorkpieces(SalesProjectRow project) {
        loadWorkpieces(project, false);
    }

    private void loadWorkpieces(SalesProjectRow project, boolean restoreSelectionOnFailure) {
        if (project == null) {
            projectWorkpiecesLoadGeneration++;
            projectWorkpiecesLoading = false;
            workpieceTable.getItems().clear();
            saveDraft();
            return;
        }
        projectWorkpiecesLoading = true;
        projectSwitchTarget = restoreSelectionOnFailure ? project : null;
        if (restoreSelectionOnFailure) {
            projectComboBox.setDisable(true);
        }
        long loadGeneration = ++projectWorkpiecesLoadGeneration;
        taskRunner.execute(() -> workpieceService.findByProject(project.id()).stream()
                        .map(PricingWorkpiece::fromProject).toList(), messages,
                workpieces -> {
                    if (loadGeneration == projectWorkpiecesLoadGeneration
                            && projectComboBox.getValue() != null
                            && project.id().equals(projectComboBox.getValue().id())) {
                        projectWorkpiecesLoading = false;
                        if (restoreSelectionOnFailure) {
                            projectComboBox.setDisable(false);
                            projectSwitchTarget = null;
                        }
                        workpieceTable.setItems(FXCollections.observableArrayList(workpieces));
                        StatusLabelSupport.setSuccess(statusLabel, text("status.synced"));
                        saveDraft();
                        updateSummary();
                        if (closeRequested) {
                            finishCloseSave();
                        }
                    }
                }, message -> {
                    if (loadGeneration == projectWorkpiecesLoadGeneration
                            && projectComboBox.getValue() != null
                            && project.id().equals(projectComboBox.getValue().id())) {
                        StatusLabelSupport.setError(statusLabel, message);
                        projectWorkpiecesLoading = false;
                        if (restoreSelectionOnFailure) {
                            restoringDraft = true;
                            try {
                                projectComboBox.getSelectionModel().clearSelection();
                            } finally {
                                restoringDraft = false;
                            }
                            projectComboBox.setDisable(false);
                            projectSwitchTarget = null;
                        }
                        if (closeRequested) {
                            finishCloseSave();
                        }
                    }
                });
    }

    private void editWorkpiece(PricingWorkpiece workpiece) {
        editingWorkpieceId = workpiece.getId();
        if (!workpieceForm.getStyleClass().contains("editing")) {
            workpieceForm.getStyleClass().add("editing");
        }
        editingIndicator.setVisible(true);
        editingIndicator.setManaged(true);
        nameField.setText(workpiece.getName());
        lengthField.setText(formatDimension(workpiece.getLengthMm()));
        widthField.setText(formatDimension(workpiece.getWidthMm()));
        quantityField.setText(Integer.toString(workpiece.getQuantity()));
        materials.stream()
                .filter(material -> material.id().equals(workpiece.getMaterial().id()))
                .findFirst().ifPresent(materialComboBox.getSelectionModel()::select);
        if (workpiece.getEdgeBanding() == null) {
            edgeBandingComboBox.getSelectionModel().clearSelection();
        } else {
            edgeBandings.stream()
                    .filter(edge -> edge.id().equals(workpiece.getEdgeBanding().id()))
                    .findFirst().ifPresent(edgeBandingComboBox.getSelectionModel()::select);
        }
        topEdgeCheckBox.setSelected(workpiece.isEdgeTop());
        bottomEdgeCheckBox.setSelected(workpiece.isEdgeBottom());
        leftEdgeCheckBox.setSelected(workpiece.isEdgeLeft());
        rightEdgeCheckBox.setSelected(workpiece.isEdgeRight());
        addWorkpieceButton.setText(text("pricing.update-workpiece"));
        cancelEditButton.setVisible(true);
        cancelEditButton.setManaged(true);
    }

    private void confirmDeleteWorkpiece(PricingWorkpiece workpiece) {
        if (!UiTaskRunner.confirm(format("dialog.confirm-delete-workpiece", workpiece.getName()),
                messages)) {
            return;
        }
        removeWorkpiece(workpiece);
    }

    private void removeWorkpiece(PricingWorkpiece workpiece) {
        if (workpiece.getProjectWorkpieceId() == null) {
            workpieceTable.getItems().remove(workpiece);
            saveDraft();
            updateSummary();
            if (hasPendingMaterialPriceInWorkpieces()) {
                StatusLabelSupport.setWarning(statusLabel,
                        text("pricing.material-price-pending"));
            } else {
                StatusLabelSupport.setSuccess(statusLabel,
                        text("status.workpiece-deleted"));
            }
            return;
        }
        StatusLabelSupport.setWarning(statusLabel, text("error.workpiece-delete-unavailable"));
    }

    private void updateSummary() {
        List<Workpiece> workpieces = workpieceTable.getItems().stream()
                .map(this::toCore)
                .toList();
        Double waste = nonNegative(wasteField);
        Double hours = nonNegative(hoursField);
        Double laborRate = nonNegative(laborRateField);
        Double machineRate = nonNegative(machineRateField);
        Double margin = nonNegative(marginField);
        if (waste == null || hours == null || laborRate == null
                || machineRate == null || margin == null || margin >= 100) {
            clearTotals();
            if (margin != null && margin >= 100) {
                StatusLabelSupport.setWarning(statusLabel, text("validation.margin-range"));
            }
            return;
        }
        try {
            long sheetCount = pricingEngine.calculateSheetCount(workpieces, waste);
            double materialCost = pricingEngine.calculateSheetConsumption(workpieces, waste);
            double edgeMeters = workpieces.stream()
                    .mapToDouble(Workpiece::getEdgeBandingLinearMeters).sum();
            double edgeCost = pricingEngine.calculateEdgeBandingCost(workpieces);
            double hardwareCost = hardwareUsages.stream()
                    .mapToDouble(usage -> usage.getHardware().getUnitPrice()
                            * usage.getQuantity())
                    .sum();
            double laborCost = hours * (laborRate + machineRate);
            double baseCost = pricingEngine.calculateBaseProjectCost(
                    workpieces, hardwareUsages, hours, laborRate, machineRate, waste);
            double suggestedPrice = pricingEngine.calculateTotalProjectCost(
                    workpieces, hardwareUsages, hours, laborRate, machineRate, margin, waste);
            sheetCountLabel.setText(Long.toString(sheetCount));
            edgeMetersLabel.setText(formatNumber(edgeMeters) + " m");
            materialCostLabel.setText(currency(materialCost));
            edgeCostLabel.setText(currency(edgeCost));
            hardwareCostLabel.setText(currency(hardwareCost));
            laborCostLabel.setText(currency(laborCost));
            baseCostLabel.setText(currency(baseCost));
            suggestedPriceLabel.setText(currency(suggestedPrice));
            profitLabel.setText(currency(suggestedPrice - baseCost));
        } catch (MaterialPricePendingException exception) {
            clearTotals();
            StatusLabelSupport.setWarning(statusLabel,
                    text("pricing.material-price-pending"));
        } catch (IllegalArgumentException exception) {
            clearTotals();
            StatusLabelSupport.setError(statusLabel, text("error.pricing-input"));
        }
    }

    private void markHardwareDraftSaved(long hardwareGeneration) {
        if (hardwareGeneration == hardwareSaveGeneration) {
            hardwareUsagesDirty = false;
            snapshotHardwareUsages();
        }
    }

    private void snapshotHardwareUsages() {
        hardwareUsagesBaseline.clear();
        hardwareUsages.forEach(usage ->
                hardwareUsagesBaseline.add(new HardwareUsage(
                        usage.getHardware(), usage.getQuantity())));
    }

    private void restoreHardwareUsagesBaseline() {
        hardwareUsages.clear();
        hardwareUsagesBaseline.forEach(usage ->
                hardwareUsages.add(new HardwareUsage(
                        usage.getHardware(), usage.getQuantity())));
        hardwareUsagesDirty = false;
        hardwareSaveGeneration++;
        renderHardwareSummary();
    }

    private void removeHardware(HardwareUsage usage) {
        hardwareUsages.remove(usage);
        hardwareUsagesDirty = true;
        hardwareSaveGeneration++;
        renderHardwareSummary();
        saveDraft();
        updateSummary();
    }

    private void renderHardwareSummary() {
        hardwareSummary.getChildren().clear();
        for (HardwareUsage usage : hardwareUsages) {
            Label description = new Label(usage.getHardware().getName() + " × "
                    + usage.getQuantity());
            HBox.setHgrow(description, javafx.scene.layout.Priority.ALWAYS);
            Button removeButton = new Button("×");
            removeButton.getStyleClass().add("icon-button");
            removeButton.setTooltip(new Tooltip(text("tooltip.remove-hardware")));
            removeButton.setOnAction(event -> {
                removeHardware(usage);
            });
            HBox row = new HBox(6, description, removeButton);
            row.setAlignment(Pos.CENTER_LEFT);
            hardwareSummary.getChildren().add(row);
        }
    }

    private TableCell<PricingWorkpiece, Void> createActionsCell(
            Consumer<PricingWorkpiece> editAction,
            Consumer<PricingWorkpiece> deleteAction
    ) {
        return new TableCell<>() {
            private final Button editButton = actionButton("tooltip.action-edit",
                    EDIT_ICON_PATH);
            private final Button deleteButton = actionButton("tooltip.action-delete",
                    DELETE_ICON_PATH);
            private final HBox buttons = new HBox(5, editButton, deleteButton);

            {
                setAlignment(Pos.CENTER);
                buttons.setAlignment(Pos.CENTER);
                editButton.getStyleClass().add("btn-edit");
                deleteButton.getStyleClass().add("btn-delete");
                editButton.setOnAction(event -> {
                    PricingWorkpiece row = getTableRow().getItem();
                    if (row != null) {
                        editAction.accept(row);
                    }
                });
                deleteButton.setOnAction(event -> {
                    PricingWorkpiece row = getTableRow().getItem();
                    if (row != null) {
                        deleteAction.accept(row);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    buttons.getChildren().clear();
                    return;
                }
                PricingWorkpiece row = getTableRow().getItem();
                configureActionButtons(buttons, editButton, deleteButton, row);
                setGraphic(buttons);
            }
        };
    }

    static void configureActionButtons(
            HBox buttons,
            Button editButton,
            Button deleteButton,
            PricingWorkpiece workpiece
    ) {
        buttons.getChildren().setAll(workpiece != null
                        && workpiece.getProjectWorkpieceId() == null
                        ? List.of(editButton, deleteButton)
                        : List.of(editButton));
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

    private Workpiece toCore(PricingWorkpiece entity) {
        Material material = toCore(entity.getMaterial());
        EdgeBanding edgeBanding = entity.getEdgeBanding() == null
                ? null : toCore(entity.getEdgeBanding());
        return new Workpiece(entity.getProjectWorkpieceId() == null
                ? entity.getId() : entity.getProjectWorkpieceId(), entity.getName(),
                entity.getLengthMm().doubleValue(), entity.getWidthMm().doubleValue(),
                entity.getQuantity(), material, edgeBanding, entity.isEdgeTop(),
                entity.isEdgeBottom(), entity.isEdgeLeft(), entity.isEdgeRight());
    }

    private Material toCore(MaterialRow material) {
        return new Material(material.id(), material.name(), material.color(),
                material.thicknessMm().doubleValue(), material.lengthMm().doubleValue(),
                material.widthMm().doubleValue(), material.pricePerSheet().doubleValue());
    }

    private EdgeBanding toCore(EdgeBandingRow edgeBanding) {
        return new EdgeBanding(edgeBanding.id(), edgeBanding.name(),
                edgeBanding.widthMm().doubleValue(), edgeBanding.pricePerMeter().doubleValue());
    }

    private Hardware toCore(HardwareRow hardware) {
        return new Hardware(hardware.id(), hardware.name(), hardware.unit(),
                hardware.unitPrice().doubleValue());
    }

    public boolean confirmLeaveIfUnsaved() {
        if (!hasUnsavedWorkpieceContent()) {
            return true;
        }

        if (!unsavedWorkpieceConfirmation.getAsBoolean()) {
            return false;
        }
        if (hardwareUsagesDirty) {
            restoreHardwareUsagesBaseline();
        }
        clearForm();
        return true;
    }

    public void invalidateComposition() {
        balcaoPanelController.invalidate();
    }

    private boolean hasUnsavedWorkpieceContent() {
        if (editingWorkpieceId != null) {
            return true;
        }
        return hardwareUsagesDirty
                || !isBlank(nameField.getText())
                || !isBlank(lengthField.getText())
                || !isBlank(widthField.getText())
                || !isBlank(quantityField.getText())
                || materialComboBox.getValue() != null
                || edgeBandingComboBox.getValue() != null
                || topEdgeCheckBox.isSelected()
                || bottomEdgeCheckBox.isSelected()
                || leftEdgeCheckBox.isSelected()
                || rightEdgeCheckBox.isSelected();
    }

    private boolean hasUnsavedWorkpieceOrEditingContent() {
        if (editingWorkpieceId != null) {
            return true;
        }
        return !isBlank(nameField.getText())
                || !isBlank(lengthField.getText())
                || !isBlank(widthField.getText())
                || !isBlank(quantityField.getText())
                || materialComboBox.getValue() != null
                || edgeBandingComboBox.getValue() != null
                || topEdgeCheckBox.isSelected()
                || bottomEdgeCheckBox.isSelected()
                || leftEdgeCheckBox.isSelected()
                || rightEdgeCheckBox.isSelected();
    }

    private boolean confirmDiscardUnsavedWorkpiece() {
        return UiTaskRunner.confirm(
                text("dialog.confirm-discard-workpiece"), messages);
    }

    private boolean confirmDiscardStandaloneWorkpieces() {
        return UiTaskRunner.confirm(
                text("dialog.confirm-discard-standalone-workpieces"), messages);
    }

    private boolean confirmDiscardProjectContext() {
        return UiTaskRunner.confirm(
                text("dialog.confirm-discard-project-context"), messages);
    }

    private boolean confirmProjectSwitch(
            boolean hasStandaloneWorkpieces,
            boolean hasFormOrHardwareChanges
    ) {
        if (!hasStandaloneWorkpieces && !hasFormOrHardwareChanges) {
            return true;
        }
        if (hasStandaloneWorkpieces && hasFormOrHardwareChanges) {
            return projectContextConfirmation.getAsBoolean();
        }
        if (hasStandaloneWorkpieces) {
            return standaloneWorkpieceConfirmation.getAsBoolean();
        }
        return unsavedWorkpieceConfirmation.getAsBoolean();
    }

    private boolean hasStandaloneWorkpieces() {
        return workpieceTable.getItems().stream()
                .anyMatch(workpiece -> workpiece.getProjectWorkpieceId() == null);
    }

    private void clearForm() {
        editingWorkpieceId = null;
        workpieceForm.getStyleClass().remove("editing");
        editingIndicator.setVisible(false);
        editingIndicator.setManaged(false);
        nameField.clear();
        lengthField.clear();
        widthField.clear();
        quantityField.clear();
        materialComboBox.getSelectionModel().clearSelection();
        edgeBandingComboBox.getSelectionModel().clearSelection();
        topEdgeCheckBox.setSelected(false);
        bottomEdgeCheckBox.setSelected(false);
        leftEdgeCheckBox.setSelected(false);
        rightEdgeCheckBox.setSelected(false);
        addWorkpieceButton.setText(text("pricing.add-workpiece"));
        cancelEditButton.setVisible(false);
        cancelEditButton.setManaged(false);
    }

    private boolean hasPendingMaterialPriceInWorkpieces() {
        return workpieceTable.getItems().stream().anyMatch(workpiece ->
                workpiece.getMaterial() == null
                        || workpiece.getMaterial().pricePerSheet() == null
                        || workpiece.getMaterial().pricePerSheet().signum() <= 0);
    }

    private void clearTotals() {
        sheetCountLabel.setText("—");
        edgeMetersLabel.setText("—");
        materialCostLabel.setText("—");
        edgeCostLabel.setText("—");
        hardwareCostLabel.setText("—");
        laborCostLabel.setText("—");
        baseCostLabel.setText("—");
        suggestedPriceLabel.setText("—");
        profitLabel.setText("—");
    }

    private void showValidation(String key) {
        UiTaskRunner.showError(text("dialog.error-header"), text(key), messages);
    }

    private String materialName(MaterialRow material) {
        return material.name() + " · " + material.color() + " · "
                + formatDimension(material.thicknessMm()) + " mm";
    }

    private String edgeBandingName(EdgeBandingRow edgeBanding) {
        return edgeBanding.name() + " · " + formatDimension(edgeBanding.widthMm())
                + " mm";
    }

    private String hardwareName(HardwareRow hardware) {
        return hardware.name() + " · " + currency(hardware.unitPrice())
                + " / " + hardware.unit();
    }

    private String currency(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(locale()).format(amount);
    }

    private String currency(double amount) {
        return NumberFormat.getCurrencyInstance(locale()).format(amount);
    }

    private String formatDimension(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private String formatNumber(double value) {
        return NumberFormat.getNumberInstance(locale()).format(value);
    }

    private Double nonNegative(TextField field) {
        BigDecimal value = decimal(field);
        return value == null || value.signum() < 0 ? null : value.doubleValue();
    }

    private BigDecimal decimal(TextField field) {
        try {
            return new BigDecimal(field.getText().trim().replace(',', '.'));
        } catch (NumberFormatException | NullPointerException exception) {
            return null;
        }
    }

    private Integer integer(TextField field) {
        try {
            return Integer.valueOf(field.getText().trim());
        } catch (NumberFormatException | NullPointerException exception) {
            return null;
        }
    }

    private <T> ListCell<T> cell(StringConverter<T> converter) {
        return new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : converter.toString(item));
            }
        };
    }

    private String text(String key) {
        return messages.getString(key);
    }

    private String format(String key, Object... arguments) {
        return MessageFormat.format(text(key), arguments);
    }

    private Locale locale() {
        return messages.getLocale();
    }

    private static boolean sameProject(SalesProjectRow first, SalesProjectRow second) {
        return first == second || first != null && second != null
                && first.id().equals(second.id());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

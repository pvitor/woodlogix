package com.woodlogix.desktop.ui.standalone;

import com.woodlogix.application.edgebanding.EdgeBandingRow;
import com.woodlogix.application.hardware.HardwareRow;
import com.woodlogix.application.material.MaterialRow;
import com.woodlogix.core.model.EdgeBanding;
import com.woodlogix.core.model.Hardware;
import com.woodlogix.core.model.HardwareUsage;
import com.woodlogix.core.model.Material;
import com.woodlogix.core.model.MaterialPricePendingException;
import com.woodlogix.core.model.Workpiece;
import com.woodlogix.core.service.PricingEngine;
import com.woodlogix.desktop.service.RemoteEdgeBandingService;
import com.woodlogix.desktop.service.RemoteHardwareService;
import com.woodlogix.desktop.service.RemoteMaterialService;
import com.woodlogix.desktop.service.RemoteStandaloneEstimateService;
import com.woodlogix.desktop.service.StandaloneEstimateData;
import com.woodlogix.desktop.service.StandaloneEstimatePdfService;
import com.woodlogix.desktop.service.StandaloneEstimatePdfSnapshot;
import com.woodlogix.desktop.ui.StatusLabelSupport;
import com.woodlogix.desktop.ui.UiTaskRunner;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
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
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

@Component
@Lazy
public class StandaloneEstimateController implements Initializable {
    private static final Logger LOGGER =
            LoggerFactory.getLogger(StandaloneEstimateController.class);
    private static final String EDIT_ICON_PATH =
            "M3 11.5 L10.8 3.7 C11.5 3 12.6 3 13.3 3.7 C14 4.4 14 5.5 "
                    + "13.3 6.2 L5.5 14 H3 Z M9.8 4.7 L12.3 7.2";
    private static final String DELETE_ICON_PATH =
            "M2 4 H14 M6 4 V2 H10 V4 M4 4 L4.8 14 H11.2 L12 4 "
                    + "M6.5 6 V12 M9.5 6 V12";

    private final RemoteStandaloneEstimateService estimateService;
    private final RemoteMaterialService materialService;
    private final RemoteEdgeBandingService edgeBandingService;
    private final RemoteHardwareService hardwareService;
    private final StandaloneEstimatePdfService pdfService;
    private final UiTaskRunner taskRunner;
    private final PricingEngine pricingEngine = new PricingEngine();
    private final Supplier<LocalDate> today;
    private final List<HardwareModel> hardwareModels = new ArrayList<>();

    private ResourceBundle messages;
    private List<MaterialRow> materials = List.of();
    private List<EdgeBandingRow> edgeBandings = List.of();
    private List<HardwareRow> hardwares = List.of();
    private String currentEstimateId;
    private String editingLineLocalId;
    private StandaloneEstimateData savedEstimate;
    private ContentSnapshot baselineContent;
    private RawSnapshot baselineRaw;
    private LocalDate baselineNewExpiry;
    private boolean restoring;
    private boolean operationInProgress;
    private long loadGeneration;
    private BooleanSupplier leaveConfirmation =
            () -> UiTaskRunner.confirm(text("standalone.confirm-discard-changes"), messages);
    private BooleanSupplier deleteConfirmation =
            () -> UiTaskRunner.confirm(text("standalone.confirm-delete"), messages);

    @FXML private Label statusLabel;
    @FXML private TableView<StandaloneEstimateData> estimateTable;
    @FXML private TableColumn<StandaloneEstimateData, String> customerColumn;
    @FXML private TableColumn<StandaloneEstimateData, String> pieceCountColumn;
    @FXML private TableColumn<StandaloneEstimateData, String> validityColumn;
    @FXML private TextField customerNameField;
    @FXML private DatePicker expiresOnPicker;
    @FXML private VBox workpieceForm;
    @FXML private TextField nameField;
    @FXML private TextField lengthField;
    @FXML private TextField widthField;
    @FXML private TextField quantityField;
    @FXML private ComboBox<MaterialRow> materialComboBox;
    @FXML private ComboBox<EdgeBandingRow> edgeBandingComboBox;
    @FXML private CheckBox topEdgeCheckBox;
    @FXML private CheckBox bottomEdgeCheckBox;
    @FXML private CheckBox leftEdgeCheckBox;
    @FXML private CheckBox rightEdgeCheckBox;
    @FXML private Button cancelEditButton;
    @FXML private Button addWorkpieceButton;
    @FXML private Label editingIndicator;
    @FXML private TableView<StandaloneEstimateLineModel> workpieceTable;
    @FXML private TableColumn<StandaloneEstimateLineModel, String> workpieceNameColumn;
    @FXML private TableColumn<StandaloneEstimateLineModel, String> dimensionsColumn;
    @FXML private TableColumn<StandaloneEstimateLineModel, String> quantityColumn;
    @FXML private TableColumn<StandaloneEstimateLineModel, String> materialColumn;
    @FXML private TableColumn<StandaloneEstimateLineModel, Void> actionsColumn;
    @FXML private Button moveUpButton;
    @FXML private Button moveDownButton;
    @FXML private TextField wasteField;
    @FXML private TextField hoursField;
    @FXML private TextField laborRateField;
    @FXML private TextField machineRateField;
    @FXML private TextField marginField;
    @FXML private ComboBox<HardwareRow> hardwareComboBox;
    @FXML private TextField hardwareQuantityField;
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
    @FXML private Button newButton;
    @FXML private Button saveButton;
    @FXML private Button deleteButton;
    @FXML private Button exportButton;

    @Autowired
    public StandaloneEstimateController(
            RemoteStandaloneEstimateService estimateService,
            RemoteMaterialService materialService,
            RemoteEdgeBandingService edgeBandingService,
            RemoteHardwareService hardwareService,
            StandaloneEstimatePdfService pdfService,
            UiTaskRunner taskRunner
    ) {
        this(estimateService, materialService, edgeBandingService, hardwareService,
                pdfService, taskRunner, LocalDate::now);
    }

    StandaloneEstimateController(
            RemoteStandaloneEstimateService estimateService,
            RemoteMaterialService materialService,
            RemoteEdgeBandingService edgeBandingService,
            RemoteHardwareService hardwareService,
            StandaloneEstimatePdfService pdfService,
            UiTaskRunner taskRunner,
            Supplier<LocalDate> today
    ) {
        this.estimateService = Objects.requireNonNull(estimateService);
        this.materialService = Objects.requireNonNull(materialService);
        this.edgeBandingService = Objects.requireNonNull(edgeBandingService);
        this.hardwareService = Objects.requireNonNull(hardwareService);
        this.pdfService = Objects.requireNonNull(pdfService);
        this.taskRunner = Objects.requireNonNull(taskRunner);
        this.today = Objects.requireNonNull(today);
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        messages = resources;
        configureComboBoxes();
        configureTables();
        resetForNew();
        for (TextField field : List.of(
                customerNameField, wasteField, hoursField, laborRateField,
                machineRateField, marginField)) {
            field.textProperty().addListener((observable, oldValue, newValue) -> {
                updateSummary();
                updateActionState();
            });
        }
        workpieceTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> updateActionState());
        refreshData();
    }

    public void refreshData() {
        if (operationInProgress || hasUnsavedChanges()
                && !leaveConfirmation.getAsBoolean()) {
            return;
        }
        if (hasUnsavedChanges()) {
            restoreBaseline();
        }
        setOperationInProgress(true);
        StatusLabelSupport.setNeutral(statusLabel, text("status.loading"));
        long generation = ++loadGeneration;
        taskRunner.execute(() -> new ViewData(
                        estimateService.findAllValid(),
                        materialService.findAll(),
                        edgeBandingService.findAll(),
                        hardwareService.findAll()),
                messages, data -> {
                    if (generation != loadGeneration) {
                        return;
                    }
                    boolean applied = applyViewData(data);
                    setOperationInProgress(false);
                    if (applied) {
                        StatusLabelSupport.setSuccess(statusLabel,
                                text("status.synced"));
                    }
                }, message -> {
                    if (generation == loadGeneration) {
                        setOperationInProgress(false);
                        StatusLabelSupport.setError(statusLabel, message);
                    }
                });
    }

    public void invalidateOperations() {
        loadGeneration++;
        setOperationInProgress(false);
    }

    @FXML
    private void openSelectedEstimate() {
        if (operationInProgress) {
            return;
        }
        StandaloneEstimateData selected = estimateTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showValidation("standalone.validation.select-estimate");
            return;
        }
        if (hasUnsavedChanges() && !leaveConfirmation.getAsBoolean()) {
            return;
        }
        if (hasUnsavedChanges()) {
            restoreBaseline();
        }
        setOperationInProgress(true);
        String selectedId = selected.id();
        long generation = ++loadGeneration;
        taskRunner.execute(() -> estimateService.findById(selectedId), messages, estimate -> {
            if (generation != loadGeneration) {
                return;
            }
            boolean applied = applyEstimate(estimate);
            setOperationInProgress(false);
            if (applied) {
                StatusLabelSupport.setSuccess(statusLabel,
                        text("standalone.status.opened"));
            }
        }, message -> {
            if (generation == loadGeneration) {
                setOperationInProgress(false);
                StatusLabelSupport.setError(statusLabel, message);
            }
        });
    }

    @FXML
    private void startNewEstimate() {
        if (operationInProgress) {
            return;
        }
        if (hasUnsavedChanges() && !leaveConfirmation.getAsBoolean()) {
            return;
        }
        resetForNew();
        StatusLabelSupport.setNeutral(statusLabel, text("standalone.status.new"));
    }

    @FXML
    private void saveEstimate() {
        if (operationInProgress) {
            return;
        }
        if (hasPendingLineForm()) {
            showValidation("standalone.validation.pending-line");
            return;
        }
        if (hasPendingHardwareForm()) {
            showValidation("standalone.validation.pending-hardware");
            return;
        }
        StandaloneEstimateData data = buildData();
        if (data == null) {
            showValidation("standalone.validation.invalid");
            return;
        }
        if (currentEstimateId != null) {
            ContentSnapshot content = ContentSnapshot.of(data);
            if (content.equals(baselineContent)) {
                StatusLabelSupport.setWarning(statusLabel,
                        text("standalone.status.no-changes"));
                return;
            }
            setOperationInProgress(true);
            taskRunner.execute(() -> estimateService.update(currentEstimateId, data),
                    messages, saved -> {
                        if (applySavedEstimate(saved)) {
                            StatusLabelSupport.setSuccess(statusLabel,
                                    text("standalone.status.updated"));
                        }
                    }, message -> {
                        setOperationInProgress(false);
                        StatusLabelSupport.setError(statusLabel, message);
                    });
            return;
        }
        setOperationInProgress(true);
        taskRunner.execute(() -> estimateService.create(data), messages, saved -> {
            if (applySavedEstimate(saved)) {
                StatusLabelSupport.setSuccess(statusLabel,
                        text("standalone.status.created"));
            }
        }, message -> {
            setOperationInProgress(false);
            StatusLabelSupport.setError(statusLabel, message);
        });
    }

    @FXML
    private void deleteEstimate() {
        if (currentEstimateId == null || operationInProgress) {
            return;
        }
        if (!deleteConfirmation.getAsBoolean()) {
            return;
        }
        String estimateId = currentEstimateId;
        setOperationInProgress(true);
        taskRunner.execute(() -> {
            estimateService.delete(estimateId);
            return null;
        }, messages, ignored -> {
            resetForNew();
            setOperationInProgress(false);
            StatusLabelSupport.setSuccess(statusLabel,
                    text("standalone.status.deleted"));
            loadValidEstimates();
        }, message -> {
            setOperationInProgress(false);
            StatusLabelSupport.setError(statusLabel, message);
        });
    }

    @FXML
    private void exportPdf() {
        if (operationInProgress
                || hasPendingLineForm()
                || hasPendingHardwareForm()) {
            showValidation("standalone.validation.export-content");
            return;
        }
        StandaloneEstimatePdfSnapshot snapshot = buildPdfSnapshot();
        if (snapshot == null) {
            showValidation("standalone.validation.invalid");
            return;
        }
        if (hasPendingMaterialPrice(snapshot)) {
            StatusLabelSupport.setWarning(statusLabel,
                    text("pricing.material-price-pending"));
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle(text("standalone.pdf.save-title"));
        chooser.setInitialFileName(safeFileName(
                hasText(customerNameField.getText())
                        ? customerNameField.getText().trim()
                        : text("standalone.pdf.filename-default")) + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                text("standalone.pdf.filter"), "*.pdf"));
        Window window = statusLabel.getScene() == null
                ? null : statusLabel.getScene().getWindow();
        java.io.File selectedFile = chooser.showSaveDialog(window);
        if (selectedFile != null) {
            exportPdf(snapshot, selectedFile.toPath());
        }
    }

    void exportPdf(Path destination) {
        StandaloneEstimatePdfSnapshot snapshot = buildPdfSnapshot();
        if (snapshot == null) {
            showValidation("standalone.validation.invalid");
            return;
        }
        if (hasPendingMaterialPrice(snapshot)) {
            StatusLabelSupport.setWarning(statusLabel,
                    text("pricing.material-price-pending"));
            return;
        }
        exportPdf(snapshot, destination);
    }

    private void exportPdf(
            StandaloneEstimatePdfSnapshot snapshot,
            Path destination
    ) {
        setOperationInProgress(true);
        taskRunner.execute(() -> {
            pdfService.export(snapshot, destination);
            return destination;
        }, messages, path -> {
            setOperationInProgress(false);
            StatusLabelSupport.setSuccess(statusLabel, MessageFormat.format(
                    text("standalone.status.exported"), path));
        }, message -> {
            setOperationInProgress(false);
            StatusLabelSupport.setError(statusLabel, message);
        });
    }

    @FXML
    private void saveWorkpiece() {
        if (operationInProgress) {
            return;
        }
        BigDecimal length = decimal(lengthField);
        BigDecimal width = decimal(widthField);
        Integer quantity = integer(quantityField);
        MaterialRow material = materialComboBox.getValue();
        EdgeBandingRow edgeBanding = edgeBandingComboBox.getValue();
        boolean edgesSelected = topEdgeCheckBox.isSelected()
                || bottomEdgeCheckBox.isSelected()
                || leftEdgeCheckBox.isSelected()
                || rightEdgeCheckBox.isSelected();
        if (isBlank(nameField.getText()) || length == null || width == null
                || length.signum() <= 0 || width.signum() <= 0
                || quantity == null || quantity <= 0 || material == null
                || edgesSelected && edgeBanding == null) {
            showValidation("validation.workpiece-required");
            return;
        }
        StandaloneEstimateLineModel editing = editingLineLocalId == null
                ? null
                : findLine(editingLineLocalId);
        StandaloneEstimateLineModel created = new StandaloneEstimateLineModel(
                editing == null ? null : editing.getLineId(),
                nameField.getText().trim(), length, width, quantity, material,
                edgeBanding, topEdgeCheckBox.isSelected(), bottomEdgeCheckBox.isSelected(),
                leftEdgeCheckBox.isSelected(), rightEdgeCheckBox.isSelected());
        if (editing == null) {
            workpieceTable.getItems().add(created);
        } else {
            StandaloneEstimateLineModel replacement = created.withLocalIdFrom(editing);
            int index = workpieceTable.getItems().indexOf(editing);
            workpieceTable.getItems().set(index, replacement);
        }
        clearWorkpieceForm();
        updateSummary();
        updateActionState();
        if (hasPendingMaterialPriceInWorkpieces()) {
            StatusLabelSupport.setWarning(statusLabel,
                    text("pricing.material-price-pending"));
        } else {
            StatusLabelSupport.setSuccess(statusLabel, text(
                    editing == null ? "standalone.status.line-added"
                            : "standalone.status.line-updated"));
        }
    }

    @FXML
    private void cancelEdit() {
        if (operationInProgress) {
            return;
        }
        clearWorkpieceForm();
        updateActionState();
    }

    @FXML
    private void moveLineUp() {
        moveSelectedLine(-1);
    }

    @FXML
    private void moveLineDown() {
        moveSelectedLine(1);
    }

    private void moveSelectedLine(int offset) {
        if (operationInProgress) {
            return;
        }
        StandaloneEstimateLineModel selected =
                workpieceTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        int currentIndex = workpieceTable.getItems().indexOf(selected);
        int targetIndex = currentIndex + offset;
        if (targetIndex < 0 || targetIndex >= workpieceTable.getItems().size()) {
            return;
        }
        workpieceTable.getItems().remove(selected);
        workpieceTable.getItems().add(targetIndex, selected);
        workpieceTable.getSelectionModel().select(selected);
        updateActionState();
    }

    @FXML
    private void addHardware() {
        if (operationInProgress) {
            return;
        }
        HardwareRow hardware = hardwareComboBox.getValue();
        Integer quantity = integer(hardwareQuantityField);
        if (hardware == null || quantity == null || quantity <= 0) {
            showValidation("validation.hardware-usage-required");
            return;
        }
        int index = -1;
        for (int candidate = 0; candidate < hardwareModels.size(); candidate++) {
            if (hardwareModels.get(candidate).hardware().id().equals(hardware.id())) {
                index = candidate;
                break;
            }
        }
        HardwareModel updated = new HardwareModel(hardware, quantity);
        if (index < 0) {
            hardwareModels.add(updated);
        } else {
            hardwareModels.set(index, updated);
        }
        hardwareComboBox.getSelectionModel().clearSelection();
        hardwareQuantityField.clear();
        renderHardwareSummary();
        updateSummary();
        updateActionState();
    }

    public boolean confirmLeaveIfUnsaved() {
        if (operationInProgress) {
            StatusLabelSupport.setWarning(statusLabel,
                    text("standalone.status.operation-in-progress"));
            return false;
        }
        if (!hasUnsavedChanges()) {
            return true;
        }
        if (!leaveConfirmation.getAsBoolean()) {
            return false;
        }
        restoreBaseline();
        return true;
    }

    void setLeaveConfirmation(BooleanSupplier confirmation) {
        leaveConfirmation = Objects.requireNonNull(confirmation);
    }

    void setDeleteConfirmation(BooleanSupplier confirmation) {
        deleteConfirmation = Objects.requireNonNull(confirmation);
    }

    private boolean applyViewData(ViewData data) {
        restoring = true;
        try {
            estimateTable.setItems(FXCollections.observableArrayList(data.estimates()));
            materials = List.copyOf(data.materials());
            edgeBandings = List.copyOf(data.edgeBandings());
            hardwares = List.copyOf(data.hardwares());
            materialComboBox.setItems(FXCollections.observableArrayList(materials));
            edgeBandingComboBox.setItems(FXCollections.observableArrayList(edgeBandings));
            hardwareComboBox.setItems(FXCollections.observableArrayList(hardwares));
        } finally {
            restoring = false;
        }
        if (savedEstimate != null) {
            return applyEstimate(savedEstimate);
        } else {
            resetForNew();
            return true;
        }
    }

    private boolean applyEstimate(StandaloneEstimateData estimate) {
        List<StandaloneEstimateLineModel> restoredLines;
        List<HardwareModel> restoredHardware;
        try {
            restoredLines = estimate.lines().stream()
                    .map(this::toLineModel).toList();
            restoredHardware = estimate.hardwares().stream()
                    .map(item -> new HardwareModel(
                            findHardware(item.hardwareId()), item.quantity()))
                    .toList();
            restoring = true;
            savedEstimate = estimate;
            currentEstimateId = estimate.id();
            customerNameField.setText(estimate.customerName());
            expiresOnPicker.setValue(today.get().plusDays(15));
            wasteField.setText(decimalText(estimate.wasteFactor()));
            hoursField.setText(decimalText(estimate.estimatedHours()));
            laborRateField.setText(decimalText(estimate.hourlyRate()));
            machineRateField.setText(decimalText(estimate.machineRate()));
            marginField.setText(decimalText(estimate.profitMargin()));
            workpieceTable.setItems(
                    FXCollections.observableArrayList(restoredLines));
            hardwareModels.clear();
            hardwareModels.addAll(restoredHardware);
            clearWorkpieceForm();
            renderHardwareSummary();
            baselineContent = ContentSnapshot.of(estimate);
            baselineRaw = captureRaw();
            updateSummary();
            updateActionState();
        } catch (RuntimeException exception) {
            LOGGER.error(
                    "Could not restore standalone estimate catalog references",
                    exception);
            StatusLabelSupport.setError(statusLabel,
                    text("standalone.error.catalog-reference"));
            return false;
        } finally {
            restoring = false;
        }
        return true;
    }

    private boolean applySavedEstimate(StandaloneEstimateData estimate) {
        boolean applied = applyEstimate(estimate);
        setOperationInProgress(false);
        if (applied) {
            upsertEstimate(estimate);
        }
        return applied;
    }

    private void upsertEstimate(StandaloneEstimateData estimate) {
        List<StandaloneEstimateData> estimates = new ArrayList<>(estimateTable.getItems());
        estimates.removeIf(item -> item.id().equals(estimate.id()));
        estimates.add(estimate);
        estimates.sort(Comparator.comparing(StandaloneEstimateData::expiresOn)
                .thenComparing(StandaloneEstimateData::id));
        estimateTable.setItems(FXCollections.observableArrayList(estimates));
        estimateTable.getSelectionModel().select(estimate);
    }

    private void loadValidEstimates() {
        taskRunner.execute(estimateService::findAllValid, messages,
                estimates -> estimateTable.setItems(
                        FXCollections.observableArrayList(estimates)),
                message -> StatusLabelSupport.setError(statusLabel, message));
    }

    private void resetForNew() {
        restoring = true;
        try {
            savedEstimate = null;
            currentEstimateId = null;
            customerNameField.clear();
            expiresOnPicker.setValue(today.get().plusDays(15));
            baselineNewExpiry = expiresOnPicker.getValue();
            wasteField.setText("15");
            hoursField.setText("0");
            laborRateField.setText("0");
            machineRateField.setText("0");
            marginField.setText("30");
            workpieceTable.getItems().clear();
            hardwareModels.clear();
            clearWorkpieceForm();
            hardwareComboBox.getSelectionModel().clearSelection();
            hardwareQuantityField.clear();
            renderHardwareSummary();
            updateSummary();
            baselineContent = captureContent();
            baselineRaw = captureRaw();
        } finally {
            restoring = false;
        }
        updateActionState();
    }

    private void restoreBaseline() {
        if (savedEstimate == null) {
            resetForNew();
        } else {
            applyEstimate(savedEstimate);
        }
    }

    private void configureComboBoxes() {
        materialComboBox.setCellFactory(list -> materialCell());
        materialComboBox.setButtonCell(materialCell());
        edgeBandingComboBox.setCellFactory(list -> edgeBandingCell());
        edgeBandingComboBox.setButtonCell(edgeBandingCell());
        hardwareComboBox.setCellFactory(list -> hardwareCell());
        hardwareComboBox.setButtonCell(hardwareCell());
    }

    private void configureTables() {
        customerColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                hasText(cell.getValue().customerName())
                        ? cell.getValue().customerName()
                        : text("standalone.no-customer")));
        pieceCountColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                Integer.toString(cell.getValue().lines().size())));
        validityColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatDate(cell.getValue().expiresOn())));
        estimateTable.setItems(FXCollections.observableArrayList());

        workpieceNameColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getName()));
        dimensionsColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                decimalText(cell.getValue().getLengthMm()) + " x "
                        + decimalText(cell.getValue().getWidthMm()) + " mm"));
        quantityColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(Integer.toString(
                        cell.getValue().getQuantity())));
        materialColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                materialName(cell.getValue().getMaterial())));
        actionsColumn.setCellFactory(column -> lineActionsCell());
        workpieceTable.setItems(FXCollections.observableArrayList());
    }

    private TableCell<StandaloneEstimateLineModel, Void> lineActionsCell() {
        return new TableCell<>() {
            private final Button editButton = actionButton(
                    "tooltip.action-edit", EDIT_ICON_PATH);
            private final Button deleteButton = actionButton(
                    "tooltip.action-delete", DELETE_ICON_PATH);
            private final HBox buttons = new HBox(5, editButton, deleteButton);

            {
                buttons.setAlignment(Pos.CENTER);
                editButton.getStyleClass().add("btn-edit");
                deleteButton.getStyleClass().add("btn-delete");
                editButton.setOnAction(event -> {
                    StandaloneEstimateLineModel line = getTableRow().getItem();
                    if (line != null) {
                        editLine(line);
                    }
                });
                deleteButton.setOnAction(event -> {
                    StandaloneEstimateLineModel line = getTableRow().getItem();
                    if (line != null && UiTaskRunner.confirm(MessageFormat.format(
                            text("standalone.confirm-delete-line"), line.getName()),
                            messages)) {
                        removeLine(line);
                    }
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

    private void editLine(StandaloneEstimateLineModel line) {
        if (operationInProgress) {
            return;
        }
        StandaloneEstimateLineModel existing = findLine(line.getLocalId());
        if (existing == null) {
            return;
        }
        editingLineLocalId = existing.getLocalId();
        nameField.setText(existing.getName());
        lengthField.setText(decimalText(existing.getLengthMm()));
        widthField.setText(decimalText(existing.getWidthMm()));
        quantityField.setText(Integer.toString(existing.getQuantity()));
        materialComboBox.getSelectionModel().select(existing.getMaterial());
        if (existing.getEdgeBanding() == null) {
            edgeBandingComboBox.getSelectionModel().clearSelection();
        } else {
            edgeBandingComboBox.getSelectionModel().select(existing.getEdgeBanding());
        }
        topEdgeCheckBox.setSelected(existing.isEdgeTop());
        bottomEdgeCheckBox.setSelected(existing.isEdgeBottom());
        leftEdgeCheckBox.setSelected(existing.isEdgeLeft());
        rightEdgeCheckBox.setSelected(existing.isEdgeRight());
        updateEditingIndicator();
        updateActionState();
    }

    private void removeLine(StandaloneEstimateLineModel line) {
        if (operationInProgress) {
            return;
        }
        workpieceTable.getItems().removeIf(item ->
                item.getLocalId().equals(line.getLocalId()));
        if (line.getLocalId().equals(editingLineLocalId)) {
            clearWorkpieceForm();
        }
        updateSummary();
        updateActionState();
        if (hasPendingMaterialPriceInWorkpieces()) {
            StatusLabelSupport.setWarning(statusLabel,
                    text("pricing.material-price-pending"));
        } else {
            StatusLabelSupport.setSuccess(statusLabel,
                    text("standalone.status.line-removed"));
        }
    }

    private void renderHardwareSummary() {
        hardwareSummary.getChildren().clear();
        for (HardwareModel usage : hardwareModels) {
            Label description = new Label(usage.hardware().name()
                    + " x " + usage.quantity() + " " + usage.hardware().unit());
            HBox.setHgrow(description, javafx.scene.layout.Priority.ALWAYS);
            Button edit = actionButton("tooltip.action-edit",
                    EDIT_ICON_PATH);
            edit.setOnAction(event -> {
                hardwareComboBox.getSelectionModel().select(usage.hardware());
                hardwareQuantityField.setText(Integer.toString(usage.quantity()));
                updateActionState();
            });
            Button remove = actionButton("tooltip.action-delete",
                    DELETE_ICON_PATH);
            remove.setOnAction(event -> {
                hardwareModels.remove(usage);
                renderHardwareSummary();
                updateSummary();
                updateActionState();
            });
            HBox row = new HBox(6, description, edit, remove);
            row.setAlignment(Pos.CENTER_LEFT);
            hardwareSummary.getChildren().add(row);
        }
    }

    private StandaloneEstimateData buildData() {
        BigDecimal waste = decimal(wasteField);
        BigDecimal hours = decimal(hoursField);
        BigDecimal hourlyRate = decimal(laborRateField);
        BigDecimal machineRate = decimal(machineRateField);
        BigDecimal margin = decimal(marginField);
        LocalDate expiresOn = expiresOnPicker.getValue();
        if (!nonNegative(waste) || !nonNegative(hours) || !nonNegative(hourlyRate)
                || !nonNegative(machineRate) || !nonNegative(margin)
                || margin.compareTo(BigDecimal.valueOf(100)) >= 0
                || expiresOn == null) {
            return null;
        }
        List<StandaloneEstimateData.LineData> lines = workpieceTable.getItems().stream()
                .map(line -> new StandaloneEstimateData.LineData(
                        line.getLineId(), line.getName(), line.getLengthMm(),
                        line.getWidthMm(), line.getQuantity(),
                        line.getMaterial().id(),
                        line.getEdgeBanding() == null ? null : line.getEdgeBanding().id(),
                        line.isEdgeTop(), line.isEdgeBottom(),
                        line.isEdgeLeft(), line.isEdgeRight()))
                .toList();
        List<StandaloneEstimateData.HardwareData> hardwareData = hardwareModels.stream()
                .sorted(Comparator.comparing(model -> model.hardware().id()))
                .map(model -> new StandaloneEstimateData.HardwareData(
                        model.hardware().id(), model.quantity()))
                .toList();
        return new StandaloneEstimateData(
                currentEstimateId,
                optionalText(customerNameField.getText()),
                waste, hours, hourlyRate, machineRate, margin, expiresOn,
                lines, hardwareData);
    }

    private StandaloneEstimatePdfSnapshot buildPdfSnapshot() {
        StandaloneEstimateData data = buildData();
        if (data == null) {
            return null;
        }
        List<StandaloneEstimatePdfSnapshot.Line> lines = workpieceTable.getItems().stream()
                .map(line -> {
                    MaterialRow material = line.getMaterial();
                    EdgeBandingRow edge = line.getEdgeBanding();
                    return new StandaloneEstimatePdfSnapshot.Line(
                            line.getName(), line.getLengthMm(), line.getWidthMm(),
                            line.getQuantity(), material.id(), material.name(),
                            material.color(), material.thicknessMm(), material.lengthMm(),
                            material.widthMm(), material.pricePerSheet(),
                            edge == null ? null : edge.id(),
                            edge == null ? null : edge.name(),
                            edge == null ? null : edge.widthMm(),
                            edge == null ? null : edge.pricePerMeter(),
                            line.isEdgeTop(), line.isEdgeBottom(),
                            line.isEdgeLeft(), line.isEdgeRight());
                })
                .toList();
        List<StandaloneEstimatePdfSnapshot.Hardware> hardwareSnapshot =
                hardwareModels.stream().map(model -> {
                    HardwareRow hardware = model.hardware();
                    return new StandaloneEstimatePdfSnapshot.Hardware(
                            hardware.id(), hardware.name(), hardware.unit(),
                            hardware.unitPrice(), model.quantity());
                }).toList();
        return new StandaloneEstimatePdfSnapshot(
                data.customerName(), data.wasteFactor(), data.estimatedHours(),
                data.hourlyRate(), data.machineRate(), data.profitMargin(),
                data.expiresOn(), lines, hardwareSnapshot);
    }

    private void updateSummary() {
        if (restoring && workpieceTable == null) {
            return;
        }
        BigDecimal waste = decimal(wasteField);
        BigDecimal hours = decimal(hoursField);
        BigDecimal hourlyRate = decimal(laborRateField);
        BigDecimal machineRate = decimal(machineRateField);
        BigDecimal margin = decimal(marginField);
        if (!nonNegative(waste) || !nonNegative(hours) || !nonNegative(hourlyRate)
                || !nonNegative(machineRate) || !nonNegative(margin)
                || margin.compareTo(BigDecimal.valueOf(100)) >= 0) {
            clearTotals();
            return;
        }
        try {
            List<Workpiece> workpieces = workpieceTable.getItems().stream()
                    .map(this::toCore)
                    .toList();
            List<HardwareUsage> usages = hardwareModels.stream()
                    .map(model -> new HardwareUsage(
                            toCore(model.hardware()), model.quantity()))
                    .toList();
            long sheets = pricingEngine.calculateSheetCount(
                    workpieces, waste.doubleValue());
            double materialCost = pricingEngine.calculateSheetConsumption(
                    workpieces, waste.doubleValue());
            double edgeMeters = workpieces.stream()
                    .mapToDouble(Workpiece::getEdgeBandingLinearMeters)
                    .sum();
            double edgeCost = pricingEngine.calculateEdgeBandingCost(workpieces);
            double hardwareCost = usages.stream()
                    .mapToDouble(usage -> usage.getHardware().getUnitPrice()
                            * usage.getQuantity())
                    .sum();
            double laborCost = hours.doubleValue()
                    * (hourlyRate.doubleValue() + machineRate.doubleValue());
            double baseCost = pricingEngine.calculateBaseProjectCost(
                    workpieces, usages, hours.doubleValue(), hourlyRate.doubleValue(),
                    machineRate.doubleValue(), waste.doubleValue());
            double suggested = pricingEngine.calculateTotalProjectCost(
                    workpieces, usages, hours.doubleValue(), hourlyRate.doubleValue(),
                    machineRate.doubleValue(), margin.doubleValue(), waste.doubleValue());
            sheetCountLabel.setText(Long.toString(sheets));
            edgeMetersLabel.setText(number(edgeMeters) + " m");
            materialCostLabel.setText(currency(materialCost));
            edgeCostLabel.setText(currency(edgeCost));
            hardwareCostLabel.setText(currency(hardwareCost));
            laborCostLabel.setText(currency(laborCost));
            baseCostLabel.setText(currency(baseCost));
            suggestedPriceLabel.setText(currency(suggested));
            profitLabel.setText(currency(suggested - baseCost));
        } catch (MaterialPricePendingException exception) {
            clearTotals();
            StatusLabelSupport.setWarning(statusLabel,
                    text("pricing.material-price-pending"));
        } catch (RuntimeException exception) {
            clearTotals();
        }
    }

    private boolean hasPendingMaterialPrice(
            StandaloneEstimatePdfSnapshot snapshot) {
        return snapshot.lines().stream().anyMatch(line ->
                line.pricePerSheet() == null
                        || line.pricePerSheet().signum() <= 0);
    }

    private boolean hasPendingMaterialPriceInWorkpieces() {
        return workpieceTable.getItems().stream().anyMatch(line ->
                line.getMaterial() == null
                        || line.getMaterial().pricePerSheet() == null
                        || line.getMaterial().pricePerSheet().signum() <= 0);
    }

    private void clearTotals() {
        sheetCountLabel.setText("-");
        edgeMetersLabel.setText("-");
        materialCostLabel.setText("-");
        edgeCostLabel.setText("-");
        hardwareCostLabel.setText("-");
        laborCostLabel.setText("-");
        baseCostLabel.setText("-");
        suggestedPriceLabel.setText("-");
        profitLabel.setText("-");
    }

    private StandaloneEstimateLineModel findLine(String localId) {
        return workpieceTable.getItems().stream()
                .filter(item -> item.getLocalId().equals(localId))
                .findFirst().orElse(null);
    }

    private StandaloneEstimateLineModel toLineModel(StandaloneEstimateData.LineData line) {
        return new StandaloneEstimateLineModel(
                line.id(), line.name(), line.lengthMm(), line.widthMm(),
                line.quantity(), findMaterial(line.materialId()),
                findEdgeBanding(line.edgeBandingId()), line.edgeTop(),
                line.edgeBottom(), line.edgeLeft(), line.edgeRight());
    }

    private Workpiece toCore(StandaloneEstimateLineModel line) {
        return new Workpiece(
                line.getLineId() == null ? line.getLocalId() : line.getLineId(),
                line.getName(), line.getLengthMm().doubleValue(),
                line.getWidthMm().doubleValue(), line.getQuantity(),
                toCore(line.getMaterial()),
                line.getEdgeBanding() == null ? null : toCore(line.getEdgeBanding()),
                line.isEdgeTop(), line.isEdgeBottom(),
                line.isEdgeLeft(), line.isEdgeRight());
    }

    private Material toCore(MaterialRow material) {
        return new Material(material.id(), material.name(), material.color(),
                material.thicknessMm().doubleValue(), material.lengthMm().doubleValue(),
                material.widthMm().doubleValue(), material.pricePerSheet().doubleValue());
    }

    private EdgeBanding toCore(EdgeBandingRow edgeBanding) {
        return new EdgeBanding(edgeBanding.id(), edgeBanding.name(),
                edgeBanding.widthMm().doubleValue(),
                edgeBanding.pricePerMeter().doubleValue());
    }

    private Hardware toCore(HardwareRow hardware) {
        return new Hardware(hardware.id(), hardware.name(), hardware.unit(),
                hardware.unitPrice().doubleValue());
    }

    private void clearWorkpieceForm() {
        editingLineLocalId = null;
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
        updateEditingIndicator();
    }

    private void updateEditingIndicator() {
        boolean editing = editingLineLocalId != null;
        workpieceForm.getStyleClass().remove("editing");
        if (editing) {
            workpieceForm.getStyleClass().add("editing");
        }
        editingIndicator.setVisible(editing);
        editingIndicator.setManaged(editing);
        cancelEditButton.setVisible(editing);
        cancelEditButton.setManaged(editing);
        addWorkpieceButton.setText(text(editing
                ? "pricing.update-workpiece" : "pricing.add-workpiece"));
    }

    private boolean hasUnsavedChanges() {
        if (restoring) {
            return false;
        }
        if (hasPendingLineForm() || hasPendingHardwareForm()) {
            return true;
        }
        if (currentEstimateId == null
                && !Objects.equals(expiresOnPicker.getValue(), baselineNewExpiry)) {
            return true;
        }
        ContentSnapshot current = captureContent();
        if (current != null && baselineContent != null) {
            return !current.equals(baselineContent);
        }
        return !Objects.equals(captureRaw(), baselineRaw);
    }

    private boolean hasPendingLineForm() {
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

    private boolean hasPendingHardwareForm() {
        return hardwareComboBox.getValue() != null
                || !isBlank(hardwareQuantityField.getText());
    }

    private ContentSnapshot captureContent() {
        BigDecimal waste = decimal(wasteField);
        BigDecimal hours = decimal(hoursField);
        BigDecimal hourlyRate = decimal(laborRateField);
        BigDecimal machineRate = decimal(machineRateField);
        BigDecimal margin = decimal(marginField);
        if (!nonNegative(waste) || !nonNegative(hours) || !nonNegative(hourlyRate)
                || !nonNegative(machineRate) || !nonNegative(margin)
                || margin.compareTo(BigDecimal.valueOf(100)) >= 0) {
            return null;
        }
        List<LineSnapshot> lines = workpieceTable.getItems().stream()
                .map(line -> new LineSnapshot(
                        line.getLineId(), line.getName(),
                        canonical(line.getLengthMm()), canonical(line.getWidthMm()),
                        line.getQuantity(), line.getMaterial().id(),
                        line.getEdgeBanding() == null ? null : line.getEdgeBanding().id(),
                        line.isEdgeTop(), line.isEdgeBottom(),
                        line.isEdgeLeft(), line.isEdgeRight()))
                .toList();
        List<HardwareSnapshot> hardware = hardwareModels.stream()
                .map(model -> new HardwareSnapshot(
                        model.hardware().id(), model.quantity()))
                .sorted(Comparator.comparing(HardwareSnapshot::hardwareId))
                .toList();
        return new ContentSnapshot(
                optionalText(customerNameField.getText()), canonical(waste),
                canonical(hours), canonical(hourlyRate), canonical(machineRate),
                canonical(margin), lines, hardware);
    }

    private RawSnapshot captureRaw() {
        return new RawSnapshot(
                customerNameField.getText(),
                wasteField.getText(), hoursField.getText(),
                laborRateField.getText(), machineRateField.getText(),
                marginField.getText(),
                workpieceTable.getItems().stream().map(LineRaw::of).toList(),
                hardwareModels.stream().map(model -> new HardwareSnapshot(
                                model.hardware().id(), model.quantity()))
                        .sorted(Comparator.comparing(HardwareSnapshot::hardwareId))
                        .toList());
    }

    private MaterialRow findMaterial(String id) {
        return materials.stream().filter(material -> material.id().equals(id))
                .findFirst().orElseThrow(() ->
                        new IllegalStateException(
                                "Standalone estimate material is no longer available"));
    }

    private EdgeBandingRow findEdgeBanding(String id) {
        if (id == null) {
            return null;
        }
        return edgeBandings.stream().filter(edge -> edge.id().equals(id))
                .findFirst().orElseThrow(() ->
                        new IllegalStateException(
                                "Standalone estimate edge banding is no longer available"));
    }

    private HardwareRow findHardware(String id) {
        return hardwares.stream().filter(hardware -> hardware.id().equals(id))
                .findFirst().orElseThrow(() ->
                        new IllegalStateException(
                                "Standalone estimate hardware is no longer available"));
    }

    private void setOperationInProgress(boolean inProgress) {
        operationInProgress = inProgress;
        updateActionState();
    }

    private void updateActionState() {
        if (newButton == null) {
            return;
        }
        newButton.setDisable(operationInProgress);
        saveButton.setDisable(operationInProgress);
        deleteButton.setDisable(operationInProgress || currentEstimateId == null);
        exportButton.setDisable(operationInProgress);
        estimateTable.setDisable(operationInProgress);
        workpieceForm.setDisable(operationInProgress);
        workpieceTable.setDisable(operationInProgress);
        customerNameField.setDisable(operationInProgress);
        expiresOnPicker.setDisable(operationInProgress);
        for (TextField field : List.of(
                wasteField, hoursField, laborRateField,
                machineRateField, marginField,
                hardwareQuantityField)) {
            field.setDisable(operationInProgress);
        }
        hardwareComboBox.setDisable(operationInProgress);
        hardwareSummary.setDisable(operationInProgress);
        int selectedIndex = workpieceTable.getSelectionModel().getSelectedIndex();
        moveUpButton.setDisable(operationInProgress || selectedIndex <= 0);
        moveDownButton.setDisable(operationInProgress
                || selectedIndex < 0
                || selectedIndex >= workpieceTable.getItems().size() - 1);
    }

    private ListCell<MaterialRow> materialCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(MaterialRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : materialName(item));
            }
        };
    }

    private ListCell<EdgeBandingRow> edgeBandingCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(EdgeBandingRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : edgeBandingName(item));
            }
        };
    }

    private ListCell<HardwareRow> hardwareCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(HardwareRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : hardwareName(item));
            }
        };
    }

    private String materialName(MaterialRow material) {
        return material.name() + " - " + material.color() + " - "
                + decimalText(material.thicknessMm()) + " mm";
    }

    private String edgeBandingName(EdgeBandingRow edgeBanding) {
        return edgeBanding.name() + " - "
                + decimalText(edgeBanding.widthMm()) + " mm";
    }

    private String hardwareName(HardwareRow hardware) {
        return hardware.name() + " - " + currency(hardware.unitPrice())
                + " / " + hardware.unit();
    }

    private String currency(BigDecimal value) {
        return NumberFormat.getCurrencyInstance(messages.getLocale()).format(value);
    }

    private String currency(double value) {
        return NumberFormat.getCurrencyInstance(messages.getLocale()).format(value);
    }

    private String number(double value) {
        return NumberFormat.getNumberInstance(messages.getLocale()).format(value);
    }

    private String formatDate(LocalDate date) {
        return date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(messages.getLocale()));
    }

    private static String decimalText(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static BigDecimal canonical(BigDecimal value) {
        BigDecimal normalized = value.stripTrailingZeros();
        return normalized.scale() < 0 ? normalized.setScale(0) : normalized;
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

    private static boolean nonNegative(BigDecimal value) {
        return value != null && value.signum() >= 0;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String optionalText(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private void showValidation(String key) {
        UiTaskRunner.showError(
                text("dialog.error-header"), text(key), messages);
    }

    private String text(String key) {
        return messages.getString(key);
    }

    private static String safeFileName(String value) {
        return value.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }

    private record ViewData(
            List<StandaloneEstimateData> estimates,
            List<MaterialRow> materials,
            List<EdgeBandingRow> edgeBandings,
            List<HardwareRow> hardwares
    ) {
    }

    private record HardwareModel(HardwareRow hardware, int quantity) {
    }

    private record LineSnapshot(
            String lineId,
            String name,
            BigDecimal lengthMm,
            BigDecimal widthMm,
            int quantity,
            String materialId,
            String edgeBandingId,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight
    ) {
    }

    private record HardwareSnapshot(String hardwareId, int quantity) {
    }

    private record ContentSnapshot(
            String customerName,
            BigDecimal wasteFactor,
            BigDecimal estimatedHours,
            BigDecimal hourlyRate,
            BigDecimal machineRate,
            BigDecimal profitMargin,
            List<LineSnapshot> lines,
            List<HardwareSnapshot> hardwares
    ) {
        private static ContentSnapshot of(StandaloneEstimateData estimate) {
            return new ContentSnapshot(
                    estimate.customerName(),
                    canonical(estimate.wasteFactor()),
                    canonical(estimate.estimatedHours()),
                    canonical(estimate.hourlyRate()),
                    canonical(estimate.machineRate()),
                    canonical(estimate.profitMargin()),
                    estimate.lines().stream().map(line -> new LineSnapshot(
                            line.id(), line.name(), canonical(line.lengthMm()),
                            canonical(line.widthMm()), line.quantity(),
                            line.materialId(), line.edgeBandingId(),
                            line.edgeTop(), line.edgeBottom(),
                            line.edgeLeft(), line.edgeRight())).toList(),
                    estimate.hardwares().stream().map(hardware ->
                                    new HardwareSnapshot(
                                            hardware.hardwareId(), hardware.quantity()))
                            .sorted(Comparator.comparing(HardwareSnapshot::hardwareId))
                            .toList());
        }
    }

    private record RawSnapshot(
            String customerName,
            String wasteFactor,
            String estimatedHours,
            String hourlyRate,
            String machineRate,
            String profitMargin,
            List<LineRaw> lines,
            List<HardwareSnapshot> hardwares
    ) {
    }

    private record LineRaw(
            String localId,
            String lineId,
            String name,
            BigDecimal lengthMm,
            BigDecimal widthMm,
            int quantity,
            String materialId,
            String edgeBandingId,
            boolean edgeTop,
            boolean edgeBottom,
            boolean edgeLeft,
            boolean edgeRight
    ) {
        private static LineRaw of(StandaloneEstimateLineModel line) {
            return new LineRaw(
                    line.getLocalId(), line.getLineId(), line.getName(),
                    canonical(line.getLengthMm()), canonical(line.getWidthMm()),
                    line.getQuantity(), line.getMaterial().id(),
                    line.getEdgeBanding() == null ? null : line.getEdgeBanding().id(),
                    line.isEdgeTop(), line.isEdgeBottom(),
                    line.isEdgeLeft(), line.isEdgeRight());
        }
    }
}

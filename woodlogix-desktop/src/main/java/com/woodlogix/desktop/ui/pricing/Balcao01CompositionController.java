package com.woodlogix.desktop.ui.pricing;

import com.woodlogix.application.material.MaterialRow;
import com.woodlogix.desktop.api.client.ApiHttpException;
import com.woodlogix.desktop.api.client.ApiTransportException;
import com.woodlogix.desktop.api.client.Balcao01CommercialCompositionApiClient;
import com.woodlogix.desktop.api.dto.Balcao01CommercialCompositionRequest;
import com.woodlogix.desktop.api.dto.Balcao01CommercialCompositionResponse;
import com.woodlogix.desktop.api.dto.Balcao01CommercialCompositionResponse.Line;
import com.woodlogix.desktop.api.dto.Balcao01CommercialCompositionResponse.SolidComponent;
import com.woodlogix.desktop.api.dto.Balcao01GeometryResponse;
import com.woodlogix.desktop.ui.StatusLabelSupport;
import com.woodlogix.desktop.ui.UiTaskRunner;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URL;
import java.text.MessageFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;

@Component
@Lazy
public class Balcao01CompositionController implements Initializable {
    private static final Logger LOGGER = LoggerFactory.getLogger(Balcao01CompositionController.class);
    private final Balcao01CommercialCompositionApiClient client;
    private final UiTaskRunner taskRunner;
    private ResourceBundle messages;
    private long generation;
    private boolean loading;
    private boolean updatingMaterials;

    @FXML private ComboBox<MaterialRow> mdf18Combo;
    @FXML private ComboBox<MaterialRow> mdf6Combo;
    @FXML private Button calculateButton;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private Label statusLabel;
    @FXML private TitledPane errorDetails;
    @FXML private TextArea errorDetailsText;
    @FXML private VBox resultPane;
    @FXML private Label summaryLabel;
    @FXML private VBox geometryContent;
    @FXML private VBox linesContent;
    @FXML private VBox hardwareContent;
    @FXML private VBox solidsContent;
    @FXML private VBox valuesContent;
    @FXML private VBox pendingContent;

    public Balcao01CompositionController(
            Balcao01CommercialCompositionApiClient client, UiTaskRunner taskRunner) {
        this.client = Objects.requireNonNull(client);
        this.taskRunner = Objects.requireNonNull(taskRunner);
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        messages = resources;
        StringConverter<MaterialRow> converter = new StringConverter<>() {
            @Override
            public String toString(MaterialRow material) {
                return material == null ? "" : material.name() + " · " + material.color()
                        + " · " + material.thicknessMm().toPlainString() + " mm";
            }

            @Override
            public MaterialRow fromString(String value) {
                throw new UnsupportedOperationException();
            }
        };
        mdf18Combo.setConverter(converter);
        mdf6Combo.setConverter(converter);
        mdf18Combo.valueProperty().addListener((observable, oldValue, newValue) -> selectionChanged());
        mdf6Combo.valueProperty().addListener((observable, oldValue, newValue) -> selectionChanged());
        invalidate();
    }

    public void setMaterials(List<MaterialRow> materials) {
        String selected18 = selectedId(mdf18Combo);
        String selected6 = selectedId(mdf6Combo);
        updatingMaterials = true;
        try {
            setItems(mdf18Combo, materials, 18, selected18);
            setItems(mdf6Combo, materials, 6, selected6);
        } finally {
            updatingMaterials = false;
        }
        invalidate();
    }

    private void setItems(ComboBox<MaterialRow> combo, List<MaterialRow> materials,
                          int thickness, String selectedId) {
        List<MaterialRow> compatibleThickness = materials.stream()
                .filter(material -> material.thicknessMm().compareTo(BigDecimal.valueOf(thickness)) == 0)
                .toList();
        combo.setItems(FXCollections.observableArrayList(compatibleThickness));
        compatibleThickness.stream().filter(material -> material.id().equals(selectedId))
                .findFirst().ifPresentOrElse(combo.getSelectionModel()::select,
                        combo.getSelectionModel()::clearSelection);
    }

    private static String selectedId(ComboBox<MaterialRow> combo) {
        return combo.getValue() == null ? null : combo.getValue().id();
    }

    private void selectionChanged() {
        if (!updatingMaterials) {
            invalidate();
        }
    }

    public void invalidate() {
        generation++;
        loading = false;
        setVisible(resultPane, false);
        setVisible(errorDetails, false);
        errorDetailsText.clear();
        StatusLabelSupport.setNeutral(statusLabel, text("balcao.initial"));
        updateLoading();
    }

    @FXML
    private void clearMdf6() {
        mdf6Combo.getSelectionModel().clearSelection();
    }

    @FXML
    private void calculate() {
        if (loading) {
            return;
        }
        String mdf18 = selectedId(mdf18Combo);
        if (mdf18 == null) {
            StatusLabelSupport.setWarning(statusLabel, text("balcao.required"));
            return;
        }
        String mdf6 = selectedId(mdf6Combo);
        long requestGeneration = ++generation;
        loading = true;
        setVisible(resultPane, false);
        setVisible(errorDetails, false);
        StatusLabelSupport.setNeutral(statusLabel, text("balcao.loading"));
        updateLoading();
        taskRunner.executeHandled(
                () -> client.calculate(new Balcao01CommercialCompositionRequest(mdf18, mdf6)),
                result -> {
                    if (requestGeneration != generation) {
                        return;
                    }
                    loading = false;
                    updateLoading();
                    try {
                        render(result);
                        setVisible(resultPane, true);
                        StatusLabelSupport.setSuccess(statusLabel, text("balcao.loaded"));
                    } catch (RuntimeException failure) {
                        showFailure(failure);
                    }
                },
                failure -> {
                    if (requestGeneration != generation) {
                        return;
                    }
                    loading = false;
                    updateLoading();
                    showFailure(failure);
                });
    }

    private void updateLoading() {
        calculateButton.setDisable(loading || selectedId(mdf18Combo) == null);
        setVisible(loadingIndicator, loading);
    }

    private void showFailure(Throwable failure) {
        LOGGER.error("Could not load preliminary Balcao 01 composition", failure);
        setVisible(resultPane, false);
        String key = "balcao.error-unexpected";
        String detail = failure.getClass().getSimpleName();
        if (failure instanceof ApiHttpException http) {
            if (http.statusCode() == 400) {
                key = "balcao.error-400";
            } else if (http.statusCode() == 404) {
                key = "balcao.error-404";
            }
            detail += " · HTTP " + http.statusCode();
            if (http.diagnosticId() != null) {
                detail += " · " + http.diagnosticId();
            }
        } else if (failure instanceof ApiTransportException transport) {
            key = "balcao.error-transport";
            detail += " · " + transport.reason();
        }
        StatusLabelSupport.setError(statusLabel, text(key));
        errorDetailsText.setText(detail);
        setVisible(errorDetails, true);
    }

    private void render(Balcao01CommercialCompositionResponse response) {
        var resolved = Objects.requireNonNull(response.resolved());
        var composition = Objects.requireNonNull(response.composition());
        summaryLabel.setText(format("balcao.summary",
                resolved.template().name(), resolved.template().code(),
                resolved.templateVersion().versionCode(),
                yesNo(resolved.templateVersion().manufacturingApproved()),
                yesNo(resolved.manufacturingReady()),
                yesNo(composition.incomplete())));
        renderGeometry(resolved.configuration(), resolved.geometry());
        List<String> lines = new ArrayList<>();
        composition.calculatedLines().forEach(line -> lines.add(lineText(line)));
        composition.estimatedLines().forEach(line -> lines.add(lineText(line)));
        composition.pendingLines().forEach(line -> lines.add(lineText(line)));
        setLines(linesContent, lines);
        setLines(hardwareContent, composition.hardwareUsages().stream()
                .map(usage -> format("balcao.hardware-line", usage.hardware().name(),
                        usage.quantity(), usage.hardware().unit())).toList());
        List<String> solids = new ArrayList<>(composition.solidComponents().stream()
                .map(this::solidText).toList());
        solids.add(format("balcao.solid-total", present(composition.solidVolumeTotalMm3()),
                decimal(composition.solidVolumeTotalCm3()),
                decimal(composition.solidVolumeTotalM3())));
        setLines(solidsContent, solids);
        setLines(valuesContent, List.of(
                text("balcao.partial-warning"),
                format("balcao.calculated-subtotal", number(composition.calculatedSubtotal())),
                format("balcao.estimated-subtotal", number(composition.estimatedSubtotal())),
                format("balcao.sheet-estimate", number(composition.areaBasedSheetPurchaseEstimate()))));
        List<String> pending = new ArrayList<>();
        pending.add(text("balcao.technical-pending"));
        pending.addAll(resolved.pendingTechnicalData());
        pending.add(text("balcao.resolved-assumptions"));
        pending.addAll(resolved.assumptions());
        pending.add(text("balcao.commercial-assumptions"));
        pending.addAll(composition.assumptions());
        setLines(pendingContent, pending);
    }

    private void renderGeometry(Balcao01CommercialCompositionResponse.Configuration config,
                                Balcao01GeometryResponse geometry) {
        List<String> lines = new ArrayList<>();
        lines.add(format("balcao.external-dimensions", decimal(config.externalWidthMm()),
                decimal(config.externalDepthMm()), decimal(config.externalHeightMm())));
        lines.add(format("balcao.body-dimensions", decimal(config.externalWidthMm()),
                decimal(config.externalDepthMm()), decimal(config.bodyHeightMm())));
        setLines(geometryContent, lines);
        if (geometry == null) {
            return;
        }
        if (geometry.fixedShelfPosition() != null) {
            var shelf = geometry.fixedShelfPosition();
            addGeometrySection("balcao.shelf", List.of(format("balcao.shelf-position",
                    present(shelf.reference()), decimal(shelf.lowerFaceMm()),
                    decimal(shelf.upperFaceMm()), decimal(shelf.centerMm()))));
        }
        if (geometry.backPanelGeometry() != null) {
            var back = geometry.backPanelGeometry();
            List<String> backLines = new ArrayList<>();
            backLines.add(format("balcao.back-dimensions", decimal(back.nominalWidthMm()),
                    decimal(back.nominalHeightMm()), decimal(back.nominalThicknessMm())));
            backLines.add(format("balcao.back-status", yesNo(back.finalCutDimensionsApproved()),
                    yesNo(back.fixedShelfDepthRelationshipPending())));
            if (back.channelGeometry() != null) {
                var channel = back.channelGeometry();
                backLines.add(format("balcao.channel", decimal(channel.nominalWidthMm()),
                        decimal(channel.nominalDepthMm()), decimal(channel.rearEdgeOffsetMm()),
                        present(channel.offsetReference()), channel.grooveCount()));
                if (channel.grooveComponents() != null) {
                    backLines.add(format("balcao.channel-components",
                            String.join(", ", channel.grooveComponents().stream()
                                    .map(this::present).toList())));
                }
            }
            addGeometrySection("balcao.back", backLines);
        }
        if (geometry.footGeometry() != null) {
            renderFootGeometry(geometry.footGeometry());
        }
        if (geometry.frontDoorGeometry() != null) {
            renderDoorGeometry(geometry.frontDoorGeometry());
        }
    }

    private void renderFootGeometry(Balcao01GeometryResponse.FootGeometryResponse geometry) {
        List<String> lines = new ArrayList<>();
        if (geometry.footSpecification() != null) {
            var foot = geometry.footSpecification();
            lines.add(format("balcao.foot-dimensions", decimal(foot.widthMm()),
                    decimal(foot.depthMm()), decimal(foot.heightMm())));
            lines.add(format("balcao.foot-setback", decimal(foot.externalSetbackMm())));
        }
        if (geometry.blockSpecification() != null) {
            var block = geometry.blockSpecification();
            lines.add(format("balcao.block-dimensions", decimal(block.widthMm()),
                    decimal(block.depthMm()), decimal(block.heightMm())));
        }
        lines.add(format("balcao.foot-context", decimal(geometry.externalWidthMm()),
                decimal(geometry.externalDepthMm()), decimal(geometry.sideThicknessMm()),
                decimal(geometry.baseThicknessMm()), decimal(geometry.baseUpperFaceMm()),
                decimal(geometry.rearGrooveClearanceMm())));
        if (geometry.assemblies() != null) {
            lines.add(format("balcao.assembly-count", geometry.assemblies().size()));
            for (var assembly : geometry.assemblies()) {
                if (assembly == null) {
                    continue;
                }
                lines.add(format("balcao.assembly", present(assembly.corner())));
                if (assembly.foot() != null) {
                    var foot = assembly.foot();
                    if (foot.specification() != null) {
                        var spec = foot.specification();
                        lines.add(format("balcao.foot-dimensions", decimal(spec.widthMm()),
                                decimal(spec.depthMm()), decimal(spec.heightMm())));
                        lines.add(format("balcao.foot-setback", decimal(spec.externalSetbackMm())));
                    }
                    lines.add(format("balcao.foot-placement", present(foot.corner()),
                            decimal(foot.minimumXmm()), decimal(foot.maximumXmm()),
                            decimal(foot.minimumYmm()), decimal(foot.maximumYmm()),
                            decimal(foot.minimumZmm()), decimal(foot.maximumZmm())));
                }
                if (assembly.block() != null) {
                    var block = assembly.block();
                    if (block.specification() != null) {
                        var spec = block.specification();
                        lines.add(format("balcao.block-dimensions", decimal(spec.widthMm()),
                                decimal(spec.depthMm()), decimal(spec.heightMm())));
                    }
                    lines.add(format("balcao.block-placement", present(block.corner()),
                            decimal(block.minimumXmm()), decimal(block.maximumXmm()),
                            decimal(block.minimumYmm()), decimal(block.maximumYmm()),
                            decimal(block.minimumZmm()), decimal(block.maximumZmm())));
                }
            }
        }
        addGeometrySection("balcao.feet", lines);
    }

    private void renderDoorGeometry(Balcao01GeometryResponse.FrontDoorGeometryResponse geometry) {
        List<String> lines = new ArrayList<>();
        lines.add(format("balcao.door-dimensions", decimal(geometry.nominalWidthMm()),
                decimal(geometry.nominalHeightMm()), decimal(geometry.nominalThicknessMm())));
        lines.add(format("balcao.door-gaps", decimal(geometry.leftOuterGapMm()),
                decimal(geometry.rightOuterGapMm()), decimal(geometry.interDoorGapMm()),
                decimal(geometry.topGapMm()), decimal(geometry.bottomGapMm())));
        lines.add(format("balcao.door-status", yesNo(geometry.finalCutDimensionsApproved()),
                present(geometry.mountingType()), status(geometry.mountingValidationStatus())));
        if (geometry.doors() != null) {
            for (var door : geometry.doors()) {
                if (door != null) {
                    lines.add(format("balcao.door-item", present(door.name()), present(door.side()),
                            door.quantity(), decimal(door.nominalWidthMm()),
                            decimal(door.nominalHeightMm()), decimal(door.nominalThicknessMm())));
                }
            }
        }
        if (geometry.hingePreparation() != null) {
            var hinge = geometry.hingePreparation();
            lines.add(format("balcao.hinge-spec", present(hinge.hingeCode()),
                    present(hinge.mountingPlateCode()), hinge.openingAngleDegrees(),
                    decimal(hinge.cupDiameterMm()), decimal(hinge.cupDepthMm()),
                    yesNo(hinge.damped())));
            lines.add(format("balcao.hinge-hypothesis", hinge.hypothesisCountPerDoor(),
                    status(hinge.countStatus()), status(hinge.doorWeightStatus()),
                    status(hinge.positionStatus())));
            lines.add(format("balcao.hinge-pending", status(hinge.lowerHingeInterferenceStatus()),
                    status(hinge.holeReleaseStatus()), status(hinge.manufacturingReleaseStatus()),
                    yesNo(hinge.drillingPositionsModeled()), yesNo(hinge.manufacturingReady())));
            lines.add(format("balcao.hinge-measures", decimal(hinge.fdMm()), decimal(hinge.bMm()),
                    decimal(hinge.nominalHeightHMm()), decimal(hinge.physicalPlateHeightMm()),
                    decimal(hinge.nominalOverlayMm()), decimal(hinge.doorThicknessMm())));
            lines.add(format("balcao.hinge-adjustments", decimal(hinge.verticalAdjustmentMinimumMm()),
                    decimal(hinge.verticalAdjustmentMaximumMm()),
                    decimal(hinge.lateralAdjustmentMinimumMm()),
                    decimal(hinge.lateralAdjustmentMaximumMm()),
                    decimal(hinge.depthAdjustmentMinimumMm()),
                    decimal(hinge.depthAdjustmentMaximumMm())));
            lines.add(format("balcao.hinge-gap", decimal(hinge.minimumReferenceGapMm()),
                    status(hinge.minimumReferenceGapScopeStatus())));
        }
        addGeometrySection("balcao.doors", lines);
    }

    private void addGeometrySection(String titleKey, List<String> lines) {
        VBox content = new VBox(4);
        setLines(content, lines);
        TitledPane section = new TitledPane(text(titleKey), content);
        section.setExpanded(false);
        geometryContent.getChildren().add(section);
    }

    private String yesNo(boolean value) {
        return text(value ? "balcao.yes" : "balcao.no");
    }

    private String lineText(Line line) {
        String piece = line.workpiece() == null ? text("balcao.no-piece")
                : format("balcao.piece", line.workpiece().quantity(),
                        line.workpiece().lengthMm(), line.workpiece().widthMm(),
                        line.workpiece().material() == null ? text("balcao.not-informed")
                                : format("balcao.material", present(line.workpiece().material().name()),
                                        present(line.workpiece().material().color()),
                                        decimal(line.workpiece().material().thicknessMm())));
        String pending = line.pendingData() == null ? "" : " · " + line.pendingData();
        return format("balcao.line", line.description(), status(line.technicalStatus()),
                status(line.commercialStatus()), piece + pending);
    }

    private String solidText(SolidComponent component) {
        return format("balcao.solid-line", component.description(), component.quantity(),
                present(component.lengthMm()), present(component.widthMm()), present(component.heightMm()),
                present(component.unitVolumeMm3()), present(component.totalVolumeMm3()),
                status(component.technicalStatus()), status(component.commercialStatus()));
    }

    private String status(String code) {
        if (code == null) {
            return text("balcao.not-informed");
        }
        String key = "balcao.status." + code;
        return messages.containsKey(key) ? messages.getString(key) : code;
    }

    private String number(double value) {
        NumberFormat format = NumberFormat.getNumberInstance(messages.getLocale());
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(value);
    }

    private String decimal(BigDecimal value) {
        return value == null ? text("balcao.not-informed") : value.toPlainString();
    }

    private String present(String value) {
        return value == null ? text("balcao.not-informed") : value;
    }

    private void setLines(VBox container, List<String> lines) {
        container.getChildren().clear();
        if (lines.isEmpty()) {
            lines = List.of(text("balcao.none-returned"));
        }
        for (String line : lines) {
            Label label = new Label(line);
            label.setWrapText(true);
            container.getChildren().add(label);
        }
    }

    private String text(String key) {
        return messages.getString(key);
    }

    private String format(String key, Object... values) {
        return new MessageFormat(text(key), messages.getLocale()).format(values);
    }

    private static void setVisible(javafx.scene.Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }
}

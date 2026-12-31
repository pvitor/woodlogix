package com.woodlogix.desktop.ui.pricing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.woodlogix.application.material.MaterialRow;
import com.woodlogix.desktop.api.client.ApiHttpException;
import com.woodlogix.desktop.api.client.ApiResponseException;
import com.woodlogix.desktop.api.client.ApiTransportException;
import com.woodlogix.desktop.api.client.Balcao01CommercialCompositionApiClient;
import com.woodlogix.desktop.api.dto.Balcao01CommercialCompositionRequest;
import com.woodlogix.desktop.api.dto.Balcao01CommercialCompositionResponse;
import com.woodlogix.desktop.service.RemoteEdgeBandingService;
import com.woodlogix.desktop.service.RemoteEstimateDraftService;
import com.woodlogix.desktop.service.RemoteHardwareService;
import com.woodlogix.desktop.service.RemoteMaterialService;
import com.woodlogix.desktop.service.RemoteProjectWorkpieceService;
import com.woodlogix.desktop.service.RemoteSalesPipelineService;
import com.woodlogix.desktop.ui.JavaFxTestSupport;
import com.woodlogix.desktop.ui.UiTaskRunner;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableView;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class Balcao01CompositionControllerTest {
    private final Balcao01CommercialCompositionApiClient client =
            mock(Balcao01CommercialCompositionApiClient.class);
    private final ControlledRunner runner = new ControlledRunner();
    private final MaterialRow mdf18 = material("18", "18");
    private final MaterialRow other18 = material("other", "18");
    private final MaterialRow mdf6 = material("6", "6");
    private Balcao01CompositionController controller;

    @BeforeAll
    static void startJavaFx() throws Exception {
        JavaFxTestSupport.start();
    }

    @BeforeEach
    void loadPanel() throws Exception {
        fx(() -> {
            controller = new Balcao01CompositionController(client, runner);
            FXMLLoader loader = new FXMLLoader(getClass().getResource("balcao01-composition-view.fxml"),
                    ResourceBundle.getBundle("com.woodlogix.desktop.i18n.messages", Locale.US));
            loader.setControllerFactory(type -> controller);
            loader.load();
            controller.setMaterials(List.of(mdf18, other18, mdf6));
            return null;
        });
    }

    @AfterEach
    void stopRunner() {
        runner.shutdown();
    }

    @Test
    void requiresMdf18AndSendsSelectedIdsWhileShowingLoading() throws Exception {
        fx(() -> {
            assertTrue(button().isDisabled());
            assertEquals("Select materials and request the composition.", status().getText());
            assertEquals(List.of(mdf18, other18), combo("mdf18Combo").getItems());
            assertEquals(List.of(mdf6), combo("mdf6Combo").getItems());
            combo("mdf18Combo").getSelectionModel().select(mdf18);
            button().fire();
            assertTrue(button().isDisabled());
            assertTrue(indicator().isVisible());
            assertEquals("Loading composition...", status().getText());
            button().fire();
            assertEquals(1, runner.operations.size());
            return null;
        });
        when(client.calculate(new Balcao01CommercialCompositionRequest("18", null)))
                .thenAnswer(invocation -> {
                    assertFalse(Platform.isFxApplicationThread());
                    return response();
                });
        Balcao01CommercialCompositionResponse result = runner.operation(0).call();
        fx(() -> {
            runner.operation(0).succeed(result);
            assertFalse(indicator().isVisible());
            combo("mdf6Combo").getSelectionModel().select(mdf6);
            button().fire();
            return null;
        });
        when(client.calculate(new Balcao01CommercialCompositionRequest("18", "6")))
                .thenReturn(result);
        runner.operation(1).call();
        verify(client).calculate(new Balcao01CommercialCompositionRequest("18", null));
        verify(client).calculate(new Balcao01CommercialCompositionRequest("18", "6"));
    }

    @Test
    void presentsGeometryStatesPendingItemsAndPartialValuesWithoutLosingVolumes()
            throws Exception {
        Balcao01CommercialCompositionResponse result = response();
        fx(() -> {
            combo("mdf18Combo").getSelectionModel().select(mdf18);
            button().fire();
            runner.operation(0).succeed(result);
            assertTrue(((VBox) field("resultPane")).isVisible());
            String summary = ((Label) field("summaryLabel")).getText();
            assertTrue(summary.contains("Manufacturing ready: no"));
            assertTrue(summary.contains("Composition incomplete: yes"));
            assertTrue(content("geometryContent").contains("1200"));
            assertTrue(content("geometryContent").contains("Nominal foot"));
            assertTrue(content("geometryContent").contains("Nominal back"));
            assertTrue(content("geometryContent").contains("lower face: 373.00 mm"));
            assertTrue(content("geometryContent").contains("upper face: 391 mm"));
            assertTrue(content("geometryContent").contains("center: 382 mm"));
            assertTrue(content("geometryContent").contains("width 6.50 mm · depth 8 mm"));
            assertTrue(content("geometryContent").contains("rear offset 15 mm"));
            assertTrue(content("geometryContent").contains("grooves: 4"));
            assertTrue(content("geometryContent").contains("SIDE_LEFT, BASE"));
            assertTrue(content("geometryContent").contains("Block (W × D × H): 82 × 50 × 36 mm"));
            assertTrue(content("geometryContent").contains("Assemblies returned: 1"));
            assertTrue(content("geometryContent").contains("Assembly at corner: FRONT_LEFT"));
            assertTrue(content("geometryContent").contains("Foot (FRONT_LEFT) · X: 50 to 100 mm"));
            assertTrue(content("geometryContent").contains("Block (FRONT_LEFT) · X: 18 to 100 mm"));
            assertTrue(content("geometryContent").contains("Nominal door (W × H × thickness): 597 × 796 × 18 mm"));
            assertTrue(content("geometryContent").contains("between doors 2.00 mm"));
            assertTrue(content("geometryContent").contains("Hinge: 71B3550 · plate: 173L6100"));
            assertTrue(content("geometryContent").contains("Hypothetical quantity per door: 3"));
            assertTrue(content("geometryContent").contains("hole release: pending technical data"));
            assertTrue(content("geometryContent").contains("blocked by pending data"));
            assertTrue(content("geometryContent").contains("manufacturing ready: no"));
            assertTrue(content("geometryContent").contains("Minimum reference gap: 1.20 mm"));
            assertEquals(4, ((VBox) field("geometryContent")).getChildren().stream()
                    .filter(TitledPane.class::isInstance)
                    .map(TitledPane.class::cast).filter(pane -> !pane.isExpanded()).count());
            assertTrue(content("linesContent").contains("estimated"));
            assertTrue(content("linesContent").contains("HINGE"));
            assertTrue(content("hardwareContent").contains("Hinge"));
            assertTrue(content("solidsContent").contains("price pending"));
            assertTrue(content("solidsContent").contains("123456789012345678901234567890"));
            assertTrue(content("valuesContent").contains("Partial subtotals"));
            assertTrue(content("valuesContent").contains("123.45"));
            assertTrue(content("valuesContent").contains("67.89"));
            assertTrue(content("valuesContent").contains("320.00"));
            assertTrue(content("pendingContent").contains("Technical assumption"));
            assertTrue(content("pendingContent").contains("Commercial assumption"));
            return null;
        });
    }

    @Test
    void distinguishesManufacturingReadinessFromCommercialCompleteness() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode json = mapper.valueToTree(response());
        ((ObjectNode) json.get("composition")).put("incomplete", false);
        ((ObjectNode) json.path("resolved").path("templateVersion"))
                .put("manufacturingApproved", true);
        Balcao01CommercialCompositionResponse complete =
                mapper.treeToValue(json, Balcao01CommercialCompositionResponse.class);
        fx(() -> {
            combo("mdf18Combo").getSelectionModel().select(mdf18);
            button().fire();
            runner.operation(0).succeed(complete);
            String summary = ((Label) field("summaryLabel")).getText();
            assertTrue(summary.contains("Manufacturing ready: no"));
            assertTrue(summary.contains("Template version approved for manufacturing: yes"));
            assertFalse(summary.contains("Commercial status"));
            assertTrue(summary.contains("Composition incomplete: no"));
            return null;
        });
    }

    @Test
    void rendersMissingOptionalGeometryAndNullableFieldsWithoutInventingValues() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode json = mapper.valueToTree(response());
        ObjectNode resolved = (ObjectNode) json.get("resolved");
        resolved.putNull("geometry");
        Balcao01CommercialCompositionResponse missing =
                mapper.treeToValue(json, Balcao01CommercialCompositionResponse.class);
        fx(() -> {
            combo("mdf18Combo").getSelectionModel().select(mdf18);
            button().fire();
            runner.operation(0).succeed(missing);
            assertTrue(((VBox) field("resultPane")).isVisible());
            assertFalse(content("geometryContent").contains("Nominal door"));
            button().fire();
            return null;
        });
        ObjectNode geometry = (ObjectNode) ((ObjectNode) mapper.valueToTree(response())
                .get("resolved")).get("geometry");
        geometry.putNull("fixedShelfPosition");
        ((ObjectNode) geometry.get("backPanelGeometry")).putNull("channelGeometry");
        ((ObjectNode) geometry.get("footGeometry")).putNull("blockSpecification");
        ((ObjectNode) geometry.get("footGeometry")).putNull("assemblies");
        ObjectNode door = (ObjectNode) geometry.get("frontDoorGeometry");
        door.putNull("leftOuterGapMm");
        door.putNull("doors");
        door.putNull("hingePreparation");
        resolved.set("geometry", geometry);
        Balcao01CommercialCompositionResponse partial =
                mapper.treeToValue(json, Balcao01CommercialCompositionResponse.class);
        fx(() -> {
            runner.operation(1).succeed(partial);
            assertTrue(((VBox) field("resultPane")).isVisible());
            String text = content("geometryContent");
            assertTrue(text.contains("left not provided mm"));
            assertFalse(text.contains("lower face"));
            assertFalse(text.contains("Groove:"));
            assertFalse(text.contains("Block (W"));
            assertFalse(text.contains("Hinge:"));
            button().fire();
            return null;
        });
        geometry.putNull("backPanelGeometry");
        geometry.putNull("footGeometry");
        geometry.putNull("frontDoorGeometry");
        resolved.set("geometry", geometry);
        Balcao01CommercialCompositionResponse noStructures =
                mapper.treeToValue(json, Balcao01CommercialCompositionResponse.class);
        fx(() -> {
            runner.operation(2).succeed(noStructures);
            assertTrue(((VBox) field("resultPane")).isVisible());
            assertTrue(((VBox) field("geometryContent")).getChildren().stream()
                    .noneMatch(TitledPane.class::isInstance));
            return null;
        });
    }

    @Test
    void loadsPanelWithAllConfiguredLanguages() throws Exception {
        Balcao01CommercialCompositionResponse result = response();
        fx(() -> {
            for (Locale locale : List.of(new Locale("pt", "BR"), Locale.US,
                    new Locale("es", "ES"))) {
                var panel = new Balcao01CompositionController(client, runner);
                var loader = new FXMLLoader(getClass().getResource("balcao01-composition-view.fxml"),
                        ResourceBundle.getBundle("com.woodlogix.desktop.i18n.messages", locale));
                loader.setControllerFactory(type -> panel);
                loader.load();
                panel.setMaterials(List.of(mdf18));
                combo(panel, "mdf18Combo").getSelectionModel().select(mdf18);
                ((Button) ReflectionTestUtils.getField(panel, "calculateButton")).fire();
                runner.operation(runner.operations.size() - 1).succeed(result);
                assertTrue(((VBox) ReflectionTestUtils.getField(panel, "resultPane")).isVisible());
            }
            return null;
        });
    }

    @Test
    void discardsOldSuccessAndFailureAfterSelectionChangeAndAbandonment() throws Exception {
        Balcao01CommercialCompositionResponse result = response();
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode oldJson = mapper.valueToTree(result);
        ((ObjectNode) oldJson.path("resolved").path("template")).put("name", "Obsolete");
        Balcao01CommercialCompositionResponse obsolete =
                mapper.treeToValue(oldJson, Balcao01CommercialCompositionResponse.class);
        fx(() -> {
            combo("mdf18Combo").getSelectionModel().select(mdf18);
            button().fire();
            Pending first = runner.operation(0);
            combo("mdf18Combo").getSelectionModel().select(other18);
            assertFalse(indicator().isVisible());
            button().fire();
            Pending second = runner.operation(1);
            first.succeed(result);
            first.fail(new RuntimeException("obsolete"));
            assertTrue(indicator().isVisible());
            assertFalse(((TitledPane) field("errorDetails")).isVisible());
            assertFalse(((VBox) field("resultPane")).isVisible());
            second.succeed(result);
            assertTrue(((VBox) field("resultPane")).isVisible());
            first.succeed(obsolete);
            assertFalse(((Label) field("summaryLabel")).getText().contains("Obsolete"));
            button().fire();
            Pending third = runner.operation(2);
            combo("mdf6Combo").getSelectionModel().select(mdf6);
            third.succeed(result);
            third.fail(new RuntimeException("obsolete after MDF6 selection"));
            assertFalse(((VBox) field("resultPane")).isVisible());
            assertFalse(((TitledPane) field("errorDetails")).isVisible());
            button().fire();
            Pending fourth = runner.operation(3);
            controller.invalidate();
            fourth.succeed(result);
            fourth.fail(new RuntimeException("obsolete after navigation"));
            assertFalse(((VBox) field("resultPane")).isVisible());
            assertFalse(((TitledPane) field("errorDetails")).isVisible());
            assertFalse(indicator().isVisible());
            return null;
        });
    }

    @Test
    void realRunnerDiscardsStaleFailureBeforeShowingNewResult() throws Exception {
        UiTaskRunner realRunner = new UiTaskRunner();
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch loaded = new CountDownLatch(1);
        Balcao01CommercialCompositionResponse result = response();
        when(client.calculate(new Balcao01CommercialCompositionRequest("18", null)))
                .thenAnswer(invocation -> {
                    assertFalse(Platform.isFxApplicationThread());
                    started.countDown();
                    if (!release.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timed out waiting for test release");
                    }
                    throw new IllegalStateException("obsolete failure");
                });
        when(client.calculate(new Balcao01CommercialCompositionRequest("other", null)))
                .thenReturn(result);
        try {
            Balcao01CompositionController panel = fx(() -> {
                var instance = new Balcao01CompositionController(client, realRunner);
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("balcao01-composition-view.fxml"),
                        ResourceBundle.getBundle("com.woodlogix.desktop.i18n.messages", Locale.US));
                loader.setControllerFactory(type -> instance);
                loader.load();
                instance.setMaterials(List.of(mdf18, other18));
                Label panelStatus = (Label) ReflectionTestUtils.getField(instance, "statusLabel");
                panelStatus.textProperty().addListener((observable, oldValue, newValue) -> {
                    if ("Preliminary composition loaded.".equals(newValue)) {
                        loaded.countDown();
                    }
                });
                combo(instance, "mdf18Combo").getSelectionModel().select(mdf18);
                ((Button) ReflectionTestUtils.getField(instance, "calculateButton")).fire();
                return instance;
            });
            assertTrue(started.await(10, TimeUnit.SECONDS));
            int windowsBefore = fx(() -> {
                combo(panel, "mdf18Combo").getSelectionModel().select(other18);
                ((Button) ReflectionTestUtils.getField(panel, "calculateButton")).fire();
                return (int) Window.getWindows().stream().filter(Window::isShowing).count();
            });
            release.countDown();
            assertTrue(loaded.await(10, TimeUnit.SECONDS));
            fx(() -> {
                assertTrue(((VBox) ReflectionTestUtils.getField(panel, "resultPane")).isVisible());
                assertFalse(((TitledPane) ReflectionTestUtils.getField(panel, "errorDetails"))
                        .isVisible());
                assertEquals(windowsBefore,
                        Window.getWindows().stream().filter(Window::isShowing).count());
                return null;
            });
        } finally {
            release.countDown();
            realRunner.shutdown();
        }
    }

    @Test
    void reportsHttpTransportAndUnexpectedErrorsAndRecoversLoadingState() throws Exception {
        ApiHttpException badRequest = mock(ApiHttpException.class);
        ApiHttpException notFound = mock(ApiHttpException.class);
        when(badRequest.statusCode()).thenReturn(400);
        when(notFound.statusCode()).thenReturn(404);
        ApiTransportException transport = mock(ApiTransportException.class);
        when(transport.reason()).thenReturn(ApiTransportException.Reason.TIMEOUT);
        ApiResponseException invalidResponse = mock(ApiResponseException.class);
        List<Throwable> failures = List.of(badRequest, notFound, transport, invalidResponse);
        List<String> expected = List.of("Check the materials", "selected material was not found",
                "timed out", "technical details");
        fx(() -> {
            combo("mdf18Combo").getSelectionModel().select(mdf18);
            for (int i = 0; i < failures.size(); i++) {
                button().fire();
                runner.operation(i).fail(failures.get(i));
                assertTrue(status().getText().contains(expected.get(i)));
                assertTrue(((TitledPane) field("errorDetails")).isVisible());
                assertFalse(indicator().isVisible());
                assertFalse(button().isDisabled());
            }
            return null;
        });
    }

    @Test
    void panelDoesNotMutateManualEstimate() throws Exception {
        var drafts = mock(RemoteEstimateDraftService.class);
        var pieces = mock(RemoteProjectWorkpieceService.class);
        Balcao01CommercialCompositionResponse result = response();
        fx(() -> {
            PricingController pricing = new PricingController(
                    mock(RemoteSalesPipelineService.class), pieces,
                    mock(RemoteMaterialService.class), mock(RemoteEdgeBandingService.class),
                    mock(RemoteHardwareService.class), drafts, runner);
            Balcao01CompositionController panel = new Balcao01CompositionController(client, runner);
            FXMLLoader loader = new FXMLLoader(getClass().getResource("pricing-view.fxml"),
                    ResourceBundle.getBundle("com.woodlogix.desktop.i18n.messages", Locale.US));
            loader.setControllerFactory(type -> type == PricingController.class ? pricing : panel);
            loader.load();
            panel.setMaterials(List.of(mdf18));
            String base = ((Label) ReflectionTestUtils.getField(pricing, "baseCostLabel")).getText();
            String suggested = ((Label) ReflectionTestUtils.getField(pricing, "suggestedPriceLabel"))
                    .getText();
            var table = (TableView<?>) ReflectionTestUtils.getField(pricing, "workpieceTable");
            var hardware = (VBox) ReflectionTestUtils.getField(pricing, "hardwareSummary");
            combo(panel, "mdf18Combo").getSelectionModel().select(mdf18);
            ((Button) ReflectionTestUtils.getField(panel, "calculateButton")).fire();
            runner.operation(0).succeed(result);
            assertTrue(table.getItems().isEmpty());
            assertTrue(hardware.getChildren().isEmpty());
            assertEquals(base, ((Label) ReflectionTestUtils.getField(pricing, "baseCostLabel")).getText());
            assertEquals(suggested, ((Label) ReflectionTestUtils.getField(pricing, "suggestedPriceLabel")).getText());
            pricing.invalidateComposition();
            assertFalse(((VBox) ReflectionTestUtils.getField(panel, "resultPane")).isVisible());
            return null;
        });
        verifyNoInteractions(drafts, pieces);
    }

    private Object field(String name) {
        return ReflectionTestUtils.getField(controller, name);
    }

    private Button button() { return (Button) field("calculateButton"); }
    private Label status() { return (Label) field("statusLabel"); }
    private ProgressIndicator indicator() { return (ProgressIndicator) field("loadingIndicator"); }
    private ComboBox<MaterialRow> combo(String name) { return combo(controller, name); }

    @SuppressWarnings("unchecked")
    private static ComboBox<MaterialRow> combo(Balcao01CompositionController panel, String name) {
        return (ComboBox<MaterialRow>) ReflectionTestUtils.getField(panel, name);
    }

    private String content(String name) {
        return nodeText((Node) field(name));
    }

    private String nodeText(Node node) {
        if (node instanceof Label label) {
            return label.getText();
        }
        if (node instanceof TitledPane pane) {
            return pane.getText() + "\n" + nodeText(pane.getContent());
        }
        if (node instanceof VBox box) {
            return box.getChildren().stream().map(this::nodeText)
                    .reduce("", (a, b) -> a + "\n" + b);
        }
        return "";
    }

    private static MaterialRow material(String id, String thickness) {
        return new MaterialRow(id, "MDF " + thickness, "White", new BigDecimal(thickness),
                new BigDecimal("2750"), new BigDecimal("1840"), new BigDecimal("200"));
    }

    private static Balcao01CommercialCompositionResponse response() throws Exception {
        return new ObjectMapper().readValue("""
                {"resolved":{"template":{"name":"Balcão 01","code":"BALCAO-01"},
                  "templateVersion":{"versionCode":"1-preliminary"},
                  "configuration":{"externalWidthMm":1200,"externalDepthMm":550,
                    "externalHeightMm":900,"bodyHeightMm":800},
                  "geometry":{"fixedShelfPosition":{"reference":"BASE","lowerFaceMm":373.00,
                    "upperFaceMm":391,"centerMm":382},
                    "footGeometry":{"footSpecification":{"widthMm":50,"depthMm":50,"heightMm":100,
                      "externalSetbackMm":50},"blockSpecification":{"widthMm":82,"depthMm":50,"heightMm":36},
                      "rearGrooveClearanceMm":28.5,"assemblies":[{"corner":"FRONT_LEFT",
                        "foot":{"corner":"FRONT_LEFT","minimumXmm":50,"maximumXmm":100,
                          "minimumYmm":50,"maximumYmm":100,"minimumZmm":0,"maximumZmm":100},
                        "block":{"corner":"FRONT_LEFT","minimumXmm":18,"maximumXmm":100,
                          "minimumYmm":50,"maximumYmm":100,"minimumZmm":118,"maximumZmm":154}}]},
                    "backPanelGeometry":{"nominalWidthMm":1164,"nominalHeightMm":764,"nominalThicknessMm":6,
                      "fixedShelfDepthRelationshipPending":true,"channelGeometry":{"nominalWidthMm":6.50,
                        "nominalDepthMm":8,"rearEdgeOffsetMm":15,"offsetReference":"REAR_EDGE",
                        "grooveCount":4,"grooveComponents":["SIDE_LEFT","BASE"]}},
                    "frontDoorGeometry":{"nominalWidthMm":597,"nominalHeightMm":796,"nominalThicknessMm":18,
                      "leftOuterGapMm":2,"rightOuterGapMm":2,"interDoorGapMm":2.00,"topGapMm":2,"bottomGapMm":2,
                      "mountingType":"OVERLAY","mountingValidationStatus":"PENDING_MANUFACTURER_VALIDATION",
                      "doors":[{"name":"Left door","side":"LEFT","quantity":1,"nominalWidthMm":597,
                        "nominalHeightMm":796,"nominalThicknessMm":18}],
                      "hingePreparation":{"hingeCode":"71B3550","mountingPlateCode":"173L6100",
                        "openingAngleDegrees":110,"cupDiameterMm":35,"cupDepthMm":13,"damped":true,
                        "hypothesisCountPerDoor":3,"countStatus":"PENDING_REAL_DOOR_WEIGHT",
                        "doorWeightStatus":"PENDING_REAL_DOOR_WEIGHT",
                        "positionStatus":"PENDING_VERTICAL_DISTRIBUTION",
                        "lowerHingeInterferenceStatus":"PENDING_BASE_AND_BLOCK_VALIDATION",
                        "holeReleaseStatus":"PENDING_TECHNICAL_DATA",
                        "manufacturingReleaseStatus":"BLOCKED_BY_PENDING_DATA",
                        "minimumReferenceGapMm":1.20,"minimumReferenceGapScopeStatus":"PENDING_DOCUMENTED_SCOPE",
                        "drillingPositionsModeled":false,"manufacturingReady":false}}},
                  "manufacturingReady":false,"pendingTechnicalData":["HINGE"],
                  "assumptions":["Technical assumption"]},
                 "composition":{"calculatedLines":[],
                  "estimatedLines":[{"id":"door","description":"Door","technicalStatus":"ESTIMATED",
                    "commercialStatus":"PRICED","workpiece":{"quantity":2,"lengthMm":796,"widthMm":597,
                      "material":{"name":"MDF"}}}],
                  "pendingLines":[{"id":"hinge","description":"Hinge","technicalStatus":"PENDING",
                    "commercialStatus":"NOT_APPLICABLE","pendingData":"HINGE"}],
                  "hardwareUsages":[{"hardware":{"name":"Hinge","unit":"UNIT"},"quantity":6}],
                  "solidComponents":[{"description":"Feet","quantity":4,"lengthMm":"50","widthMm":"50",
                    "heightMm":"100","unitVolumeMm3":"250000",
                    "totalVolumeMm3":"123456789012345678901234567890",
                    "technicalStatus":"CALCULATED","commercialStatus":"PRICE_PENDING"}],
                  "calculatedSubtotal":123.45,"estimatedSubtotal":67.89,"areaBasedSheetPurchaseEstimate":320,
                  "assumptions":["Commercial assumption"],"incomplete":true}}
                """, Balcao01CommercialCompositionResponse.class);
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(20, TimeUnit.SECONDS);
    }

    private static final class ControlledRunner extends UiTaskRunner {
        private final List<Pending> operations = new ArrayList<>();

        @Override
        @SuppressWarnings("unchecked")
        public <T> void executeHandled(Callable<T> operation, Consumer<T> success,
                                       Consumer<Throwable> failure) {
            operations.add(new Pending(() -> (Balcao01CommercialCompositionResponse) operation.call(),
                    result -> success.accept((T) result), failure));
        }

        private Pending operation(int index) {
            return operations.get(index);
        }
    }

    private record Pending(Callable<Balcao01CommercialCompositionResponse> operation,
                           Consumer<Balcao01CommercialCompositionResponse> success,
                           Consumer<Throwable> failure) {
        Balcao01CommercialCompositionResponse call() throws Exception { return operation.call(); }
        void succeed(Balcao01CommercialCompositionResponse result) { success.accept(result); }
        void fail(Throwable problem) { failure.accept(problem); }
    }
}

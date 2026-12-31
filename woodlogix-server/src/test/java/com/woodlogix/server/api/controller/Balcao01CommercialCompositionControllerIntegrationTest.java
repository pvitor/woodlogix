package com.woodlogix.server.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.woodlogix.application.furniture.Balcao01FurnitureCompositionResult;
import com.woodlogix.application.furniture.Balcao01FurnitureCompositionUseCase;
import com.woodlogix.application.material.MaterialCatalog;
import com.woodlogix.application.material.MaterialInput;
import com.woodlogix.application.material.MaterialRow;
import com.woodlogix.core.model.Balcao01MaterialIncompatibleException;
import com.woodlogix.core.model.EdgeBanding;
import com.woodlogix.core.model.FurnitureCommercialComposition;
import com.woodlogix.core.model.FurnitureCommercialLine;
import com.woodlogix.core.model.FurnitureCommercialStatus;
import com.woodlogix.core.model.FurnitureSolidComponent;
import com.woodlogix.core.model.FurnitureTechnicalStatus;
import com.woodlogix.core.model.Hardware;
import com.woodlogix.core.model.HardwareUsage;
import com.woodlogix.core.model.Material;
import com.woodlogix.core.model.Workpiece;
import com.woodlogix.server.WoodLogixServerApplication;
import com.woodlogix.server.api.dto.Balcao01CommercialCompositionRequest;
import com.woodlogix.server.api.mapper.Balcao01CommercialCompositionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = WoodLogixServerApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
class Balcao01CommercialCompositionControllerIntegrationTest {
    private static final String PATH =
            "/api/v1/furniture/balcao-01/commercial-composition";

    @TempDir
    static Path temporaryDirectory;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private MaterialCatalog materials;
    @Autowired
    private Balcao01FurnitureCompositionUseCase useCase;
    @Autowired
    private Balcao01CommercialCompositionMapper mapper;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private ObjectMapper objectMapper;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("woodlogix.database.path",
                () -> temporaryDirectory.resolve("balcao-api.db").toString());
        registry.add("spring.main.banner-mode", () -> "off");
        registry.add("logging.level.root", () -> "ERROR");
        registry.add("logging.file.name", () -> "");
    }

    @Test
    void returnsResolvedContextAndCommercialCompositionWithoutChangingMaterials()
            throws Exception {
        MaterialRow mdf18 = material("MDF 18", "White", "18", "200");
        MaterialRow mdf6 = material("MDF 6", "White", "6", "120");
        List<MaterialRow> before = materials.findAll();

        JsonNode response = calculate(Map.of(
                "mdf18MaterialId", mdf18.id(), "mdf6MaterialId", mdf6.id()));
        JsonNode resolved = response.path("resolved");
        JsonNode composition = response.path("composition");

        assertEquals("template-balcao-01",
                resolved.path("template").path("templateId").asText());
        assertEquals("BALCAO-01", resolved.path("template").path("code").asText());
        assertEquals("Balcão 01", resolved.path("template").path("name").asText());
        assertEquals("template-balcao-01-v1",
                resolved.path("templateVersion").path("versionId").asText());
        assertEquals("template-balcao-01",
                resolved.path("templateVersion").path("templateId").asText());
        assertEquals("1-preliminary",
                resolved.path("templateVersion").path("versionCode").asText());
        assertEquals("BALCAO-01-PREVIEW-1",
                resolved.path("templateVersion").path("ruleSetId").asText());
        assertFalse(resolved.path("templateVersion").path("manufacturingApproved").asBoolean());
        JsonNode configuration = resolved.path("configuration");
        assertEquals(1200, configuration.path("externalWidthMm").asInt());
        assertEquals(550, configuration.path("externalDepthMm").asInt());
        assertEquals(900, configuration.path("externalHeightMm").asInt());
        assertEquals(800, configuration.path("bodyHeightMm").asInt());
        assertEquals(100, configuration.path("footHeightMm").asInt());
        assertEquals(2, configuration.path("doorCount").asInt());
        assertEquals(1, configuration.path("fixedShelfCount").asInt());
        assertEquals(6, configuration.path("backThicknessMm").asInt());
        assertFalse(resolved.path("manufacturingReady").asBoolean());
        assertTrue(containsText(resolved.path("pendingTechnicalData"),
                "HINGE_MODEL_AND_FIXINGS"));
        assertFalse(resolved.path("assumptions").isEmpty());
        assertGeometry(resolved.path("geometry"), mdf18.id());
        var coreResolved = useCase.calculate(mdf18.id(), mdf6.id()).resolved();
        JsonNode geometry = resolved.path("geometry");
        assertCoreFields(coreResolved.getFixedShelfPosition(), geometry.path("fixedShelfPosition"));
        assertCoreFields(coreResolved.getBackPanelGeometry(), geometry.path("backPanelGeometry"));
        assertCoreFields(coreResolved.getFootGeometry(), geometry.path("footGeometry"));
        assertCoreFields(coreResolved.getFrontDoorGeometry(), geometry.path("frontDoorGeometry"));

        JsonNode calculated = composition.path("calculatedLines");
        JsonNode estimated = composition.path("estimatedLines");
        JsonNode pending = composition.path("pendingLines");
        assertEquals(6, calculated.size());
        assertEquals(2, estimated.size());
        assertEquals(resolved.path("pendingTechnicalData").size(), pending.size());
        JsonNode side = findById(calculated, "balcao-01-left-side");
        assertEquals("CALCULATED", side.path("technicalStatus").asText());
        assertEquals("PRICED", side.path("commercialStatus").asText());
        assertTrue(side.path("pendingData").isNull());
        assertEquals(800.0, side.path("workpiece").path("lengthMm").asDouble());
        assertEquals(550.0, side.path("workpiece").path("widthMm").asDouble());
        assertEquals(1, side.path("workpiece").path("quantity").asInt());
        assertEquals(mdf18.id(), side.path("workpiece").path("material").path("id").asText());
        assertEquals(200.0, side.path("workpiece").path("material").path("pricePerSheet").asDouble());
        assertTrue(side.path("workpiece").path("edgeBanding").isNull());
        assertFalse(side.path("workpiece").path("edgeTop").asBoolean());
        JsonNode door = findById(estimated, "balcao-01-door-left");
        assertEquals("ESTIMATED", door.path("technicalStatus").asText());
        assertEquals("PRICED", door.path("commercialStatus").asText());
        assertEquals(597.0, door.path("workpiece").path("widthMm").asDouble());
        JsonNode hingePending = findById(pending, "HINGE_MODEL_AND_FIXINGS");
        assertEquals("PENDING", hingePending.path("technicalStatus").asText());
        assertEquals("NOT_APPLICABLE", hingePending.path("commercialStatus").asText());
        assertEquals("HINGE_MODEL_AND_FIXINGS", hingePending.path("pendingData").asText());
        assertTrue(hingePending.path("workpiece").isNull());
        assertTrue(composition.path("hardwareUsages").isEmpty());

        JsonNode solids = composition.path("solidComponents");
        assertEquals(2, solids.size());
        JsonNode feet = findById(solids, "balcao-01-feet");
        assertEquals(4, feet.path("quantity").asInt());
        assertEquals(50, feet.path("lengthMm").asInt());
        assertEquals(50, feet.path("widthMm").asInt());
        assertEquals(100, feet.path("heightMm").asInt());
        assertEquals("CALCULATED", feet.path("technicalStatus").asText());
        assertEquals("PRICE_PENDING", feet.path("commercialStatus").asText());
        assertEquals("250000", feet.path("unitVolumeMm3").asText());
        assertEquals("1000000", feet.path("totalVolumeMm3").asText());
        JsonNode blocks = findById(solids, "balcao-01-reinforcement-blocks");
        assertEquals(4, blocks.path("quantity").asInt());
        assertEquals(82, blocks.path("lengthMm").asInt());
        assertEquals(50, blocks.path("widthMm").asInt());
        assertEquals(36, blocks.path("heightMm").asInt());
        assertEquals("PRICE_PENDING", blocks.path("commercialStatus").asText());
        assertEquals("147600", blocks.path("unitVolumeMm3").asText());
        assertEquals("590400", blocks.path("totalVolumeMm3").asText());
        assertEquals("1590400", composition.path("solidVolumeTotalMm3").asText());
        assertEquals(1590.4, composition.path("solidVolumeTotalCm3").asDouble(), 0.000001);
        assertEquals(0.0015904, composition.path("solidVolumeTotalM3").asDouble(), 0.000000001);
        assertEquals((2_800_600.0 * 200 + 889_296.0 * 120) / 5_060_000,
                composition.path("calculatedSubtotal").asDouble(), 0.000001);
        assertEquals(2 * 597.0 * 796 * 200 / 5_060_000,
                composition.path("estimatedSubtotal").asDouble(), 0.000001);
        assertEquals(320.0, composition.path("areaBasedSheetPurchaseEstimate").asDouble());
        assertEquals(0.0, composition.path("nominalWasteFactorPercentage").asDouble());
        assertTrue(composition.path("incomplete").asBoolean());
        assertTrue(composition.path("assumptions").size()
                > resolved.path("assumptions").size());
        assertEquals(before, materials.findAll());
    }

    @Test
    void omittingMdf6PreservesPendingStateAndDoesNotInventBackPanel() throws Exception {
        MaterialRow mdf18 = material("MDF 18", "White", "18", "200");

        JsonNode response = calculate(Map.of("mdf18MaterialId", mdf18.id()));

        assertTrue(containsText(response.path("resolved").path("pendingTechnicalData"),
                "MDF6_MATERIAL_REQUIRED"));
        JsonNode composition = response.path("composition");
        assertEquals(5, composition.path("calculatedLines").size());
        assertEquals("MDF6_MATERIAL_REQUIRED", findById(
                composition.path("pendingLines"), "MDF6_MATERIAL_REQUIRED")
                .path("pendingData").asText());
        assertTrue(composition.path("incomplete").asBoolean());
        assertFalse(response.path("resolved").path("manufacturingReady").asBoolean());

        MvcResult explicitNull = mockMvc.perform(post(PATH).contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(objectMapper.createObjectNode()
                                .put("mdf18MaterialId", mdf18.id())
                                .putNull("mdf6MaterialId"))))
                .andExpect(status().isOk()).andReturn();
        assertTrue(containsText(json(explicitNull).path("resolved")
                        .path("pendingTechnicalData"), "MDF6_MATERIAL_REQUIRED"));
    }

    @Test
    void rejectsMalformedMissingBlankUnknownAndNonStringFields() throws Exception {
        for (String request : List.of(
                "", "null", "{", "{}", "{\"mdf18MaterialId\":null}",
                "{\"mdf18MaterialId\":\" \"}",
                "{\"mdf18MaterialId\":\"valid\",\"mdf6MaterialId\":\" \"}",
                "{\"mdf18MaterialId\":\"valid\",\"externalWidthMm\":1200}",
                "{\"mdf18MaterialId\":\"valid\",\"template\":{}}",
                "{\"mdf18MaterialId\":\"valid\",\"manufacturingReady\":true}",
                "{\"mdf18MaterialId\":\"valid\"} {}",
                "{\"mdf18MaterialId\":123}",
                "{\"mdf18MaterialId\":\"valid\",\"mdf6MaterialId\":false}")) {
            MvcResult result = mockMvc.perform(post(PATH)
                            .contentType(APPLICATION_JSON).content(request))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                    .andReturn();
            JsonNode error = json(result);
            assertEquals("VALIDATION_ERROR", error.path("code").asText(), request);
            assertEquals("validation.material-invalid", error.path("messageKey").asText(), request);
        }
    }

    @Test
    void returnsNotFoundForEitherSelectedMaterial() throws Exception {
        MaterialRow mdf18 = material("MDF 18", "White", "18", "200");
        for (Map<String, String> request : List.of(
                Map.of("mdf18MaterialId", "missing"),
                Map.of("mdf18MaterialId", mdf18.id(), "mdf6MaterialId", "missing"))) {
            MvcResult result = mockMvc.perform(post(PATH).contentType(APPLICATION_JSON)
                            .content(objectMapper.writeValueAsBytes(request)))
                    .andExpect(status().isNotFound()).andReturn();
            assertEquals("NOT_FOUND", json(result).path("code").asText());
            assertEquals("error.material-not-found", json(result).path("messageKey").asText());
        }
    }

    @Test
    void rejectsIncompatibleMaterialWithoutExposingException() throws Exception {
        MaterialRow mdf18 = material("MDF 18", "White", "18", "200");
        MaterialRow wrongThickness = material("Wrong", "White", "15", "200");
        MaterialRow wrongColor18 = material("Wrong color 18", "Black", "18", "200");
        MaterialRow wrongColor = material("Wrong color", "Black", "6", "120");
        for (Map<String, String> request : List.of(
                Map.of("mdf18MaterialId", wrongThickness.id()),
                Map.of("mdf18MaterialId", wrongColor18.id()),
                Map.of("mdf18MaterialId", mdf18.id(), "mdf6MaterialId", wrongThickness.id()),
                Map.of("mdf18MaterialId", mdf18.id(), "mdf6MaterialId", wrongColor.id()))) {
            MvcResult result = mockMvc.perform(post(PATH).contentType(APPLICATION_JSON)
                            .content(objectMapper.writeValueAsBytes(request)))
                    .andExpect(status().isBadRequest()).andReturn();
            assertEquals("VALIDATION_ERROR", json(result).path("code").asText());
            assertEquals("validation.material-invalid", json(result).path("messageKey").asText());
        }
    }

    @Test
    void mapsOnlyTypedMaterialIncompatibilityRegardlessOfMessage() {
        var stub = mock(Balcao01FurnitureCompositionUseCase.class);
        var controller = new Balcao01CommercialCompositionController(stub, mapper);
        when(stub.calculate("incompatible", null))
                .thenThrow(new Balcao01MaterialIncompatibleException("different detail"));
        var unexpected = new IllegalArgumentException(
                "mdf18Material must have 18 mm thickness");
        when(stub.calculate("unexpected", null)).thenThrow(unexpected);

        assertEquals(400, controller.calculate(
                new Balcao01CommercialCompositionRequest("incompatible", null))
                .getStatusCode().value());
        assertSame(unexpected, assertThrows(IllegalArgumentException.class,
                () -> controller.calculate(
                        new Balcao01CommercialCompositionRequest("unexpected", null))));
    }

    @Test
    void legacyZeroPriceIsExposedAsPendingRatherThanAZeroPrice() throws Exception {
        String id = "legacy-zero-balcao";
        jdbc.update("INSERT INTO materials "
                        + "(id, name, color, thickness_mm, length_mm, width_mm, price_per_sheet) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                id, "Legacy MDF", "White", new BigDecimal("18"),
                new BigDecimal("2750"), new BigDecimal("1840"), BigDecimal.ZERO);
        List<MaterialRow> before = materials.findAll();

        JsonNode response = calculate(Map.of("mdf18MaterialId", id));
        JsonNode composition = response.path("composition");
        JsonNode line = findById(composition.path("calculatedLines"),
                "balcao-01-left-side");
        assertEquals("PRICE_PENDING", line.path("commercialStatus").asText());
        assertTrue(line.path("workpiece").path("material").path("pricePerSheet").isNull());
        assertTrue(findById(response.path("resolved").path("geometry")
                        .path("frontDoorGeometry").path("doors"), "balcao-01-door-left")
                .path("material").path("pricePerSheet").isNull());
        assertEquals("PRICE_PENDING", findById(
                composition.path("estimatedLines"), "balcao-01-door-left")
                .path("commercialStatus").asText());
        assertTrue(composition.path("incomplete").asBoolean());
        assertFalse(response.path("resolved").path("manufacturingReady").asBoolean());
        assertEquals(before, materials.findAll());
    }

    @Test
    void serializesHardwareEdgeBandingAndLargeSolidVolumesWithoutLoss() throws Exception {
        MaterialRow mdf18 = material("MDF 18", "White", "18", "200");
        var resolved = useCase.calculate(mdf18.id(), null).resolved();
        Material material = new Material("material", "MDF", "White",
                18, 2750, 1840, 200);
        EdgeBanding edge = new EdgeBanding("edge", "PVC", 22, 3.5);
        Workpiece piece = new Workpiece("piece", "Panel", 500, 300, 2,
                material, edge, true, false, true, false);
        var line = FurnitureCommercialLine.calculated(
                "piece", "Panel", piece, FurnitureCommercialStatus.PRICED);
        var usage = new HardwareUsage(new Hardware("hinge", "Hinge", "UN", 12.5), 3);
        var solid = new FurnitureSolidComponent(
                "solid", "Solid", new BigInteger("9007199254740993"),
                BigInteger.ONE, BigInteger.ONE, 2,
                FurnitureTechnicalStatus.CALCULATED, FurnitureCommercialStatus.PRICE_PENDING);
        var composition = new FurnitureCommercialComposition(
                List.of(line), List.of(), List.of(), List.of(usage), List.of(solid),
                5, 0, 200, 0, List.of("test assumption"), true);
        var stub = mock(Balcao01FurnitureCompositionUseCase.class);
        when(stub.calculate("selected", null))
                .thenReturn(new Balcao01FurnitureCompositionResult(resolved, composition));
        MockMvc isolatedMvc = MockMvcBuilders
                .standaloneSetup(new Balcao01CommercialCompositionController(stub, mapper))
                .build();

        MvcResult result = isolatedMvc.perform(post(PATH).contentType(APPLICATION_JSON)
                        .content("{\"mdf18MaterialId\":\"selected\"}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode response = json(result).path("composition");
        JsonNode hardware = response.path("hardwareUsages").get(0);
        assertEquals(3, hardware.path("quantity").asInt());
        assertEquals("hinge", hardware.path("hardware").path("id").asText());
        assertEquals("Hinge", hardware.path("hardware").path("name").asText());
        assertEquals("UN", hardware.path("hardware").path("unit").asText());
        assertEquals(12.5, hardware.path("hardware").path("unitPrice").asDouble());
        JsonNode mappedPiece = response.path("calculatedLines").get(0).path("workpiece");
        assertEquals("edge", mappedPiece.path("edgeBanding").path("id").asText());
        assertEquals(22, mappedPiece.path("edgeBanding").path("widthMm").asInt());
        assertEquals(3.5, mappedPiece.path("edgeBanding").path("pricePerLinearMeter").asDouble());
        assertTrue(mappedPiece.path("edgeTop").asBoolean());
        assertFalse(mappedPiece.path("edgeBottom").asBoolean());
        assertTrue(mappedPiece.path("edgeLeft").asBoolean());
        assertFalse(mappedPiece.path("edgeRight").asBoolean());
        assertEquals("9007199254740993",
                response.path("solidComponents").get(0).path("unitVolumeMm3").asText());
        assertEquals("9007199254740993",
                response.path("solidComponents").get(0).path("lengthMm").asText());
        assertEquals("18014398509481986",
                response.path("solidComponents").get(0).path("totalVolumeMm3").asText());
        assertEquals("18014398509481986", response.path("solidVolumeTotalMm3").asText());
    }

    private MaterialRow material(String name, String color, String thickness, String price) {
        return materials.create(new MaterialInput(name, color, new BigDecimal(thickness),
                new BigDecimal("2750"), new BigDecimal("1840"), new BigDecimal(price)));
    }

    private JsonNode calculate(Map<String, String> request) throws Exception {
        MvcResult result = mockMvc.perform(post(PATH).contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andReturn();
        return json(result);
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private static JsonNode findById(JsonNode items, String id) {
        for (JsonNode item : items) {
            if (id.equals(item.path("id").asText())) {
                return item;
            }
        }
        throw new AssertionError("Missing id " + id);
    }

    private static boolean containsText(JsonNode items, String text) {
        for (JsonNode item : items) {
            if (text.equals(item.asText())) {
                return true;
            }
        }
        return false;
    }

    private static void assertGeometry(JsonNode geometry, String mdf18Id) {
        JsonNode shelf = geometry.path("fixedShelfPosition");
        assertEquals("TOP_OF_INTERNAL_BASE", shelf.path("reference").asText());
        assertEquals(373, shelf.path("lowerFaceMm").asInt());
        assertEquals(391, shelf.path("upperFaceMm").asInt());
        assertEquals(382, shelf.path("centerMm").asInt());

        JsonNode back = geometry.path("backPanelGeometry");
        assertEquals(1164, back.path("nominalWidthMm").asInt());
        assertEquals(764, back.path("nominalHeightMm").asInt());
        assertEquals(6, back.path("nominalThicknessMm").asInt());
        assertFalse(back.path("finalCutDimensionsApproved").asBoolean());
        assertTrue(back.path("fixedShelfDepthRelationshipPending").asBoolean());
        JsonNode channel = back.path("channelGeometry");
        assertEquals(6.5, channel.path("nominalWidthMm").asDouble());
        assertEquals(8, channel.path("nominalDepthMm").asInt());
        assertEquals(15, channel.path("rearEdgeOffsetMm").asInt());
        assertEquals("NEAREST_CHANNEL_EDGE_FROM_REAR_EDGE",
                channel.path("offsetReference").asText());
        assertEquals(4, channel.path("grooveCount").asInt());
        assertEquals(List.of("LEFT_SIDE", "RIGHT_SIDE", "TOP", "BASE"),
                java.util.stream.StreamSupport.stream(
                                channel.path("grooveComponents").spliterator(), false)
                        .map(JsonNode::asText).toList());

        JsonNode feet = geometry.path("footGeometry");
        assertEquals(1200, feet.path("externalWidthMm").asInt());
        assertEquals(550, feet.path("externalDepthMm").asInt());
        assertEquals(18, feet.path("sideThicknessMm").asInt());
        assertEquals(18, feet.path("baseThicknessMm").asInt());
        assertEquals(118, feet.path("baseUpperFaceMm").asInt());
        assertEquals(28.5, feet.path("rearGrooveClearanceMm").asDouble());
        JsonNode footSpec = feet.path("footSpecification");
        assertEquals(50, footSpec.path("widthMm").asInt());
        assertEquals(50, footSpec.path("depthMm").asInt());
        assertEquals(100, footSpec.path("heightMm").asInt());
        assertEquals(50, footSpec.path("externalSetbackMm").asInt());
        JsonNode blockSpec = feet.path("blockSpecification");
        assertEquals(82, blockSpec.path("widthMm").asInt());
        assertEquals(50, blockSpec.path("depthMm").asInt());
        assertEquals(36, blockSpec.path("heightMm").asInt());
        JsonNode assemblies = feet.path("assemblies");
        assertEquals(4, assemblies.size());
        JsonNode frontLeft = findByCorner(assemblies, "FRONT_LEFT");
        assertEquals(50, frontLeft.path("foot").path("minimumXmm").asInt());
        assertEquals(100, frontLeft.path("foot").path("maximumXmm").asInt());
        assertEquals(18, frontLeft.path("block").path("minimumXmm").asInt());
        assertEquals(118, frontLeft.path("block").path("minimumZmm").asInt());
        assertEquals(154, frontLeft.path("block").path("maximumZmm").asInt());
        assertEquals(100, frontLeft.path("foot").path("specification")
                .path("heightMm").asInt());
        assertEquals(82, frontLeft.path("block").path("specification")
                .path("widthMm").asInt());

        JsonNode doors = geometry.path("frontDoorGeometry");
        assertEquals(597, doors.path("nominalWidthMm").asInt());
        assertEquals(796, doors.path("nominalHeightMm").asInt());
        assertEquals(18, doors.path("nominalThicknessMm").asInt());
        assertEquals(2, doors.path("leftOuterGapMm").asInt());
        assertEquals(2, doors.path("rightOuterGapMm").asInt());
        assertEquals(2, doors.path("interDoorGapMm").asInt());
        assertEquals(2, doors.path("topGapMm").asInt());
        assertEquals(2, doors.path("bottomGapMm").asInt());
        assertFalse(doors.path("finalCutDimensionsApproved").asBoolean());
        assertEquals("OVERLAY", doors.path("mountingType").asText());
        assertEquals("PENDING_MANUFACTURER_VALIDATION",
                doors.path("mountingValidationStatus").asText());
        assertEquals(2, doors.path("doors").size());
        JsonNode left = findById(doors.path("doors"), "balcao-01-door-left");
        assertEquals("LEFT", left.path("side").asText());
        assertEquals(597, left.path("nominalWidthMm").asInt());
        assertEquals(796, left.path("nominalHeightMm").asInt());
        assertEquals(1, left.path("quantity").asInt());
        assertEquals(mdf18Id, left.path("material").path("id").asText());
        JsonNode hinges = doors.path("hingePreparation");
        assertEquals("BLUM_71B3550", hinges.path("hingeCode").asText());
        assertEquals("BLUM_173L6100", hinges.path("mountingPlateCode").asText());
        assertEquals(110, hinges.path("openingAngleDegrees").asInt());
        assertEquals(35, hinges.path("cupDiameterMm").asInt());
        assertEquals(13, hinges.path("cupDepthMm").asInt());
        assertEquals(3, hinges.path("hypothesisCountPerDoor").asInt());
        assertEquals("PENDING_REAL_DOOR_WEIGHT", hinges.path("countStatus").asText());
        assertEquals("PENDING_VERTICAL_DISTRIBUTION", hinges.path("positionStatus").asText());
        assertEquals("PENDING_BASE_AND_BLOCK_VALIDATION",
                hinges.path("lowerHingeInterferenceStatus").asText());
        assertEquals("PENDING_TECHNICAL_DATA", hinges.path("holeReleaseStatus").asText());
        assertEquals("BLOCKED_BY_PENDING_DATA",
                hinges.path("manufacturingReleaseStatus").asText());
        assertEquals(11, hinges.path("fdMm").asInt());
        assertEquals(5, hinges.path("bMm").asInt());
        assertEquals(0, hinges.path("nominalHeightHMm").asInt());
        assertEquals(8.5, hinges.path("physicalPlateHeightMm").asDouble());
        assertEquals(16, hinges.path("nominalOverlayMm").asInt());
        assertEquals(0.8, hinges.path("minimumReferenceGapMm").asDouble());
        assertEquals("PENDING_DOCUMENTED_SCOPE",
                hinges.path("minimumReferenceGapScopeStatus").asText());
        assertEquals(18, hinges.path("doorThicknessMm").asInt());
        assertFalse(hinges.path("drillingPositionsModeled").asBoolean());
        assertFalse(hinges.path("manufacturingReady").asBoolean());
    }

    private static JsonNode findByCorner(JsonNode items, String corner) {
        for (JsonNode item : items) {
            if (corner.equals(item.path("corner").asText())) {
                return item;
            }
        }
        throw new AssertionError("Missing corner " + corner);
    }

    private static void assertCoreFields(Object expected, JsonNode actual) throws Exception {
        assertNotNull(actual);
        assertFalse(actual.isMissingNode(), "Missing JSON node");
        if (expected == null) {
            assertTrue(actual.isNull());
        } else if (expected instanceof Enum<?> value) {
            assertEquals(value.name(), actual.asText());
        } else if (expected instanceof String value) {
            assertEquals(value, actual.asText());
        } else if (expected instanceof Boolean value) {
            assertTrue(actual.isBoolean());
            assertEquals(value, actual.booleanValue());
        } else if (expected instanceof Number value) {
            assertTrue(actual.isNumber());
            assertEquals(0, new BigDecimal(value.toString())
                    .compareTo(actual.decimalValue()));
        } else if (expected instanceof List<?> values) {
            assertTrue(actual.isArray());
            assertEquals(values.size(), actual.size());
            for (int i = 0; i < values.size(); i++) {
                assertCoreFields(values.get(i), actual.get(i));
            }
        } else {
            for (Field field : expected.getClass().getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                    continue;
                }
                field.setAccessible(true);
                JsonNode fieldValue = actual.get(field.getName());
                assertNotNull(fieldValue, expected.getClass().getSimpleName()
                        + "." + field.getName());
                if (expected instanceof Material material
                        && field.getName().equals("pricePerSheet")
                        && material.isPricePending()) {
                    assertTrue(fieldValue.isNull());
                } else {
                    assertCoreFields(field.get(expected), fieldValue);
                }
            }
        }
    }
}

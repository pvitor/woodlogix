package com.woodlogix.core.service;

import com.woodlogix.core.model.Balcao01MaterialIncompatibleException;
import com.woodlogix.core.model.Balcao01Template;
import com.woodlogix.core.model.FurnitureConfiguration;
import com.woodlogix.core.model.FurniturePendingData;
import com.woodlogix.core.model.FurnitureTemplate;
import com.woodlogix.core.model.FurnitureTemplateVersion;
import com.woodlogix.core.model.Material;
import com.woodlogix.core.model.ResolvedFurnitureConfiguration;
import com.woodlogix.core.model.Workpiece;
import com.woodlogix.core.model.FixedShelfPosition;
import com.woodlogix.core.model.BackPanelChannelGeometry;
import com.woodlogix.core.model.BackPanelChannelReference;
import com.woodlogix.core.model.BackPanelChannelComponent;
import com.woodlogix.core.model.BackPanelGeometry;
import com.woodlogix.core.model.FurnitureBlockPlacement;
import com.woodlogix.core.model.FurnitureBlockSpecification;
import com.woodlogix.core.model.FurnitureCorner;
import com.woodlogix.core.model.FurnitureFootAssembly;
import com.woodlogix.core.model.FurnitureFootGeometry;
import com.woodlogix.core.model.FurnitureFootPlacement;
import com.woodlogix.core.model.FurnitureFootSpecification;
import com.woodlogix.core.model.FrontDoorGeometry;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Balcao01FurnitureRuleSet implements FurnitureRuleSet {
    public static final String RULE_SET_ID = Balcao01Template.RULE_SET_ID;

    private final Material mdf18Material;
    private final Material mdf6Material;

    public Balcao01FurnitureRuleSet(Material mdf18Material) {
        this(mdf18Material, null);
    }

    public Balcao01FurnitureRuleSet(
            Material mdf18Material,
            Material mdf6Material) {
        this.mdf18Material = Objects.requireNonNull(
                mdf18Material, "mdf18Material must not be null");
        this.mdf6Material = mdf6Material;
        if (Double.compare(mdf18Material.getThicknessMm(), 18.0) != 0) {
            throw new Balcao01MaterialIncompatibleException(
                    "mdf18Material must have 18 mm thickness");
        }
        if (!"Branco".equalsIgnoreCase(mdf18Material.getColor())
                && !"White".equalsIgnoreCase(mdf18Material.getColor())) {
            throw new Balcao01MaterialIncompatibleException(
                    "mdf18Material must use the white finish");
        }
        if (mdf6Material != null) {
            if (Double.compare(mdf6Material.getThicknessMm(), 6.0) != 0) {
                throw new Balcao01MaterialIncompatibleException(
                        "mdf6Material must have 6 mm thickness");
            }
            if (!"Branco".equalsIgnoreCase(mdf6Material.getColor())
                    && !"White".equalsIgnoreCase(mdf6Material.getColor())) {
                throw new Balcao01MaterialIncompatibleException(
                        "mdf6Material must use the white finish");
            }
        }
    }

    @Override
    public ResolvedFurnitureConfiguration resolve(
            FurnitureTemplate template,
            FurnitureTemplateVersion templateVersion,
            FurnitureConfiguration configuration) {
        Objects.requireNonNull(template, "template must not be null");
        Objects.requireNonNull(templateVersion, "templateVersion must not be null");
        Objects.requireNonNull(configuration, "configuration must not be null");
        if (!Balcao01Template.TEMPLATE.getCode().equals(template.getCode())) {
            throw new IllegalArgumentException(
                    "This rule set applies only to "
                            + Balcao01Template.TEMPLATE.getCode());
        }
        if (!template.getTemplateId().equals(templateVersion.getTemplateId())) {
            throw new IllegalArgumentException(
                    "Template version must belong to the template");
        }
        if (!RULE_SET_ID.equals(templateVersion.getRuleSetId())) {
            throw new IllegalArgumentException(
                    "Template version uses an incompatible rule set");
        }
        validateReferenceDimensions(configuration);

        double bodyHeight = configuration.getBodyHeightMm().doubleValue();
        double externalDepth = configuration.getExternalDepthMm().doubleValue();
        double panelWidthBetweenSides =
                calculateWidthBetweenSides(configuration);
        BigDecimal sideThickness = BigDecimal.valueOf(
                mdf18Material.getThicknessMm());
        BigDecimal baseThickness = new BigDecimal("18");
        FixedShelfPosition fixedShelfPosition =
                FixedShelfPosition.calculate(
                        configuration.getBodyHeightMm(),
                        sideThickness,
                        baseThickness,
                        sideThickness);
        BackPanelChannelGeometry channelGeometry =
                new BackPanelChannelGeometry(
                        new BigDecimal("6.5"),
                        new BigDecimal("8"),
                        new BigDecimal("15"),
                        BackPanelChannelReference
                                .NEAREST_CHANNEL_EDGE_FROM_REAR_EDGE,
                        4,
                        List.of(
                                BackPanelChannelComponent.LEFT_SIDE,
                                BackPanelChannelComponent.RIGHT_SIDE,
                                BackPanelChannelComponent.TOP,
                                BackPanelChannelComponent.BASE));
        BackPanelGeometry backPanelGeometry =
                new BackPanelGeometry(
                        BigDecimal.valueOf(panelWidthBetweenSides),
                        configuration.getBodyHeightMm()
                                .subtract(sideThickness.multiply(
                                        BigDecimal.valueOf(2))),
                        BigDecimal.valueOf(
                                mdf6Material == null
                                        ? 6
                                        : mdf6Material.getThicknessMm()),
                        channelGeometry);
        FurnitureFootGeometry footGeometry = resolveFootGeometry(
                configuration, sideThickness, baseThickness, backPanelGeometry);
        FrontDoorGeometry frontDoorGeometry = new FrontDoorGeometry(
                configuration.getExternalWidthMm(),
                configuration.getBodyHeightMm(),
                new BigDecimal("2"),
                new BigDecimal("2"),
                new BigDecimal("2"),
                new BigDecimal("2"),
                new BigDecimal("2"),
                mdf18Material);

        Workpiece leftSide = new Workpiece(
                "balcao-01-left-side",
                "Lateral esquerda",
                bodyHeight,
                externalDepth,
                1,
                mdf18Material,
                null,
                false,
                false,
                false,
                false);
        Workpiece rightSide = new Workpiece(
                "balcao-01-right-side",
                "Lateral direita",
                bodyHeight,
                externalDepth,
                1,
                mdf18Material,
                null,
                false,
                false,
                false,
                false);
        Workpiece top = new Workpiece(
                "balcao-01-top",
                "Tampo",
                panelWidthBetweenSides,
                externalDepth,
                1,
                mdf18Material,
                null,
                false,
                false,
                false,
                false);
        Workpiece base = new Workpiece(
                "balcao-01-base",
                "Base",
                panelWidthBetweenSides,
                externalDepth,
                1,
                mdf18Material,
                null,
                false,
                false,
                false,
                false);
        Workpiece fixedShelf = new Workpiece(
                "balcao-01-fixed-shelf",
                "Prateleira fixa",
                panelWidthBetweenSides,
                externalDepth,
                1,
                mdf18Material,
                null,
                false,
                false,
                false,
                false);
        List<Workpiece> resolvedWorkpieces = new java.util.ArrayList<>(
                List.of(leftSide, rightSide, top, base, fixedShelf));
        if (mdf6Material != null) {
            resolvedWorkpieces.add(new Workpiece(
                    "balcao-01-back-panel",
                    "Fundo MDF6 - nominal",
                    backPanelGeometry.getNominalWidthMm().doubleValue(),
                    backPanelGeometry.getNominalHeightMm().doubleValue(),
                    1,
                    mdf6Material,
                    null,
                    false,
                    false,
                    false,
                    false));
        }
        List<FurniturePendingData> pendingData = new ArrayList<>(List.of(
                FurniturePendingData.PANEL_JOINERY_AND_REINFORCEMENTS,
                FurniturePendingData.FINAL_FRONT_DOOR_CUT_DIMENSIONS,
                FurniturePendingData.FRONT_DOOR_OVERLAY_MOUNTING_VALIDATION,
                FurniturePendingData.HINGE_MODEL_AND_FIXINGS,
                FurniturePendingData.FIXED_SHELF_SUPPORT_AND_LOAD,
                FurniturePendingData.BACK_PANEL_AND_CHANNEL_GEOMETRY,
                FurniturePendingData.FOOT_SIZE_AND_FIXATION,
                FurniturePendingData.FOOT_FASTENERS_AND_PILOT_HOLES,
                FurniturePendingData.FOOT_ADHESIVE,
                FurniturePendingData.WOOD_SPECIES_AND_MOISTURE,
                FurniturePendingData.LOWER_DOOR_HARDWARE_VALIDATION,
                FurniturePendingData.PHYSICAL_LOAD_TEST,
                FurniturePendingData.PULL_HANDLES,
                FurniturePendingData.FASTENERS_AND_HARDWARE,
                FurniturePendingData.EDGE_BANDING_SELECTION));
        if (mdf6Material == null) {
            pendingData.add(FurniturePendingData.MDF6_MATERIAL_REQUIRED);
        }

        return new ResolvedFurnitureConfiguration(
                template,
                templateVersion,
                configuration,
                List.copyOf(resolvedWorkpieces),
                List.of(),
                List.copyOf(pendingData),
                List.of(
                        "Geometria principal preliminar: laterais 800 x 550 mm e tampo/base 1164 x 550 mm.",
                        "Prateleira fixa centralizada: face inferior " + fixedShelfPosition.getLowerFaceMm()
                                + " mm, face superior " + fixedShelfPosition.getUpperFaceMm()
                                + " mm, centro " + fixedShelfPosition.getCenterMm()
                                + " mm, medidos a partir da face superior da base interna.",
                        "Profundidade da prateleira mantida provisoriamente em " + externalDepth + " mm; fundo, ranhura e folga traseira ainda não definidos.",
                        "Fundo nominal 1164 x 764 mm em MDF6; medidas de corte não aprovadas até validar cantos, folgas e montagem das ranhuras.",
                        "Ranhuras nominalmente 6,5 mm de largura x 8 mm de profundidade; 15 mm medidos da borda traseira até a borda mais próxima da ranhura.",
                        "Geometria preliminar dos pés: quatro pés 50 x 50 x 100 mm, quatro blocos 82 x 50 x 36 mm sobre a face superior da base e encostados nas laterais.",
                        "Geometria preliminar das duas portas frontais: 597 x 796 mm por porta em MDF18 branco, com folgas externas, superior e inferior de 2 mm e folga central de 2 mm.",
                        "As portas são representadas como sobrepostas (overlay); essa montagem não foi validada pelo fabricante das dobradiças.",
                        "As dimensões de 597 x 796 mm são preliminares: corte final e validação da montagem sobreposta permanecem pendentes separadamente.",
                        "Configuração técnica confirmada da dobradiça: Blum 71B3550, CLIP top BLUMOTION 110°, braço reto, fixação por parafusos, caneco 35 x 13 mm.",
                        "Placa Blum 173L6100: espaçamento 0 mm, altura física 8,5 mm, altura nominal H 0 mm e ajuste vertical ±3 mm.",
                        "Geometria de sobreposição: FD 11 mm, B 5 mm, OL = FD + B - H = 16 mm; folga mínima de referência 0,8 mm.",
                        "A aplicabilidade da folga mínima de 0,8 mm às demais folgas da porta não está documentalmente determinada; não é aplicada automaticamente fora da condição documental conhecida.",
                        "As três dobradiças por porta são apenas uma hipótese não validada; modelo, braço/calço, furos, quantidade e posições permanecem pendentes.",
                        "A interferência da dobradiça inferior com a base e os blocos frontais permanece pendente; não foram modeladas posições de furação.",
                        mdf6Material == null
                                ? "Material MDF6 não informado; fundo sem chapa cadastrada e custo completo indisponível."
                                : "Material MDF6 informado e validado; custo ainda depende das dimensões comerciais e do preço da chapa.",
                        "A composição externa 900 mm é mantida como 800 mm de corpo mais 100 mm de pés.",
                        "Peças, furações e ferragens não estão liberadas para fabricação."),
                false,
                fixedShelfPosition,
                backPanelGeometry,
                footGeometry,
                frontDoorGeometry);
    }

    private double calculateWidthBetweenSides(
            FurnitureConfiguration configuration) {
        BigDecimal sideThickness = BigDecimal.valueOf(
                mdf18Material.getThicknessMm());
        BigDecimal panelWidth = configuration.getExternalWidthMm()
                .subtract(sideThickness.multiply(BigDecimal.valueOf(2)));
        if (panelWidth.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Width between sides must be positive");
        }
        return panelWidth.doubleValue();
    }

    private FurnitureFootGeometry resolveFootGeometry(
            FurnitureConfiguration configuration,
            BigDecimal sideThickness,
            BigDecimal baseThickness,
            BackPanelGeometry backPanelGeometry) {
        FurnitureFootSpecification footSpecification =
                new FurnitureFootSpecification(
                        new BigDecimal("50"),
                        new BigDecimal("50"),
                        configuration.getFootHeightMm(),
                        new BigDecimal("50"));
        FurnitureBlockSpecification blockSpecification =
                new FurnitureBlockSpecification(
                        footSpecification.getExternalSetbackMm()
                                .add(footSpecification.getWidthMm())
                                .subtract(sideThickness),
                        new BigDecimal("50"),
                        new BigDecimal("36"));
        BigDecimal baseUpperFace = configuration.getFootHeightMm()
                .add(baseThickness);
        BigDecimal footRightX = configuration.getExternalWidthMm()
                .subtract(footSpecification.getExternalSetbackMm())
                .subtract(footSpecification.getWidthMm());
        BigDecimal rearFootY = configuration.getExternalDepthMm()
                .subtract(footSpecification.getExternalSetbackMm())
                .subtract(footSpecification.getDepthMm());
        BigDecimal blockRightX = configuration.getExternalWidthMm()
                .subtract(sideThickness)
                .subtract(blockSpecification.getWidthMm());

        BigDecimal footLeftX = footSpecification.getExternalSetbackMm();
        BigDecimal frontFootY = footSpecification.getExternalSetbackMm();
        BigDecimal leftBlockX = sideThickness;
        BigDecimal frontBlockY = frontFootY;
        BigDecimal rearBlockY = rearFootY;

        List<FurnitureFootAssembly> assemblies = List.of(
                createFootAssembly(
                        FurnitureCorner.FRONT_LEFT,
                        footSpecification,
                        blockSpecification,
                        footLeftX,
                        frontFootY,
                        leftBlockX,
                        frontBlockY,
                        baseUpperFace),
                createFootAssembly(
                        FurnitureCorner.FRONT_RIGHT,
                        footSpecification,
                        blockSpecification,
                        footRightX,
                        frontFootY,
                        blockRightX,
                        frontBlockY,
                        baseUpperFace),
                createFootAssembly(
                        FurnitureCorner.REAR_LEFT,
                        footSpecification,
                        blockSpecification,
                        footLeftX,
                        rearFootY,
                        leftBlockX,
                        rearBlockY,
                        baseUpperFace),
                createFootAssembly(
                        FurnitureCorner.REAR_RIGHT,
                        footSpecification,
                        blockSpecification,
                        footRightX,
                        rearFootY,
                        blockRightX,
                        rearBlockY,
                        baseUpperFace));

        // Y=0 is the external front face and Y grows toward the external rear face.
        // The rear face is Y=externalDepth; 15 mm is measured from that face
        // to the nearest edge of the back-panel groove.
        BigDecimal rearExternalFaceY =
                configuration.getExternalDepthMm();
        BigDecimal grooveNearestEdgeY = rearExternalFaceY
                .subtract(backPanelGeometry.getChannelGeometry()
                        .getRearEdgeOffsetMm());
        BigDecimal grooveFrontEdgeY = grooveNearestEdgeY
                .subtract(backPanelGeometry.getChannelGeometry()
                        .getNominalWidthMm());
        return new FurnitureFootGeometry(
                footSpecification,
                blockSpecification,
                assemblies,
                configuration.getExternalWidthMm(),
                configuration.getExternalDepthMm(),
                sideThickness,
                baseThickness,
                baseUpperFace,
                grooveFrontEdgeY);
    }

    private FurnitureFootAssembly createFootAssembly(
            FurnitureCorner corner,
            FurnitureFootSpecification footSpecification,
            FurnitureBlockSpecification blockSpecification,
            BigDecimal footX,
            BigDecimal footY,
            BigDecimal blockX,
            BigDecimal blockY,
            BigDecimal baseUpperFace) {
        FurnitureFootPlacement foot = new FurnitureFootPlacement(
                corner,
                footSpecification,
                footX,
                footX.add(footSpecification.getWidthMm()),
                footY,
                footY.add(footSpecification.getDepthMm()),
                BigDecimal.ZERO,
                footSpecification.getHeightMm());
        FurnitureBlockPlacement block = new FurnitureBlockPlacement(
                corner,
                blockSpecification,
                blockX,
                blockX.add(blockSpecification.getWidthMm()),
                blockY,
                blockY.add(blockSpecification.getDepthMm()),
                baseUpperFace,
                baseUpperFace.add(blockSpecification.getHeightMm()));
        return new FurnitureFootAssembly(foot, block);
    }

    private static void validateReferenceDimensions(
            FurnitureConfiguration configuration) {
        requireEquals(configuration.getExternalWidthMm(), "1200",
                "externalWidthMm");
        requireEquals(configuration.getExternalDepthMm(), "550",
                "externalDepthMm");
        requireEquals(configuration.getExternalHeightMm(), "900",
                "externalHeightMm");
        requireEquals(configuration.getBodyHeightMm(), "800", "bodyHeightMm");
        requireEquals(configuration.getFootHeightMm(), "100", "footHeightMm");
        if (configuration.getDoorCount() != 2) {
            throw new IllegalArgumentException(
                    "BALCAO-01 reference configuration requires two doors");
        }
        if (configuration.getFixedShelfCount() != 1) {
            throw new IllegalArgumentException(
                    "BALCAO-01 reference configuration requires one fixed shelf");
        }
        requireEquals(configuration.getBackThicknessMm(), "6",
                "backThicknessMm");
    }

    private static void requireEquals(
            BigDecimal actual,
            String expected,
            String field) {
        if (actual.compareTo(new BigDecimal(expected)) != 0) {
            throw new IllegalArgumentException(
                    field + " must equal " + expected + " mm for BALCAO-01");
        }
    }
}

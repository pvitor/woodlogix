package com.woodlogix.core.service;

import com.woodlogix.core.model.FrontDoor;
import com.woodlogix.core.model.FurnitureCommercialComposition;
import com.woodlogix.core.model.FurnitureCommercialLine;
import com.woodlogix.core.model.FurnitureCommercialStatus;
import com.woodlogix.core.model.FurniturePendingData;
import com.woodlogix.core.model.FurnitureSolidComponent;
import com.woodlogix.core.model.FurnitureFootGeometry;
import com.woodlogix.core.model.FurnitureBlockSpecification;
import com.woodlogix.core.model.FurnitureFootSpecification;
import com.woodlogix.core.model.FurnitureTechnicalStatus;
import com.woodlogix.core.model.ResolvedFurnitureConfiguration;
import com.woodlogix.core.model.Workpiece;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class FurnitureCommercialCalculator {
    private final PricingEngine pricingEngine;

    public FurnitureCommercialCalculator(PricingEngine pricingEngine) {
        this.pricingEngine = Objects.requireNonNull(
                pricingEngine, "pricingEngine must not be null");
    }

    public FurnitureCommercialComposition calculate(
            ResolvedFurnitureConfiguration resolved) {
        Objects.requireNonNull(resolved, "resolved must not be null");
        double nominalWasteFactorPercentage = 0;

        List<FurnitureCommercialLine> calculatedLines = new ArrayList<>();
        List<Workpiece> pricedCalculatedWorkpieces = new ArrayList<>();
        for (Workpiece workpiece : resolved.getWorkpieces()) {
            FurnitureCommercialStatus commercialStatus =
                    workpiece.getMaterial().isPricePending()
                            ? FurnitureCommercialStatus.PRICE_PENDING
                            : FurnitureCommercialStatus.PRICED;
            calculatedLines.add(FurnitureCommercialLine.calculated(
                    workpiece.getId(),
                    workpiece.getName(),
                    workpiece,
                    commercialStatus));
            if (commercialStatus == FurnitureCommercialStatus.PRICED) {
                pricedCalculatedWorkpieces.add(workpiece);
            }
        }

        List<FurnitureCommercialLine> estimatedLines = new ArrayList<>();
        List<Workpiece> pricedEstimatedWorkpieces = new ArrayList<>();
        if (resolved.getFrontDoorGeometry() != null) {
            for (FrontDoor door : resolved.getFrontDoorGeometry().getDoors()) {
                Workpiece estimatedDoor = new Workpiece(
                        door.getId(),
                        door.getName(),
                        door.getNominalHeightMm().doubleValue(),
                        door.getNominalWidthMm().doubleValue(),
                        door.getQuantity(),
                        door.getMaterial(),
                        null,
                        false,
                        false,
                        false,
                        false);
                FurnitureCommercialStatus commercialStatus =
                        door.getMaterial().isPricePending()
                                ? FurnitureCommercialStatus.PRICE_PENDING
                                : FurnitureCommercialStatus.PRICED;
                estimatedLines.add(FurnitureCommercialLine.estimated(
                        door.getId(),
                        door.getName(),
                        estimatedDoor,
                        commercialStatus));
                if (commercialStatus == FurnitureCommercialStatus.PRICED) {
                    pricedEstimatedWorkpieces.add(estimatedDoor);
                }
            }
        }

        List<FurnitureCommercialLine> pendingLines = new ArrayList<>();
        for (FurniturePendingData pendingData
                : resolved.getPendingTechnicalData()) {
            pendingLines.add(FurnitureCommercialLine.pending(pendingData));
        }

        List<FurnitureSolidComponent> solidComponents = new ArrayList<>();
        if (resolved.getFootGeometry() != null) {
            FurnitureFootSpecification footSpecification =
                    resolved.getFootGeometry().getFootSpecification();
            FurnitureBlockSpecification blockSpecification =
                    resolved.getFootGeometry().getBlockSpecification();
            solidComponents.add(new FurnitureSolidComponent(
                    "balcao-01-feet",
                    "Pés de madeira maciça",
                    exactMillimeterInteger(
                            footSpecification.getWidthMm(), "foot width"),
                    exactMillimeterInteger(
                            footSpecification.getDepthMm(), "foot depth"),
                    exactMillimeterInteger(
                            footSpecification.getHeightMm(), "foot height"),
                    resolved.getFootGeometry().getAssemblies().size(),
                    FurnitureTechnicalStatus.CALCULATED,
                    FurnitureCommercialStatus.PRICE_PENDING));
            solidComponents.add(new FurnitureSolidComponent(
                    "balcao-01-reinforcement-blocks",
                    "Blocos internos de reforço",
                    exactMillimeterInteger(
                            blockSpecification.getWidthMm(), "block width"),
                    exactMillimeterInteger(
                            blockSpecification.getDepthMm(), "block depth"),
                    exactMillimeterInteger(
                            blockSpecification.getHeightMm(), "block height"),
                    resolved.getFootGeometry().getAssemblies().size(),
                    FurnitureTechnicalStatus.CALCULATED,
                    FurnitureCommercialStatus.PRICE_PENDING));
        }

        List<Workpiece> pricedSheetWorkpieces = new ArrayList<>(
                pricedCalculatedWorkpieces.size()
                        + pricedEstimatedWorkpieces.size());
        pricedSheetWorkpieces.addAll(pricedCalculatedWorkpieces);
        pricedSheetWorkpieces.addAll(pricedEstimatedWorkpieces);

        double areaBasedSheetPurchaseEstimate =
                pricingEngine.calculateSheetConsumption(
                        pricedSheetWorkpieces,
                        nominalWasteFactorPercentage);
        double calculatedSubtotal =
                pricingEngine.calculateExactSheetMaterialCost(
                        pricedCalculatedWorkpieces);
        double estimatedSubtotal =
                pricingEngine.calculateExactSheetMaterialCost(
                        pricedEstimatedWorkpieces);

        List<String> commercialAssumptions =
                new ArrayList<>(resolved.getAssumptions());
        commercialAssumptions.add(
                "Desperdício nominal de chapas usado nesta composição: 0%.");
        commercialAssumptions.add(
                "A estimativa de aquisição usa área total e chapas inteiras, "
                        + "sem nesting, plano de corte, orientação ou perdas de serra.");
        commercialAssumptions.add(
                "O custo comercial atual contempla somente chapas; "
                        + "não inclui fita, ferragens, mão de obra, "
                        + "máquinas, operações ou portas definitivas.");

        boolean incomplete =
                !resolved.getPendingTechnicalData().isEmpty()
                        || !estimatedLines.isEmpty()
                        || solidComponents.stream().anyMatch(
                                component -> component.getCommercialStatus()
                                        == FurnitureCommercialStatus.PRICE_PENDING)
                        || calculatedLines.stream().anyMatch(
                                line -> line.getCommercialStatus()
                                        == FurnitureCommercialStatus.PRICE_PENDING)
                        || estimatedLines.stream().anyMatch(
                                line -> line.getCommercialStatus()
                                        == FurnitureCommercialStatus.PRICE_PENDING);

        return new FurnitureCommercialComposition(
                calculatedLines,
                estimatedLines,
                pendingLines,
                resolved.getHardwareUsages(),
                solidComponents,
                calculatedSubtotal,
                estimatedSubtotal,
                areaBasedSheetPurchaseEstimate,
                nominalWasteFactorPercentage,
                commercialAssumptions,
                incomplete);
    }

    private static BigInteger exactMillimeterInteger(
            BigDecimal value,
            String field) {
        Objects.requireNonNull(value, field + " must not be null");
        try {
            return value.toBigIntegerExact();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    field + " must be an integer number of millimeters");
        }
    }
}

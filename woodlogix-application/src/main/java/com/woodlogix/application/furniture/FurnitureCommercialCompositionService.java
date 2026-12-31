package com.woodlogix.application.furniture;

import com.woodlogix.core.model.FurnitureCommercialComposition;
import com.woodlogix.core.model.ResolvedFurnitureConfiguration;
import com.woodlogix.core.service.FurnitureCommercialCalculator;

import java.util.Objects;

public final class FurnitureCommercialCompositionService {
    private final FurnitureCommercialCalculator calculator;

    public FurnitureCommercialCompositionService(
            FurnitureCommercialCalculator calculator) {
        this.calculator = Objects.requireNonNull(
                calculator, "calculator must not be null");
    }

    public FurnitureCommercialComposition calculate(
            ResolvedFurnitureConfiguration resolved) {
        Objects.requireNonNull(resolved, "resolved must not be null");
        return calculator.calculate(resolved);
    }
}

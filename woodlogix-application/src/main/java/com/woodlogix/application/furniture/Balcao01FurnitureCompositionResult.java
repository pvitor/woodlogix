package com.woodlogix.application.furniture;

import com.woodlogix.core.model.FurnitureCommercialComposition;
import com.woodlogix.core.model.ResolvedFurnitureConfiguration;

import java.util.Objects;

public record Balcao01FurnitureCompositionResult(
        ResolvedFurnitureConfiguration resolved,
        FurnitureCommercialComposition composition) {
    public Balcao01FurnitureCompositionResult {
        Objects.requireNonNull(resolved, "resolved must not be null");
        Objects.requireNonNull(composition, "composition must not be null");
    }
}

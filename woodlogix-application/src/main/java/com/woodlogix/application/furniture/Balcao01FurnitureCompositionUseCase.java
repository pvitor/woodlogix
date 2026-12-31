package com.woodlogix.application.furniture;

import com.woodlogix.application.material.MaterialCatalogPort;
import com.woodlogix.application.material.MaterialNotFoundException;
import com.woodlogix.application.material.MaterialRow;
import com.woodlogix.application.transaction.TransactionPort;
import com.woodlogix.core.model.Balcao01Template;
import com.woodlogix.core.model.FurnitureConfiguration;
import com.woodlogix.core.model.Material;
import com.woodlogix.core.model.ResolvedFurnitureConfiguration;
import com.woodlogix.core.service.Balcao01FurnitureRuleSet;

import java.util.Objects;

public final class Balcao01FurnitureCompositionUseCase {
    private final MaterialCatalogPort materials;
    private final TransactionPort transactions;
    private final FurnitureCommercialCompositionService compositionService;

    public Balcao01FurnitureCompositionUseCase(
            MaterialCatalogPort materials,
            TransactionPort transactions,
            FurnitureCommercialCompositionService compositionService) {
        this.materials = Objects.requireNonNull(
                materials, "materials must not be null");
        this.transactions = Objects.requireNonNull(
                transactions, "transactions must not be null");
        this.compositionService = Objects.requireNonNull(
                compositionService, "compositionService must not be null");
    }

    public Balcao01FurnitureCompositionResult calculate(
            FurnitureConfiguration configuration,
            String mdf18MaterialId,
            String mdf6MaterialId) {
        Objects.requireNonNull(configuration, "configuration must not be null");
        requireMaterialId(mdf18MaterialId, "mdf18MaterialId");
        if (mdf6MaterialId != null) {
            requireMaterialId(mdf6MaterialId, "mdf6MaterialId");
        }

        return transactions.executeReadOnly(() -> {
            Material mdf18 = findMaterial(mdf18MaterialId);
            Material mdf6 = mdf6MaterialId == null
                    ? null
                    : findMaterial(mdf6MaterialId);
            ResolvedFurnitureConfiguration resolved =
                    new Balcao01FurnitureRuleSet(mdf18, mdf6).resolve(
                            Balcao01Template.TEMPLATE,
                            Balcao01Template.PRELIMINARY_VERSION,
                            configuration);
            return new Balcao01FurnitureCompositionResult(
                    resolved,
                    compositionService.calculate(resolved));
        });
    }

    private Material findMaterial(String id) {
        MaterialRow row = materials.findById(id)
                .orElseThrow(MaterialNotFoundException::new);
        return new Material(
                row.id(),
                row.name(),
                row.color(),
                row.thicknessMm().doubleValue(),
                row.lengthMm().doubleValue(),
                row.widthMm().doubleValue(),
                row.pricePerSheet().doubleValue());
    }

    private static void requireMaterialId(String id, String field) {
        Objects.requireNonNull(id, field + " must not be null");
        if (id.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }
}

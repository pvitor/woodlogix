package com.woodlogix.desktop.api.dto;

import com.woodlogix.core.enums.CurrencyCode;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public record ProposalCreateRequest(
        String salesProjectId,
        RecipientRequest recipient,
        CurrencyCode currency,
        BigDecimal conversionUyuPerUsd,
        List<DraftItemRequest> items,
        DiscountRequest generalDiscount,
        int validityDays,
        CommercialTermsRequest commercialTerms
) {
    public ProposalCreateRequest {
        salesProjectId = requireText(salesProjectId, "salesProjectId");
        currency = Objects.requireNonNull(currency, "currency must not be null");
        items = List.copyOf(Objects.requireNonNull(items, "items must not be null"));
        commercialTerms = Objects.requireNonNull(
                commercialTerms, "commercialTerms must not be null");
    }

    public record RecipientRequest(
            String displayName,
            ContactRequest contact
    ) {
        public RecipientRequest {
            displayName = requireText(displayName, "displayName");
        }
    }

    public record ContactRequest(
            String displayName,
            String phone,
            String email
    ) {
    }

    public record DraftItemRequest(
            String lineId,
            String description,
            BigDecimal quantity,
            String unitCode,
            BigDecimal unitPriceAmount,
            CurrencyCode unitPriceCurrency,
            DiscountRequest individualDiscount,
            TaxRequest tax,
            CatalogReferenceRequest catalogReference,
            InternalCostsRequest directCosts
    ) {
        public DraftItemRequest {
            lineId = requireText(lineId, "lineId");
            description = requireText(description, "description");
            quantity = Objects.requireNonNull(quantity, "quantity must not be null");
            unitCode = requireText(unitCode, "unitCode");
            unitPriceAmount = Objects.requireNonNull(
                    unitPriceAmount, "unitPriceAmount must not be null");
            unitPriceCurrency = Objects.requireNonNull(
                    unitPriceCurrency, "unitPriceCurrency must not be null");
            tax = Objects.requireNonNull(tax, "tax must not be null");
        }
    }

    public record DiscountRequest(
            String type,
            BigDecimal percentage,
            BigDecimal amount,
            CurrencyCode currency
    ) {
    }

    public record TaxRequest(
            String mode,
            BigDecimal rate
    ) {
        public TaxRequest {
            mode = requireText(mode, "mode");
            rate = Objects.requireNonNull(rate, "rate must not be null");
        }
    }

    public record CatalogReferenceRequest(
            String type,
            String id
    ) {
    }

    public record InternalCostsRequest(
            MoneyRequest materials,
            MoneyRequest edgeBanding,
            MoneyRequest hardware,
            MoneyRequest labor,
            MoneyRequest machines,
            MoneyRequest extras
    ) {
        public InternalCostsRequest {
            materials = Objects.requireNonNull(materials, "materials must not be null");
            edgeBanding = Objects.requireNonNull(edgeBanding, "edgeBanding must not be null");
            hardware = Objects.requireNonNull(hardware, "hardware must not be null");
            labor = Objects.requireNonNull(labor, "labor must not be null");
            machines = Objects.requireNonNull(machines, "machines must not be null");
            extras = Objects.requireNonNull(extras, "extras must not be null");
        }
    }

    public record MoneyRequest(
            BigDecimal amount,
            CurrencyCode currency
    ) {
        public MoneyRequest {
            amount = Objects.requireNonNull(amount, "amount must not be null");
            currency = Objects.requireNonNull(currency, "currency must not be null");
        }
    }

    public record CommercialTermsRequest(
            String paymentTerms,
            String leadTime,
            String transportTerms,
            String installationTerms,
            String notes
    ) {
        public CommercialTermsRequest {
            paymentTerms = requireText(paymentTerms, "paymentTerms");
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}

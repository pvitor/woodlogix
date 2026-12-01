package com.woodlogix.core.service;

import com.woodlogix.core.enums.CurrencyCode;
import com.woodlogix.core.model.Money;
import com.woodlogix.core.model.ProposalDraftItem;

import java.math.BigDecimal;
import java.util.Objects;

public class ProposalCommercialCalculator {

    public Money calculateLineSubtotal(ProposalDraftItem item) {
        Objects.requireNonNull(item, "item must not be null");
        return calculateLineSubtotal(
                item.getQuantity(),
                item.getUnitPriceBeforeDiscountsAndTax());
    }

    public Money calculateLineSubtotal(
            ProposalDraftItem item,
            CurrencyCode currency) {
        Objects.requireNonNull(item, "item must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        return calculateLineSubtotal(
                item.getQuantity(),
                item.getUnitPriceBeforeDiscountsAndTax(),
                currency);
    }

    public Money calculateLineSubtotal(
            BigDecimal quantity,
            Money unitPrice) {
        Objects.requireNonNull(quantity, "quantity must not be null");
        if (quantity.signum() <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        Objects.requireNonNull(unitPrice, "unitPrice must not be null");
        if (unitPrice.getAmount().signum() < 0) {
            throw new IllegalArgumentException("unitPrice must not be negative");
        }
        return new Money(
                quantity.multiply(unitPrice.getAmount()),
                unitPrice.getCurrency());
    }

    public Money calculateLineSubtotal(
            BigDecimal quantity,
            Money unitPrice,
            CurrencyCode currency) {
        Objects.requireNonNull(unitPrice, "unitPrice must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        if (unitPrice.getCurrency() != currency) {
            throw new IllegalArgumentException(
                    "Unit price currency must match the proposal currency");
        }
        return calculateLineSubtotal(quantity, unitPrice);
    }
}

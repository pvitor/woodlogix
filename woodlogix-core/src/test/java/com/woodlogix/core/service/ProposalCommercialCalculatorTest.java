package com.woodlogix.core.service;

import com.woodlogix.core.enums.CurrencyCode;
import com.woodlogix.core.model.Money;
import com.woodlogix.core.model.ProposalDraftItem;
import com.woodlogix.core.model.ProposalLineId;
import com.woodlogix.core.model.TaxInput;
import com.woodlogix.core.model.TaxMode;
import com.woodlogix.core.model.UnitOfMeasure;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProposalCommercialCalculatorTest {
    private final ProposalCommercialCalculator calculator =
            new ProposalCommercialCalculator();

    @Test
    void calculatesSubtotalForIntegerQuantity() {
        Money subtotal = calculator.calculateLineSubtotal(
                new BigDecimal("3"),
                money("10.00", CurrencyCode.UYU));

        assertEquals(new BigDecimal("30.00"), subtotal.getAmount());
        assertEquals(CurrencyCode.UYU, subtotal.getCurrency());
    }

    @Test
    void calculatesSubtotalForFractionalQuantity() {
        Money subtotal = calculator.calculateLineSubtotal(
                new BigDecimal("1.250"),
                money("10.00", CurrencyCode.UYU));

        assertEquals(new BigDecimal("12.50000"), subtotal.getAmount());
    }

    @Test
    void calculatesSubtotalWithDecimalUnitPrice() {
        Money subtotal = calculator.calculateLineSubtotal(
                new BigDecimal("2"),
                money("10.1234", CurrencyCode.USD));

        assertEquals(new BigDecimal("20.2468"), subtotal.getAmount());
        assertEquals(CurrencyCode.USD, subtotal.getCurrency());
    }

    @Test
    void preservesPrecisionWithMoreThanTwoDecimalPlaces() {
        Money subtotal = calculator.calculateLineSubtotal(
                new BigDecimal("1.250"),
                money("10.1234", CurrencyCode.USD));

        assertEquals(new BigDecimal("12.6542500"), subtotal.getAmount());
        assertEquals(7, subtotal.getAmount().scale());
    }

    @Test
    void rejectsInvalidQuantity() {
        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculateLineSubtotal(
                        BigDecimal.ZERO,
                        money("10", CurrencyCode.UYU)));
        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculateLineSubtotal(
                        new BigDecimal("-1"),
                        money("10", CurrencyCode.UYU)));
        assertThrows(NullPointerException.class, () ->
                calculator.calculateLineSubtotal(
                        null,
                        money("10", CurrencyCode.UYU)));
    }

    @Test
    void rejectsNegativeUnitPriceAndNullItem() {
        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculateLineSubtotal(
                        BigDecimal.ONE,
                        money("-1", CurrencyCode.UYU)));
        assertThrows(NullPointerException.class, () ->
                calculator.calculateLineSubtotal((ProposalDraftItem) null));
    }

    @Test
    void calculatesSubtotalFromDraftItem() {
        ProposalDraftItem item = draftItem(
                new BigDecimal("1.5"),
                money("20.125", CurrencyCode.UYU));

        Money subtotal = calculator.calculateLineSubtotal(item);

        assertEquals(new BigDecimal("30.1875"), subtotal.getAmount());
    }

    @Test
    void rejectsCurrencyIncompatibility() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("10", CurrencyCode.USD));

        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculateLineSubtotal(item, CurrencyCode.UYU));
    }

    private static ProposalDraftItem draftItem(
            BigDecimal quantity,
            Money unitPrice) {
        return new ProposalDraftItem(
                new ProposalLineId("line-1"),
                "Item",
                quantity,
                new UnitOfMeasure("un"),
                unitPrice,
                null,
                new TaxInput(TaxMode.EXCLUDED, BigDecimal.ZERO),
                null,
                null);
    }

    private static Money money(String amount, CurrencyCode currency) {
        return new Money(new BigDecimal(amount), currency);
    }
}

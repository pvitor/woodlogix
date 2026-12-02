package com.woodlogix.core.service;

import com.woodlogix.core.enums.CurrencyCode;
import com.woodlogix.core.model.Money;
import com.woodlogix.core.model.FixedDiscountInput;
import com.woodlogix.core.model.FixedDiscountSnapshot;
import com.woodlogix.core.model.PercentageDiscountInput;
import com.woodlogix.core.model.PercentageDiscountSnapshot;
import com.woodlogix.core.model.DiscountSnapshot;
import com.woodlogix.core.model.DiscountInput;
import com.woodlogix.core.model.ProposalDraftItem;
import com.woodlogix.core.model.ProposalLineId;
import com.woodlogix.core.model.TaxInput;
import com.woodlogix.core.model.TaxMode;
import com.woodlogix.core.model.UnitOfMeasure;
import com.woodlogix.core.model.ProposalDraft;
import com.woodlogix.core.model.ProposalDraftId;
import com.woodlogix.core.model.ProposalDraftStatus;
import com.woodlogix.core.model.ProposalId;
import com.woodlogix.core.model.SalesProjectId;
import com.woodlogix.core.model.ValidityPeriod;
import com.woodlogix.core.model.CommercialTermsDraft;
import com.woodlogix.core.model.PaymentTerms;
import com.woodlogix.core.model.CustomerSnapshot;
import com.woodlogix.core.model.ProposalCalculationResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.List;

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

    @Test
    void appliesTenPercentIndividualDiscount() {
        ProposalDraftItem item = draftItem(
                new BigDecimal("2"),
                money("50.00", CurrencyCode.UYU),
                new PercentageDiscountInput(new BigDecimal("10")));

        DiscountSnapshot snapshot = calculator.calculateIndividualDiscount(item);

        assertEquals(PercentageDiscountSnapshot.class, snapshot.getClass());
        PercentageDiscountSnapshot percentage =
                (PercentageDiscountSnapshot) snapshot;
        assertEquals(new BigDecimal("10"), percentage.getPercentage());
        assertEquals(new BigDecimal("10.00"),
                percentage.getAppliedAmount().getAmount());
        assertEquals(CurrencyCode.UYU,
                percentage.getAppliedAmount().getCurrency());
    }

    @Test
    void appliesOneHundredPercentIndividualDiscount() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("25.50", CurrencyCode.UYU),
                new PercentageDiscountInput(new BigDecimal("100")));

        PercentageDiscountSnapshot snapshot =
                (PercentageDiscountSnapshot) calculator.calculateIndividualDiscount(item);

        assertEquals(new BigDecimal("25.50"),
                snapshot.getAppliedAmount().getAmount());
    }

    @Test
    void appliesFixedDiscountInferiorToSubtotal() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("100.00", CurrencyCode.USD),
                new FixedDiscountInput(money("25.50", CurrencyCode.USD)));

        FixedDiscountSnapshot snapshot =
                (FixedDiscountSnapshot) calculator.calculateIndividualDiscount(item);

        assertEquals(new BigDecimal("25.50"),
                snapshot.getInformedAmount().getAmount());
        assertEquals(new BigDecimal("25.50"),
                snapshot.getAppliedAmount().getAmount());
        assertEquals(CurrencyCode.USD,
                snapshot.getAppliedAmount().getCurrency());
    }

    @Test
    void appliesFixedDiscountEqualToSubtotal() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("100.00", CurrencyCode.UYU),
                new FixedDiscountInput(money("100.00", CurrencyCode.UYU)));

        FixedDiscountSnapshot snapshot =
                (FixedDiscountSnapshot) calculator.calculateIndividualDiscount(item);

        assertEquals(new BigDecimal("100.00"),
                snapshot.getAppliedAmount().getAmount());
    }

    @Test
    void rejectsFixedDiscountSuperiorToSubtotal() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("100.00", CurrencyCode.UYU),
                new FixedDiscountInput(money("100.01", CurrencyCode.UYU)));

        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculateIndividualDiscount(item));
        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculateIndividualDiscountAmount(item));
    }

    @Test
    void appliesPercentageDiscountWithDecimalResultAndPreservesPrecision() {
        ProposalDraftItem item = draftItem(
                new BigDecimal("1.250"),
                money("10.1234", CurrencyCode.USD),
                new PercentageDiscountInput(new BigDecimal("12.5")));

        PercentageDiscountSnapshot snapshot =
                (PercentageDiscountSnapshot) calculator.calculateIndividualDiscount(item);

        assertEquals(new BigDecimal("1.58178125"),
                snapshot.getAppliedAmount().getAmount());
        assertEquals(8, snapshot.getAppliedAmount().getAmount().scale());
        assertEquals(CurrencyCode.USD,
                snapshot.getAppliedAmount().getCurrency());
    }

    @Test
    void returnsZeroAndNullSnapshotWhenIndividualDiscountIsAbsent() {
        ProposalDraftItem item = draftItem(
                new BigDecimal("2"),
                money("50.125", CurrencyCode.USD));

        assertEquals(null, calculator.calculateIndividualDiscount(item));
        Money applied = calculator.calculateIndividualDiscountAmount(item);
        assertEquals(BigDecimal.ZERO, applied.getAmount());
        assertEquals(CurrencyCode.USD, applied.getCurrency());
    }

    @Test
    void rejectsFixedDiscountWithIncompatibleCurrency() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("100", CurrencyCode.USD),
                new FixedDiscountInput(money("10", CurrencyCode.USD)));
        Money subtotalInUyu = money("100", CurrencyCode.UYU);

        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculateIndividualDiscount(item, subtotalInUyu));
    }

    @Test
    void allocatesTenProportionallyWithoutInternalResidual() {
        ProposalDraftItem first = draftItem(
                "rounding-10-1",
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU));
        ProposalDraftItem second = draftItem(
                "rounding-10-2",
                BigDecimal.ONE,
                money("200", CurrencyCode.UYU));

        Map<ProposalLineId, Money> allocations =
                calculator.calculateGeneralDiscountAllocations(
                        java.util.List.of(first, second),
                        new FixedDiscountInput(money("10", CurrencyCode.UYU)));

        assertEquals(new BigDecimal("3.3333333333333333333333333333333333333333"),
                allocations.get(first.getLineId()).getAmount());
        assertEquals(new BigDecimal("6.6666666666666666666666666666666666666667"),
                allocations.get(second.getLineId()).getAmount());
    }

    @Test
    void allocatesThreeEqualBasesWithoutInternalResidual() {
        ProposalDraftItem first = draftItem(
                "rounding-three-1",
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU));
        ProposalDraftItem second = draftItem(
                "rounding-three-2",
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU));
        ProposalDraftItem third = draftItem(
                "rounding-three-3",
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU));

        Map<ProposalLineId, Money> allocations =
                calculator.calculateGeneralDiscountAllocations(
                        java.util.List.of(first, second, third),
                        new FixedDiscountInput(money("1", CurrencyCode.UYU)));

        assertEquals(0,
                new BigDecimal("0.3333333333333333333333333333333333333333").compareTo(
                        allocations.get(first.getLineId()).getAmount()));
        assertEquals(0,
                new BigDecimal("0.3333333333333333333333333333333333333333").compareTo(
                        allocations.get(second.getLineId()).getAmount()));
        assertEquals(0,
                new BigDecimal("0.3333333333333333333333333333333333333334").compareTo(
                        allocations.get(third.getLineId()).getAmount()));
    }

    @Test
    void roundedAllocationsAndZeroBaseHaveNoInternalResidual() {
        ProposalDraftItem zero = draftItem(
                "rounding-zero",
                BigDecimal.ONE,
                money("10", CurrencyCode.UYU),
                new PercentageDiscountInput(new BigDecimal("100")));
        ProposalDraftItem first = draftItem(
                "rounding-sum-1",
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU));
        ProposalDraftItem last = draftItem(
                "rounding-sum-2",
                BigDecimal.ONE,
                money("200", CurrencyCode.UYU));

        Map<ProposalLineId, Money> allocations =
                calculator.calculateGeneralDiscountAllocations(
                        java.util.List.of(zero, first, last),
                        new FixedDiscountInput(money("10", CurrencyCode.UYU)));

        assertEquals(0,
                BigDecimal.ZERO.compareTo(
                        allocations.get(zero.getLineId()).getAmount()));
        assertEquals(new BigDecimal("3.3333333333333333333333333333333333333333"),
                allocations.get(first.getLineId()).getAmount());
        assertEquals(new BigDecimal("6.6666666666666666666666666666666666666667"),
                allocations.get(last.getLineId()).getAmount());
    }

    @Test
    void calculatesPercentageGeneralDiscount() {
        ProposalDraftItem first = draftItem(
                "general-percent-1",
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU));
        ProposalDraftItem second = draftItem(
                "general-percent-2",
                BigDecimal.ONE,
                money("50", CurrencyCode.UYU));

        DiscountSnapshot snapshot = calculator.calculateGeneralDiscount(
                java.util.List.of(first, second),
                new PercentageDiscountInput(new BigDecimal("10")));

        PercentageDiscountSnapshot percentage =
                (PercentageDiscountSnapshot) snapshot;
        assertEquals(new BigDecimal("10"), percentage.getPercentage());
        assertEquals(new BigDecimal("15"), percentage.getAppliedAmount().getAmount());
        assertEquals(CurrencyCode.UYU,
                percentage.getAppliedAmount().getCurrency());
    }

    @Test
    void calculatesFixedGeneralDiscountAndPreservesInformedAmount() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("100.125", CurrencyCode.USD));

        FixedDiscountSnapshot snapshot =
                (FixedDiscountSnapshot) calculator.calculateGeneralDiscount(
                        java.util.List.of(item),
                        new FixedDiscountInput(money("25.125", CurrencyCode.USD)));

        assertEquals(new BigDecimal("25.125"),
                snapshot.getInformedAmount().getAmount());
        assertEquals(new BigDecimal("25.125"),
                snapshot.getAppliedAmount().getAmount());
    }

    @Test
    void allocatesGeneralDiscountProportionally() {
        ProposalDraftItem first = draftItem(
                "allocation-sum-1",
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU));
        ProposalDraftItem second = draftItem(
                "allocation-sum-2",
                BigDecimal.ONE,
                money("50", CurrencyCode.UYU));
        java.util.Map<ProposalLineId, Money> allocations =
                calculator.calculateGeneralDiscountAllocations(
                        java.util.List.of(first, second),
                        new FixedDiscountInput(money("15", CurrencyCode.UYU)));

        assertEquals(0,
                new BigDecimal("10").compareTo(
                        allocations.get(first.getLineId()).getAmount()));
        assertEquals(0,
                new BigDecimal("5").compareTo(
                        allocations.get(second.getLineId()).getAmount()));
    }

    @Test
    void allocatesGeneralDiscountForDifferentBases() {
        ProposalDraftItem first = draftItem(
                "different-base-1",
                BigDecimal.ONE,
                money("80", CurrencyCode.USD));
        ProposalDraftItem second = draftItem(
                "different-base-2",
                BigDecimal.ONE,
                money("20", CurrencyCode.USD));

        java.util.Map<ProposalLineId, Money> allocations =
                calculator.calculateGeneralDiscountAllocations(
                        java.util.List.of(first, second),
                        new PercentageDiscountInput(new BigDecimal("10")));

        assertEquals(new BigDecimal("8"),
                allocations.get(first.getLineId()).getAmount());
        assertEquals(0,
                new BigDecimal("2").compareTo(
                        allocations.get(second.getLineId()).getAmount()));
    }

    @Test
    void allocatesZeroToItemWithZeroBase() {
        ProposalDraftItem zeroBase = draftItem(
                "zero-base-1",
                BigDecimal.ONE,
                money("10", CurrencyCode.UYU),
                new PercentageDiscountInput(new BigDecimal("100")));
        ProposalDraftItem positiveBase = draftItem(
                "zero-base-2",
                BigDecimal.ONE,
                money("20", CurrencyCode.UYU));

        java.util.Map<ProposalLineId, Money> allocations =
                calculator.calculateGeneralDiscountAllocations(
                        java.util.List.of(zeroBase, positiveBase),
                        new FixedDiscountInput(money("5", CurrencyCode.UYU)));

        assertEquals(0,
                BigDecimal.ZERO.compareTo(
                        allocations.get(zeroBase.getLineId()).getAmount()));
        assertEquals(0,
                new BigDecimal("5").compareTo(
                        allocations.get(positiveBase.getLineId()).getAmount()));
    }

    @Test
    void allowsGeneralDiscountEqualToAvailableBase() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU));

        FixedDiscountSnapshot snapshot =
                (FixedDiscountSnapshot) calculator.calculateGeneralDiscount(
                        java.util.List.of(item),
                        new FixedDiscountInput(money("100", CurrencyCode.UYU)));

        assertEquals(new BigDecimal("100"),
                snapshot.getAppliedAmount().getAmount());
    }

    @Test
    void rejectsGeneralDiscountSuperiorToAvailableBase() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU));

        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculateGeneralDiscount(
                        java.util.List.of(item),
                        new FixedDiscountInput(money("100.01", CurrencyCode.UYU))));
    }

    @Test
    void allocatesHundredPercentWithinSubCentBase() {
        ProposalDraftItem item = draftItem(
                "sub-cent-base",
                BigDecimal.ONE,
                money("0.006", CurrencyCode.UYU));

        Map<ProposalLineId, Money> allocations =
                calculator.calculateGeneralDiscountAllocations(
                        java.util.List.of(item),
                        new PercentageDiscountInput(new BigDecimal("100")));

        Money allocation = allocations.get(item.getLineId());
        assertEquals(0,
                allocation.getAmount().compareTo(
                        new BigDecimal("0.006")));
        assertEquals(CurrencyCode.UYU, allocation.getCurrency());
        assertEquals(false,
                allocation.getAmount().signum() < 0);
    }

    @Test
    void returnsZeroSnapshotWhenGeneralDiscountIsAbsent() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("100", CurrencyCode.USD));

        assertEquals(null, calculator.calculateGeneralDiscount(
                java.util.List.of(item), null));
        Money applied = calculator.calculateGeneralDiscountAmount(
                java.util.List.of(item), null, CurrencyCode.USD);
        assertEquals(BigDecimal.ZERO, applied.getAmount());
        assertEquals(CurrencyCode.USD, applied.getCurrency());
    }

    @Test
    void rejectsGeneralDiscountWithIncompatibleCurrency() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("100", CurrencyCode.USD));

        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculateGeneralDiscount(
                        java.util.List.of(item),
                        new FixedDiscountInput(money("10", CurrencyCode.UYU)),
                        CurrencyCode.USD));
    }

    @Test
    void preservesPrecisionInGeneralDiscountAndAllocations() {
        ProposalDraftItem first = draftItem(
                "precision-general-1",
                BigDecimal.ONE,
                money("10.1234", CurrencyCode.USD));
        ProposalDraftItem second = draftItem(
                "precision-general-2",
                BigDecimal.ONE,
                money("20.2468", CurrencyCode.USD));

        DiscountSnapshot snapshot = calculator.calculateGeneralDiscount(
                java.util.List.of(first, second),
                new PercentageDiscountInput(new BigDecimal("12.5")));
        PercentageDiscountSnapshot percentage =
                (PercentageDiscountSnapshot) snapshot;
        assertEquals(new BigDecimal("3.796275"),
                percentage.getAppliedAmount().getAmount());

        java.util.Map<ProposalLineId, Money> allocations =
                calculator.calculateGeneralDiscountAllocations(
                        java.util.List.of(first, second),
                        new PercentageDiscountInput(new BigDecimal("12.5")));
        assertEquals(new BigDecimal("1.265425"),
                allocations.get(first.getLineId()).getAmount());
        assertEquals(0,
                new BigDecimal("2.530850").compareTo(
                        allocations.get(second.getLineId()).getAmount()));
    }

    @Test
    void considersIndividualDiscountsBeforeGeneralRateio() {
        ProposalDraftItem first = draftItem(
                "individual-before-general-1",
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU),
                new PercentageDiscountInput(new BigDecimal("50")));
        ProposalDraftItem second = draftItem(
                "individual-before-general-2",
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU));

        java.util.Map<ProposalLineId, Money> allocations =
                calculator.calculateGeneralDiscountAllocations(
                        java.util.List.of(first, second),
                        new FixedDiscountInput(money("30", CurrencyCode.UYU)));

        assertEquals(0,
                new BigDecimal("10").compareTo(
                        allocations.get(first.getLineId()).getAmount()));
        assertEquals(0,
                new BigDecimal("20").compareTo(
                        allocations.get(second.getLineId()).getAmount()));
    }

    @Test
    void rejectsPositiveGeneralDiscountForZeroBaseTotal() {
        ProposalDraftItem item = draftItem(
                BigDecimal.ONE,
                money("100", CurrencyCode.UYU),
                new PercentageDiscountInput(new BigDecimal("100")));

        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculateGeneralDiscount(
                        java.util.List.of(item),
                        new FixedDiscountInput(money("1", CurrencyCode.UYU))));
        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculateGeneralDiscountAllocations(
                        java.util.List.of(item),
                        new PercentageDiscountInput(new BigDecimal("10"))));
    }

    @Test
    void calculatesExcludedVatAndCompleteProposalTotals() {
        ProposalDraft draft = proposalDraft(List.of(
                draftItemWithTax(
                        "line-1",
                        new BigDecimal("2"),
                        money("50", CurrencyCode.UYU),
                        null,
                        TaxMode.EXCLUDED,
                        new BigDecimal("10"))));

        ProposalCalculationResult result = calculator.calculate(draft);

        assertEquals(0,
                new BigDecimal("100").compareTo(
                        result.getLineResults().get(0).getLineSubtotal().getAmount()));
        assertEquals(0,
                new BigDecimal("100").compareTo(
                        result.getLineResults().get(0).getTaxableBase().getAmount()));
        assertEquals(0,
                new BigDecimal("10").compareTo(
                        result.getLineResults().get(0).getTax().getTaxAmount().getAmount()));
        assertEquals(0,
                new BigDecimal("110").compareTo(
                        result.getLineResults().get(0).getFinalTotal().getAmount()));
        assertEquals(0,
                new BigDecimal("100").compareTo(
                        result.getTotals().getSubtotal().getAmount()));
        assertEquals(0,
                new BigDecimal("100").compareTo(
                        result.getTotals().getTaxableBase().getAmount()));
        assertEquals(0,
                new BigDecimal("10").compareTo(
                        result.getTotals().getTaxTotal().getAmount()));
        assertEquals(0,
                new BigDecimal("110").compareTo(
                        result.getTotals().getFinalTotal().getAmount()));
    }

    @Test
    void calculatesIncludedVatAndPreservesInternalPrecision() {
        ProposalDraft draft = proposalDraft(List.of(
                draftItemWithTax(
                        "line-1",
                        BigDecimal.ONE,
                        money("121", CurrencyCode.UYU),
                        null,
                        TaxMode.INCLUDED,
                        new BigDecimal("21"))));

        ProposalCalculationResult result = calculator.calculate(draft);

        assertEquals(0,
                new BigDecimal("121").compareTo(
                        result.getLineResults().get(0).getLineSubtotal().getAmount()));
        assertEquals(0,
                new BigDecimal("100").compareTo(
                        result.getLineResults().get(0).getTaxableBase().getAmount()));
        assertEquals(0,
                new BigDecimal("21").compareTo(
                        result.getLineResults().get(0).getTax().getTaxAmount().getAmount()));
        assertEquals(0,
                new BigDecimal("121").compareTo(
                        result.getLineResults().get(0).getFinalTotal().getAmount()));
        assertEquals(0,
                new BigDecimal("121").compareTo(
                        result.getTotals().getFinalTotal().getAmount()));
    }

    @Test
    void includesIndividualAndGeneralDiscountsBeforeVat() {
        ProposalDraft draft = proposalDraft(
                List.of(
                        draftItemWithTax(
                                "line-1",
                                BigDecimal.ONE,
                                money("100", CurrencyCode.UYU),
                                new PercentageDiscountInput(new BigDecimal("10")),
                                TaxMode.EXCLUDED,
                                new BigDecimal("10")),
                        draftItemWithTax(
                                "line-2",
                                BigDecimal.ONE,
                                money("100", CurrencyCode.UYU),
                                null,
                                TaxMode.EXCLUDED,
                                new BigDecimal("10"))),
                new PercentageDiscountInput(new BigDecimal("10")));

        ProposalCalculationResult result = calculator.calculate(draft);

        assertEquals(new BigDecimal("10"),
                result.getTotals().getIndividualDiscountTotal().getAmount());
        assertEquals(new BigDecimal("19"),
                result.getTotals().getGeneralDiscountTotal().getAmount());
        assertEquals(0,
                new BigDecimal("171").compareTo(
                        result.getTotals().getTaxableBase().getAmount()));
        assertEquals(0,
                new BigDecimal("17.1").compareTo(
                        result.getTotals().getTaxTotal().getAmount()));
        assertEquals(0,
                new BigDecimal("188.1").compareTo(
                        result.getTotals().getFinalTotal().getAmount()));
    }

    @Test
    void calculatesProposalFromMultipleItemsPreservingDecimals() {
        ProposalDraft draft = proposalDraft(List.of(
                draftItemWithTax(
                        "line-1",
                        BigDecimal.ONE,
                        money("100.1234", CurrencyCode.USD),
                        null,
                        TaxMode.EXCLUDED,
                        new BigDecimal("18.125"))));

        ProposalCalculationResult result = calculator.calculate(draft);
        assertEquals(0,
                new BigDecimal("118.27076625").compareTo(
                        result.getTotals().getFinalTotal().getAmount()));
    }

    @Test
    void distributesOneWithThreeItemsAndClosesExactInternalSum() {
        ProposalDraft draft = proposalDraft(List.of(
                draftItemWithTax(
                        "line-1", BigDecimal.ONE, money("100", CurrencyCode.UYU),
                        null, TaxMode.EXCLUDED, BigDecimal.ZERO),
                draftItemWithTax(
                        "line-2", BigDecimal.ONE, money("100", CurrencyCode.UYU),
                        null, TaxMode.EXCLUDED, BigDecimal.ZERO),
                draftItemWithTax(
                        "line-3", BigDecimal.ONE, money("100", CurrencyCode.UYU),
                        null, TaxMode.EXCLUDED, BigDecimal.ZERO)),
                new FixedDiscountInput(money("1", CurrencyCode.UYU)));

        Map<ProposalLineId, Money> allocations =
                calculator.calculateGeneralDiscountAllocations(
                        draft.getItems(),
                        draft.getGeneralDiscount());

        assertEquals(0,
                new BigDecimal("0.3333333333333333333333333333333333333333").compareTo(
                        allocations.get(new ProposalLineId("line-1")).getAmount()));
        assertEquals(0,
                new BigDecimal("0.3333333333333333333333333333333333333333").compareTo(
                        allocations.get(new ProposalLineId("line-2")).getAmount()));
        assertEquals(0,
                new BigDecimal("0.3333333333333333333333333333333333333334").compareTo(
                        allocations.get(new ProposalLineId("line-3")).getAmount()));
        assertEquals(0,
                new BigDecimal("1").compareTo(
                        allocations.values().stream()
                                .map(Money::getAmount)
                                .reduce(BigDecimal.ZERO, BigDecimal::add)));
    }

    @Test
    void aggregatesDirectCostsByCategoryAndCurrency() {
        ProposalDraftItem first = new ProposalDraftItem(
                new ProposalLineId("cost-1"),
                "First",
                BigDecimal.ONE,
                new UnitOfMeasure("un"),
                money("100", CurrencyCode.UYU),
                null,
                new TaxInput(TaxMode.EXCLUDED, BigDecimal.ZERO),
                null,
                new com.woodlogix.core.model.InternalCostBreakdown(
                        money("1", CurrencyCode.UYU),
                        money("2", CurrencyCode.UYU),
                        money("3", CurrencyCode.UYU),
                        money("4", CurrencyCode.UYU),
                        money("5", CurrencyCode.UYU),
                        money("6", CurrencyCode.UYU)));
        ProposalDraftItem second = new ProposalDraftItem(
                new ProposalLineId("cost-2"),
                "Second",
                BigDecimal.ONE,
                new UnitOfMeasure("un"),
                money("100", CurrencyCode.UYU),
                null,
                new TaxInput(TaxMode.EXCLUDED, BigDecimal.ZERO),
                null,
                new com.woodlogix.core.model.InternalCostBreakdown(
                        money("10", CurrencyCode.UYU),
                        money("20", CurrencyCode.UYU),
                        money("30", CurrencyCode.UYU),
                        money("40", CurrencyCode.UYU),
                        money("50", CurrencyCode.UYU),
                        money("60", CurrencyCode.UYU)));

        ProposalCalculationResult result =
                calculator.calculate(proposalDraft(List.of(first, second)));

        com.woodlogix.core.model.InternalCostBreakdown costs =
                result.getGeneralCosts();
        assertEquals(new BigDecimal("11"),
                costs.getMaterials().getAmount());
        assertEquals(new BigDecimal("22"),
                costs.getEdgeBanding().getAmount());
        assertEquals(new BigDecimal("33"),
                costs.getHardware().getAmount());
        assertEquals(new BigDecimal("44"),
                costs.getLabor().getAmount());
        assertEquals(new BigDecimal("55"),
                costs.getMachines().getAmount());
        assertEquals(new BigDecimal("66"),
                costs.getExtras().getAmount());
        assertEquals(CurrencyCode.UYU, costs.getTotal().getCurrency());
    }

    private static ProposalDraft proposalDraft(List<ProposalDraftItem> items) {
        return proposalDraft(items, null);
    }

    private static ProposalDraft proposalDraft(
            List<ProposalDraftItem> items,
            DiscountInput generalDiscount) {
        return new ProposalDraft(
                new ProposalDraftId("draft-1"),
                new ProposalId("PROP-2026-0001"),
                new SalesProjectId("project-1"),
                null,
                ProposalDraftStatus.EDITABLE,
                new CustomerSnapshot("customer-1", "Customer"),
                null,
                items.get(0).getUnitPriceBeforeDiscountsAndTax().getCurrency(),
                null,
                items,
                generalDiscount,
                ValidityPeriod.of(30),
                new CommercialTermsDraft(
                        new PaymentTerms("Net 30"),
                        null,
                        null,
                        null,
                        null));
    }

    private static ProposalDraftItem draftItemWithTax(
            String lineId,
            BigDecimal quantity,
            Money unitPrice,
            DiscountInput discount,
            TaxMode taxMode,
            BigDecimal taxRate) {
        return new ProposalDraftItem(
                new ProposalLineId(lineId),
                "Item",
                quantity,
                new UnitOfMeasure("un"),
                unitPrice,
                discount,
                new TaxInput(taxMode, taxRate),
                null,
                null);
    }

    private static ProposalDraftItem draftItem(
            BigDecimal quantity,
            Money unitPrice) {
        return draftItem(quantity, unitPrice, null);
    }

    private static ProposalDraftItem draftItem(
            String lineId,
            BigDecimal quantity,
            Money unitPrice) {
        return draftItem(lineId, quantity, unitPrice, null);
    }

    private static ProposalDraftItem draftItem(
            String lineId,
            BigDecimal quantity,
            Money unitPrice,
            DiscountInput discount) {
        return new ProposalDraftItem(
                new ProposalLineId(lineId),
                "Item",
                quantity,
                new UnitOfMeasure("un"),
                unitPrice,
                discount,
                new TaxInput(TaxMode.EXCLUDED, BigDecimal.ZERO),
                null,
                null);
    }

    private static ProposalDraftItem draftItem(
            BigDecimal quantity,
            Money unitPrice,
            DiscountInput discount) {
        return new ProposalDraftItem(
                new ProposalLineId("line-1"),
                "Item",
                quantity,
                new UnitOfMeasure("un"),
                unitPrice,
                discount,
                new TaxInput(TaxMode.EXCLUDED, BigDecimal.ZERO),
                null,
                null);
    }

    private static Money money(String amount, CurrencyCode currency) {
        return new Money(new BigDecimal(amount), currency);
    }
}

package com.woodlogix.core.service;

import com.woodlogix.core.enums.CurrencyCode;
import com.woodlogix.core.model.DiscountInput;
import com.woodlogix.core.model.DiscountSnapshot;
import com.woodlogix.core.model.FixedDiscountInput;
import com.woodlogix.core.model.FixedDiscountSnapshot;
import com.woodlogix.core.model.InternalCostBreakdown;
import com.woodlogix.core.model.Money;
import com.woodlogix.core.model.PercentageDiscountInput;
import com.woodlogix.core.model.PercentageDiscountSnapshot;
import com.woodlogix.core.model.ProposalDraftItem;
import com.woodlogix.core.model.ProposalLineId;
import com.woodlogix.core.model.ProposalDraft;
import com.woodlogix.core.model.ProposalCalculationResult;
import com.woodlogix.core.model.ProposalCalculationLineResult;
import com.woodlogix.core.model.ProposalTotalsSnapshot;
import com.woodlogix.core.model.TaxInput;
import com.woodlogix.core.model.TaxMode;
import com.woodlogix.core.model.TaxSnapshot;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ProposalCommercialCalculator {
    private static final int ALLOCATION_PRECISION_SCALE = 40;

    public ProposalCalculationResult calculate(ProposalDraft draft) {
        Objects.requireNonNull(draft, "draft must not be null");
        CurrencyCode currency = draft.getCurrency();
        List<ProposalCalculationLineResult> lineResults =
                new ArrayList<>(draft.getItems().size());

        Map<ProposalLineId, Money> generalAllocations =
                calculateGeneralDiscountAllocations(
                        draft.getItems(),
                        draft.getGeneralDiscount(),
                        currency);

        BigDecimal subtotalAmount = BigDecimal.ZERO;
        BigDecimal individualDiscountAmount = BigDecimal.ZERO;
        BigDecimal taxableBaseAmount = BigDecimal.ZERO;
        BigDecimal taxAmount = BigDecimal.ZERO;
        BigDecimal finalAmount = BigDecimal.ZERO;

        for (ProposalDraftItem item : draft.getItems()) {
            Money subtotal = calculateLineSubtotal(item);
            subtotalAmount = subtotalAmount.add(subtotal.getAmount());

            DiscountSnapshot individualDiscount =
                    calculateIndividualDiscount(item, subtotal);
            Money individualApplied = calculateAppliedDiscountAmount(
                    individualDiscount,
                    new Money(BigDecimal.ZERO, currency));
            individualDiscountAmount =
                    individualDiscountAmount.add(individualApplied.getAmount());

            Money generalAllocation = generalAllocations.get(item.getLineId());
            if (generalAllocation == null) {
                throw new IllegalArgumentException(
                        "General discount allocation is missing a draft line");
            }

            Money baseAfterDiscounts = subtotal.subtract(individualApplied)
                    .subtract(generalAllocation);
            if (baseAfterDiscounts.getAmount().signum() < 0) {
                throw new IllegalArgumentException(
                        "Item taxable base must not be negative");
            }

            TaxSnapshot tax = calculateTax(
                    item.getTax(),
                    baseAfterDiscounts);
            taxableBaseAmount = taxableBaseAmount.add(
                    tax.getTaxableBase().getAmount());
            taxAmount = taxAmount.add(tax.getTaxAmount().getAmount());

            Money finalTotal = tax.getMode() == TaxMode.INCLUDED
                    ? baseAfterDiscounts
                    : baseAfterDiscounts.add(tax.getTaxAmount());
            finalAmount = finalAmount.add(finalTotal.getAmount());

            lineResults.add(new ProposalCalculationLineResult(
                    item.getLineId(),
                    subtotal,
                    individualDiscount,
                    generalAllocation,
                    tax.getTaxableBase(),
                    tax,
                    finalTotal));
        }

        BigDecimal generalDiscountAmount = calculateGeneralDiscountAmount(
                draft.getItems(),
                draft.getGeneralDiscount(),
                currency).getAmount();

        ProposalTotalsSnapshot totals = new ProposalTotalsSnapshot(
                new Money(subtotalAmount, currency),
                new Money(individualDiscountAmount, currency),
                new Money(generalDiscountAmount, currency),
                new Money(taxableBaseAmount, currency),
                new Money(taxAmount, currency),
                new Money(finalAmount, currency));
        InternalCostBreakdown generalCosts =
                calculateGeneralCosts(draft.getItems(), currency);

        return new ProposalCalculationResult(
                draft.getProposalId(),
                draft.getDraftId(),
                draft.getRevision(),
                lineResults,
                calculateGeneralDiscount(
                        draft.getItems(),
                        draft.getGeneralDiscount(),
                        currency),
                totals,
                generalCosts);
    }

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

    public DiscountSnapshot calculateIndividualDiscount(ProposalDraftItem item) {
        Objects.requireNonNull(item, "item must not be null");
        return calculateIndividualDiscount(
                item,
                calculateLineSubtotal(item));
    }

    public DiscountSnapshot calculateIndividualDiscount(
            ProposalDraftItem item,
            Money subtotal) {
        Objects.requireNonNull(item, "item must not be null");
        Objects.requireNonNull(subtotal, "subtotal must not be null");
        if (subtotal.getAmount().signum() < 0) {
            throw new IllegalArgumentException("subtotal must not be negative");
        }
        if (subtotal.getCurrency()
                != item.getUnitPriceBeforeDiscountsAndTax().getCurrency()) {
            throw new IllegalArgumentException(
                    "Subtotal currency must match the item currency");
        }

        DiscountInput discount = item.getIndividualDiscount();
        if (discount == null) {
            return null;
        }
        if (discount instanceof PercentageDiscountInput percentage) {
            BigDecimal appliedAmount = subtotal.getAmount()
                    .multiply(percentage.getPercentage())
                    .divide(BigDecimal.valueOf(100));
            if (appliedAmount.compareTo(subtotal.getAmount()) > 0) {
                throw new IllegalArgumentException(
                        "Individual discount must not exceed line subtotal");
            }
            return new PercentageDiscountSnapshot(
                    percentage.getPercentage(),
                    new Money(appliedAmount, subtotal.getCurrency()));
        }

        FixedDiscountInput fixed = (FixedDiscountInput) discount;
        if (fixed.getAmount().getCurrency() != subtotal.getCurrency()) {
            throw new IllegalArgumentException(
                    "Discount currency must match the item currency");
        }
        if (fixed.getAmount().getAmount().compareTo(subtotal.getAmount()) > 0) {
            throw new IllegalArgumentException(
                    "Individual discount must not exceed line subtotal");
        }
        return new FixedDiscountSnapshot(
                fixed.getAmount(),
                fixed.getAmount());
    }

    public Money calculateIndividualDiscountAmount(ProposalDraftItem item) {
        Objects.requireNonNull(item, "item must not be null");
        Money subtotal = calculateLineSubtotal(item);
        return calculateIndividualDiscountAmount(item, subtotal);
    }

    public Money calculateIndividualDiscountAmount(
            ProposalDraftItem item,
            Money subtotal) {
        Objects.requireNonNull(item, "item must not be null");
        Objects.requireNonNull(subtotal, "subtotal must not be null");
        DiscountSnapshot discount = calculateIndividualDiscount(item, subtotal);
        if (discount == null) {
            return new Money(BigDecimal.ZERO, subtotal.getCurrency());
        }
        if (discount instanceof PercentageDiscountSnapshot percentage) {
            return percentage.getAppliedAmount();
        }
        return ((FixedDiscountSnapshot) discount).getAppliedAmount();
    }

    public DiscountSnapshot calculateGeneralDiscount(
            List<ProposalDraftItem> items,
            DiscountInput generalDiscount,
            CurrencyCode currency) {
        Objects.requireNonNull(items, "items must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        if (generalDiscount == null) {
            return null;
        }
        Money applied = calculateGeneralDiscountAmount(
                items, generalDiscount, currency);
        if (generalDiscount instanceof PercentageDiscountInput percentage) {
            return new PercentageDiscountSnapshot(
                    percentage.getPercentage(),
                    applied);
        }
        FixedDiscountInput fixed = (FixedDiscountInput) generalDiscount;
        if (fixed.getAmount().getCurrency() != currency) {
            throw new IllegalArgumentException(
                    "General discount currency must match the proposal currency");
        }
        return new FixedDiscountSnapshot(fixed.getAmount(), applied);
    }

    public DiscountSnapshot calculateGeneralDiscount(
            List<ProposalDraftItem> items,
            DiscountInput generalDiscount) {
        Objects.requireNonNull(items, "items must not be null");
        if (items.isEmpty()) {
            if (generalDiscount == null) {
                return null;
            }
            throw new IllegalArgumentException(
                    "Base total is zero for a non-empty general discount");
        }
        CurrencyCode currency = items.get(0)
                .getUnitPriceBeforeDiscountsAndTax().getCurrency();
        return calculateGeneralDiscount(items, generalDiscount, currency);
    }

    public Money calculateGeneralDiscountAmount(
            List<ProposalDraftItem> items,
            DiscountInput generalDiscount,
            CurrencyCode currency) {
        Objects.requireNonNull(items, "items must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        Money baseTotal = calculateGeneralDiscountBaseTotal(items, currency);

        if (generalDiscount == null) {
            return new Money(BigDecimal.ZERO, currency);
        }
        BigDecimal appliedAmount;
        if (generalDiscount instanceof PercentageDiscountInput percentage) {
            appliedAmount = exactDivide(
                    baseTotal.getAmount()
                            .multiply(percentage.getPercentage()),
                    BigDecimal.valueOf(100),
                    "general discount percentage");
        } else {
            FixedDiscountInput fixed = (FixedDiscountInput) generalDiscount;
            if (fixed.getAmount().getCurrency() != currency) {
                throw new IllegalArgumentException(
                        "General discount currency must match the proposal currency");
            }
            appliedAmount = fixed.getAmount().getAmount();
        }

        if (appliedAmount.signum() < 0) {
            throw new IllegalArgumentException(
                    "General discount must not be negative");
        }
        if (appliedAmount.compareTo(baseTotal.getAmount()) > 0) {
            throw new IllegalArgumentException(
                    "General discount must not exceed the available base");
        }
        if (baseTotal.getAmount().signum() == 0
                && appliedAmount.signum() > 0) {
            throw new IllegalArgumentException(
                    "General discount cannot be applied to a zero base");
        }
        return new Money(appliedAmount, currency);
    }

    public Map<ProposalLineId, Money> calculateGeneralDiscountAllocations(
            List<ProposalDraftItem> items,
            DiscountInput generalDiscount,
            CurrencyCode currency) {
        Objects.requireNonNull(items, "items must not be null");
        Map<ProposalLineId, Money> allocations = new LinkedHashMap<>();
        if (items.isEmpty()) {
            if (generalDiscount instanceof PercentageDiscountInput percentage
                    && percentage.getPercentage().signum() > 0) {
                throw new IllegalArgumentException(
                        "General discount cannot be applied to a zero base");
            }
            if (generalDiscount instanceof FixedDiscountInput fixed
                    && fixed.getAmount().getAmount().signum() > 0) {
                throw new IllegalArgumentException(
                        "General discount cannot be applied to a zero base");
            }
            return allocations;
        }
        Objects.requireNonNull(currency, "currency must not be null");

        Money baseTotal = calculateGeneralDiscountBaseTotal(items, currency);
        Money generalDiscountAmount = calculateGeneralDiscountAmount(
                items, generalDiscount, currency);
        if (baseTotal.getAmount().signum() == 0) {
            if (isPositiveGeneralDiscount(generalDiscount)) {
                throw new IllegalArgumentException(
                        "General discount cannot be applied to a zero base");
            }
            for (ProposalDraftItem item : items) {
                allocations.put(
                        item.getLineId(),
                        new Money(BigDecimal.ZERO, currency));
            }
            return allocations;
        }

        Map<ProposalLineId, Money> proportionalAllocations = new LinkedHashMap<>();
        ProposalLineId lastEligibleLineId = null;
        for (ProposalDraftItem item : items) {
            Money base = calculateItemDiscountBase(item);
            if (base.getCurrency() != currency) {
                throw new IllegalArgumentException(
                        "Item base currency must match the proposal currency");
            }
            BigDecimal allocatedAmount;
            if (base.getAmount().signum() == 0) {
                allocatedAmount = BigDecimal.ZERO.setScale(
                        ALLOCATION_PRECISION_SCALE,
                        RoundingMode.UNNECESSARY);
            } else {
                allocatedAmount = divideProportionally(
                        generalDiscountAmount.getAmount(),
                        base.getAmount(),
                        baseTotal.getAmount());
                lastEligibleLineId = item.getLineId();
            }
            proportionalAllocations.put(
                    item.getLineId(),
                    new Money(allocatedAmount, currency));
        }

        if (lastEligibleLineId != null) {
            BigDecimal allocatedTotal = BigDecimal.ZERO.setScale(
                    ALLOCATION_PRECISION_SCALE,
                    RoundingMode.UNNECESSARY);
            for (Money allocation : proportionalAllocations.values()) {
                allocatedTotal = allocatedTotal.add(allocation.getAmount());
            }
            BigDecimal target = generalDiscountAmount.getAmount().setScale(
                    ALLOCATION_PRECISION_SCALE,
                    RoundingMode.UNNECESSARY);
            BigDecimal residual = target.subtract(allocatedTotal);
            Money lastAllocation =
                    proportionalAllocations.get(lastEligibleLineId);
            BigDecimal adjusted = lastAllocation.getAmount().add(residual);
            proportionalAllocations.put(
                    lastEligibleLineId,
                    new Money(adjusted, currency));
        }

        allocations.putAll(proportionalAllocations);

        validateAllocationCurrencies(allocations, currency);
        validateAllocationBases(allocations, items, currency);
        return Map.copyOf(allocations);
    }

    public Map<ProposalLineId, Money> calculateGeneralDiscountAllocations(
            List<ProposalDraftItem> items,
            DiscountInput generalDiscount) {
        Objects.requireNonNull(items, "items must not be null");
        if (items.isEmpty()) {
            return calculateGeneralDiscountAllocations(
                    items, generalDiscount, null);
        }
        CurrencyCode currency = items.get(0)
                .getUnitPriceBeforeDiscountsAndTax().getCurrency();
        return calculateGeneralDiscountAllocations(
                items, generalDiscount, currency);
    }

    private Money calculateGeneralDiscountBaseTotal(
            List<ProposalDraftItem> items,
            CurrencyCode currency) {
        BigDecimal total = BigDecimal.ZERO;
        for (ProposalDraftItem item : items) {
            Objects.requireNonNull(item, "items must not contain null");
            Money base = calculateItemDiscountBase(item);
            if (base.getCurrency() != currency) {
                throw new IllegalArgumentException(
                        "Item base currency must match the proposal currency");
            }
            total = total.add(base.getAmount());
        }
        return new Money(total, currency);
    }

    private Money calculateItemDiscountBase(ProposalDraftItem item) {
        Money subtotal = calculateLineSubtotal(item);
        Money individualDiscount = calculateIndividualDiscountAmount(
                item, subtotal);
        return subtotal.subtract(individualDiscount);
    }

    private static BigDecimal exactDivide(
            BigDecimal dividend,
            BigDecimal divisor,
            String operation) {
        if (divisor.signum() == 0) {
            throw new IllegalArgumentException(
                    operation + " cannot divide by zero");
        }
        try {
            return dividend.divide(divisor);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    operation + " requires a non-terminating division "
                            + "and premature rounding is not allowed",
                    exception);
        }
    }

    private static BigDecimal divideProportionally(
            BigDecimal generalDiscountAmount,
            BigDecimal itemBase,
            BigDecimal baseTotal) {
        if (baseTotal.signum() == 0) {
            throw new IllegalArgumentException(
                    "General discount allocation cannot divide by zero");
        }
        BigDecimal dividend = generalDiscountAmount.multiply(itemBase);
        try {
            return dividend.divide(baseTotal);
        } catch (ArithmeticException ignored) {
            return dividend.divide(
                    baseTotal,
                    ALLOCATION_PRECISION_SCALE,
                    RoundingMode.HALF_UP);
        }
    }

    private static Money calculateAppliedDiscountAmount(
            DiscountSnapshot discount,
            Money empty) {
        if (discount == null) {
            return empty;
        }
        if (discount instanceof PercentageDiscountSnapshot percentage) {
            return percentage.getAppliedAmount();
        }
        return ((FixedDiscountSnapshot) discount).getAppliedAmount();
    }

    private static TaxSnapshot calculateTax(
            TaxInput taxInput,
            Money baseAfterDiscounts) {
        Objects.requireNonNull(taxInput, "taxInput must not be null");
        BigDecimal rate = taxInput.getRate();
        if (taxInput.getMode() == TaxMode.EXCLUDED) {
            BigDecimal taxAmount = baseAfterDiscounts.getAmount()
                    .multiply(rate)
                    .divide(BigDecimal.valueOf(100));
            return new TaxSnapshot(
                    TaxMode.EXCLUDED,
                    rate,
                    baseAfterDiscounts,
                    new Money(taxAmount, baseAfterDiscounts.getCurrency()));
        }

        BigDecimal divisor = BigDecimal.ONE.add(
                rate.divide(BigDecimal.valueOf(100)));
        BigDecimal taxableBaseAmount;
        try {
            taxableBaseAmount = baseAfterDiscounts.getAmount().divide(divisor);
        } catch (ArithmeticException ignored) {
            taxableBaseAmount = baseAfterDiscounts.getAmount().divide(
                    divisor,
                    ALLOCATION_PRECISION_SCALE,
                    RoundingMode.HALF_UP);
        }
        BigDecimal taxAmount = baseAfterDiscounts.getAmount()
                .subtract(taxableBaseAmount);
        return new TaxSnapshot(
                TaxMode.INCLUDED,
                rate,
                new Money(taxableBaseAmount, baseAfterDiscounts.getCurrency()),
                new Money(taxAmount, baseAfterDiscounts.getCurrency()));
    }

    private static InternalCostBreakdown calculateGeneralCosts(
            List<ProposalDraftItem> items,
            CurrencyCode currency) {
        BigDecimal materials = BigDecimal.ZERO;
        BigDecimal edgeBanding = BigDecimal.ZERO;
        BigDecimal hardware = BigDecimal.ZERO;
        BigDecimal labor = BigDecimal.ZERO;
        BigDecimal machines = BigDecimal.ZERO;
        BigDecimal extras = BigDecimal.ZERO;

        for (ProposalDraftItem item : items) {
            InternalCostBreakdown costs = item.getDirectCosts();
            if (costs == null) {
                continue;
            }
            if (costs.getMaterials().getCurrency() != currency
                    || costs.getEdgeBanding().getCurrency() != currency
                    || costs.getHardware().getCurrency() != currency
                    || costs.getLabor().getCurrency() != currency
                    || costs.getMachines().getCurrency() != currency
                    || costs.getExtras().getCurrency() != currency) {
                throw new IllegalArgumentException(
                        "Direct cost values must use proposal currency");
            }
            materials = materials.add(costs.getMaterials().getAmount());
            edgeBanding = edgeBanding.add(costs.getEdgeBanding().getAmount());
            hardware = hardware.add(costs.getHardware().getAmount());
            labor = labor.add(costs.getLabor().getAmount());
            machines = machines.add(costs.getMachines().getAmount());
            extras = extras.add(costs.getExtras().getAmount());
        }

        boolean hasCosts = false;
        for (ProposalDraftItem item : items) {
            if (item.getDirectCosts() != null) {
                hasCosts = true;
                break;
            }
        }
        if (!hasCosts) {
            return null;
        }
        return new InternalCostBreakdown(
                new Money(materials, currency),
                new Money(edgeBanding, currency),
                new Money(hardware, currency),
                new Money(labor, currency),
                new Money(machines, currency),
                new Money(extras, currency));
    }

    private static void validateAllocationCurrencies(
            Map<ProposalLineId, Money> allocations,
            CurrencyCode currency) {
        for (Money allocation : allocations.values()) {
            if (allocation.getCurrency() != currency) {
                throw new IllegalArgumentException(
                        "General discount allocations must use proposal currency");
            }
        }
    }

    private void validateAllocationBases(
            Map<ProposalLineId, Money> allocations,
            List<ProposalDraftItem> items,
            CurrencyCode currency) {
        for (ProposalDraftItem item : items) {
            Money base = calculateItemDiscountBase(item);
            Money allocation = allocations.get(item.getLineId());
            if (allocation == null) {
                throw new IllegalArgumentException(
                        "General discount allocation is missing a draft line");
            }
            if (allocation.getAmount().signum() < 0) {
                throw new IllegalArgumentException(
                        "General discount allocation must not be negative");
            }
            if (allocation.getAmount().compareTo(base.getAmount()) > 0) {
                throw new IllegalArgumentException(
                        "General discount allocation must not exceed item base");
            }
            if (allocation.getCurrency() != currency) {
                throw new IllegalArgumentException(
                        "General discount allocations must use proposal currency");
            }
        }
    }

    private static boolean isPositiveGeneralDiscount(
            DiscountInput generalDiscount) {
        if (generalDiscount instanceof PercentageDiscountInput percentage) {
            return percentage.getPercentage().signum() > 0;
        }
        if (generalDiscount instanceof FixedDiscountInput fixed) {
            return fixed.getAmount().getAmount().signum() > 0;
        }
        return false;
    }
}

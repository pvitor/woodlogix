package com.woodlogix.server.api.mapper;

import com.woodlogix.application.proposal.CreateProposalInput;
import com.woodlogix.application.proposal.ProposalRecord;
import com.woodlogix.application.proposal.ProposalSummaryRow;
import com.woodlogix.core.enums.CurrencyCode;
import com.woodlogix.core.model.CatalogReference;
import com.woodlogix.core.model.CatalogType;
import com.woodlogix.core.model.CommercialTermsDraft;
import com.woodlogix.core.model.ContactSnapshot;
import com.woodlogix.core.model.CustomerSnapshot;
import com.woodlogix.core.model.DiscountInput;
import com.woodlogix.core.model.FixedDiscountInput;
import com.woodlogix.core.model.InstallationTerms;
import com.woodlogix.core.model.InternalCostBreakdown;
import com.woodlogix.core.model.LeadTime;
import com.woodlogix.core.model.ManualConversion;
import com.woodlogix.core.model.Money;
import com.woodlogix.core.model.PaymentTerms;
import com.woodlogix.core.model.PercentageDiscountInput;
import com.woodlogix.core.model.Proposal;
import com.woodlogix.core.model.ProposalDraft;
import com.woodlogix.core.model.ProposalDraftItem;
import com.woodlogix.core.model.ProposalLineId;
import com.woodlogix.core.model.RecipientSnapshot;
import com.woodlogix.core.model.SalesProjectId;
import com.woodlogix.core.model.TaxInput;
import com.woodlogix.core.model.TaxMode;
import com.woodlogix.core.model.TransportTerms;
import com.woodlogix.core.model.UnitOfMeasure;
import com.woodlogix.core.model.ValidityPeriod;
import com.woodlogix.server.api.dto.ProposalCreateRequest;
import com.woodlogix.server.api.dto.ProposalResponse;
import com.woodlogix.server.api.dto.ProposalSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

import java.util.ArrayList;
import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ProposalMapper {
    default CreateProposalInput toInput(ProposalCreateRequest request) {
        RecipientSnapshot recipient = toRecipient(request.recipient());
        return new CreateProposalInput(
                new SalesProjectId(request.salesProjectId()),
                recipient,
                request.currency(),
                request.conversionUyuPerUsd() == null
                        ? null
                        : new ManualConversion(request.conversionUyuPerUsd()),
                toDraftItems(request.items(), request.currency()),
                toDiscount(request.generalDiscount()),
                ValidityPeriod.of(request.validityDays()),
                toCommercialTerms(request.commercialTerms()));
    }

    default ProposalResponse toResponse(ProposalRecord record) {
        Proposal proposal = record.proposal();
        ProposalDraft draft = proposal.getCurrentDraft();
        if (draft == null) {
            throw new IllegalArgumentException(
                    "Proposal response requires an editable current draft");
        }
        return new ProposalResponse(
                proposal.getProposalId().getValue(),
                proposal.getSalesProjectId().getValue(),
                record.persistenceVersion(),
                toDraftResponse(draft));
    }

    default ProposalSummaryResponse toSummaryResponse(ProposalSummaryRow row) {
        return new ProposalSummaryResponse(
                row.proposalId().getValue(),
                row.salesProjectId().getValue());
    }

    default List<ProposalSummaryResponse> toSummaryResponses(
            List<ProposalSummaryRow> rows) {
        List<ProposalSummaryResponse> responses = new ArrayList<>(rows.size());
        for (ProposalSummaryRow row : rows) {
            responses.add(toSummaryResponse(row));
        }
        return responses;
    }

    private ProposalResponse.DraftResponse toDraftResponse(ProposalDraft draft) {
        return new ProposalResponse.DraftResponse(
                draft.getDraftId().getValue(),
                draft.getRevision().getValue(),
                draft.getStatus(),
                new ProposalResponse.CustomerResponse(
                        draft.getCustomer().getCustomerId(),
                        draft.getCustomer().getDisplayName()),
                toRecipientRequest(draft.getRecipient()),
                draft.getCurrency(),
                draft.getConversion() == null
                        ? null
                        : draft.getConversion().getUyuPerUsd(),
                toItemRequests(draft.getItems()),
                toDiscountRequest(draft.getGeneralDiscount()),
                draft.getValidityPeriod().getDays(),
                toCommercialTermsRequest(draft.getCommercialTerms()));
    }

    private List<ProposalDraftItem> toDraftItems(
            List<ProposalCreateRequest.DraftItemRequest> requests,
            CurrencyCode currency) {
        List<ProposalDraftItem> items = new ArrayList<>(requests.size());
        for (ProposalCreateRequest.DraftItemRequest request : requests) {
            if (request.unitPriceCurrency() != currency) {
                throw new IllegalArgumentException(
                        "Draft item values must use draft currency");
            }
            items.add(new ProposalDraftItem(
                    new ProposalLineId(request.lineId()),
                    request.description(),
                    request.quantity(),
                    new UnitOfMeasure(request.unitCode()),
                    new Money(request.unitPriceAmount(), request.unitPriceCurrency()),
                    toDiscount(request.individualDiscount()),
                    new TaxInput(
                            TaxMode.valueOf(request.tax().mode()),
                            request.tax().rate()),
                    toCatalogReference(request.catalogReference()),
                    toInternalCosts(request.directCosts())));
        }
        return items;
    }

    private static RecipientSnapshot toRecipient(
            ProposalCreateRequest.RecipientRequest request) {
        if (request == null) {
            return null;
        }
        ProposalCreateRequest.ContactRequest contact = request.contact();
        return new RecipientSnapshot(
                request.displayName(),
                contact == null
                        ? null
                        : new ContactSnapshot(
                                contact.displayName(),
                                contact.phone(),
                                contact.email()));
    }

    private static ProposalCreateRequest.RecipientRequest toRecipientRequest(
            RecipientSnapshot recipient) {
        if (recipient == null) {
            return null;
        }
        ProposalCreateRequest.ContactRequest contact = recipient.getContact() == null
                ? null
                : new ProposalCreateRequest.ContactRequest(
                        recipient.getContact().getDisplayName(),
                        recipient.getContact().getPhone(),
                        recipient.getContact().getEmail());
        return new ProposalCreateRequest.RecipientRequest(
                recipient.getDisplayName(),
                contact);
    }

    private static DiscountInput toDiscount(
            ProposalCreateRequest.DiscountRequest request) {
        if (request == null) {
            return null;
        }
        return switch (request.type().toUpperCase()) {
            case "PERCENTAGE" -> new PercentageDiscountInput(request.percentage());
            case "FIXED" -> new FixedDiscountInput(
                    new Money(request.amount(), request.currency()));
            default -> throw new IllegalArgumentException(
                    "Unknown discount type");
        };
    }

    private static ProposalCreateRequest.DiscountRequest toDiscountRequest(
            DiscountInput discount) {
        if (discount == null) {
            return null;
        }
        if (discount instanceof PercentageDiscountInput percentage) {
            return new ProposalCreateRequest.DiscountRequest(
                    "PERCENTAGE",
                    percentage.getPercentage(),
                    null,
                    null);
        }
        FixedDiscountInput fixed = (FixedDiscountInput) discount;
        return new ProposalCreateRequest.DiscountRequest(
                "FIXED",
                null,
                fixed.getAmount().getAmount(),
                fixed.getAmount().getCurrency());
    }

    private static CatalogReference toCatalogReference(
            ProposalCreateRequest.CatalogReferenceRequest request) {
        if (request == null) {
            return null;
        }
        return new CatalogReference(
                CatalogType.valueOf(request.type()),
                request.id());
    }

    private static ProposalCreateRequest.CatalogReferenceRequest toCatalogReferenceRequest(
            CatalogReference reference) {
        if (reference == null) {
            return null;
        }
        return new ProposalCreateRequest.CatalogReferenceRequest(
                reference.getCatalogType().name(),
                reference.getCatalogId());
    }

    private static InternalCostBreakdown toInternalCosts(
            ProposalCreateRequest.InternalCostsRequest request) {
        if (request == null) {
            return null;
        }
        return new InternalCostBreakdown(
                toMoney(request.materials()),
                toMoney(request.edgeBanding()),
                toMoney(request.hardware()),
                toMoney(request.labor()),
                toMoney(request.machines()),
                toMoney(request.extras()));
    }

    private static ProposalCreateRequest.InternalCostsRequest toInternalCostsRequest(
            InternalCostBreakdown costs) {
        if (costs == null) {
            return null;
        }
        return new ProposalCreateRequest.InternalCostsRequest(
                toMoneyRequest(costs.getMaterials()),
                toMoneyRequest(costs.getEdgeBanding()),
                toMoneyRequest(costs.getHardware()),
                toMoneyRequest(costs.getLabor()),
                toMoneyRequest(costs.getMachines()),
                toMoneyRequest(costs.getExtras()));
    }

    private static Money toMoney(
            ProposalCreateRequest.MoneyRequest request) {
        return new Money(request.amount(), request.currency());
    }

    private static ProposalCreateRequest.MoneyRequest toMoneyRequest(Money money) {
        return new ProposalCreateRequest.MoneyRequest(
                money.getAmount(),
                money.getCurrency());
    }

    private static CommercialTermsDraft toCommercialTerms(
            ProposalCreateRequest.CommercialTermsRequest request) {
        return new CommercialTermsDraft(
                new PaymentTerms(request.paymentTerms()),
                request.leadTime() == null
                        ? null
                        : new LeadTime(request.leadTime()),
                request.transportTerms() == null
                        ? null
                        : new TransportTerms(request.transportTerms()),
                request.installationTerms() == null
                        ? null
                        : new InstallationTerms(request.installationTerms()),
                request.notes());
    }

    private static ProposalCreateRequest.CommercialTermsRequest toCommercialTermsRequest(
            CommercialTermsDraft terms) {
        return new ProposalCreateRequest.CommercialTermsRequest(
                terms.getPaymentTerms().getDescription(),
                terms.getLeadTime() == null
                        ? null
                        : terms.getLeadTime().getDescription(),
                terms.getTransportTerms() == null
                        ? null
                        : terms.getTransportTerms().getDescription(),
                terms.getInstallationTerms() == null
                        ? null
                        : terms.getInstallationTerms().getDescription(),
                terms.getNotes());
    }

    private static List<ProposalCreateRequest.DraftItemRequest> toItemRequests(
            List<ProposalDraftItem> items) {
        List<ProposalCreateRequest.DraftItemRequest> requests =
                new ArrayList<>(items.size());
        for (ProposalDraftItem item : items) {
            requests.add(new ProposalCreateRequest.DraftItemRequest(
                    item.getLineId().getValue(),
                    item.getDescription(),
                    item.getQuantity(),
                    item.getUnit().getCode(),
                    item.getUnitPriceBeforeDiscountsAndTax().getAmount(),
                    item.getUnitPriceBeforeDiscountsAndTax().getCurrency(),
                    toDiscountRequest(item.getIndividualDiscount()),
                    new ProposalCreateRequest.TaxRequest(
                            item.getTax().getMode().name(),
                            item.getTax().getRate()),
                    toCatalogReferenceRequest(item.getCatalogReference()),
                    toInternalCostsRequest(item.getDirectCosts())));
        }
        return requests;
    }
}

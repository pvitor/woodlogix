package com.woodlogix.desktop.api.dto;

import com.woodlogix.core.enums.CurrencyCode;
import com.woodlogix.core.model.ProposalDraftStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public record ProposalResponse(
        String id,
        String salesProjectId,
        long persistenceVersion,
        DraftResponse draft
) {
    public ProposalResponse {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(salesProjectId, "salesProjectId must not be null");
        Objects.requireNonNull(draft, "draft must not be null");
    }

    public record DraftResponse(
            String id,
            long revision,
            ProposalDraftStatus status,
            CustomerResponse customer,
            ProposalCreateRequest.RecipientRequest recipient,
            CurrencyCode currency,
            BigDecimal conversionUyuPerUsd,
            List<ProposalCreateRequest.DraftItemRequest> items,
            ProposalCreateRequest.DiscountRequest generalDiscount,
            int validityDays,
            ProposalCreateRequest.CommercialTermsRequest commercialTerms
    ) {
        public DraftResponse {
            Objects.requireNonNull(id, "draft id must not be null");
            items = List.copyOf(Objects.requireNonNull(items, "items must not be null"));
            Objects.requireNonNull(status, "status must not be null");
        }
    }

    public record CustomerResponse(
            String id,
            String displayName
    ) {
    }
}

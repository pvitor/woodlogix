package com.woodlogix.desktop.service;

import com.woodlogix.application.proposal.CreateProposalInput;
import com.woodlogix.application.proposal.ProposalRecord;
import com.woodlogix.application.proposal.ProposalSummaryRow;
import com.woodlogix.core.enums.CurrencyCode;
import com.woodlogix.core.model.CommercialTermsDraft;
import com.woodlogix.core.model.PaymentTerms;
import com.woodlogix.core.model.SalesProjectId;
import com.woodlogix.core.model.ValidityPeriod;
import com.woodlogix.desktop.api.client.ProposalApiClient;
import com.woodlogix.desktop.api.dto.ProposalCreateRequest;
import com.woodlogix.desktop.api.mapper.ProposalMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoteProposalServiceTest {
    private final ProposalApiClient client = mock(ProposalApiClient.class);
    private final ProposalMapper mapper = new ProposalMapper();
    private final RemoteProposalService service =
            new RemoteProposalService(client, mapper);

    @Test
    void delegatesProposalOperations() {
        CreateProposalInput input = new CreateProposalInput(
                new SalesProjectId("project-1"),
                null,
                CurrencyCode.USD,
                null,
                List.of(),
                null,
                ValidityPeriod.of(30),
                new CommercialTermsDraft(
                        new PaymentTerms("Net 30"),
                        null,
                        null,
                        null,
                        null));

        com.woodlogix.desktop.api.dto.ProposalResponse response =
                new com.woodlogix.desktop.api.dto.ProposalResponse(
                        "PROP-2026-0001",
                        "project-1",
                        0,
                        new com.woodlogix.desktop.api.dto.ProposalResponse.DraftResponse(
                                "draft-1",
                                1,
                                com.woodlogix.core.model.ProposalDraftStatus.EDITABLE,
                                new com.woodlogix.desktop.api.dto.ProposalResponse.CustomerResponse(
                                        "customer-1", "Customer"),
                                null,
                                CurrencyCode.USD,
                                null,
                                List.of(),
                                null,
                                30,
                                new ProposalCreateRequest.CommercialTermsRequest(
                                        "Net 30", null, null, null, null)));

        when(client.create(mapper.toRequest(input))).thenReturn(response);
        when(client.findById("PROP-2026-0001")).thenReturn(response);
        when(client.findAllBySalesProjectId("project-1"))
                .thenReturn(List.of(
                        new com.woodlogix.desktop.api.dto.ProposalSummaryResponse(
                                "PROP-2026-0001", "project-1")));

        ProposalRecord created = service.create(input);
        assertEquals("PROP-2026-0001",
                created.proposal().getProposalId().getValue());
        assertEquals("PROP-2026-0001",
                service.findById(created.proposal().getProposalId())
                        .proposal().getProposalId().getValue());
        List<ProposalSummaryRow> summaries =
                service.findAllBySalesProjectId(new SalesProjectId("project-1"));
        assertEquals("PROP-2026-0001",
                summaries.get(0).proposalId().getValue());

        verify(client).create(mapper.toRequest(input));
        verify(client).findById("PROP-2026-0001");
        verify(client).findAllBySalesProjectId("project-1");
    }

    @Test
    void preservesClientFailures() {
        RuntimeException failure = new RuntimeException("transport failure");
        com.woodlogix.core.model.ProposalId id =
                new com.woodlogix.core.model.ProposalId("PROP-2026-0001");
        when(client.findById("PROP-2026-0001")).thenThrow(failure);

        assertSame(failure, assertThrows(RuntimeException.class,
                () -> service.findById(id)));
    }
}

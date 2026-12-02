package com.woodlogix.desktop.service;

import com.woodlogix.application.proposal.CreateProposalInput;
import com.woodlogix.application.proposal.ProposalRecord;
import com.woodlogix.application.proposal.ProposalSummaryRow;
import com.woodlogix.core.model.ProposalId;
import com.woodlogix.core.model.SalesProjectId;
import com.woodlogix.desktop.api.client.ProposalApiClient;
import com.woodlogix.desktop.api.mapper.ProposalMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class RemoteProposalService {
    private final ProposalApiClient client;
    private final ProposalMapper mapper;

    public RemoteProposalService(
            ProposalApiClient client,
            ProposalMapper mapper) {
        this.client = Objects.requireNonNull(client, "client must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    public ProposalRecord create(CreateProposalInput input) {
        Objects.requireNonNull(input, "input must not be null");
        return mapper.toRecord(client.create(mapper.toRequest(input)));
    }

    public ProposalRecord findById(ProposalId proposalId) {
        Objects.requireNonNull(proposalId, "proposalId must not be null");
        return mapper.toRecord(client.findById(proposalId.getValue()));
    }

    public List<ProposalSummaryRow> findAllBySalesProjectId(
            SalesProjectId salesProjectId) {
        Objects.requireNonNull(
                salesProjectId, "salesProjectId must not be null");
        return mapper.toSummaryRows(
                client.findAllBySalesProjectId(salesProjectId.getValue()));
    }
}

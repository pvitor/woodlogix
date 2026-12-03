package com.woodlogix.application.proposal;

import com.woodlogix.application.transaction.TransactionPort;
import com.woodlogix.core.model.Proposal;
import com.woodlogix.core.model.ProposalDraft;
import com.woodlogix.core.model.ProposalDraftId;
import com.woodlogix.core.model.ProposalDraftStatus;
import com.woodlogix.core.model.ProposalId;
import com.woodlogix.core.model.SalesProjectId;
import com.woodlogix.core.model.ProposalCalculationResult;
import com.woodlogix.core.service.ProposalCommercialCalculator;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ProposalManagement {
    private final ProposalPersistencePort proposals;
    private final ProposalProjectPort projects;
    private final TransactionPort transactions;
    private final Clock clock;
    private final ProposalCommercialCalculator calculator;

    public ProposalManagement(
            ProposalPersistencePort proposals,
            ProposalProjectPort projects,
            TransactionPort transactions,
            Clock clock) {
        this(proposals, projects, transactions, clock, new ProposalCommercialCalculator());
    }

    public ProposalManagement(
            ProposalPersistencePort proposals,
            ProposalProjectPort projects,
            TransactionPort transactions,
            Clock clock,
            ProposalCommercialCalculator calculator) {
        this.proposals = Objects.requireNonNull(proposals);
        this.projects = Objects.requireNonNull(projects);
        this.transactions = Objects.requireNonNull(transactions);
        this.clock = Objects.requireNonNull(clock);
        this.calculator = Objects.requireNonNull(calculator);
    }

    public ProposalRecord create(CreateProposalInput input) {
        Objects.requireNonNull(input, "input must not be null");
        return transactions.executeWithResult(() -> {
            ProposalId proposalId = proposals.reserveNextId(LocalDate.now(clock).getYear());
            ProposalProjectReference project = projects.findById(input.salesProjectId())
                    .orElseThrow(SalesProjectNotFoundException::new);
            if (!project.salesProjectId().equals(input.salesProjectId())) {
                throw new IllegalArgumentException("Project reference does not match input");
            }

            ProposalDraft draft = new ProposalDraft(
                    new ProposalDraftId(UUID.randomUUID().toString()),
                    proposalId,
                    project.salesProjectId(),
                    null,
                    ProposalDraftStatus.EDITABLE,
                    project.customer(),
                    input.recipient(),
                    input.currency(),
                    input.conversion(),
                    input.items(),
                    input.generalDiscount(),
                    input.validityPeriod(),
                    input.commercialTerms());
            Proposal proposal = new Proposal(proposalId, project.salesProjectId(), draft);
            return proposals.saveNew(proposal);
        });
    }

    public ProposalRecord findById(ProposalId proposalId) {
        Objects.requireNonNull(proposalId, "proposalId must not be null");
        return transactions.executeReadOnly(() -> proposals.findById(proposalId)
                .orElseThrow(ProposalNotFoundException::new));
    }

    public ProposalCalculationResult calculate(ProposalId proposalId) {
        Objects.requireNonNull(proposalId, "proposalId must not be null");
        return transactions.executeReadOnly(() -> {
            ProposalRecord record = proposals.findById(proposalId)
                    .orElseThrow(ProposalNotFoundException::new);
            ProposalDraft draft = record.proposal().getCurrentDraft();
            if (draft == null) {
                throw new IllegalStateException("Proposal has no current draft");
            }
            return calculator.calculate(draft);
        });
    }

    public List<ProposalSummaryRow> findAllBySalesProjectId(
            SalesProjectId salesProjectId) {
        Objects.requireNonNull(salesProjectId, "salesProjectId must not be null");
        return transactions.executeReadOnly(
                () -> proposals.findAllBySalesProjectId(salesProjectId));
    }
}

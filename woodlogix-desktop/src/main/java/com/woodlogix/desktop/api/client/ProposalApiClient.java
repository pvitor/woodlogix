package com.woodlogix.desktop.api.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.woodlogix.desktop.api.dto.ProposalCreateRequest;
import com.woodlogix.desktop.api.dto.ProposalResponse;
import com.woodlogix.desktop.api.dto.ProposalSummaryResponse;

import java.util.List;
import java.util.Objects;

public final class ProposalApiClient {
    private static final TypeReference<ProposalResponse> PROPOSAL =
            new TypeReference<>() {
            };
    private static final TypeReference<List<ProposalSummaryResponse>> PROPOSAL_LIST =
            new TypeReference<>() {
            };

    private final ApiHttpClient httpClient;

    public ProposalApiClient(ApiHttpClient httpClient) {
        this.httpClient = Objects.requireNonNull(
                httpClient, "httpClient must not be null");
    }

    public ProposalResponse create(ProposalCreateRequest request) {
        return httpClient.post("proposals", request, PROPOSAL);
    }

    public ProposalResponse findById(String id) {
        return httpClient.get(
                ApiUri.path("proposals/{segment}", id),
                PROPOSAL);
    }

    public List<ProposalSummaryResponse> findAllBySalesProjectId(
            String projectId) {
        return httpClient.get(
                ApiUri.path(
                        "sales-projects/{segment}/proposals",
                        projectId),
                PROPOSAL_LIST);
    }
}

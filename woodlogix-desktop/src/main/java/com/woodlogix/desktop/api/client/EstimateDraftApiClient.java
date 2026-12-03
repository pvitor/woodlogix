package com.woodlogix.desktop.api.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.woodlogix.desktop.api.dto.ActiveDraftResponse;
import com.woodlogix.desktop.api.dto.EstimateDraftDto;

import java.util.Objects;

public final class EstimateDraftApiClient {
    private static final TypeReference<ActiveDraftResponse> ACTIVE_DRAFT =
            new TypeReference<>() {
            };

    private final ApiHttpClient httpClient;

    public EstimateDraftApiClient(ApiHttpClient httpClient) {
        this.httpClient = Objects.requireNonNull(
                httpClient, "httpClient must not be null");
    }

    public ActiveDraftResponse findActiveDraft() {
        return httpClient.get("active-draft", ACTIVE_DRAFT);
    }

    public ActiveDraftResponse saveActiveDraft(EstimateDraftDto request) {
        return httpClient.put("active-draft", request, ACTIVE_DRAFT);
    }
}

package com.woodlogix.desktop.api.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.woodlogix.desktop.api.dto.StandaloneEstimateRequest;
import com.woodlogix.desktop.api.dto.StandaloneEstimateResponse;

import java.util.List;
import java.util.Objects;

public final class StandaloneEstimateApiClient {
    private static final String BASE_PATH = "standalone-estimates";
    private static final TypeReference<StandaloneEstimateResponse> ESTIMATE =
            new TypeReference<>() {
            };
    private static final TypeReference<List<StandaloneEstimateResponse>> ESTIMATE_LIST =
            new TypeReference<>() {
            };

    private final ApiHttpClient httpClient;

    public StandaloneEstimateApiClient(ApiHttpClient httpClient) {
        this.httpClient = Objects.requireNonNull(
                httpClient, "httpClient must not be null");
    }

    public StandaloneEstimateResponse create(StandaloneEstimateRequest request) {
        return httpClient.post(BASE_PATH, request, ESTIMATE);
    }

    public List<StandaloneEstimateResponse> findAllValid() {
        return httpClient.get(BASE_PATH, ESTIMATE_LIST);
    }

    public StandaloneEstimateResponse findById(String id) {
        return httpClient.get(
                ApiUri.path(BASE_PATH + "/{segment}", id),
                ESTIMATE);
    }

    public StandaloneEstimateResponse update(
            String id,
            StandaloneEstimateRequest request
    ) {
        return httpClient.put(
                ApiUri.path(BASE_PATH + "/{segment}", id),
                request,
                ESTIMATE);
    }

    public void delete(String id) {
        httpClient.delete(ApiUri.path(BASE_PATH + "/{segment}", id));
    }
}

package com.woodlogix.desktop.api.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.woodlogix.desktop.api.dto.Balcao01CommercialCompositionRequest;
import com.woodlogix.desktop.api.dto.Balcao01CommercialCompositionResponse;

import java.util.Objects;

public final class Balcao01CommercialCompositionApiClient {
    private static final TypeReference<Balcao01CommercialCompositionResponse> RESPONSE =
            new TypeReference<>() {
            };

    private final ApiHttpClient httpClient;

    public Balcao01CommercialCompositionApiClient(ApiHttpClient httpClient) {
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient must not be null");
    }

    public Balcao01CommercialCompositionResponse calculate(
            Balcao01CommercialCompositionRequest request) {
        return httpClient.post("furniture/balcao-01/commercial-composition", request, RESPONSE);
    }
}

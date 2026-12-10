package com.woodlogix.desktop.service;

import com.woodlogix.desktop.api.client.EstimateDraftApiClient;
import com.woodlogix.desktop.api.mapper.EstimateDraftMapper;
import org.springframework.validation.annotation.Validated;

import java.util.Objects;
import java.util.Optional;

@Validated
public class RemoteEstimateDraftService {
    private final EstimateDraftApiClient client;
    private final EstimateDraftMapper mapper;

    public RemoteEstimateDraftService(
            EstimateDraftApiClient client,
            EstimateDraftMapper mapper
    ) {
        this.client = Objects.requireNonNull(client, "client must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    public void saveActiveDraft(EstimateDraftData data) {
        Objects.requireNonNull(data, "data must not be null");
        client.saveActiveDraft(mapper.toRequest(data));
    }

    public Optional<EstimateDraftData> findActiveDraft() {
        return mapper.toActiveDraftData(client.findActiveDraft());
    }
}

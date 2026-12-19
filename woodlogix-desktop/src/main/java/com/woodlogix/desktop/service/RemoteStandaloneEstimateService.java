package com.woodlogix.desktop.service;

import com.woodlogix.desktop.api.client.StandaloneEstimateApiClient;
import com.woodlogix.desktop.api.mapper.StandaloneEstimateMapper;

import java.util.List;
import java.util.Objects;

public class RemoteStandaloneEstimateService {
    private final StandaloneEstimateApiClient client;
    private final StandaloneEstimateMapper mapper;

    public RemoteStandaloneEstimateService(
            StandaloneEstimateApiClient client,
            StandaloneEstimateMapper mapper
    ) {
        this.client = Objects.requireNonNull(client, "client must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    public StandaloneEstimateData create(StandaloneEstimateData data) {
        Objects.requireNonNull(data, "data must not be null");
        return mapper.toData(client.create(mapper.toRequest(data)));
    }

    public List<StandaloneEstimateData> findAllValid() {
        return mapper.toData(client.findAllValid());
    }

    public StandaloneEstimateData findById(String id) {
        Objects.requireNonNull(id, "id must not be null");
        return mapper.toData(client.findById(id));
    }

    public StandaloneEstimateData update(String id, StandaloneEstimateData data) {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(data, "data must not be null");
        return mapper.toData(client.update(id, mapper.toRequest(data)));
    }

    public void delete(String id) {
        Objects.requireNonNull(id, "id must not be null");
        client.delete(id);
    }
}

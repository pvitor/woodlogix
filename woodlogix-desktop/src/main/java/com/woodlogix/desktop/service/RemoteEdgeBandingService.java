package com.woodlogix.desktop.service;

import com.woodlogix.application.edgebanding.EdgeBandingRow;
import com.woodlogix.desktop.api.client.EdgeBandingApiClient;
import com.woodlogix.desktop.api.mapper.EdgeBandingMapper;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Objects;

@Service
@Validated
public class RemoteEdgeBandingService {
    private final EdgeBandingApiClient client;
    private final EdgeBandingMapper mapper;

    public RemoteEdgeBandingService(
            EdgeBandingApiClient client,
            EdgeBandingMapper mapper
    ) {
        this.client = Objects.requireNonNull(client, "client must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    public EdgeBandingRow create(EdgeBandingData data) {
        Objects.requireNonNull(data, "data must not be null");
        return mapper.toRow(client.create(mapper.toRequest(data)));
    }

    public EdgeBandingRow update(String id, EdgeBandingData data) {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(data, "data must not be null");
        return mapper.toRow(client.update(id, mapper.toRequest(data)));
    }

    public void delete(String id) {
        Objects.requireNonNull(id, "id must not be null");
        client.delete(id);
    }

    public List<EdgeBandingRow> findAll() {
        return mapper.toRows(client.findAll());
    }
}

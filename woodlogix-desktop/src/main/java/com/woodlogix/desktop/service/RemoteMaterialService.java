package com.woodlogix.desktop.service;

import com.woodlogix.application.material.MaterialRow;
import com.woodlogix.desktop.api.client.MaterialApiClient;
import com.woodlogix.desktop.api.mapper.MaterialMapper;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Objects;

@Service
@Validated
public class RemoteMaterialService {
    private final MaterialApiClient client;
    private final MaterialMapper mapper;

    public RemoteMaterialService(MaterialApiClient client, MaterialMapper mapper) {
        this.client = Objects.requireNonNull(client, "client must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    public MaterialRow create(MaterialData data) {
        Objects.requireNonNull(data, "data must not be null");
        return mapper.toRow(client.create(mapper.toRequest(data)));
    }

    public MaterialRow update(String id, MaterialData data) {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(data, "data must not be null");
        return mapper.toRow(client.update(id, mapper.toRequest(data)));
    }

    public void delete(String id) {
        Objects.requireNonNull(id, "id must not be null");
        client.delete(id);
    }

    public List<MaterialRow> findAll() {
        return mapper.toRows(client.findAll());
    }
}

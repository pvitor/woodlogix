package com.woodlogix.desktop.service;

import com.woodlogix.application.hardware.HardwareRow;
import com.woodlogix.desktop.api.client.HardwareApiClient;
import com.woodlogix.desktop.api.mapper.HardwareMapper;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Objects;

@Service
@Validated
public class RemoteHardwareService {
    private final HardwareApiClient client;
    private final HardwareMapper mapper;

    public RemoteHardwareService(HardwareApiClient client, HardwareMapper mapper) {
        this.client = Objects.requireNonNull(client, "client must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    public HardwareRow create(HardwareData data) {
        Objects.requireNonNull(data, "data must not be null");
        return mapper.toRow(client.create(mapper.toRequest(data)));
    }

    public HardwareRow update(String id, HardwareData data) {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(data, "data must not be null");
        return mapper.toRow(client.update(id, mapper.toRequest(data)));
    }

    public void delete(String id) {
        Objects.requireNonNull(id, "id must not be null");
        client.delete(id);
    }

    public List<HardwareRow> findAll() {
        return mapper.toRows(client.findAll());
    }
}

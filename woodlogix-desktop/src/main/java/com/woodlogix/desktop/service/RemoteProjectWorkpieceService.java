package com.woodlogix.desktop.service;

import com.woodlogix.application.workpiece.ProjectWorkpieceRow;
import com.woodlogix.desktop.api.client.ProjectWorkpieceApiClient;
import com.woodlogix.desktop.api.mapper.ProjectWorkpieceMapper;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;

@Validated
public class RemoteProjectWorkpieceService {
    private final ProjectWorkpieceApiClient client;
    private final ProjectWorkpieceMapper mapper;

    public RemoteProjectWorkpieceService(
            ProjectWorkpieceApiClient client,
            ProjectWorkpieceMapper mapper
    ) {
        this.client = Objects.requireNonNull(client, "client must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    public ProjectWorkpieceRow create(@Valid ProjectWorkpieceData data) {
        Objects.requireNonNull(data, "data must not be null");
        return mapper.toRow(client.create(mapper.toRequest(data)));
    }

    public ProjectWorkpieceRow update(String id, @Valid ProjectWorkpieceData data) {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(data, "data must not be null");
        return mapper.toRow(client.update(id, mapper.toRequest(data)));
    }

    public List<ProjectWorkpieceRow> findByProject(String projectId) {
        Objects.requireNonNull(projectId, "projectId must not be null");
        return mapper.toRows(client.findByProject(projectId));
    }

    public List<ProjectWorkpieceRow> findAll() {
        return mapper.toRows(client.findAll());
    }
}

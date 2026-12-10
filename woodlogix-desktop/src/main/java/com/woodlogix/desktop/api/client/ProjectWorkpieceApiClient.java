package com.woodlogix.desktop.api.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.woodlogix.desktop.api.dto.ProjectWorkpieceRequest;
import com.woodlogix.desktop.api.dto.ProjectWorkpieceResponse;

import java.util.List;
import java.util.Objects;

public final class ProjectWorkpieceApiClient {
    private static final TypeReference<List<ProjectWorkpieceResponse>> WORKPIECE_LIST =
            new TypeReference<>() {
            };
    private static final TypeReference<ProjectWorkpieceResponse> WORKPIECE =
            new TypeReference<>() {
            };

    private final ApiHttpClient httpClient;

    public ProjectWorkpieceApiClient(ApiHttpClient httpClient) {
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient must not be null");
    }

    public List<ProjectWorkpieceResponse> findByProject(String projectId) {
        return httpClient.get(
                ApiUri.path("sales-projects/{segment}/workpieces", projectId),
                WORKPIECE_LIST);
    }

    public List<ProjectWorkpieceResponse> findAll() {
        return httpClient.get("project-workpieces", WORKPIECE_LIST);
    }

    public ProjectWorkpieceResponse create(ProjectWorkpieceRequest request) {
        return httpClient.post("project-workpieces", request, WORKPIECE);
    }

    public ProjectWorkpieceResponse update(String id, ProjectWorkpieceRequest request) {
        return httpClient.put(
                ApiUri.path("project-workpieces/{segment}", id),
                request,
                WORKPIECE);
    }
}

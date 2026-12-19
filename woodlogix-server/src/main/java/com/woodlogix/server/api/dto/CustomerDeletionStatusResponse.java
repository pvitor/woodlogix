package com.woodlogix.server.api.dto;

public record CustomerDeletionStatusResponse(
        boolean hasEnvironments,
        boolean hasProjects
) {
}

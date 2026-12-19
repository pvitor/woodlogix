package com.woodlogix.desktop.api.dto;

public record CustomerDeletionStatusResponse(
        boolean hasEnvironments,
        boolean hasProjects
) {
}

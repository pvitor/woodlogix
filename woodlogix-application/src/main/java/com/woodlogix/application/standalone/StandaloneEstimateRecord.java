package com.woodlogix.application.standalone;

import com.woodlogix.core.model.StandaloneEstimate;

import java.util.Objects;

public record StandaloneEstimateRecord(StandaloneEstimate estimate) {
    public StandaloneEstimateRecord {
        Objects.requireNonNull(estimate, "estimate must not be null");
    }

    public com.woodlogix.core.model.StandaloneEstimateId id() {
        return estimate.getId();
    }
}

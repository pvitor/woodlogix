package com.woodlogix.application.standalone;

import java.util.Objects;

public record StandaloneEstimateHardwareInput(String hardwareId, int quantity) {
    public StandaloneEstimateHardwareInput {
        Objects.requireNonNull(hardwareId, "hardwareId must not be null");
    }
}

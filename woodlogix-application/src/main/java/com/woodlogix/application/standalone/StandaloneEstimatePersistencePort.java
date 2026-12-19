package com.woodlogix.application.standalone;

import com.woodlogix.core.model.StandaloneEstimate;
import com.woodlogix.core.model.StandaloneEstimateId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StandaloneEstimatePersistencePort {
    StandaloneEstimateRecord saveNew(StandaloneEstimate estimate);

    StandaloneEstimateRecord update(StandaloneEstimate estimate);

    Optional<StandaloneEstimateRecord> findById(StandaloneEstimateId id);

    List<StandaloneEstimateRecord> findAllValid(LocalDate today);

    boolean deleteById(StandaloneEstimateId id);

    int deleteExpired(LocalDate today);
}

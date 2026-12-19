package com.woodlogix.server.persistence.repository;

import com.woodlogix.server.persistence.entity.StandaloneEstimateLineEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StandaloneEstimateLineRepository
        extends JpaRepository<StandaloneEstimateLineEntity, String> {
}

package com.woodlogix.server.persistence.repository;

import com.woodlogix.server.persistence.entity.StandaloneEstimateHardwareEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StandaloneEstimateHardwareRepository
        extends JpaRepository<StandaloneEstimateHardwareEntity, String> {
}

package com.woodlogix.server.persistence.repository;

import com.woodlogix.server.persistence.entity.StandaloneEstimateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface StandaloneEstimateRepository
        extends JpaRepository<StandaloneEstimateEntity, String> {
    List<StandaloneEstimateEntity> findByExpiresOnGreaterThanEqualOrderByExpiresOnAscIdAsc(
            LocalDate today);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM StandaloneEstimateEntity estimate "
            + "WHERE estimate.expiresOn < :today")
    int deleteExpired(@Param("today") LocalDate today);
}

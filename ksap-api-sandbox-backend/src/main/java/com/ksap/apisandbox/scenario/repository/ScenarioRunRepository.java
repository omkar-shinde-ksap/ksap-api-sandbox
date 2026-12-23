package com.ksap.apisandbox.scenario.repository;

import com.ksap.apisandbox.scenario.domain.ScenarioRun;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScenarioRunRepository extends JpaRepository<ScenarioRun, UUID> {
    List<ScenarioRun> findByScenarioIdOrderByStartedAtDesc(UUID scenarioId);
    List<ScenarioRun> findByStatus(String status);

    @Modifying
    @Query("DELETE FROM ScenarioRun r WHERE r.startedAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") Instant cutoff);
}

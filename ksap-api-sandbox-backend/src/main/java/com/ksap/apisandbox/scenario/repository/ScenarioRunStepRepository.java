package com.ksap.apisandbox.scenario.repository;

import com.ksap.apisandbox.scenario.domain.ScenarioRunStep;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScenarioRunStepRepository extends JpaRepository<ScenarioRunStep, UUID> {
    List<ScenarioRunStep> findByRunIdOrderByCreatedAtAsc(UUID runId);
}

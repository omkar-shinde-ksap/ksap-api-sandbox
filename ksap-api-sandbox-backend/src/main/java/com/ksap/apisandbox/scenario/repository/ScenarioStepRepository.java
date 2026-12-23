package com.ksap.apisandbox.scenario.repository;

import com.ksap.apisandbox.scenario.domain.ScenarioStep;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScenarioStepRepository extends JpaRepository<ScenarioStep, UUID> {
    List<ScenarioStep> findByScenarioIdOrderBySeqAsc(UUID scenarioId);
}

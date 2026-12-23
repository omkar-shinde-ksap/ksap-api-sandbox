package com.ksap.apisandbox.scenario.repository;

import com.ksap.apisandbox.scenario.domain.Scenario;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScenarioRepository extends JpaRepository<Scenario, UUID> {
    List<Scenario> findByProfileIdOrderByCodeAsc(UUID profileId);
    Optional<Scenario> findByProfileIdAndCode(UUID profileId, String code);
}

package com.ksap.apisandbox.scenario.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "scenario_run")
public class ScenarioRun extends BaseEntity {

    @Column(name = "scenario_id", nullable = false)
    private UUID scenarioId;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "run_variables", columnDefinition = "TEXT")
    private String runVariables;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    public UUID getScenarioId() { return scenarioId; }
    public String getStatus() { return status; }
    public String getRunVariables() { return runVariables; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public String getErrorMessage() { return errorMessage; }

    public void setScenarioId(UUID scenarioId) { this.scenarioId = scenarioId; }
    public void setStatus(String status) { this.status = status; }
    public void setRunVariables(String runVariables) { this.runVariables = runVariables; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public void setFinishedAt(Instant finishedAt) { this.finishedAt = finishedAt; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}

package com.ksap.apisandbox.scenario.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "scenario_run_step")
public class ScenarioRunStep extends BaseEntity {

    @Column(name = "run_id", nullable = false)
    private UUID runId;

    @Column(name = "step_id", nullable = false)
    private UUID stepId;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(name = "exchange_ids", columnDefinition = "TEXT")
    private String exchangeIds;

    @Column(columnDefinition = "TEXT")
    private String message;

    public UUID getRunId() { return runId; }
    public UUID getStepId() { return stepId; }
    public String getStatus() { return status; }
    public long getDurationMs() { return durationMs; }
    public String getExchangeIds() { return exchangeIds; }
    public String getMessage() { return message; }

    public void setRunId(UUID runId) { this.runId = runId; }
    public void setStepId(UUID stepId) { this.stepId = stepId; }
    public void setStatus(String status) { this.status = status; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }
    public void setExchangeIds(String exchangeIds) { this.exchangeIds = exchangeIds; }
    public void setMessage(String message) { this.message = message; }
}

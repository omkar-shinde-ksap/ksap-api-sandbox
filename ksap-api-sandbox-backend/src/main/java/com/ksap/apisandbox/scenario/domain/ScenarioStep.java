package com.ksap.apisandbox.scenario.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "scenario_step")
public class ScenarioStep extends BaseEntity {

    @Column(name = "scenario_id", nullable = false)
    private UUID scenarioId;

    @Column(nullable = false)
    private int seq;

    @Column(name = "step_type", nullable = false, length = 30)
    private String stepType;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "config_json", columnDefinition = "TEXT")
    private String configJson;

    @Column(name = "continue_on_failure", nullable = false)
    private boolean continueOnFailure = false;

    public UUID getScenarioId() { return scenarioId; }
    public int getSeq() { return seq; }
    public String getStepType() { return stepType; }
    public String getName() { return name; }
    public String getConfigJson() { return configJson; }
    public boolean isContinueOnFailure() { return continueOnFailure; }

    public void setScenarioId(UUID scenarioId) { this.scenarioId = scenarioId; }
    public void setSeq(int seq) { this.seq = seq; }
    public void setStepType(String stepType) { this.stepType = stepType; }
    public void setName(String name) { this.name = name; }
    public void setConfigJson(String configJson) { this.configJson = configJson; }
    public void setContinueOnFailure(boolean continueOnFailure) { this.continueOnFailure = continueOnFailure; }
}

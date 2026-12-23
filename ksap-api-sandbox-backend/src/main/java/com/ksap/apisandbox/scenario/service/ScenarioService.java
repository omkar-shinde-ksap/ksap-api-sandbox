package com.ksap.apisandbox.scenario.service;

import com.ksap.apisandbox.profile.repository.ProfileRepository;
import com.ksap.apisandbox.scenario.domain.Scenario;
import com.ksap.apisandbox.scenario.domain.ScenarioRun;
import com.ksap.apisandbox.scenario.domain.ScenarioRunStep;
import com.ksap.apisandbox.scenario.domain.ScenarioStep;
import com.ksap.apisandbox.scenario.repository.ScenarioRepository;
import com.ksap.apisandbox.scenario.repository.ScenarioRunRepository;
import com.ksap.apisandbox.scenario.repository.ScenarioRunStepRepository;
import com.ksap.apisandbox.scenario.repository.ScenarioStepRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScenarioService {

    private final ScenarioRepository scenarioRepository;
    private final ScenarioStepRepository stepRepository;
    private final ScenarioRunRepository runRepository;
    private final ScenarioRunStepRepository runStepRepository;
    private final ProfileRepository profileRepository;

    public ScenarioService(
            ScenarioRepository scenarioRepository,
            ScenarioStepRepository stepRepository,
            ScenarioRunRepository runRepository,
            ScenarioRunStepRepository runStepRepository,
            ProfileRepository profileRepository) {
        this.scenarioRepository = scenarioRepository;
        this.stepRepository = stepRepository;
        this.runRepository = runRepository;
        this.runStepRepository = runStepRepository;
        this.profileRepository = profileRepository;
    }

    public List<Scenario> list(UUID profileId) {
        if (profileId == null) {
            return scenarioRepository.findAll();
        }
        return scenarioRepository.findByProfileIdOrderByCodeAsc(profileId);
    }

    public Scenario get(UUID id) {
        return scenarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Scenario not found: " + id));
    }

    @Transactional
    public Scenario create(Scenario input) {
        if (input.getProfileId() == null || !profileRepository.existsById(input.getProfileId())) {
            throw new IllegalArgumentException("Valid profileId is required");
        }
        if (input.getCode() == null || input.getCode().isBlank()) {
            throw new IllegalArgumentException("code is required");
        }
        if (input.getName() == null || input.getName().isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        Scenario s = new Scenario();
        s.setProfileId(input.getProfileId());
        s.setCode(input.getCode());
        s.setName(input.getName());
        return scenarioRepository.save(s);
    }

    @Transactional
    public void delete(UUID id) {
        if (!scenarioRepository.existsById(id)) {
            throw new IllegalArgumentException("Scenario not found: " + id);
        }
        scenarioRepository.deleteById(id);
    }

    public List<ScenarioStep> listSteps(UUID scenarioId) {
        get(scenarioId);
        return stepRepository.findByScenarioIdOrderBySeqAsc(scenarioId);
    }

    @Transactional
    public ScenarioStep addStep(UUID scenarioId, ScenarioStep input) {
        get(scenarioId);
        if (input.getStepType() == null || input.getStepType().isBlank()) {
            throw new IllegalArgumentException("stepType is required");
        }
        if (input.getName() == null || input.getName().isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        ScenarioStep step = new ScenarioStep();
        step.setScenarioId(scenarioId);
        step.setSeq(input.getSeq());
        step.setStepType(input.getStepType().toUpperCase());
        step.setName(input.getName());
        step.setConfigJson(input.getConfigJson());
        step.setContinueOnFailure(input.isContinueOnFailure());
        return stepRepository.save(step);
    }

    @Transactional
    public void deleteStep(UUID scenarioId, UUID stepId) {
        ScenarioStep step = stepRepository.findById(stepId)
                .orElseThrow(() -> new IllegalArgumentException("Step not found: " + stepId));
        if (!step.getScenarioId().equals(scenarioId)) {
            throw new IllegalArgumentException("Step does not belong to scenario");
        }
        stepRepository.delete(step);
    }

    public List<ScenarioRun> listRuns(UUID scenarioId) {
        return runRepository.findByScenarioIdOrderByStartedAtDesc(scenarioId);
    }

    public Map<String, Object> getRunDetail(UUID runId) {
        ScenarioRun run = runRepository.findById(runId)
                .orElseThrow(() -> new IllegalArgumentException("Run not found: " + runId));
        List<ScenarioRunStep> steps = runStepRepository.findByRunIdOrderByCreatedAtAsc(runId);
        return Map.of("run", run, "steps", steps);
    }
}

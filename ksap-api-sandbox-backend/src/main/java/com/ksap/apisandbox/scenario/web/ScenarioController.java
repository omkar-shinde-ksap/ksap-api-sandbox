package com.ksap.apisandbox.scenario.web;

import com.ksap.apisandbox.scenario.domain.Scenario;
import com.ksap.apisandbox.scenario.domain.ScenarioRun;
import com.ksap.apisandbox.scenario.domain.ScenarioStep;
import com.ksap.apisandbox.scenario.service.ScenarioRunner;
import com.ksap.apisandbox.scenario.service.ScenarioService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sandbox/scenarios")
public class ScenarioController {

    private final ScenarioService scenarioService;
    private final ScenarioRunner scenarioRunner;

    public ScenarioController(ScenarioService scenarioService, ScenarioRunner scenarioRunner) {
        this.scenarioService = scenarioService;
        this.scenarioRunner = scenarioRunner;
    }

    @GetMapping
    public List<Scenario> list(@RequestParam(required = false) UUID profileId) {
        return scenarioService.list(profileId);
    }

    @GetMapping("/{id}")
    public Scenario get(@PathVariable UUID id) {
        return scenarioService.get(id);
    }

    @PostMapping
    public ResponseEntity<Scenario> create(@RequestBody Scenario scenario) {
        return ResponseEntity.status(201).body(scenarioService.create(scenario));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        scenarioService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/steps")
    public List<ScenarioStep> listSteps(@PathVariable UUID id) {
        return scenarioService.listSteps(id);
    }

    @PostMapping("/{id}/steps")
    public ResponseEntity<ScenarioStep> addStep(@PathVariable UUID id, @RequestBody ScenarioStep step) {
        return ResponseEntity.status(201).body(scenarioService.addStep(id, step));
    }

    @DeleteMapping("/{id}/steps/{stepId}")
    public ResponseEntity<Void> deleteStep(@PathVariable UUID id, @PathVariable UUID stepId) {
        scenarioService.deleteStep(id, stepId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/runs")
    public ResponseEntity<ScenarioRun> startRun(
            @PathVariable UUID id,
            @RequestBody(required = false) Map<String, String> variables) {
        return ResponseEntity.status(202).body(scenarioRunner.start(id, variables));
    }

    @GetMapping("/{id}/runs")
    public List<ScenarioRun> listRuns(@PathVariable UUID id) {
        return scenarioService.listRuns(id);
    }

    @GetMapping("/runs/{runId}")
    public Map<String, Object> getRunDetail(@PathVariable UUID runId) {
        return scenarioService.getRunDetail(runId);
    }

    @PostMapping("/runs/{runId}/stop")
    public ResponseEntity<Map<String, String>> stopRun(@PathVariable UUID runId) {
        scenarioRunner.stopRun(runId);
        return ResponseEntity.ok(Map.of("status", "STOP_REQUESTED"));
    }

    @PostMapping("/runs/{runId}/manual")
    public ResponseEntity<Map<String, String>> completeManual(
            @PathVariable UUID runId,
            @RequestBody Map<String, Boolean> body) {
        boolean proceed = Boolean.TRUE.equals(body.get("proceed"));
        scenarioRunner.completeManualStep(runId, proceed);
        return ResponseEntity.ok(Map.of("status", proceed ? "CONTINUED" : "FAILED"));
    }
}

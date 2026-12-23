package com.ksap.apisandbox.scenario.service;

import com.ksap.apisandbox.common.util.JsonPathUtil;
import com.ksap.apisandbox.exchange.domain.Exchange;
import com.ksap.apisandbox.exchange.domain.ExchangeDirection;
import com.ksap.apisandbox.exchange.repository.ExchangeRepository;
import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.profile.service.ProfileService;
import com.ksap.apisandbox.receive.domain.Receiver;
import com.ksap.apisandbox.receive.dto.ModeUpdateRequest;
import com.ksap.apisandbox.receive.repository.ReceiverRepository;
import com.ksap.apisandbox.receive.service.ReceiverService;
import com.ksap.apisandbox.receive.service.RequestMatcher;
import com.ksap.apisandbox.scenario.domain.Scenario;
import com.ksap.apisandbox.scenario.domain.ScenarioRun;
import com.ksap.apisandbox.scenario.domain.ScenarioRunStep;
import com.ksap.apisandbox.scenario.domain.ScenarioStep;
import com.ksap.apisandbox.scenario.repository.ScenarioRepository;
import com.ksap.apisandbox.scenario.repository.ScenarioRunRepository;
import com.ksap.apisandbox.scenario.repository.ScenarioRunStepRepository;
import com.ksap.apisandbox.scenario.repository.ScenarioStepRepository;
import com.ksap.apisandbox.send.domain.Template;
import com.ksap.apisandbox.send.dto.SendResultDto;
import com.ksap.apisandbox.send.repository.TemplateRepository;
import com.ksap.apisandbox.send.service.PlaceholderRenderer;
import com.ksap.apisandbox.send.service.RestClientSender;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class ScenarioRunner {

    private final ScenarioRepository scenarioRepository;
    private final ScenarioStepRepository stepRepository;
    private final ScenarioRunRepository runRepository;
    private final ScenarioRunStepRepository runStepRepository;
    private final ProfileService profileService;
    private final ReceiverRepository receiverRepository;
    private final ReceiverService receiverService;
    private final TemplateRepository templateRepository;
    private final ExchangeRepository exchangeRepository;
    private final RequestMatcher requestMatcher;
    private final RestClientSender sender;
    private final PlaceholderRenderer placeholderRenderer;
    private final ObjectMapper objectMapper;
    private final Executor executor;

    private final Map<UUID, UUID> activeProfileRuns = new ConcurrentHashMap<>();
    private final Set<UUID> stopRequested = ConcurrentHashMap.newKeySet();
    private final Map<UUID, CompletableFuture<Boolean>> manualGates = new ConcurrentHashMap<>();

    public ScenarioRunner(
            ScenarioRepository scenarioRepository,
            ScenarioStepRepository stepRepository,
            ScenarioRunRepository runRepository,
            ScenarioRunStepRepository runStepRepository,
            ProfileService profileService,
            ReceiverRepository receiverRepository,
            ReceiverService receiverService,
            TemplateRepository templateRepository,
            ExchangeRepository exchangeRepository,
            RequestMatcher requestMatcher,
            RestClientSender sender,
            PlaceholderRenderer placeholderRenderer,
            ObjectMapper objectMapper,
            @Qualifier("gatewayAsyncExecutor") Executor executor) {
        this.scenarioRepository = scenarioRepository;
        this.stepRepository = stepRepository;
        this.runRepository = runRepository;
        this.runStepRepository = runStepRepository;
        this.profileService = profileService;
        this.receiverRepository = receiverRepository;
        this.receiverService = receiverService;
        this.templateRepository = templateRepository;
        this.exchangeRepository = exchangeRepository;
        this.requestMatcher = requestMatcher;
        this.sender = sender;
        this.placeholderRenderer = placeholderRenderer;
        this.objectMapper = objectMapper;
        this.executor = executor;
    }

    public ScenarioRun start(UUID scenarioId, Map<String, String> initialVars) {
        Scenario scenario = scenarioRepository.findById(scenarioId)
                .orElseThrow(() -> new IllegalArgumentException("Scenario not found: " + scenarioId));
        Profile profile = profileService.getProfile(scenario.getProfileId());

        UUID existing = activeProfileRuns.get(profile.getId());
        if (existing != null) {
            throw new IllegalStateException("Profile " + profile.getCode() + " already has an active run: " + existing);
        }

        Map<String, String> runVars = new LinkedHashMap<>();
        if (initialVars != null) {
            runVars.putAll(initialVars);
        }

        ScenarioRun run = new ScenarioRun();
        run.setScenarioId(scenario.getId());
        run.setStatus("RUNNING");
        run.setStartedAt(Instant.now());
        run.setRunVariables(toJson(runVars));
        run = runRepository.save(run);

        UUID runId = run.getId();
        UUID prev = activeProfileRuns.putIfAbsent(profile.getId(), runId);
        if (prev != null) {
            run.setStatus("FAILED");
            run.setFinishedAt(Instant.now());
            run.setErrorMessage("Profile already has active run: " + prev);
            runRepository.save(run);
            throw new IllegalStateException("Profile " + profile.getCode() + " already has an active run: " + prev);
        }

        executor.execute(() -> executeRun(profile, scenario, runId, runVars));
        return run;
    }

    public void stopRun(UUID runId) {
        stopRequested.add(runId);
        CompletableFuture<Boolean> gate = manualGates.remove(runId);
        if (gate != null) {
            gate.complete(false);
        }
    }

    public void completeManualStep(UUID runId, boolean proceed) {
        CompletableFuture<Boolean> gate = manualGates.remove(runId);
        if (gate == null) {
            throw new IllegalStateException("No manual step is waiting for run: " + runId);
        }
        gate.complete(proceed);
    }

    private void executeRun(Profile profile, Scenario scenario, UUID runId, Map<String, String> runVars) {
        List<ScenarioStep> steps = stepRepository.findByScenarioIdOrderBySeqAsc(scenario.getId());
        boolean failed = false;
        String lastResponseBody = "";
        String errorMessage = null;

        try {
            for (ScenarioStep step : steps) {
                if (stopRequested.contains(runId)) {
                    recordSkipped(runId, step.getId(), "Stopped by user");
                    failed = true;
                    errorMessage = "Stopped by user";
                    continue;
                }
                if (failed) {
                    recordSkipped(runId, step.getId(), "Skipped due to previous failure");
                    continue;
                }

                long startNanos = System.nanoTime();
                StepOutcome outcome = runStep(profile, runId, step, runVars, lastResponseBody);
                long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
                if (outcome.lastBody() != null) {
                    lastResponseBody = outcome.lastBody();
                }

                ScenarioRunStep runStep = new ScenarioRunStep();
                runStep.setRunId(runId);
                runStep.setStepId(step.getId());
                runStep.setStatus(outcome.passed() ? "PASSED" : "FAILED");
                runStep.setDurationMs(durationMs);
                runStep.setExchangeIds(toJson(outcome.exchangeIds()));
                runStep.setMessage(outcome.message());
                runStepRepository.save(runStep);

                if (!outcome.passed() && !step.isContinueOnFailure()) {
                    failed = true;
                    errorMessage = step.getName() + ": " + outcome.message();
                }
            }
        } catch (Exception e) {
            failed = true;
            errorMessage = e.getMessage();
        } finally {
            stopRequested.remove(runId);
            manualGates.remove(runId);
            activeProfileRuns.remove(profile.getId(), runId);

            ScenarioRun run = runRepository.findById(runId).orElse(null);
            if (run != null) {
                run.setStatus(failed ? "FAILED" : "PASSED");
                run.setFinishedAt(Instant.now());
                run.setRunVariables(toJson(runVars));
                run.setErrorMessage(errorMessage);
                runRepository.save(run);
            }
        }
    }

    private StepOutcome runStep(
            Profile profile,
            UUID runId,
            ScenarioStep step,
            Map<String, String> runVars,
            String lastResponseBody) {

        JsonNode cfg = readJson(step.getConfigJson());
        String type = step.getStepType().toUpperCase();

        try {
            return switch (type) {
                case "SEND" -> runSend(profile, runId, cfg, runVars);
                case "WAIT_FOR_RECEIVE" -> runWaitForReceive(profile, runId, cfg, runVars);
                case "EXPECT_NO_RECEIVE" -> runExpectNoReceive(profile, runId, cfg);
                case "POLL_UNTIL" -> runPollUntil(profile, runId, cfg, runVars);
                case "SET_MODE" -> runSetMode(profile, cfg);
                case "DELAY" -> runDelay(runId, cfg);
                case "ASSERT" -> runAssert(profile, cfg, runVars, lastResponseBody);
                case "MANUAL" -> runManual(runId, cfg);
                default -> StepOutcome.fail("Unknown step type: " + type, List.of());
            };
        } catch (Exception e) {
            return StepOutcome.fail(e.getMessage(), List.of());
        }
    }

    private StepOutcome runSend(Profile profile, UUID runId, JsonNode cfg, Map<String, String> runVars) {
        Template tpl = resolveTemplate(profile.getId(), cfg);
        SendResultDto res = sender.sendTemplate(profile, tpl, runVars, Map.of(), "", null, null, runId, false);
        int expectedStatus = cfg.has("expectedStatus") ? cfg.path("expectedStatus").asInt() : -1;
        if (expectedStatus > 0 && res.statusCode() != expectedStatus) {
            return StepOutcome.fail("Expected status " + expectedStatus + " but got " + res.statusCode(),
                    List.of(res.exchangeId().toString()), res.responseBody());
        }
        return StepOutcome.pass("Status " + res.statusCode(), List.of(res.exchangeId().toString()), res.responseBody());
    }

    private StepOutcome runWaitForReceive(Profile profile, UUID runId, JsonNode cfg, Map<String, String> runVars)
            throws InterruptedException {
        Receiver receiver = resolveReceiver(profile.getId(), cfg);
        String bodyConditions = cfg.has("bodyConditions") ? cfg.path("bodyConditions").toString() : null;
        int timeoutSec = cfg.path("timeoutSeconds").asInt(30);
        Instant since = Instant.now().minusSeconds(1);
        Instant deadline = Instant.now().plusSeconds(timeoutSec);

        while (Instant.now().isBefore(deadline) && !stopRequested.contains(runId)) {
            List<Exchange> matches = exchangeRepository
                    .findByProfileIdAndDirectionAndOccurredAtAfterOrderByOccurredAtAsc(
                            profile.getId(), ExchangeDirection.RECEIVED.name(), since);
            for (Exchange ex : matches) {
                if (receiver != null && !receiver.getId().equals(ex.getReceiverId())) {
                    continue;
                }
                if (bodyConditions != null && !requestMatcher.matchesBodyConditions(bodyConditions, ex.getRequestBody())) {
                    continue;
                }
                if (cfg.has("extract") && cfg.path("extract").isObject()) {
                    cfg.path("extract").properties().forEach(entry -> {
                        String val = JsonPathUtil.readAsString(ex.getRequestBody(), entry.getValue().asString(""));
                        if (val != null) {
                            runVars.put(entry.getKey(), val);
                        }
                    });
                }
                return StepOutcome.pass("Matched received call " + ex.getUrl(), List.of(ex.getId().toString()), ex.getRequestBody());
            }
            Thread.sleep(500);
        }
        return StepOutcome.fail("Timed out waiting for receive after " + timeoutSec + "s", List.of());
    }

    private StepOutcome runExpectNoReceive(Profile profile, UUID runId, JsonNode cfg) throws InterruptedException {
        Receiver receiver = resolveReceiver(profile.getId(), cfg);
        String bodyConditions = cfg.has("bodyConditions") ? cfg.path("bodyConditions").toString() : null;
        int waitSec = cfg.path("waitSeconds").asInt(10);
        Instant since = Instant.now();
        Instant deadline = since.plusSeconds(waitSec);

        while (Instant.now().isBefore(deadline) && !stopRequested.contains(runId)) {
            List<Exchange> matches = exchangeRepository
                    .findByProfileIdAndDirectionAndOccurredAtAfterOrderByOccurredAtAsc(
                            profile.getId(), ExchangeDirection.RECEIVED.name(), since);
            for (Exchange ex : matches) {
                if (receiver != null && !receiver.getId().equals(ex.getReceiverId())) {
                    continue;
                }
                if (bodyConditions != null && !requestMatcher.matchesBodyConditions(bodyConditions, ex.getRequestBody())) {
                    continue;
                }
                return StepOutcome.fail("Unexpected call received: " + ex.getUrl(), List.of(ex.getId().toString()));
            }
            Thread.sleep(500);
        }
        return StepOutcome.pass("No matching call received during " + waitSec + "s", List.of(), null);
    }

    private StepOutcome runPollUntil(Profile profile, UUID runId, JsonNode cfg, Map<String, String> runVars)
            throws InterruptedException {
        Template tpl = resolveTemplate(profile.getId(), cfg);
        String jsonPath = cfg.path("jsonPath").asString("");
        String equalsValue = cfg.path("equals").asString("");
        int intervalSec = Math.max(1, cfg.path("intervalSeconds").asInt(2));
        int timeoutSec = cfg.path("timeoutSeconds").asInt(30);
        Instant deadline = Instant.now().plusSeconds(timeoutSec);
        List<String> exIds = new ArrayList<>();
        String lastBody = "";

        while (Instant.now().isBefore(deadline) && !stopRequested.contains(runId)) {
            SendResultDto res = sender.sendTemplate(profile, tpl, runVars, Map.of(), "", null, null, runId, false);
            exIds.add(res.exchangeId().toString());
            lastBody = res.responseBody();
            String actual = JsonPathUtil.readAsString(lastBody, jsonPath);
            if (equalsValue.equals(actual)) {
                return StepOutcome.pass("Matched " + jsonPath + " == " + equalsValue, exIds, lastBody);
            }
            Thread.sleep(intervalSec * 1000L);
        }
        return StepOutcome.fail("POLL_UNTIL timed out waiting for " + jsonPath + " == " + equalsValue, exIds, lastBody);
    }

    private StepOutcome runSetMode(Profile profile, JsonNode cfg) {
        String mode = cfg.path("mode").asString("NORMAL");
        if (cfg.has("receiverId") || cfg.has("receiverCode")) {
            Receiver receiver = resolveReceiver(profile.getId(), cfg);
            if (receiver == null) {
                return StepOutcome.fail("Receiver not found for SET_MODE", List.of());
            }
            Integer target = cfg.has("failCountTarget") ? cfg.path("failCountTarget").asInt() : null;
            Integer slowMs = cfg.has("slowDelayMs") ? cfg.path("slowDelayMs").asInt() : null;
            receiverService.updateMode(receiver.getId(), new ModeUpdateRequest(mode, target, slowMs));
            return StepOutcome.pass("Set receiver " + receiver.getCode() + " mode=" + mode, List.of(), null);
        }
        profileService.setOverrideMode(profile.getId(), "CLEAR".equalsIgnoreCase(mode) ? null : mode);
        return StepOutcome.pass("Set profile overrideMode=" + mode, List.of(), null);
    }

    private StepOutcome runDelay(UUID runId, JsonNode cfg) throws InterruptedException {
        int seconds = Math.max(0, cfg.path("seconds").asInt(1));
        Instant deadline = Instant.now().plusSeconds(seconds);
        while (Instant.now().isBefore(deadline) && !stopRequested.contains(runId)) {
            Thread.sleep(250);
        }
        return StepOutcome.pass("Delayed " + seconds + "s", List.of(), null);
    }

    private StepOutcome runAssert(Profile profile, JsonNode cfg, Map<String, String> runVars, String lastResponseBody) {
        String actual = cfg.has("value")
                ? placeholderRenderer.render(profile, cfg.path("value").asString(""), runVars, Map.of(), "")
                : JsonPathUtil.readAsString(lastResponseBody, cfg.path("jsonPath").asString(""));
        String op = cfg.path("operator").asString("equals").toLowerCase();
        String expected = cfg.path("expected").asString("");

        boolean ok = switch (op) {
            case "equals" -> expected.equals(actual);
            case "contains" -> actual != null && actual.contains(expected);
            case "matches" -> actual != null && actual.matches(expected);
            case "one_of" -> {
                boolean matched = false;
                if (cfg.path("expectedList").isArray()) {
                    for (JsonNode n : cfg.path("expectedList")) {
                        if (n.asString("").equals(actual)) {
                            matched = true;
                            break;
                        }
                    }
                }
                yield matched;
            }
            default -> throw new IllegalArgumentException("Unknown ASSERT operator: " + op);
        };
        return ok
                ? StepOutcome.pass("ASSERT passed: " + actual, List.of(), null)
                : StepOutcome.fail("ASSERT failed: actual=" + actual + ", op=" + op + ", expected=" + expected, List.of());
    }

    private StepOutcome runManual(UUID runId, JsonNode cfg) throws Exception {
        int timeoutSec = cfg.path("timeoutSeconds").asInt(600);
        CompletableFuture<Boolean> gate = new CompletableFuture<>();
        manualGates.put(runId, gate);
        try {
            boolean proceed = gate.get(timeoutSec, TimeUnit.SECONDS);
            return proceed
                    ? StepOutcome.pass("Manual step continued", List.of(), null)
                    : StepOutcome.fail("Manual step marked failed", List.of());
        } catch (Exception e) {
            manualGates.remove(runId);
            return StepOutcome.fail("Manual step timed out or interrupted", List.of());
        }
    }

    private Template resolveTemplate(UUID profileId, JsonNode cfg) {
        if (cfg.has("templateId")) {
            return templateRepository.findById(UUID.fromString(cfg.path("templateId").asString()))
                    .orElseThrow(() -> new IllegalArgumentException("Template not found"));
        }
        String code = cfg.path("templateCode").asString("");
        return templateRepository.findByProfileIdAndCode(profileId, code)
                .orElseThrow(() -> new IllegalArgumentException("Template not found: " + code));
    }

    private Receiver resolveReceiver(UUID profileId, JsonNode cfg) {
        if (cfg.has("receiverId")) {
            return receiverRepository.findById(UUID.fromString(cfg.path("receiverId").asString())).orElse(null);
        }
        if (cfg.has("receiverCode")) {
            return receiverRepository.findByProfileIdAndCode(profileId, cfg.path("receiverCode").asString("")).orElse(null);
        }
        return null;
    }

    private void recordSkipped(UUID runId, UUID stepId, String message) {
        ScenarioRunStep s = new ScenarioRunStep();
        s.setRunId(runId);
        s.setStepId(stepId);
        s.setStatus("SKIPPED");
        s.setDurationMs(0);
        s.setExchangeIds("[]");
        s.setMessage(message);
        runStepRepository.save(s);
    }

    private JsonNode readJson(String json) {
        if (json == null || json.isBlank()) {
            return objectMapper.createObjectNode();
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            return objectMapper.createObjectNode();
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    private record StepOutcome(boolean passed, String message, List<String> exchangeIds, String lastBody) {
        static StepOutcome pass(String msg, List<String> ids, String body) { return new StepOutcome(true, msg, ids, body); }
        static StepOutcome fail(String msg, List<String> ids) { return new StepOutcome(false, msg, ids, null); }
        static StepOutcome fail(String msg, List<String> ids, String body) { return new StepOutcome(false, msg, ids, body); }
    }
}

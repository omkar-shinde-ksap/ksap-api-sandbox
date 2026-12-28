package com.ksap.apisandbox.receive.web;

import com.ksap.apisandbox.common.util.JsonPathUtil;
import com.ksap.apisandbox.exchange.domain.Exchange;
import com.ksap.apisandbox.exchange.repository.ExchangeRepository;
import com.ksap.apisandbox.exchange.service.ExchangeRecorder;
import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.profile.repository.ProfileRepository;
import com.ksap.apisandbox.receive.domain.Receiver;
import com.ksap.apisandbox.receive.repository.ReceiverRepository;
import com.ksap.apisandbox.receive.service.ModeEngine;
import com.ksap.apisandbox.receive.service.ModeEngine.ModeOutcome;
import com.ksap.apisandbox.receive.service.RequestMatcher;
import com.ksap.apisandbox.receive.service.TokenReceiverService;
import com.ksap.apisandbox.rule.service.RuleTriggerExecutor;
import com.ksap.apisandbox.send.service.PlaceholderRenderer;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@RestController
public class ReceiveController {

    private static final Logger log = LoggerFactory.getLogger(ReceiveController.class);

    private final ProfileRepository profileRepository;
    private final ReceiverRepository receiverRepository;
    private final ExchangeRepository exchangeRepository;
    private final RequestMatcher requestMatcher;
    private final ModeEngine modeEngine;
    private final ExchangeRecorder exchangeRecorder;
    private final ObjectMapper objectMapper;
    private final TokenReceiverService tokenReceiverService;
    private final RuleTriggerExecutor ruleTriggerExecutor;
    private final PlaceholderRenderer placeholderRenderer;

    public ReceiveController(
            ProfileRepository profileRepository,
            ReceiverRepository receiverRepository,
            ExchangeRepository exchangeRepository,
            RequestMatcher requestMatcher,
            ModeEngine modeEngine,
            ExchangeRecorder exchangeRecorder,
            ObjectMapper objectMapper,
            TokenReceiverService tokenReceiverService,
            RuleTriggerExecutor ruleTriggerExecutor,
            PlaceholderRenderer placeholderRenderer) {
        this.profileRepository = profileRepository;
        this.receiverRepository = receiverRepository;
        this.exchangeRepository = exchangeRepository;
        this.requestMatcher = requestMatcher;
        this.modeEngine = modeEngine;
        this.exchangeRecorder = exchangeRecorder;
        this.objectMapper = objectMapper;
        this.tokenReceiverService = tokenReceiverService;
        this.ruleTriggerExecutor = ruleTriggerExecutor;
        this.placeholderRenderer = placeholderRenderer;
    }

    @RequestMapping("/sys/{code}/**")
    public ResponseEntity<String> handle(@PathVariable String code, HttpServletRequest request)
            throws InterruptedException, IOException {

        Instant startedAt = Instant.now();
        long startNanos = System.nanoTime();
        String subPath = extractSubPath(code, request.getRequestURI());

        Optional<Profile> profileOpt = profileRepository.findByCode(code);
        if (profileOpt.isEmpty() || !profileOpt.get().isEnabled()) {
            log.warn("Profile not found or disabled: code={}, path={}", code, subPath);
            return notFound(code, subPath);
        }

        Profile profile = profileOpt.get();
        Map<String, String> reqHeaders = extractHeaders(request);
        String reqBody = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        List<Receiver> enabled = receiverRepository
                .findByProfileIdAndEnabledTrueOrderByPriorityDescCreatedAtAsc(profile.getId());

        Optional<Receiver> matchedOpt = requestMatcher.match(enabled, request.getMethod(), subPath, reqHeaders, reqBody);

        if (matchedOpt.isEmpty()) {
            log.warn("No matching receiver: profile={}, method={}, path={}", code, request.getMethod(), subPath);
            String errBody = notFoundBody(code, subPath);
            Map<String, String> resHeaders = Map.of("Content-Type", MediaType.APPLICATION_JSON_VALUE);
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
            exchangeRecorder.recordReceived(profile, request.getMethod(), subPath, 404, durationMs,
                    reqHeaders, reqBody, resHeaders, errBody, null, startedAt);
            return ResponseEntity.status(404).contentType(MediaType.APPLICATION_JSON).body(errBody);
        }

        Receiver receiver = matchedOpt.get();

        if (receiver.isRequireToken()) {
            String bearer = extractBearerToken(reqHeaders);
            if (!tokenReceiverService.isValidToken(profile.getId(), bearer)) {
                log.warn("Rejected unauthorized call: profile={}, receiver={}, path={}", code, receiver.getCode(), subPath);
                String errBody = "{\"error\":\"Unauthorized\"}";
                Map<String, String> resHeaders = Map.of("Content-Type", MediaType.APPLICATION_JSON_VALUE);
                long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
                exchangeRecorder.recordReceived(profile, request.getMethod(), subPath, 401, durationMs,
                        reqHeaders, reqBody, resHeaders, errBody, receiver.getId(), startedAt);
                return ResponseEntity.status(401).contentType(MediaType.APPLICATION_JSON).body(errBody);
            }
        }

        Map<String, String> resHeaders = parseHeaders(receiver.getResponseHeaders());
        int status = receiver.getResponseStatus();
        String rawResBody = receiver.getResponseBody() == null ? "" : receiver.getResponseBody();
        String resBody = rawResBody.contains("{{")
                ? placeholderRenderer.render(profile, rawResBody, Map.of(), reqHeaders, reqBody)
                : rawResBody;

        boolean replayed = false;
        if (receiver.isReplayFirstResponse()) {
            String repeatKey = extractRepeatKey(profile, reqHeaders, reqBody);
            if (repeatKey != null && !repeatKey.isBlank()) {
                Optional<Exchange> first = exchangeRepository
                        .findFirstByProfileIdAndRepeatKeyOrderByOccurredAtAsc(profile.getId(), repeatKey);
                if (first.isPresent()) {
                    status = first.get().getStatusCode();
                    resBody = first.get().getResponseBody() == null ? "" : first.get().getResponseBody();
                    resHeaders = parseHeaders(first.get().getResponseHeaders());
                    replayed = true;
                    log.info("Replayed first response: profile={}, receiver={}, repeatKey={}, status={}",
                            code, receiver.getCode(), repeatKey, status);
                }
            }
        }

        if (!replayed) {
            ModeOutcome outcome = modeEngine.evaluate(profile, receiver, status, resBody);
            status = outcome.status();
            resBody = outcome.body();
        }

        long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
        Exchange logged = exchangeRecorder.recordReceived(profile, request.getMethod(), subPath, status, durationMs,
                reqHeaders, reqBody, resHeaders, resBody, receiver.getId(), startedAt);

        if (logged.getRepeatNumber() == 1 && status >= 200 && status < 300) {
            ruleTriggerExecutor.onReceived(profile, receiver, reqHeaders, reqBody);
        }

        ResponseEntity.BodyBuilder response = ResponseEntity.status(status);
        resHeaders.forEach(response::header);
        return response.body(resBody);
    }

    private String extractBearerToken(Map<String, String> headers) {
        String auth = headers.entrySet().stream()
                .filter(e -> e.getKey().equalsIgnoreCase("Authorization"))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
        if (auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return auth.substring(7).trim();
        }
        return null;
    }

    private String extractRepeatKey(Profile profile, Map<String, String> headers, String body) {
        String keyName = profile.getRepeatKeyName();
        if (keyName == null || keyName.isBlank()) {
            return null;
        }
        if ("JSON_PATH".equalsIgnoreCase(profile.getRepeatKeySource())) {
            return JsonPathUtil.readAsString(body, keyName);
        }
        return headers.entrySet().stream()
                .filter(e -> e.getKey().equalsIgnoreCase(keyName))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private String extractSubPath(String code, String requestUri) {
        String prefix = "/sys/" + code;
        String sub = requestUri.startsWith(prefix) ? requestUri.substring(prefix.length()) : requestUri;
        return sub.isEmpty() ? "/" : sub;
    }

    private Map<String, String> extractHeaders(HttpServletRequest request) {
        Map<String, String> headers = new LinkedHashMap<>();
        Collections.list(request.getHeaderNames()).forEach(name -> headers.put(name, request.getHeader(name)));
        return headers;
    }

    private Map<String, String> parseHeaders(String headersJson) {
        if (headersJson == null || headersJson.isBlank()) {
            return Map.of("Content-Type", MediaType.APPLICATION_JSON_VALUE);
        }
        try {
            return objectMapper.readValue(headersJson, new TypeReference<>() {});
        } catch (Exception ignored) {
            return Map.of("Content-Type", MediaType.APPLICATION_JSON_VALUE);
        }
    }

    private String notFoundBody(String profileCode, String path) {
        return "{\"error\":\"No matching receiver\",\"profile\":\"" + profileCode + "\",\"path\":\"" + path + "\"}";
    }

    private ResponseEntity<String> notFound(String profileCode, String path) {
        return ResponseEntity.status(404).contentType(MediaType.APPLICATION_JSON).body(notFoundBody(profileCode, path));
    }
}

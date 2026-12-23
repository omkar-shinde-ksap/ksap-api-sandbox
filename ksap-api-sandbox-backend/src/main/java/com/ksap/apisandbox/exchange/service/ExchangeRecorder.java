package com.ksap.apisandbox.exchange.service;

import com.ksap.apisandbox.common.util.JsonPathUtil;
import com.ksap.apisandbox.exchange.domain.Exchange;
import com.ksap.apisandbox.exchange.domain.ExchangeDirection;
import com.ksap.apisandbox.exchange.repository.ExchangeRepository;
import com.ksap.apisandbox.profile.domain.Profile;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class ExchangeRecorder {

    private final ExchangeRepository exchangeRepository;
    private final ObjectMapper objectMapper;
    private final int maxBodyBytes;

    public ExchangeRecorder(
            ExchangeRepository exchangeRepository,
            ObjectMapper objectMapper,
            @Value("${api-sandbox.exchange.max-body-bytes:1048576}") int maxBodyBytes) {
        this.exchangeRepository = exchangeRepository;
        this.objectMapper = objectMapper;
        this.maxBodyBytes = maxBodyBytes;
    }

    public Exchange recordReceived(
            Profile profile,
            String method,
            String url,
            int statusCode,
            long durationMs,
            Map<String, String> requestHeaders,
            String requestBody,
            Map<String, String> responseHeaders,
            String responseBody,
            UUID receiverId,
            Instant occurredAt) {

        String repeatKey = extractRepeatKey(profile, requestHeaders, requestBody);
        int repeatNumber = 1;
        if (repeatKey != null && !repeatKey.isBlank()) {
            repeatNumber = (int) exchangeRepository.countByProfileIdAndRepeatKey(profile.getId(), repeatKey) + 1;
        }

        Exchange ex = buildBase(profile.getId(), ExchangeDirection.RECEIVED, method, url, statusCode,
                durationMs, requestHeaders, requestBody, responseHeaders, responseBody, occurredAt);
        ex.setRepeatKey(repeatKey);
        ex.setRepeatNumber(repeatNumber);
        ex.setReceiverId(receiverId);
        return exchangeRepository.save(ex);
    }

    public Exchange recordSent(
            Profile profile,
            String method,
            String url,
            int statusCode,
            long durationMs,
            Map<String, String> requestHeaders,
            String requestBody,
            Map<String, String> responseHeaders,
            String responseBody,
            UUID templateId,
            UUID ruleId,
            UUID scenarioRunId,
            Instant occurredAt) {

        Exchange ex = buildBase(profile.getId(), ExchangeDirection.SENT, method, url, statusCode,
                durationMs, requestHeaders, requestBody, responseHeaders, responseBody, occurredAt);
        ex.setTemplateId(templateId);
        ex.setRuleId(ruleId);
        ex.setScenarioRunId(scenarioRunId);
        return exchangeRepository.save(ex);
    }

    private Exchange buildBase(
            UUID profileId,
            ExchangeDirection direction,
            String method,
            String url,
            int statusCode,
            long durationMs,
            Map<String, String> requestHeaders,
            String requestBody,
            Map<String, String> responseHeaders,
            String responseBody,
            Instant occurredAt) {

        BodyClip reqClip = clipBody(requestBody);
        BodyClip resClip = clipBody(responseBody);

        Exchange ex = new Exchange();
        ex.setProfileId(profileId);
        ex.setDirection(direction.name());
        ex.setMethod(method);
        ex.setUrl(url);
        ex.setStatusCode(statusCode);
        ex.setDurationMs(durationMs);
        ex.setRequestHeaders(toJson(requestHeaders));
        ex.setRequestBody(reqClip.body());
        ex.setRequestTruncated(reqClip.truncated());
        ex.setRequestBytes(reqClip.originalBytes());
        ex.setResponseHeaders(toJson(responseHeaders));
        ex.setResponseBody(resClip.body());
        ex.setResponseTruncated(resClip.truncated());
        ex.setResponseBytes(resClip.originalBytes());
        ex.setOccurredAt(occurredAt);
        return ex;
    }

    private String extractRepeatKey(Profile profile, Map<String, String> headers, String body) {
        String keyName = profile.getRepeatKeyName();
        if (keyName == null || keyName.isBlank()) {
            return null;
        }
        if ("JSON_PATH".equalsIgnoreCase(profile.getRepeatKeySource())) {
            return JsonPathUtil.readAsString(body, keyName);
        }
        if (headers == null) {
            return null;
        }
        return headers.entrySet().stream()
                .filter(e -> e.getKey().equalsIgnoreCase(keyName))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private BodyClip clipBody(String body) {
        if (body == null) {
            return new BodyClip("", false, 0);
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= maxBodyBytes) {
            return new BodyClip(body, false, bytes.length);
        }
        String clipped = new String(bytes, 0, maxBodyBytes, StandardCharsets.UTF_8);
        return new BodyClip(clipped, true, bytes.length);
    }

    private String toJson(Object value) {
        if (value == null) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    private record BodyClip(String body, boolean truncated, long originalBytes) {}
}

package com.ksap.apisandbox.send.service;

import com.ksap.apisandbox.common.util.JsonPathUtil;
import com.ksap.apisandbox.exchange.domain.Exchange;
import com.ksap.apisandbox.exchange.service.ExchangeRecorder;
import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.send.domain.Template;
import com.ksap.apisandbox.send.domain.TemplateExtract;
import com.ksap.apisandbox.send.dto.SendResultDto;
import com.ksap.apisandbox.send.repository.TemplateExtractRepository;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class RestClientSender {

    private static final Logger log = LoggerFactory.getLogger(RestClientSender.class);

    private final RestClient restClient;
    private final PlaceholderRenderer placeholderRenderer;
    private final OutboundAuthProvider authProvider;
    private final TemplateExtractRepository extractRepository;
    private final ExchangeRecorder exchangeRecorder;
    private final ObjectMapper objectMapper;

    public RestClientSender(
            RestClient restClient,
            PlaceholderRenderer placeholderRenderer,
            OutboundAuthProvider authProvider,
            TemplateExtractRepository extractRepository,
            ExchangeRecorder exchangeRecorder,
            ObjectMapper objectMapper) {
        this.restClient = restClient;
        this.placeholderRenderer = placeholderRenderer;
        this.authProvider = authProvider;
        this.extractRepository = extractRepository;
        this.exchangeRecorder = exchangeRecorder;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> preview(
            Profile profile,
            Template template,
            Map<String, String> runVars,
            Map<String, String> reqHeaders,
            String reqBody) {

        String renderedPath = placeholderRenderer.render(profile, template.getPathTemplate(), runVars, reqHeaders, reqBody);
        String renderedBody = placeholderRenderer.render(profile, template.getBodyTemplate(), runVars, reqHeaders, reqBody);
        Map<String, String> renderedHeaders = renderHeaders(profile, template.getHeaders(), runVars, reqHeaders, reqBody);
        return Map.of(
                "method", template.getHttpMethod(),
                "url", joinUrl(profile.getTargetBaseUrl(), renderedPath),
                "headers", renderedHeaders,
                "body", renderedBody
        );
    }

    public SendResultDto sendTemplate(
            Profile profile,
            Template template,
            Map<String, String> runVars,
            Map<String, String> reqHeaders,
            String reqBody,
            String overrideBody,
            UUID ruleId,
            UUID scenarioRunId,
            boolean storeInSession) {

        String renderedPath = placeholderRenderer.render(profile, template.getPathTemplate(), runVars, reqHeaders, reqBody);
        String fullUrl = joinUrl(profile.getTargetBaseUrl(), renderedPath);
        String finalBody = overrideBody != null
                ? overrideBody
                : placeholderRenderer.render(profile, template.getBodyTemplate(), runVars, reqHeaders, reqBody);
        Map<String, String> headers = renderHeaders(profile, template.getHeaders(), runVars, reqHeaders, reqBody);

        SendResultDto result = executeRaw(profile, template.getHttpMethod(), fullUrl, headers, finalBody,
                template.getId(), ruleId, scenarioRunId, false);

        Map<String, String> extracted = runExtracts(template.getId(), finalBody, result.responseBody());
        if (!extracted.isEmpty()) {
            placeholderRenderer.recordLastExtracted(profile.getId(), template.getCode(), extracted);
            if (storeInSession) {
                extracted.forEach((k, v) -> placeholderRenderer.putSessionVar(profile.getId(), k, v));
            }
            if (runVars != null) {
                runVars.putAll(extracted);
            }
        }

        return new SendResultDto(result.exchangeId(), result.method(), result.url(),
                result.statusCode(), result.durationMs(), result.responseBody(), extracted);
    }

    public SendResultDto executeRaw(
            Profile profile,
            String method,
            String url,
            Map<String, String> baseHeaders,
            String body,
            UUID templateId,
            UUID ruleId,
            UUID scenarioRunId,
            boolean isRetryAfter401) {

        Instant startedAt = Instant.now();
        long startNanos = System.nanoTime();

        Map<String, String> finalHeaders = new LinkedHashMap<>();
        if (baseHeaders != null) {
            finalHeaders.putAll(baseHeaders);
        }
        finalHeaders.putAll(authProvider.buildAuthHeaders(profile, isRetryAfter401));

        int statusCode;
        String responseBody;
        Map<String, String> responseHeaders = new LinkedHashMap<>();

        try {
            RestClient.RequestBodySpec spec = restClient
                    .method(HttpMethod.valueOf(method.toUpperCase()))
                    .uri(url);
            finalHeaders.forEach(spec::header);
            if (body != null && !body.isEmpty() && !method.equalsIgnoreCase("GET") && !method.equalsIgnoreCase("DELETE")) {
                spec.body(body);
            }
            ResponseEntity<String> response = spec.retrieve().toEntity(String.class);
            statusCode = response.getStatusCode().value();
            responseBody = response.getBody() == null ? "" : response.getBody();
            response.getHeaders().forEach((k, v) -> responseHeaders.put(k, String.join(",", v)));
        } catch (RestClientResponseException e) {
            statusCode = e.getStatusCode().value();
            responseBody = e.getResponseBodyAsString();
            if (e.getResponseHeaders() != null) {
                e.getResponseHeaders().forEach((k, v) -> responseHeaders.put(k, String.join(",", v)));
            }
            if (statusCode == 401
                    && !isRetryAfter401
                    && "OAUTH2_CC".equalsIgnoreCase(profile.getTargetAuthType())) {
                log.info("Outbound 401 on OAUTH2_CC, refreshing token and retrying: profile={}, url={}",
                        profile.getCode(), url);
                authProvider.evictToken(profile.getId());
                return executeRaw(profile, method, url, baseHeaders, body, templateId, ruleId, scenarioRunId, true);
            }
            log.warn("Outbound error response: profile={}, {} {} -> {}",
                    profile.getCode(), method.toUpperCase(), url, statusCode);
        } catch (Exception e) {
            log.error("Outbound call failed: profile={}, {} {}, error={}",
                    profile.getCode(), method.toUpperCase(), url, e.getMessage(), e);
            throw e;
        }

        long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
        log.info("Outbound sent: profile={}, {} {} -> {} ({} ms)",
                profile.getCode(), method.toUpperCase(), url, statusCode, durationMs);
        Exchange saved = exchangeRecorder.recordSent(profile, method.toUpperCase(), url, statusCode, durationMs,
                finalHeaders, body, responseHeaders, responseBody, templateId, ruleId, scenarioRunId, startedAt);

        return new SendResultDto(saved.getId(), method.toUpperCase(), url, statusCode, durationMs, responseBody, Map.of());
    }

    private Map<String, String> runExtracts(UUID templateId, String reqBody, String resBody) {
        List<TemplateExtract> extracts = extractRepository.findByTemplateIdOrderByVarNameAsc(templateId);
        Map<String, String> out = new LinkedHashMap<>();
        for (TemplateExtract extract : extracts) {
            String source = "REQUEST".equalsIgnoreCase(extract.getSource()) ? reqBody : resBody;
            String value = JsonPathUtil.readAsString(source, extract.getJsonPath());
            if (value != null) {
                out.put(extract.getVarName(), value);
            }
        }
        return out;
    }

    private Map<String, String> renderHeaders(
            Profile profile,
            String headersJson,
            Map<String, String> runVars,
            Map<String, String> reqHeaders,
            String reqBody) {

        Map<String, String> out = new LinkedHashMap<>();
        if (headersJson == null || headersJson.isBlank()) {
            out.put("Content-Type", "application/json");
            return out;
        }
        try {
            Map<String, String> raw = objectMapper.readValue(headersJson, new TypeReference<>() {});
            raw.forEach((k, v) -> out.put(k, placeholderRenderer.render(profile, v, runVars, reqHeaders, reqBody)));
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid headers JSON in template");
        }
        return out;
    }

    private String joinUrl(String baseUrl, String path) {
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String rel = path.startsWith("/") ? path : "/" + path;
        return base + rel;
    }
}

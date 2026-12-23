package com.ksap.apisandbox.exchange.service;

import com.ksap.apisandbox.exchange.domain.Exchange;
import com.ksap.apisandbox.exchange.repository.ExchangeRepository;
import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.profile.service.ProfileService;
import com.ksap.apisandbox.send.domain.Template;
import com.ksap.apisandbox.send.dto.SendResultDto;
import com.ksap.apisandbox.send.service.RestClientSender;
import com.ksap.apisandbox.send.service.TemplateService;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class ExchangeService {

    private final ExchangeRepository exchangeRepository;
    private final ProfileService profileService;
    private final RestClientSender sender;
    private final TemplateService templateService;
    private final ObjectMapper objectMapper;

    public ExchangeService(
            ExchangeRepository exchangeRepository,
            ProfileService profileService,
            RestClientSender sender,
            TemplateService templateService,
            ObjectMapper objectMapper) {
        this.exchangeRepository = exchangeRepository;
        this.profileService = profileService;
        this.sender = sender;
        this.templateService = templateService;
        this.objectMapper = objectMapper;
    }

    public List<Exchange> search(UUID profileId, String direction, Integer minStatus, Integer maxStatus, UUID runId, String q) {
        List<Exchange> base = profileId == null
                ? exchangeRepository.findTop200ByOrderByOccurredAtDesc()
                : exchangeRepository.findTop200ByProfileIdOrderByOccurredAtDesc(profileId);

        String needle = (q == null || q.isBlank()) ? null : q.toLowerCase();
        return base.stream()
                .filter(e -> direction == null || direction.isBlank() || e.getDirection().equalsIgnoreCase(direction))
                .filter(e -> minStatus == null || e.getStatusCode() >= minStatus)
                .filter(e -> maxStatus == null || e.getStatusCode() <= maxStatus)
                .filter(e -> runId == null || runId.equals(e.getScenarioRunId()))
                .filter(e -> needle == null
                        || (e.getUrl() != null && e.getUrl().toLowerCase().contains(needle))
                        || (e.getRequestBody() != null && e.getRequestBody().toLowerCase().contains(needle))
                        || (e.getResponseBody() != null && e.getResponseBody().toLowerCase().contains(needle)))
                .toList();
    }

    public Exchange get(UUID id) {
        return exchangeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Exchange not found: " + id));
    }

    public List<Map<String, Object>> groupByRepeatKey(UUID profileId) {
        List<Exchange> base = profileId == null
                ? exchangeRepository.findTop200ByOrderByOccurredAtDesc()
                : exchangeRepository.findTop200ByProfileIdOrderByOccurredAtDesc(profileId);

        Map<String, List<Exchange>> grouped = base.stream()
                .filter(e -> e.getRepeatKey() != null && !e.getRepeatKey().isBlank())
                .collect(Collectors.groupingBy(Exchange::getRepeatKey, LinkedHashMap::new, Collectors.toList()));

        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<String, List<Exchange>> entry : grouped.entrySet()) {
            List<Exchange> attempts = entry.getValue().stream()
                    .sorted((a, b) -> a.getOccurredAt().compareTo(b.getOccurredAt()))
                    .toList();
            List<Map<String, Object>> items = new ArrayList<>();
            for (int i = 0; i < attempts.size(); i++) {
                Exchange cur = attempts.get(i);
                long deltaSec = i == 0 ? 0 : Duration.between(attempts.get(i - 1).getOccurredAt(), cur.getOccurredAt()).getSeconds();
                items.add(Map.of(
                        "attempt", i + 1,
                        "exchangeId", cur.getId(),
                        "statusCode", cur.getStatusCode(),
                        "occurredAt", cur.getOccurredAt(),
                        "secondsSincePrevious", deltaSec
                ));
            }
            out.add(Map.of("repeatKey", entry.getKey(), "attempts", items));
        }
        return out;
    }

    public SendResultDto resend(UUID exchangeId) {
        Exchange ex = get(exchangeId);
        Profile profile = profileService.getProfile(ex.getProfileId());
        Map<String, String> headers = parseHeaders(ex.getRequestHeaders());
        headers.remove("host");
        headers.remove("Host");
        headers.remove("content-length");
        headers.remove("Content-Length");
        String url = ex.getUrl().startsWith("http")
                ? ex.getUrl()
                : joinUrl(profile.getTargetBaseUrl(), ex.getUrl());
        return sender.executeRaw(profile, ex.getMethod(), url, headers, ex.getRequestBody(),
                ex.getTemplateId(), ex.getRuleId(), null, false);
    }

    public Template saveAsTemplate(UUID exchangeId, String code, String name) {
        Exchange ex = get(exchangeId);
        Template tpl = new Template();
        tpl.setProfileId(ex.getProfileId());
        tpl.setCode(code);
        tpl.setName(name);
        tpl.setHttpMethod(ex.getMethod());
        tpl.setPathTemplate(ex.getUrl());
        tpl.setHeaders(ex.getRequestHeaders());
        tpl.setBodyTemplate(ex.getRequestBody());
        return templateService.create(tpl);
    }

    private Map<String, String> parseHeaders(String headersJson) {
        if (headersJson == null || headersJson.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            return new LinkedHashMap<>(objectMapper.readValue(headersJson, new TypeReference<>() {}));
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    private String joinUrl(String baseUrl, String path) {
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String rel = path.startsWith("/") ? path : "/" + path;
        return base + rel;
    }
}

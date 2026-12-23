package com.ksap.apisandbox.receive.service;

import com.ksap.apisandbox.common.util.JsonPathUtil;
import com.ksap.apisandbox.receive.domain.Receiver;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Component
public class RequestMatcher {

    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private final ObjectMapper objectMapper;

    public RequestMatcher(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Optional<Receiver> match(
            List<Receiver> enabledReceivers,
            String method,
            String path,
            Map<String, String> headers,
            String body) {

        Receiver defaultReceiver = null;

        for (Receiver receiver : enabledReceivers) {
            if (receiver.isDefault()) {
                if (defaultReceiver == null) {
                    defaultReceiver = receiver;
                }
                continue;
            }
            if (matchesMethod(receiver.getHttpMethod(), method)
                    && pathMatcher.match(receiver.getPathPattern(), path)
                    && matchesHeaders(receiver.getHeaderConditions(), headers)
                    && matchesBody(receiver.getBodyConditions(), body)) {
                return Optional.of(receiver);
            }
        }
        return Optional.ofNullable(defaultReceiver);
    }

    public boolean matchesBodyConditions(String conditionsJson, String body) {
        return matchesBody(conditionsJson, body);
    }

    private boolean matchesMethod(String expected, String actual) {
        return "*".equals(expected)
                || "ANY".equalsIgnoreCase(expected)
                || expected.equalsIgnoreCase(actual);
    }

    private boolean matchesHeaders(String conditionsJson, Map<String, String> headers) {
        if (conditionsJson == null || conditionsJson.isBlank()) {
            return true;
        }
        try {
            Map<String, String> conditions = objectMapper.readValue(conditionsJson, new TypeReference<>() {});
            for (Map.Entry<String, String> entry : conditions.entrySet()) {
                String actual = headers.entrySet().stream()
                        .filter(h -> h.getKey().equalsIgnoreCase(entry.getKey()))
                        .map(Map.Entry::getValue)
                        .findFirst()
                        .orElse(null);
                if (actual == null || !actual.toLowerCase(Locale.ROOT)
                        .contains(entry.getValue().toLowerCase(Locale.ROOT))) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean matchesBody(String conditionsJson, String body) {
        if (conditionsJson == null || conditionsJson.isBlank()) {
            return true;
        }
        try {
            Map<String, Object> conditions = objectMapper.readValue(conditionsJson, new TypeReference<>() {});
            for (Map.Entry<String, Object> entry : conditions.entrySet()) {
                String actual = JsonPathUtil.readAsString(body, entry.getKey());
                String expected = entry.getValue() == null ? null : String.valueOf(entry.getValue());
                if (expected == null ? actual != null : !expected.equals(actual)) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

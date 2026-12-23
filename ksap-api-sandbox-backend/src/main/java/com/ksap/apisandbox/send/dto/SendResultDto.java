package com.ksap.apisandbox.send.dto;

import java.util.Map;
import java.util.UUID;

public record SendResultDto(
        UUID exchangeId,
        String method,
        String url,
        int statusCode,
        long durationMs,
        String responseBody,
        Map<String, String> extracted
) {}

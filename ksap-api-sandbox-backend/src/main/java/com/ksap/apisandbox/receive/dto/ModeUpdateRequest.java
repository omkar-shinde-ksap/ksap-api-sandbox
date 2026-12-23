package com.ksap.apisandbox.receive.dto;

public record ModeUpdateRequest(
        String mode,
        Integer failCountTarget,
        Integer slowDelayMs
) {}

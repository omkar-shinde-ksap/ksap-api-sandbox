package com.ksap.apisandbox.profile.service;

import com.ksap.apisandbox.profile.domain.Secret;
import com.ksap.apisandbox.profile.repository.SecretRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class SecretResolverService {

    private final SecretRepository secretRepository;

    public SecretResolverService(SecretRepository secretRepository) {
        this.secretRepository = secretRepository;
    }

    public Optional<String> resolve(UUID secretId) {
        if (secretId == null) {
            return Optional.empty();
        }
        Optional<Secret> secretOpt = secretRepository.findById(secretId);
        if (secretOpt.isEmpty()) {
            return Optional.empty();
        }
        Secret secret = secretOpt.get();
        String sourceType = secret.getSourceType() == null ? "" : secret.getSourceType().toUpperCase();
        String ref = secret.getReferenceValue();

        return switch (sourceType) {
            case "ENV" -> resolveEnv(ref);
            case "FILE" -> resolveFile(ref);
            default -> Optional.empty();
        };
    }

    private Optional<String> resolveEnv(String ref) {
        if (ref == null || ref.isBlank()) {
            return Optional.empty();
        }
        String varName = ref.startsWith("env://") ? ref.substring("env://".length()) : ref;
        if (varName.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(System.getenv(varName));
    }

    private Optional<String> resolveFile(String ref) {
        if (ref == null || ref.isBlank()) {
            return Optional.empty();
        }
        String pathText = ref.startsWith("file://") ? ref.substring("file://".length()) : ref;
        if (pathText.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readString(Path.of(pathText), StandardCharsets.UTF_8).trim());
        } catch (IOException e) {
            return Optional.empty();
        }
    }
}

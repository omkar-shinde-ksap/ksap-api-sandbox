package com.ksap.apisandbox.receive.service;

import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.profile.service.SecretResolverService;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class TokenReceiverService {

    private final SecretResolverService secretResolverService;
    private final Map<String, IssuedToken> tokens = new ConcurrentHashMap<>();

    public TokenReceiverService(SecretResolverService secretResolverService) {
        this.secretResolverService = secretResolverService;
    }

    public boolean areCredentialsValid(Profile profile, String clientId, String clientSecret) {
        String expectedClientId = profile.getTokenClientId();
        if (expectedClientId != null && !expectedClientId.isBlank() && !expectedClientId.equals(clientId)) {
            return false;
        }
        if (profile.getTokenSecretId() != null) {
            Optional<String> expectedSecret = secretResolverService.resolve(profile.getTokenSecretId());
            if (expectedSecret.isEmpty() || !expectedSecret.get().equals(clientSecret)) {
                return false;
            }
        }
        return true;
    }

    public IssuedToken issueToken(Profile profile) {
        int ttlSeconds = (profile.getTokenTtlSeconds() != null && profile.getTokenTtlSeconds() > 0)
                ? profile.getTokenTtlSeconds()
                : 3600;
        String tokenValue = "sandbox-" + UUID.randomUUID();
        Instant expiresAt = Instant.now().plusSeconds(ttlSeconds);
        IssuedToken issued = new IssuedToken(tokenValue, profile.getId(), ttlSeconds, expiresAt);
        tokens.put(tokenValue, issued);
        return issued;
    }

    public boolean isValidToken(UUID profileId, String tokenValue) {
        if (tokenValue == null || tokenValue.isBlank()) {
            return false;
        }
        IssuedToken issued = tokens.get(tokenValue);
        if (issued == null) {
            return false;
        }
        if (Instant.now().isAfter(issued.expiresAt())) {
            tokens.remove(tokenValue);
            return false;
        }
        return issued.profileId().equals(profileId);
    }

    public record IssuedToken(String accessToken, UUID profileId, int expiresIn, Instant expiresAt) {}
}

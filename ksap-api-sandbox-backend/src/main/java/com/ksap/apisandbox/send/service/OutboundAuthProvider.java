package com.ksap.apisandbox.send.service;

import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.profile.service.SecretResolverService;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class OutboundAuthProvider {

    private final SecretResolverService secretResolverService;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final Map<UUID, CachedToken> tokenCache = new ConcurrentHashMap<>();

    public OutboundAuthProvider(
            SecretResolverService secretResolverService,
            RestClient restClient,
            ObjectMapper objectMapper) {
        this.secretResolverService = secretResolverService;
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

    public Map<String, String> buildAuthHeaders(Profile profile, boolean forceRefresh) {
        String authType = profile.getTargetAuthType() == null ? "NONE" : profile.getTargetAuthType().toUpperCase();
        Map<String, String> config = parseConfig(profile.getTargetAuthConfig());
        Map<String, String> headers = new LinkedHashMap<>();

        return switch (authType) {
            case "NONE" -> headers;
            case "BASIC" -> {
                String user = config.getOrDefault("username", "");
                String pass = resolveSecret(profile, config, "password");
                String encoded = Base64.getEncoder().encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
                headers.put("Authorization", "Basic " + encoded);
                yield headers;
            }
            case "BEARER_STATIC" -> {
                headers.put("Authorization", "Bearer " + resolveSecret(profile, config, "token"));
                yield headers;
            }
            case "API_KEY_HEADER" -> {
                String headerName = config.getOrDefault("headerName", "X-API-Key");
                headers.put(headerName, resolveSecret(profile, config, "apiKey"));
                yield headers;
            }
            case "OAUTH2_CC" -> {
                String token = getOAuth2Token(profile, config, forceRefresh);
                headers.put("Authorization", "Bearer " + token);
                yield headers;
            }
            default -> throw new IllegalArgumentException("Unsupported targetAuthType: " + authType);
        };
    }

    public void evictToken(UUID profileId) {
        tokenCache.remove(profileId);
    }

    private String getOAuth2Token(Profile profile, Map<String, String> config, boolean forceRefresh) {
        CachedToken cached = tokenCache.get(profile.getId());
        if (!forceRefresh && cached != null && Instant.now().isBefore(cached.expiresAt())) {
            return cached.accessToken();
        }

        String tokenUrl = config.get("tokenUrl");
        String clientId = config.get("clientId");
        String scope = config.get("scope");
        if (tokenUrl == null || tokenUrl.isBlank() || clientId == null || clientId.isBlank()) {
            throw new IllegalArgumentException("OAUTH2_CC requires tokenUrl and clientId in targetAuthConfig");
        }
        String clientSecret = resolveSecret(profile, config, "clientSecret");

        StringBuilder form = new StringBuilder();
        form.append("grant_type=client_credentials");
        form.append("&client_id=").append(URLEncoder.encode(clientId, StandardCharsets.UTF_8));
        form.append("&client_secret=").append(URLEncoder.encode(clientSecret, StandardCharsets.UTF_8));
        if (scope != null && !scope.isBlank()) {
            form.append("&scope=").append(URLEncoder.encode(scope, StandardCharsets.UTF_8));
        }

        try {
            ResponseEntity<String> response = restClient.post()
                    .uri(tokenUrl)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form.toString())
                    .retrieve()
                    .toEntity(String.class);

            JsonNode json = objectMapper.readTree(response.getBody() == null ? "{}" : response.getBody());
            String accessToken = json.path("access_token").asString("");
            long expiresIn = json.path("expires_in").asLong(3600);
            if (accessToken.isBlank()) {
                throw new IllegalStateException("Token endpoint returned empty access_token");
            }
            Instant expiresAt = Instant.now().plusSeconds(Math.max(10, expiresIn - 30));
            tokenCache.put(profile.getId(), new CachedToken(accessToken, expiresAt));
            return accessToken;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 401) {
                tokenCache.remove(profile.getId());
                throw new IllegalStateException("OAuth2 token request rejected with 401; stopping without retry");
            }
            throw new IllegalStateException("OAuth2 token request failed with status " + e.getStatusCode().value());
        }
    }

    private String resolveSecret(Profile profile, Map<String, String> config, String directKey) {
        String direct = config.get(directKey);
        if (direct != null && !direct.isBlank()) {
            return direct;
        }
        return secretResolverService.resolve(profile.getTargetSecretId())
                .orElseThrow(() -> new IllegalStateException("Target secret missing for profile: " + profile.getCode()));
    }

    private Map<String, String> parseConfig(String configJson) {
        if (configJson == null || configJson.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(configJson, new TypeReference<>() {});
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid targetAuthConfig JSON");
        }
    }

    private record CachedToken(String accessToken, Instant expiresAt) {}
}

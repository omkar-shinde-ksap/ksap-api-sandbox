package com.ksap.apisandbox.receive.web;

import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.profile.repository.ProfileRepository;
import com.ksap.apisandbox.receive.service.TokenReceiverService;
import com.ksap.apisandbox.receive.service.TokenReceiverService.IssuedToken;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TokenController {

    private static final Logger log = LoggerFactory.getLogger(TokenController.class);

    private final ProfileRepository profileRepository;
    private final TokenReceiverService tokenReceiverService;

    public TokenController(ProfileRepository profileRepository, TokenReceiverService tokenReceiverService) {
        this.profileRepository = profileRepository;
        this.tokenReceiverService = tokenReceiverService;
    }

    @PostMapping(value = "/sys/{code}/oauth/token", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> issueToken(
            @PathVariable String code,
            @RequestParam(name = "grant_type", required = false) String grantType,
            @RequestParam(name = "client_id", required = false) String formClientId,
            @RequestParam(name = "client_secret", required = false) String formClientSecret,
            HttpServletRequest request) {

        Optional<Profile> profileOpt = profileRepository.findByCode(code);
        if (profileOpt.isEmpty() || !profileOpt.get().isEnabled() || !profileOpt.get().isTokenReceiverEnabled()) {
            log.warn("Token request rejected (disabled or missing): profile={}", code);
            return ResponseEntity.status(404).body(Map.of("error", "Token receiver is not enabled for profile: " + code));
        }

        Profile profile = profileOpt.get();
        if ("DOWN".equalsIgnoreCase(profile.getOverrideMode())) {
            log.warn("Token request returned 503 (DOWN mode): profile={}", code);
            return ResponseEntity.status(503).body(Map.of("error", "Service Unavailable (DOWN mode)"));
        }
        if ("AUTH_FAIL".equalsIgnoreCase(profile.getOverrideMode())) {
            log.warn("Token request returned 401 (AUTH_FAIL mode): profile={}", code);
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized (AUTH_FAIL mode)"));
        }
        if (!"client_credentials".equals(grantType)) {
            log.warn("Token request unsupported grant_type={} for profile={}", grantType, code);
            return ResponseEntity.badRequest().body(Map.of("error", "unsupported_grant_type"));
        }

        String[] creds = extractClientCredentials(request.getHeader("Authorization"), formClientId, formClientSecret);
        if (!tokenReceiverService.areCredentialsValid(profile, creds[0], creds[1])) {
            log.warn("Token request invalid client credentials: profile={}", code);
            return ResponseEntity.status(401).body(Map.of("error", "invalid_client"));
        }

        IssuedToken issued = tokenReceiverService.issueToken(profile);
        log.info("Token issued: profile={}, expiresIn={}s", code, issued.expiresIn());
        return ResponseEntity.ok(Map.of(
                "access_token", issued.accessToken(),
                "token_type", "Bearer",
                "expires_in", issued.expiresIn()
        ));
    }

    private String[] extractClientCredentials(String authHeader, String formClientId, String formClientSecret) {
        if (authHeader != null && authHeader.regionMatches(true, 0, "Basic ", 0, 6)) {
            try {
                byte[] decoded = Base64.getDecoder().decode(authHeader.substring(6).trim());
                String pair = new String(decoded, StandardCharsets.UTF_8);
                int idx = pair.indexOf(':');
                if (idx >= 0) {
                    return new String[]{pair.substring(0, idx), pair.substring(idx + 1)};
                }
            } catch (IllegalArgumentException ignored) {
                return new String[]{null, null};
            }
        }
        return new String[]{formClientId, formClientSecret};
    }
}

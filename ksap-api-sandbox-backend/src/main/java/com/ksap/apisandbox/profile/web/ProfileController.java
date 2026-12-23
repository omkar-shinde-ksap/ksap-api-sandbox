package com.ksap.apisandbox.profile.web;

import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.profile.domain.ProfileVariable;
import com.ksap.apisandbox.profile.domain.Secret;
import com.ksap.apisandbox.profile.service.ProfileImportExportService;
import com.ksap.apisandbox.profile.service.ProfileService;
import com.ksap.apisandbox.send.domain.Template;
import com.ksap.apisandbox.send.dto.SendResultDto;
import com.ksap.apisandbox.send.service.RestClientSender;
import com.ksap.apisandbox.send.service.TemplateService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sandbox/profiles")
public class ProfileController {

    private final ProfileService profileService;
    private final ProfileImportExportService importExportService;
    private final TemplateService templateService;
    private final RestClientSender sender;

    public ProfileController(
            ProfileService profileService,
            ProfileImportExportService importExportService,
            TemplateService templateService,
            RestClientSender sender) {
        this.profileService = profileService;
        this.importExportService = importExportService;
        this.templateService = templateService;
        this.sender = sender;
    }

    @GetMapping
    public List<Profile> list() {
        return profileService.listProfiles();
    }

    @GetMapping("/{id}")
    public Profile get(@PathVariable UUID id) {
        return profileService.getProfile(id);
    }

    @PostMapping
    public ResponseEntity<Profile> create(@RequestBody Profile profile) {
        return ResponseEntity.status(201).body(profileService.createProfile(profile));
    }

    @PutMapping("/{id}")
    public Profile update(@PathVariable UUID id, @RequestBody Profile profile) {
        return profileService.updateProfile(id, profile);
    }

    @PatchMapping("/{id}/enabled")
    public Profile setEnabled(@PathVariable UUID id, @RequestBody Map<String, Boolean> body) {
        return profileService.setEnabled(id, Boolean.TRUE.equals(body.get("enabled")));
    }

    @PatchMapping("/{id}/override-mode")
    public Profile setOverrideMode(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        return profileService.setOverrideMode(id, body.get("overrideMode"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        profileService.deleteProfile(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/variables")
    public List<ProfileVariable> listVariables(@PathVariable UUID id) {
        return profileService.listVariables(id);
    }

    @PostMapping("/{id}/variables")
    public ProfileVariable upsertVariable(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        return profileService.upsertVariable(id, body.get("varKey"), body.get("varValue"));
    }

    @DeleteMapping("/{id}/variables/{variableId}")
    public ResponseEntity<Void> deleteVariable(@PathVariable UUID id, @PathVariable UUID variableId) {
        profileService.deleteVariable(id, variableId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/secrets")
    public List<Secret> listSecrets(@PathVariable UUID id) {
        return profileService.listSecrets(id);
    }

    @PostMapping("/{id}/secrets")
    public ResponseEntity<Secret> createSecret(@PathVariable UUID id, @RequestBody Secret secret) {
        return ResponseEntity.status(201).body(profileService.createSecret(id, secret));
    }

    @PutMapping("/{id}/secrets/{secretId}")
    public Secret updateSecret(@PathVariable UUID id, @PathVariable UUID secretId, @RequestBody Secret secret) {
        return profileService.updateSecret(id, secretId, secret);
    }

    @DeleteMapping("/{id}/secrets/{secretId}")
    public ResponseEntity<Void> deleteSecret(@PathVariable UUID id, @PathVariable UUID secretId) {
        profileService.deleteSecret(id, secretId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/export")
    public Map<String, Object> exportProfile(@PathVariable UUID id) {
        return importExportService.exportProfile(id);
    }

    @PostMapping("/import")
    public ResponseEntity<Map<String, Object>> importProfile(@RequestBody Map<String, Object> payload) {
        return ResponseEntity.status(201).body(importExportService.importProfile(payload));
    }

    @PostMapping("/{id}/check-status")
    public SendResultDto checkStatus(@PathVariable UUID id, @RequestBody(required = false) Map<String, String> vars) {
        Profile profile = profileService.getProfile(id);
        if (profile.getStatusTemplateId() == null) {
            throw new IllegalArgumentException("statusTemplateId is not configured on profile: " + profile.getCode());
        }
        Template statusTemplate = templateService.get(profile.getStatusTemplateId());
        Map<String, String> merged = vars == null ? new LinkedHashMap<>() : new LinkedHashMap<>(vars);
        return sender.sendTemplate(profile, statusTemplate, merged, Map.of(), "", null, null, null, false);
    }
}

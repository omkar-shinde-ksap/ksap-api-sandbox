package com.ksap.apisandbox.send.web;

import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.profile.service.ProfileService;
import com.ksap.apisandbox.send.domain.Template;
import com.ksap.apisandbox.send.domain.TemplateExtract;
import com.ksap.apisandbox.send.dto.SendResultDto;
import com.ksap.apisandbox.send.service.PlaceholderRenderer;
import com.ksap.apisandbox.send.service.RestClientSender;
import com.ksap.apisandbox.send.service.TemplateService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sandbox/templates")
public class TemplateController {

    private final TemplateService templateService;
    private final ProfileService profileService;
    private final RestClientSender sender;
    private final PlaceholderRenderer placeholderRenderer;

    public TemplateController(
            TemplateService templateService,
            ProfileService profileService,
            RestClientSender sender,
            PlaceholderRenderer placeholderRenderer) {
        this.templateService = templateService;
        this.profileService = profileService;
        this.sender = sender;
        this.placeholderRenderer = placeholderRenderer;
    }

    @GetMapping
    public List<Template> list(@RequestParam(required = false) UUID profileId) {
        return templateService.list(profileId);
    }

    @GetMapping("/{id}")
    public Template get(@PathVariable UUID id) {
        return templateService.get(id);
    }

    @PostMapping
    public ResponseEntity<Template> create(@RequestBody Template template) {
        return ResponseEntity.status(201).body(templateService.create(template));
    }

    @PutMapping("/{id}")
    public Template update(@PathVariable UUID id, @RequestBody Template template) {
        return templateService.update(id, template);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        templateService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/extracts")
    public List<TemplateExtract> listExtracts(@PathVariable UUID id) {
        return templateService.listExtracts(id);
    }

    @PostMapping("/{id}/extracts")
    public ResponseEntity<TemplateExtract> addExtract(@PathVariable UUID id, @RequestBody TemplateExtract extract) {
        return ResponseEntity.status(201).body(templateService.addExtract(id, extract));
    }

    @DeleteMapping("/{id}/extracts/{extractId}")
    public ResponseEntity<Void> deleteExtract(@PathVariable UUID id, @PathVariable UUID extractId) {
        templateService.deleteExtract(id, extractId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/render")
    public Map<String, Object> render(@PathVariable UUID id, @RequestBody(required = false) Map<String, String> vars) {
        Template tpl = templateService.get(id);
        Profile profile = profileService.getProfile(tpl.getProfileId());
        return sender.preview(profile, tpl, vars == null ? Map.of() : vars, Map.of(), "");
    }

    @PostMapping("/{id}/send")
    public SendResultDto send(@PathVariable UUID id, @RequestBody(required = false) SendRequest request) {
        Template tpl = templateService.get(id);
        Profile profile = profileService.getProfile(tpl.getProfileId());
        Map<String, String> vars = (request != null && request.variables() != null) ? request.variables() : Map.of();
        String overrideBody = request == null ? null : request.overrideBody();
        return sender.sendTemplate(profile, tpl, new java.util.LinkedHashMap<>(vars), Map.of(), "", overrideBody, null, null, true);
    }

    @GetMapping("/session-vars/{profileId}")
    public Map<String, String> getSessionVars(@PathVariable UUID profileId) {
        return placeholderRenderer.getSessionVars(profileId);
    }

    @DeleteMapping("/session-vars/{profileId}")
    public ResponseEntity<Void> clearSessionVars(@PathVariable UUID profileId) {
        placeholderRenderer.clearSessionVars(profileId);
        return ResponseEntity.noContent().build();
    }

    public record SendRequest(Map<String, String> variables, String overrideBody) {}
}

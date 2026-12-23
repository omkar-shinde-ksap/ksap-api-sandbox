package com.ksap.apisandbox.send.service;

import com.ksap.apisandbox.profile.repository.ProfileRepository;
import com.ksap.apisandbox.send.domain.Template;
import com.ksap.apisandbox.send.domain.TemplateExtract;
import com.ksap.apisandbox.send.repository.TemplateExtractRepository;
import com.ksap.apisandbox.send.repository.TemplateRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TemplateService {

    private final TemplateRepository templateRepository;
    private final TemplateExtractRepository extractRepository;
    private final ProfileRepository profileRepository;

    public TemplateService(
            TemplateRepository templateRepository,
            TemplateExtractRepository extractRepository,
            ProfileRepository profileRepository) {
        this.templateRepository = templateRepository;
        this.extractRepository = extractRepository;
        this.profileRepository = profileRepository;
    }

    public List<Template> list(UUID profileId) {
        if (profileId == null) {
            return templateRepository.findAll();
        }
        return templateRepository.findByProfileIdOrderByCodeAsc(profileId);
    }

    public Template get(UUID id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Template not found: " + id));
    }

    @Transactional
    public Template create(Template input) {
        if (input.getProfileId() == null || !profileRepository.existsById(input.getProfileId())) {
            throw new IllegalArgumentException("Valid profileId is required");
        }
        if (input.getCode() == null || input.getCode().isBlank()) {
            throw new IllegalArgumentException("code is required");
        }
        if (input.getName() == null || input.getName().isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        if (input.getHttpMethod() == null || input.getHttpMethod().isBlank()) {
            throw new IllegalArgumentException("httpMethod is required");
        }
        if (input.getPathTemplate() == null || input.getPathTemplate().isBlank()) {
            throw new IllegalArgumentException("pathTemplate is required");
        }
        Template tpl = new Template();
        applyFields(tpl, input);
        return templateRepository.save(tpl);
    }

    @Transactional
    public Template update(UUID id, Template input) {
        Template tpl = get(id);
        applyFields(tpl, input);
        return templateRepository.save(tpl);
    }

    @Transactional
    public void delete(UUID id) {
        if (!templateRepository.existsById(id)) {
            throw new IllegalArgumentException("Template not found: " + id);
        }
        templateRepository.deleteById(id);
    }

    public List<TemplateExtract> listExtracts(UUID templateId) {
        get(templateId);
        return extractRepository.findByTemplateIdOrderByVarNameAsc(templateId);
    }

    @Transactional
    public TemplateExtract addExtract(UUID templateId, TemplateExtract input) {
        get(templateId);
        if (input.getVarName() == null || input.getVarName().isBlank()) {
            throw new IllegalArgumentException("varName is required");
        }
        if (input.getJsonPath() == null || input.getJsonPath().isBlank()) {
            throw new IllegalArgumentException("jsonPath is required");
        }
        TemplateExtract extract = new TemplateExtract();
        extract.setTemplateId(templateId);
        extract.setSource(input.getSource() == null ? "RESPONSE" : input.getSource().toUpperCase());
        extract.setVarName(input.getVarName());
        extract.setJsonPath(input.getJsonPath());
        return extractRepository.save(extract);
    }

    @Transactional
    public void deleteExtract(UUID templateId, UUID extractId) {
        TemplateExtract extract = extractRepository.findById(extractId)
                .orElseThrow(() -> new IllegalArgumentException("Extract not found: " + extractId));
        if (!extract.getTemplateId().equals(templateId)) {
            throw new IllegalArgumentException("Extract does not belong to template");
        }
        extractRepository.delete(extract);
    }

    private void applyFields(Template target, Template input) {
        if (input.getProfileId() != null) {
            target.setProfileId(input.getProfileId());
        }
        if (input.getCode() != null && !input.getCode().isBlank()) {
            target.setCode(input.getCode());
        }
        if (input.getName() != null && !input.getName().isBlank()) {
            target.setName(input.getName());
        }
        if (input.getHttpMethod() != null && !input.getHttpMethod().isBlank()) {
            target.setHttpMethod(input.getHttpMethod().toUpperCase());
        }
        if (input.getPathTemplate() != null && !input.getPathTemplate().isBlank()) {
            target.setPathTemplate(input.getPathTemplate());
        }
        target.setHeaders(input.getHeaders());
        target.setBodyTemplate(input.getBodyTemplate());
    }
}

package com.ksap.apisandbox.profile.service;

import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.profile.domain.ProfileVariable;
import com.ksap.apisandbox.profile.repository.ProfileRepository;
import com.ksap.apisandbox.profile.repository.ProfileVariableRepository;
import com.ksap.apisandbox.receive.domain.Receiver;
import com.ksap.apisandbox.receive.repository.ReceiverRepository;
import com.ksap.apisandbox.rule.domain.Rule;
import com.ksap.apisandbox.rule.repository.RuleRepository;
import com.ksap.apisandbox.scenario.domain.Scenario;
import com.ksap.apisandbox.scenario.domain.ScenarioStep;
import com.ksap.apisandbox.scenario.repository.ScenarioRepository;
import com.ksap.apisandbox.scenario.repository.ScenarioStepRepository;
import com.ksap.apisandbox.send.domain.Template;
import com.ksap.apisandbox.send.domain.TemplateExtract;
import com.ksap.apisandbox.send.repository.TemplateExtractRepository;
import com.ksap.apisandbox.send.repository.TemplateRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileImportExportService {

    private final ProfileRepository profileRepository;
    private final ProfileVariableRepository variableRepository;
    private final ReceiverRepository receiverRepository;
    private final TemplateRepository templateRepository;
    private final TemplateExtractRepository extractRepository;
    private final RuleRepository ruleRepository;
    private final ScenarioRepository scenarioRepository;
    private final ScenarioStepRepository stepRepository;

    public ProfileImportExportService(
            ProfileRepository profileRepository,
            ProfileVariableRepository variableRepository,
            ReceiverRepository receiverRepository,
            TemplateRepository templateRepository,
            TemplateExtractRepository extractRepository,
            RuleRepository ruleRepository,
            ScenarioRepository scenarioRepository,
            ScenarioStepRepository stepRepository) {
        this.profileRepository = profileRepository;
        this.variableRepository = variableRepository;
        this.receiverRepository = receiverRepository;
        this.templateRepository = templateRepository;
        this.extractRepository = extractRepository;
        this.ruleRepository = ruleRepository;
        this.scenarioRepository = scenarioRepository;
        this.stepRepository = stepRepository;
    }

    public Map<String, Object> exportProfile(UUID profileId) {
        Profile profile = profileRepository.findById(profileId)
                .orElseThrow(() -> new IllegalArgumentException("Profile not found: " + profileId));

        Map<String, Object> pMap = new LinkedHashMap<>();
        pMap.put("code", profile.getCode());
        pMap.put("name", profile.getName());
        pMap.put("enabled", profile.isEnabled());
        pMap.put("targetBaseUrl", profile.getTargetBaseUrl());
        pMap.put("targetAuthType", profile.getTargetAuthType());
        pMap.put("targetAuthConfig", profile.getTargetAuthConfig());
        pMap.put("repeatKeySource", profile.getRepeatKeySource());
        pMap.put("repeatKeyName", profile.getRepeatKeyName());
        pMap.put("tokenReceiverEnabled", profile.isTokenReceiverEnabled());
        pMap.put("tokenClientId", profile.getTokenClientId());
        pMap.put("tokenTtlSeconds", profile.getTokenTtlSeconds());

        List<Map<String, Object>> vars = new ArrayList<>();
        for (ProfileVariable v : variableRepository.findByProfileIdOrderByVarKeyAsc(profileId)) {
            vars.add(Map.of("varKey", v.getVarKey(), "varValue", v.getVarValue()));
        }

        List<Receiver> receivers = receiverRepository.findByProfileIdOrderByPriorityDescCreatedAtAsc(profileId);
        List<Map<String, Object>> receiverList = new ArrayList<>();
        Map<UUID, String> receiverCodes = new LinkedHashMap<>();
        for (Receiver r : receivers) {
            receiverCodes.put(r.getId(), r.getCode());
            Map<String, Object> rm = new LinkedHashMap<>();
            rm.put("code", r.getCode());
            rm.put("name", r.getName());
            rm.put("enabled", r.isEnabled());
            rm.put("isDefault", r.isDefault());
            rm.put("priority", r.getPriority());
            rm.put("httpMethod", r.getHttpMethod());
            rm.put("pathPattern", r.getPathPattern());
            rm.put("headerConditions", r.getHeaderConditions());
            rm.put("bodyConditions", r.getBodyConditions());
            rm.put("requireToken", r.isRequireToken());
            rm.put("responseStatus", r.getResponseStatus());
            rm.put("responseHeaders", r.getResponseHeaders());
            rm.put("responseBody", r.getResponseBody());
            rm.put("responseDelayMs", r.getResponseDelayMs());
            rm.put("replayFirstResponse", r.isReplayFirstResponse());
            receiverList.add(rm);
        }

        List<Template> templates = templateRepository.findByProfileIdOrderByCodeAsc(profileId);
        List<Map<String, Object>> templateList = new ArrayList<>();
        Map<UUID, String> templateCodes = new LinkedHashMap<>();
        for (Template t : templates) {
            templateCodes.put(t.getId(), t.getCode());
            Map<String, Object> tm = new LinkedHashMap<>();
            tm.put("code", t.getCode());
            tm.put("name", t.getName());
            tm.put("httpMethod", t.getHttpMethod());
            tm.put("pathTemplate", t.getPathTemplate());
            tm.put("headers", t.getHeaders());
            tm.put("bodyTemplate", t.getBodyTemplate());
            List<Map<String, String>> extracts = new ArrayList<>();
            for (TemplateExtract ex : extractRepository.findByTemplateIdOrderByVarNameAsc(t.getId())) {
                extracts.add(Map.of("source", ex.getSource(), "varName", ex.getVarName(), "jsonPath", ex.getJsonPath()));
            }
            tm.put("extracts", extracts);
            templateList.add(tm);
        }

        List<Map<String, Object>> ruleList = new ArrayList<>();
        for (Receiver r : receivers) {
            for (Rule rule : ruleRepository.findByReceiverId(r.getId())) {
                Map<String, Object> rl = new LinkedHashMap<>();
                rl.put("name", rule.getName());
                rl.put("enabled", false);
                rl.put("receiverCode", receiverCodes.get(rule.getReceiverId()));
                rl.put("bodyConditions", rule.getBodyConditions());
                rl.put("delaySeconds", rule.getDelaySeconds());
                rl.put("templateCode", templateCodes.get(rule.getTemplateId()));
                ruleList.add(rl);
            }
        }

        List<Map<String, Object>> scenarioList = new ArrayList<>();
        for (Scenario s : scenarioRepository.findByProfileIdOrderByCodeAsc(profileId)) {
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("code", s.getCode());
            sm.put("name", s.getName());
            List<Map<String, Object>> steps = new ArrayList<>();
            for (ScenarioStep st : stepRepository.findByScenarioIdOrderBySeqAsc(s.getId())) {
                Map<String, Object> stm = new LinkedHashMap<>();
                stm.put("seq", st.getSeq());
                stm.put("stepType", st.getStepType());
                stm.put("name", st.getName());
                stm.put("configJson", st.getConfigJson());
                stm.put("continueOnFailure", st.isContinueOnFailure());
                steps.add(stm);
            }
            sm.put("steps", steps);
            scenarioList.add(sm);
        }

        Map<String, Object> export = new LinkedHashMap<>();
        export.put("profile", pMap);
        export.put("variables", vars);
        export.put("receivers", receiverList);
        export.put("templates", templateList);
        export.put("rules", ruleList);
        export.put("scenarios", scenarioList);
        return export;
    }

    @SuppressWarnings("unchecked")
    @Transactional
    public Map<String, Object> importProfile(Map<String, Object> payload) {
        Map<String, Object> pMap = (Map<String, Object>) payload.get("profile");
        if (pMap == null || pMap.get("code") == null) {
            throw new IllegalArgumentException("Import payload must contain profile.code");
        }
        String code = String.valueOf(pMap.get("code"));
        if (profileRepository.findByCode(code).isPresent()) {
            throw new IllegalStateException("Profile already exists with code: " + code);
        }

        Profile profile = new Profile();
        profile.setCode(code);
        profile.setName(String.valueOf(pMap.getOrDefault("name", code)));
        profile.setEnabled(Boolean.parseBoolean(String.valueOf(pMap.getOrDefault("enabled", true))));
        profile.setTargetBaseUrl(String.valueOf(pMap.getOrDefault("targetBaseUrl", "http://127.0.0.1:8080")));
        profile.setTargetAuthType(String.valueOf(pMap.getOrDefault("targetAuthType", "NONE")));
        profile.setTargetAuthConfig(asNullableString(pMap.get("targetAuthConfig")));
        profile.setRepeatKeySource(String.valueOf(pMap.getOrDefault("repeatKeySource", "HEADER")));
        profile.setRepeatKeyName(asNullableString(pMap.get("repeatKeyName")));
        profile.setTokenReceiverEnabled(Boolean.parseBoolean(String.valueOf(pMap.getOrDefault("tokenReceiverEnabled", false))));
        profile.setTokenClientId(asNullableString(pMap.get("tokenClientId")));
        profile.setTokenTtlSeconds(pMap.get("tokenTtlSeconds") == null ? 3600 : Integer.parseInt(String.valueOf(pMap.get("tokenTtlSeconds"))));
        profile = profileRepository.save(profile);

        List<String> warnings = new ArrayList<>();
        if (!"NONE".equalsIgnoreCase(profile.getTargetAuthType())) {
            warnings.add("secret missing: configure targetSecretId for " + profile.getTargetAuthType());
        }
        if (profile.isTokenReceiverEnabled()) {
            warnings.add("secret missing: configure tokenSecretId if client secret validation is needed");
        }

        List<Map<String, Object>> vars = (List<Map<String, Object>>) payload.getOrDefault("variables", List.of());
        for (Map<String, Object> v : vars) {
            ProfileVariable pv = new ProfileVariable();
            pv.setProfileId(profile.getId());
            pv.setVarKey(String.valueOf(v.get("varKey")));
            pv.setVarValue(String.valueOf(v.getOrDefault("varValue", "")));
            variableRepository.save(pv);
        }

        Map<String, UUID> receiverIds = new LinkedHashMap<>();
        List<Map<String, Object>> receivers = (List<Map<String, Object>>) payload.getOrDefault("receivers", List.of());
        for (Map<String, Object> rm : receivers) {
            Receiver r = new Receiver();
            r.setProfileId(profile.getId());
            r.setCode(String.valueOf(rm.get("code")));
            r.setName(String.valueOf(rm.getOrDefault("name", r.getCode())));
            r.setEnabled(Boolean.parseBoolean(String.valueOf(rm.getOrDefault("enabled", true))));
            r.setDefault(Boolean.parseBoolean(String.valueOf(rm.getOrDefault("isDefault", false))));
            r.setPriority(rm.get("priority") == null ? 100 : Integer.parseInt(String.valueOf(rm.get("priority"))));
            r.setHttpMethod(String.valueOf(rm.getOrDefault("httpMethod", "POST")));
            r.setPathPattern(String.valueOf(rm.getOrDefault("pathPattern", "/")));
            r.setHeaderConditions(asNullableString(rm.get("headerConditions")));
            r.setBodyConditions(asNullableString(rm.get("bodyConditions")));
            r.setRequireToken(Boolean.parseBoolean(String.valueOf(rm.getOrDefault("requireToken", false))));
            r.setResponseStatus(rm.get("responseStatus") == null ? 200 : Integer.parseInt(String.valueOf(rm.get("responseStatus"))));
            r.setResponseHeaders(asNullableString(rm.get("responseHeaders")));
            r.setResponseBody(asNullableString(rm.get("responseBody")));
            r.setResponseDelayMs(rm.get("responseDelayMs") == null ? 0 : Integer.parseInt(String.valueOf(rm.get("responseDelayMs"))));
            r.setReplayFirstResponse(Boolean.parseBoolean(String.valueOf(rm.getOrDefault("replayFirstResponse", false))));
            r = receiverRepository.save(r);
            receiverIds.put(r.getCode(), r.getId());
        }

        Map<String, UUID> templateIds = new LinkedHashMap<>();
        List<Map<String, Object>> templates = (List<Map<String, Object>>) payload.getOrDefault("templates", List.of());
        for (Map<String, Object> tm : templates) {
            Template t = new Template();
            t.setProfileId(profile.getId());
            t.setCode(String.valueOf(tm.get("code")));
            t.setName(String.valueOf(tm.getOrDefault("name", t.getCode())));
            t.setHttpMethod(String.valueOf(tm.getOrDefault("httpMethod", "POST")));
            t.setPathTemplate(String.valueOf(tm.getOrDefault("pathTemplate", "/")));
            t.setHeaders(asNullableString(tm.get("headers")));
            t.setBodyTemplate(asNullableString(tm.get("bodyTemplate")));
            t = templateRepository.save(t);
            templateIds.put(t.getCode(), t.getId());

            List<Map<String, Object>> extracts = (List<Map<String, Object>>) tm.getOrDefault("extracts", List.of());
            for (Map<String, Object> ex : extracts) {
                TemplateExtract te = new TemplateExtract();
                te.setTemplateId(t.getId());
                te.setSource(String.valueOf(ex.getOrDefault("source", "RESPONSE")));
                te.setVarName(String.valueOf(ex.get("varName")));
                te.setJsonPath(String.valueOf(ex.get("jsonPath")));
                extractRepository.save(te);
            }
        }

        List<Map<String, Object>> rules = (List<Map<String, Object>>) payload.getOrDefault("rules", List.of());
        for (Map<String, Object> rl : rules) {
            UUID recId = receiverIds.get(String.valueOf(rl.get("receiverCode")));
            UUID tplId = templateIds.get(String.valueOf(rl.get("templateCode")));
            if (recId == null || tplId == null) {
                warnings.add("Skipped rule with missing receiver/template reference: " + rl.get("name"));
                continue;
            }
            Rule rule = new Rule();
            rule.setName(String.valueOf(rl.get("name")));
            rule.setEnabled(false);
            rule.setReceiverId(recId);
            rule.setBodyConditions(asNullableString(rl.get("bodyConditions")));
            rule.setDelaySeconds(rl.get("delaySeconds") == null ? 0 : Integer.parseInt(String.valueOf(rl.get("delaySeconds"))));
            rule.setTemplateId(tplId);
            ruleRepository.save(rule);
        }

        List<Map<String, Object>> scenarios = (List<Map<String, Object>>) payload.getOrDefault("scenarios", List.of());
        for (Map<String, Object> sm : scenarios) {
            Scenario s = new Scenario();
            s.setProfileId(profile.getId());
            s.setCode(String.valueOf(sm.get("code")));
            s.setName(String.valueOf(sm.getOrDefault("name", s.getCode())));
            s = scenarioRepository.save(s);

            List<Map<String, Object>> steps = (List<Map<String, Object>>) sm.getOrDefault("steps", List.of());
            for (Map<String, Object> stm : steps) {
                ScenarioStep st = new ScenarioStep();
                st.setScenarioId(s.getId());
                st.setSeq(stm.get("seq") == null ? 1 : Integer.parseInt(String.valueOf(stm.get("seq"))));
                st.setStepType(String.valueOf(stm.get("stepType")).toUpperCase());
                st.setName(String.valueOf(stm.getOrDefault("name", st.getStepType())));
                st.setConfigJson(asNullableString(stm.get("configJson")));
                st.setContinueOnFailure(Boolean.parseBoolean(String.valueOf(stm.getOrDefault("continueOnFailure", false))));
                stepRepository.save(st);
            }
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("profileId", profile.getId());
        report.put("code", profile.getCode());
        report.put("receiversImported", receiverIds.size());
        report.put("templatesImported", templateIds.size());
        report.put("warnings", warnings);
        return report;
    }

    private String asNullableString(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}

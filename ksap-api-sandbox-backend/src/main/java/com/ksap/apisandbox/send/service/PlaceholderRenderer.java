package com.ksap.apisandbox.send.service;

import com.ksap.apisandbox.common.util.JsonPathUtil;
import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.profile.domain.ProfileVariable;
import com.ksap.apisandbox.profile.repository.ProfileVariableRepository;
import com.ksap.apisandbox.profile.service.ProfileService;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class PlaceholderRenderer {

    private static final Pattern TOKEN = Pattern.compile("\\{\\{([^}]+)}}");
    private static final Pattern TIME_OFFSET = Pattern.compile("^(now|today)\\s*([+-]\\d+)([smhd])$");
    private static final Pattern RANDOM_NUM = Pattern.compile("^random\\.numeric\\s+(\\d+)$");
    private static final Pattern RANDOM_ALPHA = Pattern.compile("^random\\.alpha\\s+(\\d+)$");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHA = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final ProfileVariableRepository variableRepository;
    private final ProfileService profileService;
    private final Map<UUID, Map<String, String>> sessionVars = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Map<String, String>>> lastExtracted = new ConcurrentHashMap<>();

    public PlaceholderRenderer(ProfileVariableRepository variableRepository, ProfileService profileService) {
        this.variableRepository = variableRepository;
        this.profileService = profileService;
    }

    public void putSessionVar(UUID profileId, String key, String value) {
        sessionVars.computeIfAbsent(profileId, k -> new ConcurrentHashMap<>()).put(key, value);
    }

    public Map<String, String> getSessionVars(UUID profileId) {
        return sessionVars.getOrDefault(profileId, Map.of());
    }

    public void clearSessionVars(UUID profileId) {
        sessionVars.remove(profileId);
    }

    public void recordLastExtracted(UUID profileId, String templateCode, Map<String, String> extracted) {
        if (extracted == null || extracted.isEmpty()) {
            return;
        }
        lastExtracted
                .computeIfAbsent(profileId, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(templateCode, k -> new ConcurrentHashMap<>())
                .putAll(extracted);
    }

    public String render(
            Profile profile,
            String template,
            Map<String, String> runVars,
            Map<String, String> reqHeaders,
            String reqBody) {

        if (template == null || template.isEmpty()) {
            return "";
        }

        Matcher matcher = TOKEN.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String expr = matcher.group(1).trim();
            String value = resolve(profile, expr, runVars, reqHeaders, reqBody);
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private String resolve(
            Profile profile,
            String expr,
            Map<String, String> runVars,
            Map<String, String> reqHeaders,
            String reqBody) {

        if ("now".equals(expr)) {
            return Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
        }
        if ("nowLocal".equals(expr)) {
            return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        }
        if ("today".equals(expr)) {
            return LocalDate.now(ZoneOffset.UTC).toString();
        }
        if ("uuid".equals(expr)) {
            return UUID.randomUUID().toString();
        }
        if ("seq".equals(expr)) {
            return String.valueOf(profileService.nextSeq(profile.getId()));
        }

        Matcher offset = TIME_OFFSET.matcher(expr);
        if (offset.matches()) {
            String base = offset.group(1);
            long amount = Long.parseLong(offset.group(2));
            String unit = offset.group(3);
            if ("today".equals(base)) {
                if (!"d".equals(unit)) {
                    throw new IllegalArgumentException("Unsupported unit for today: " + unit);
                }
                return LocalDate.now(ZoneOffset.UTC).plusDays(amount).toString();
            }
            ChronoUnit cu = switch (unit) {
                case "s" -> ChronoUnit.SECONDS;
                case "m" -> ChronoUnit.MINUTES;
                case "h" -> ChronoUnit.HOURS;
                default -> ChronoUnit.DAYS;
            };
            return Instant.now().truncatedTo(ChronoUnit.SECONDS).plus(amount, cu).toString();
        }

        Matcher rNum = RANDOM_NUM.matcher(expr);
        if (rNum.matches()) {
            int len = Integer.parseInt(rNum.group(1));
            StringBuilder sb = new StringBuilder(len);
            for (int i = 0; i < len; i++) {
                sb.append(RANDOM.nextInt(10));
            }
            return sb.toString();
        }

        Matcher rAlpha = RANDOM_ALPHA.matcher(expr);
        if (rAlpha.matches()) {
            int len = Integer.parseInt(rAlpha.group(1));
            StringBuilder sb = new StringBuilder(len);
            for (int i = 0; i < len; i++) {
                sb.append(ALPHA.charAt(RANDOM.nextInt(ALPHA.length())));
            }
            return sb.toString();
        }

        if (expr.startsWith("var.")) {
            String name = expr.substring(4);
            if (runVars != null && runVars.containsKey(name)) {
                return runVars.get(name);
            }
            Map<String, String> sess = sessionVars.get(profile.getId());
            if (sess != null && sess.containsKey(name)) {
                return sess.get(name);
            }
            return variableRepository.findByProfileIdAndVarKey(profile.getId(), name)
                    .map(ProfileVariable::getVarValue)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown variable: var." + name));
        }

        if (expr.startsWith("last.")) {
            String rest = expr.substring(5);
            int dot = rest.indexOf('.');
            if (dot <= 0 || dot == rest.length() - 1) {
                throw new IllegalArgumentException("Invalid last placeholder: " + expr);
            }
            String templateCode = rest.substring(0, dot);
            String varName = rest.substring(dot + 1);
            Map<String, Map<String, String>> byTpl = lastExtracted.get(profile.getId());
            if (byTpl != null && byTpl.containsKey(templateCode) && byTpl.get(templateCode).containsKey(varName)) {
                return byTpl.get(templateCode).get(varName);
            }
            throw new IllegalArgumentException("No extracted value for: last." + templateCode + "." + varName);
        }

        if (expr.startsWith("req.body.")) {
            String jsonPath = expr.substring("req.body.".length());
            String val = JsonPathUtil.readAsString(reqBody, jsonPath);
            if (val == null) {
                throw new IllegalArgumentException("Missing request body field: " + jsonPath);
            }
            return val;
        }

        if (expr.startsWith("req.header.")) {
            String headerName = expr.substring("req.header.".length());
            if (reqHeaders != null) {
                return reqHeaders.entrySet().stream()
                        .filter(e -> e.getKey().equalsIgnoreCase(headerName))
                        .map(Map.Entry::getValue)
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Missing request header: " + headerName));
            }
            throw new IllegalArgumentException("Missing request header: " + headerName);
        }

        throw new IllegalArgumentException("Unknown placeholder: {{" + expr + "}}");
    }
}

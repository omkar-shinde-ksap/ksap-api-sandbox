package com.ksap.apisandbox.rule.service;

import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.receive.domain.Receiver;
import com.ksap.apisandbox.receive.service.RequestMatcher;
import com.ksap.apisandbox.rule.domain.Rule;
import com.ksap.apisandbox.rule.repository.RuleRepository;
import com.ksap.apisandbox.send.domain.Template;
import com.ksap.apisandbox.send.repository.TemplateRepository;
import com.ksap.apisandbox.send.service.RestClientSender;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RuleTriggerExecutor {

    private static final Logger log = LoggerFactory.getLogger(RuleTriggerExecutor.class);

    private final RuleRepository ruleRepository;
    private final TemplateRepository templateRepository;
    private final RequestMatcher requestMatcher;
    private final RestClientSender sender;
    private final ScheduledExecutorService scheduler;

    public RuleTriggerExecutor(
            RuleRepository ruleRepository,
            TemplateRepository templateRepository,
            RequestMatcher requestMatcher,
            RestClientSender sender,
            ScheduledExecutorService scheduler) {
        this.ruleRepository = ruleRepository;
        this.templateRepository = templateRepository;
        this.requestMatcher = requestMatcher;
        this.sender = sender;
        this.scheduler = scheduler;
    }

    public void onReceived(Profile profile, Receiver receiver, Map<String, String> reqHeaders, String reqBody) {
        List<Rule> rules = ruleRepository.findByReceiverIdAndEnabledTrue(receiver.getId());
        for (Rule rule : rules) {
            if (!requestMatcher.matchesBodyConditions(rule.getBodyConditions(), reqBody)) {
                continue;
            }
            Map<String, String> headerCopy = new LinkedHashMap<>(reqHeaders);
            long delay = Math.max(0, rule.getDelaySeconds());
            scheduler.schedule(() -> fireRule(profile, rule, headerCopy, reqBody), delay, TimeUnit.SECONDS);
        }
    }

    private void fireRule(Profile profile, Rule rule, Map<String, String> reqHeaders, String reqBody) {
        try {
            Optional<Template> tplOpt = templateRepository.findById(rule.getTemplateId());
            if (tplOpt.isEmpty()) {
                return;
            }
            sender.sendTemplate(profile, tplOpt.get(), new LinkedHashMap<>(), reqHeaders, reqBody,
                    null, rule.getId(), null, false);
        } catch (Exception e) {
            log.warn("Rule {} failed: {}", rule.getId(), e.getMessage());
        }
    }
}

package com.ksap.apisandbox.rule.service;

import com.ksap.apisandbox.receive.repository.ReceiverRepository;
import com.ksap.apisandbox.rule.domain.Rule;
import com.ksap.apisandbox.rule.repository.RuleRepository;
import com.ksap.apisandbox.send.repository.TemplateRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RuleService {

    private final RuleRepository ruleRepository;
    private final ReceiverRepository receiverRepository;
    private final TemplateRepository templateRepository;

    public RuleService(
            RuleRepository ruleRepository,
            ReceiverRepository receiverRepository,
            TemplateRepository templateRepository) {
        this.ruleRepository = ruleRepository;
        this.receiverRepository = receiverRepository;
        this.templateRepository = templateRepository;
    }

    public List<Rule> list(UUID receiverId) {
        if (receiverId == null) {
            return ruleRepository.findAll();
        }
        return ruleRepository.findByReceiverId(receiverId);
    }

    public Rule get(UUID id) {
        return ruleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Rule not found: " + id));
    }

    @Transactional
    public Rule create(Rule input) {
        if (input.getName() == null || input.getName().isBlank()) {
            throw new IllegalArgumentException("name is required");
        }
        if (input.getReceiverId() == null || !receiverRepository.existsById(input.getReceiverId())) {
            throw new IllegalArgumentException("Valid receiverId is required");
        }
        if (input.getTemplateId() == null || !templateRepository.existsById(input.getTemplateId())) {
            throw new IllegalArgumentException("Valid templateId is required");
        }
        Rule rule = new Rule();
        rule.setName(input.getName());
        rule.setEnabled(false);
        rule.setReceiverId(input.getReceiverId());
        rule.setBodyConditions(input.getBodyConditions());
        rule.setDelaySeconds(Math.max(0, input.getDelaySeconds()));
        rule.setTemplateId(input.getTemplateId());
        return ruleRepository.save(rule);
    }

    @Transactional
    public Rule update(UUID id, Rule input) {
        Rule rule = get(id);
        if (input.getName() != null && !input.getName().isBlank()) {
            rule.setName(input.getName());
        }
        rule.setEnabled(input.isEnabled());
        if (input.getReceiverId() != null) {
            rule.setReceiverId(input.getReceiverId());
        }
        rule.setBodyConditions(input.getBodyConditions());
        rule.setDelaySeconds(Math.max(0, input.getDelaySeconds()));
        if (input.getTemplateId() != null) {
            rule.setTemplateId(input.getTemplateId());
        }
        return ruleRepository.save(rule);
    }

    @Transactional
    public Rule setEnabled(UUID id, boolean enabled) {
        Rule rule = get(id);
        rule.setEnabled(enabled);
        return ruleRepository.save(rule);
    }

    @Transactional
    public void delete(UUID id) {
        if (!ruleRepository.existsById(id)) {
            throw new IllegalArgumentException("Rule not found: " + id);
        }
        ruleRepository.deleteById(id);
    }
}

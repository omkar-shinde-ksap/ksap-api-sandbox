package com.ksap.apisandbox.rule.web;

import com.ksap.apisandbox.rule.domain.Rule;
import com.ksap.apisandbox.rule.service.RuleService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sandbox/rules")
public class RuleController {

    private final RuleService ruleService;

    public RuleController(RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping
    public List<Rule> list(@RequestParam(required = false) UUID receiverId) {
        return ruleService.list(receiverId);
    }

    @GetMapping("/{id}")
    public Rule get(@PathVariable UUID id) {
        return ruleService.get(id);
    }

    @PostMapping
    public ResponseEntity<Rule> create(@RequestBody Rule rule) {
        return ResponseEntity.status(201).body(ruleService.create(rule));
    }

    @PutMapping("/{id}")
    public Rule update(@PathVariable UUID id, @RequestBody Rule rule) {
        return ruleService.update(id, rule);
    }

    @PatchMapping("/{id}/enabled")
    public Rule setEnabled(@PathVariable UUID id, @RequestBody Map<String, Boolean> body) {
        boolean enabled = Boolean.TRUE.equals(body.get("enabled"));
        return ruleService.setEnabled(id, enabled);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        ruleService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

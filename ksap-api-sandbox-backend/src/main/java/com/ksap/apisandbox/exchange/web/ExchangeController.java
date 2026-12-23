package com.ksap.apisandbox.exchange.web;

import com.ksap.apisandbox.exchange.domain.Exchange;
import com.ksap.apisandbox.exchange.service.ExchangeService;
import com.ksap.apisandbox.send.domain.Template;
import com.ksap.apisandbox.send.dto.SendResultDto;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sandbox/exchanges")
public class ExchangeController {

    private final ExchangeService exchangeService;

    public ExchangeController(ExchangeService exchangeService) {
        this.exchangeService = exchangeService;
    }

    @GetMapping
    public List<Exchange> search(
            @RequestParam(required = false) UUID profileId,
            @RequestParam(required = false) String direction,
            @RequestParam(required = false) Integer minStatus,
            @RequestParam(required = false) Integer maxStatus,
            @RequestParam(required = false) UUID runId,
            @RequestParam(required = false) String q) {
        return exchangeService.search(profileId, direction, minStatus, maxStatus, runId, q);
    }

    @GetMapping("/{id}")
    public Exchange get(@PathVariable UUID id) {
        return exchangeService.get(id);
    }

    @GetMapping("/groups")
    public List<Map<String, Object>> groups(@RequestParam(required = false) UUID profileId) {
        return exchangeService.groupByRepeatKey(profileId);
    }

    @PostMapping("/{id}/resend")
    public SendResultDto resend(@PathVariable UUID id) {
        return exchangeService.resend(id);
    }

    @PostMapping("/{id}/save-as-template")
    public ResponseEntity<Template> saveAsTemplate(
            @PathVariable UUID id,
            @RequestBody Map<String, String> body) {
        Template tpl = exchangeService.saveAsTemplate(id, body.get("code"), body.get("name"));
        return ResponseEntity.status(201).body(tpl);
    }
}

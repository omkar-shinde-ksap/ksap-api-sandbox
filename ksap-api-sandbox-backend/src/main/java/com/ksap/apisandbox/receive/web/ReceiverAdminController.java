package com.ksap.apisandbox.receive.web;

import com.ksap.apisandbox.receive.domain.Receiver;
import com.ksap.apisandbox.receive.dto.ModeUpdateRequest;
import com.ksap.apisandbox.receive.service.ReceiverService;
import java.util.List;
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
@RequestMapping("/api/sandbox/receivers")
public class ReceiverAdminController {

    private final ReceiverService receiverService;

    public ReceiverAdminController(ReceiverService receiverService) {
        this.receiverService = receiverService;
    }

    @GetMapping
    public List<Receiver> list(@RequestParam(required = false) UUID profileId) {
        return receiverService.list(profileId);
    }

    @GetMapping("/{id}")
    public Receiver get(@PathVariable UUID id) {
        return receiverService.get(id);
    }

    @PostMapping
    public ResponseEntity<Receiver> create(@RequestBody Receiver receiver) {
        return ResponseEntity.status(201).body(receiverService.create(receiver));
    }

    @PutMapping("/{id}")
    public Receiver update(@PathVariable UUID id, @RequestBody Receiver receiver) {
        return receiverService.update(id, receiver);
    }

    @PatchMapping("/{id}/mode")
    public Receiver updateMode(@PathVariable UUID id, @RequestBody ModeUpdateRequest request) {
        return receiverService.updateMode(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        receiverService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

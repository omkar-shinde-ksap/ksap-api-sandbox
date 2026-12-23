package com.ksap.apisandbox.receive.service;

import com.ksap.apisandbox.profile.repository.ProfileRepository;
import com.ksap.apisandbox.receive.domain.Receiver;
import com.ksap.apisandbox.receive.domain.ReceiverMode;
import com.ksap.apisandbox.receive.dto.ModeUpdateRequest;
import com.ksap.apisandbox.receive.repository.ReceiverRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReceiverService {

    private final ReceiverRepository receiverRepository;
    private final ProfileRepository profileRepository;

    public ReceiverService(ReceiverRepository receiverRepository, ProfileRepository profileRepository) {
        this.receiverRepository = receiverRepository;
        this.profileRepository = profileRepository;
    }

    public List<Receiver> list(UUID profileId) {
        if (profileId == null) {
            return receiverRepository.findAll();
        }
        return receiverRepository.findByProfileIdOrderByPriorityDescCreatedAtAsc(profileId);
    }

    public Receiver get(UUID id) {
        return receiverRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Receiver not found: " + id));
    }

    @Transactional
    public Receiver create(Receiver input) {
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
        if (input.getPathPattern() == null || input.getPathPattern().isBlank()) {
            throw new IllegalArgumentException("pathPattern is required");
        }
        Receiver receiver = new Receiver();
        applyFields(receiver, input);
        return receiverRepository.save(receiver);
    }

    @Transactional
    public Receiver update(UUID id, Receiver input) {
        Receiver receiver = get(id);
        applyFields(receiver, input);
        return receiverRepository.save(receiver);
    }

    @Transactional
    public Receiver updateMode(UUID id, ModeUpdateRequest request) {
        Receiver receiver = get(id);
        ReceiverMode mode;
        try {
            mode = ReceiverMode.valueOf(request.mode().toUpperCase());
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid mode: " + request.mode());
        }
        receiver.setMode(mode.name());
        receiver.setFailCountUsed(0);
        if (request.failCountTarget() != null) {
            receiver.setFailCountTarget(request.failCountTarget());
        }
        if (request.slowDelayMs() != null) {
            receiver.setSlowDelayMs(request.slowDelayMs());
        }
        return receiverRepository.save(receiver);
    }

    @Transactional
    public void delete(UUID id) {
        if (!receiverRepository.existsById(id)) {
            throw new IllegalArgumentException("Receiver not found: " + id);
        }
        receiverRepository.deleteById(id);
    }

    private void applyFields(Receiver target, Receiver input) {
        if (input.getProfileId() != null) {
            target.setProfileId(input.getProfileId());
        }
        if (input.getCode() != null && !input.getCode().isBlank()) {
            target.setCode(input.getCode());
        }
        if (input.getName() != null && !input.getName().isBlank()) {
            target.setName(input.getName());
        }
        target.setEnabled(input.isEnabled());
        target.setDefault(input.isDefault());
        target.setPriority(input.getPriority());
        if (input.getHttpMethod() != null && !input.getHttpMethod().isBlank()) {
            target.setHttpMethod(input.getHttpMethod().toUpperCase());
        }
        if (input.getPathPattern() != null && !input.getPathPattern().isBlank()) {
            target.setPathPattern(input.getPathPattern());
        }
        target.setHeaderConditions(input.getHeaderConditions());
        target.setBodyConditions(input.getBodyConditions());
        target.setRequireToken(input.isRequireToken());
        if (input.getMode() != null && !input.getMode().isBlank()) {
            target.setMode(ReceiverMode.valueOf(input.getMode().toUpperCase()).name());
        }
        target.setFailCountTarget(input.getFailCountTarget());
        target.setSlowDelayMs(input.getSlowDelayMs());
        target.setResponseStatus(input.getResponseStatus() == 0 ? 200 : input.getResponseStatus());
        target.setResponseHeaders(input.getResponseHeaders());
        target.setResponseBody(input.getResponseBody());
        target.setResponseDelayMs(input.getResponseDelayMs());
        target.setReplayFirstResponse(input.isReplayFirstResponse());
    }
}

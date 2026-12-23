package com.ksap.apisandbox.receive.service;

import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.receive.domain.Receiver;
import com.ksap.apisandbox.receive.domain.ReceiverMode;
import com.ksap.apisandbox.receive.repository.ReceiverRepository;
import org.springframework.stereotype.Component;

@Component
public class ModeEngine {

    private final ReceiverRepository receiverRepository;

    public ModeEngine(ReceiverRepository receiverRepository) {
        this.receiverRepository = receiverRepository;
    }

    public ModeOutcome evaluate(Profile profile, Receiver receiver, int normalStatus, String normalBody)
            throws InterruptedException {

        ReceiverMode effectiveMode = resolveMode(profile, receiver);

        return switch (effectiveMode) {
            case NORMAL -> {
                sleepIfPositive(receiver.getResponseDelayMs());
                yield new ModeOutcome(normalStatus, normalBody);
            }
            case DOWN -> new ModeOutcome(503, "{\"error\":\"Service Unavailable (DOWN mode)\"}");
            case FAIL_N_THEN_OK -> {
                if (receiver.getFailCountUsed() < receiver.getFailCountTarget()) {
                    receiver.setFailCountUsed(receiver.getFailCountUsed() + 1);
                    receiverRepository.save(receiver);
                    yield new ModeOutcome(503, "{\"error\":\"Service Unavailable (FAIL_N_THEN_OK "
                            + receiver.getFailCountUsed() + "/" + receiver.getFailCountTarget() + ")\"}");
                }
                sleepIfPositive(receiver.getResponseDelayMs());
                yield new ModeOutcome(normalStatus, normalBody);
            }
            case REJECT -> new ModeOutcome(400, "{\"error\":\"Bad Request (REJECT mode)\"}");
            case SLOW -> {
                sleepIfPositive(receiver.getSlowDelayMs());
                yield new ModeOutcome(normalStatus, normalBody);
            }
            case NO_ACK -> new ModeOutcome(200, "");
            case AUTH_FAIL -> new ModeOutcome(401, "{\"error\":\"Unauthorized (AUTH_FAIL mode)\"}");
        };
    }

    private ReceiverMode resolveMode(Profile profile, Receiver receiver) {
        String raw = (profile.getOverrideMode() != null && !profile.getOverrideMode().isBlank())
                ? profile.getOverrideMode()
                : receiver.getMode();
        if (raw == null || raw.isBlank()) {
            return ReceiverMode.NORMAL;
        }
        try {
            return ReceiverMode.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ReceiverMode.NORMAL;
        }
    }

    private void sleepIfPositive(int delayMs) throws InterruptedException {
        if (delayMs > 0) {
            Thread.sleep(delayMs);
        }
    }

    public record ModeOutcome(int status, String body) {}
}

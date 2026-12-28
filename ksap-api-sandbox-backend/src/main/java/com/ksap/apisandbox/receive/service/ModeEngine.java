package com.ksap.apisandbox.receive.service;

import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.receive.domain.Receiver;
import com.ksap.apisandbox.receive.domain.ReceiverMode;
import com.ksap.apisandbox.receive.repository.ReceiverRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ModeEngine {

    private static final Logger log = LoggerFactory.getLogger(ModeEngine.class);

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
            case DOWN -> {
                log.info("Mode DOWN applied: profile={}, receiver={}", profile.getCode(), receiver.getCode());
                yield new ModeOutcome(503, "{\"error\":\"Service Unavailable (DOWN mode)\"}");
            }
            case FAIL_N_THEN_OK -> {
                if (receiver.getFailCountUsed() < receiver.getFailCountTarget()) {
                    receiver.setFailCountUsed(receiver.getFailCountUsed() + 1);
                    receiverRepository.save(receiver);
                    log.info("Mode FAIL_N_THEN_OK failing {}/{}: profile={}, receiver={}",
                            receiver.getFailCountUsed(), receiver.getFailCountTarget(),
                            profile.getCode(), receiver.getCode());
                    yield new ModeOutcome(503, "{\"error\":\"Service Unavailable (FAIL_N_THEN_OK "
                            + receiver.getFailCountUsed() + "/" + receiver.getFailCountTarget() + ")\"}");
                }
                log.info("Mode FAIL_N_THEN_OK recovered: profile={}, receiver={}",
                        profile.getCode(), receiver.getCode());
                sleepIfPositive(receiver.getResponseDelayMs());
                yield new ModeOutcome(normalStatus, normalBody);
            }
            case REJECT -> {
                log.info("Mode REJECT applied: profile={}, receiver={}", profile.getCode(), receiver.getCode());
                yield new ModeOutcome(400, "{\"error\":\"Bad Request (REJECT mode)\"}");
            }
            case SLOW -> {
                log.info("Mode SLOW delaying {} ms: profile={}, receiver={}",
                        receiver.getSlowDelayMs(), profile.getCode(), receiver.getCode());
                sleepIfPositive(receiver.getSlowDelayMs());
                yield new ModeOutcome(normalStatus, normalBody);
            }
            case NO_ACK -> {
                log.info("Mode NO_ACK applied: profile={}, receiver={}", profile.getCode(), receiver.getCode());
                yield new ModeOutcome(200, "");
            }
            case AUTH_FAIL -> {
                log.info("Mode AUTH_FAIL applied: profile={}, receiver={}", profile.getCode(), receiver.getCode());
                yield new ModeOutcome(401, "{\"error\":\"Unauthorized (AUTH_FAIL mode)\"}");
            }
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

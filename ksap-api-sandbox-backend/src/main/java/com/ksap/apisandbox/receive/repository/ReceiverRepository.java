package com.ksap.apisandbox.receive.repository;

import com.ksap.apisandbox.receive.domain.Receiver;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReceiverRepository extends JpaRepository<Receiver, UUID> {
    List<Receiver> findByProfileIdAndEnabledTrueOrderByPriorityDescCreatedAtAsc(UUID profileId);
    List<Receiver> findByProfileIdOrderByPriorityDescCreatedAtAsc(UUID profileId);
    Optional<Receiver> findByProfileIdAndCode(UUID profileId, String code);
}

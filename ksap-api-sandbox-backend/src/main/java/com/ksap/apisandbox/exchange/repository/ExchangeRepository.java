package com.ksap.apisandbox.exchange.repository;

import com.ksap.apisandbox.exchange.domain.Exchange;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExchangeRepository extends JpaRepository<Exchange, UUID> {
    long countByProfileIdAndRepeatKey(UUID profileId, String repeatKey);
    Optional<Exchange> findFirstByProfileIdAndRepeatKeyOrderByOccurredAtAsc(UUID profileId, String repeatKey);
    List<Exchange> findTop200ByOrderByOccurredAtDesc();
    List<Exchange> findTop200ByProfileIdOrderByOccurredAtDesc(UUID profileId);
    List<Exchange> findByProfileIdAndDirectionAndOccurredAtAfterOrderByOccurredAtAsc(
            UUID profileId, String direction, Instant after);

    @Modifying
    @Query("DELETE FROM Exchange e WHERE e.occurredAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") Instant cutoff);

    @Query(value = "DELETE FROM exchange WHERE id IN (SELECT id FROM exchange ORDER BY occurred_at DESC OFFSET :keep)", nativeQuery = true)
    @Modifying
    int deleteBeyondMaxRows(@Param("keep") int keep);
}

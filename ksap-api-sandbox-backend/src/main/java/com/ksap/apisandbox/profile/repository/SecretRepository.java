package com.ksap.apisandbox.profile.repository;

import com.ksap.apisandbox.profile.domain.Secret;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SecretRepository extends JpaRepository<Secret, UUID> {
    List<Secret> findByProfileIdOrderByNameAsc(UUID profileId);
    Optional<Secret> findByProfileIdAndName(UUID profileId, String name);
}

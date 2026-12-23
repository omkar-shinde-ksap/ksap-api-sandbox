package com.ksap.apisandbox.profile.repository;

import com.ksap.apisandbox.profile.domain.ProfileVariable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfileVariableRepository extends JpaRepository<ProfileVariable, UUID> {
    List<ProfileVariable> findByProfileIdOrderByVarKeyAsc(UUID profileId);
    Optional<ProfileVariable> findByProfileIdAndVarKey(UUID profileId, String varKey);
}

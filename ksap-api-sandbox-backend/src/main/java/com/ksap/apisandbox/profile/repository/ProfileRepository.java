package com.ksap.apisandbox.profile.repository;

import com.ksap.apisandbox.profile.domain.Profile;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfileRepository extends JpaRepository<Profile, UUID> {
    Optional<Profile> findByCode(String code);
}

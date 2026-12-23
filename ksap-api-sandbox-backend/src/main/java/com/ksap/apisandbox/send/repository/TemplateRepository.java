package com.ksap.apisandbox.send.repository;

import com.ksap.apisandbox.send.domain.Template;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TemplateRepository extends JpaRepository<Template, UUID> {
    List<Template> findByProfileIdOrderByCodeAsc(UUID profileId);
    Optional<Template> findByProfileIdAndCode(UUID profileId, String code);
}

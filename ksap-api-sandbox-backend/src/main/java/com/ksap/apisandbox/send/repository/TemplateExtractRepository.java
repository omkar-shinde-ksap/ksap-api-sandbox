package com.ksap.apisandbox.send.repository;

import com.ksap.apisandbox.send.domain.TemplateExtract;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TemplateExtractRepository extends JpaRepository<TemplateExtract, UUID> {
    List<TemplateExtract> findByTemplateIdOrderByVarNameAsc(UUID templateId);
}

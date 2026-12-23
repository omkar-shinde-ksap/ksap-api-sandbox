package com.ksap.apisandbox.rule.repository;

import com.ksap.apisandbox.rule.domain.Rule;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RuleRepository extends JpaRepository<Rule, UUID> {
    List<Rule> findByReceiverIdAndEnabledTrue(UUID receiverId);
    List<Rule> findByReceiverId(UUID receiverId);
}

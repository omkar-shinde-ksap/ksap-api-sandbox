package com.ksap.apisandbox.rule.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "rule")
public class Rule extends BaseEntity {

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false)
    private boolean enabled = false;

    @Column(name = "receiver_id", nullable = false)
    private UUID receiverId;

    @Column(name = "body_conditions", columnDefinition = "TEXT")
    private String bodyConditions;

    @Column(name = "delay_seconds", nullable = false)
    private int delaySeconds = 0;

    @Column(name = "template_id", nullable = false)
    private UUID templateId;

    public String getName() { return name; }
    public boolean isEnabled() { return enabled; }
    public UUID getReceiverId() { return receiverId; }
    public String getBodyConditions() { return bodyConditions; }
    public int getDelaySeconds() { return delaySeconds; }
    public UUID getTemplateId() { return templateId; }

    public void setName(String name) { this.name = name; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void setReceiverId(UUID receiverId) { this.receiverId = receiverId; }
    public void setBodyConditions(String bodyConditions) { this.bodyConditions = bodyConditions; }
    public void setDelaySeconds(int delaySeconds) { this.delaySeconds = delaySeconds; }
    public void setTemplateId(UUID templateId) { this.templateId = templateId; }
}

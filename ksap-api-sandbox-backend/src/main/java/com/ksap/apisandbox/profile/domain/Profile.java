package com.ksap.apisandbox.profile.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "profile")
public class Profile extends BaseEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "override_mode", length = 30)
    private String overrideMode;

    @Column(name = "target_base_url", nullable = false, length = 500)
    private String targetBaseUrl;

    @Column(name = "target_auth_type", nullable = false, length = 30)
    private String targetAuthType = "NONE";

    @Column(name = "target_auth_config", columnDefinition = "TEXT")
    private String targetAuthConfig;

    @Column(name = "target_secret_id")
    private UUID targetSecretId;

    @Column(name = "repeat_key_source", nullable = false, length = 30)
    private String repeatKeySource = "HEADER";

    @Column(name = "repeat_key_name", length = 255)
    private String repeatKeyName = "Idempotency-Key";

    @Column(name = "token_receiver_enabled", nullable = false)
    private boolean tokenReceiverEnabled = false;

    @Column(name = "token_client_id", length = 150)
    private String tokenClientId;

    @Column(name = "token_secret_id")
    private UUID tokenSecretId;

    @Column(name = "token_ttl_seconds")
    private Integer tokenTtlSeconds = 3600;

    @Column(name = "seq_counter", nullable = false)
    private long seqCounter = 0L;

    @Column(name = "status_template_id")
    private UUID statusTemplateId;

    public String getCode() { return code; }
    public String getName() { return name; }
    public boolean isEnabled() { return enabled; }
    public String getOverrideMode() { return overrideMode; }
    public String getTargetBaseUrl() { return targetBaseUrl; }
    public String getTargetAuthType() { return targetAuthType; }
    public String getTargetAuthConfig() { return targetAuthConfig; }
    public UUID getTargetSecretId() { return targetSecretId; }
    public String getRepeatKeySource() { return repeatKeySource; }
    public String getRepeatKeyName() { return repeatKeyName; }
    public boolean isTokenReceiverEnabled() { return tokenReceiverEnabled; }
    public String getTokenClientId() { return tokenClientId; }
    public UUID getTokenSecretId() { return tokenSecretId; }
    public Integer getTokenTtlSeconds() { return tokenTtlSeconds; }
    public long getSeqCounter() { return seqCounter; }
    public UUID getStatusTemplateId() { return statusTemplateId; }

    public void setCode(String code) { this.code = code; }
    public void setName(String name) { this.name = name; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void setOverrideMode(String overrideMode) { this.overrideMode = overrideMode; }
    public void setTargetBaseUrl(String targetBaseUrl) { this.targetBaseUrl = targetBaseUrl; }
    public void setTargetAuthType(String targetAuthType) { this.targetAuthType = targetAuthType; }
    public void setTargetAuthConfig(String targetAuthConfig) { this.targetAuthConfig = targetAuthConfig; }
    public void setTargetSecretId(UUID targetSecretId) { this.targetSecretId = targetSecretId; }
    public void setRepeatKeySource(String repeatKeySource) { this.repeatKeySource = repeatKeySource; }
    public void setRepeatKeyName(String repeatKeyName) { this.repeatKeyName = repeatKeyName; }
    public void setTokenReceiverEnabled(boolean tokenReceiverEnabled) { this.tokenReceiverEnabled = tokenReceiverEnabled; }
    public void setTokenClientId(String tokenClientId) { this.tokenClientId = tokenClientId; }
    public void setTokenSecretId(UUID tokenSecretId) { this.tokenSecretId = tokenSecretId; }
    public void setTokenTtlSeconds(Integer tokenTtlSeconds) { this.tokenTtlSeconds = tokenTtlSeconds; }
    public void setSeqCounter(long seqCounter) { this.seqCounter = seqCounter; }
    public void setStatusTemplateId(UUID statusTemplateId) { this.statusTemplateId = statusTemplateId; }
}

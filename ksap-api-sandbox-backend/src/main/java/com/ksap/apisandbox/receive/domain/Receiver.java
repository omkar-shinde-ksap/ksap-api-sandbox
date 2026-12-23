package com.ksap.apisandbox.receive.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "receiver")
public class Receiver extends BaseEntity {

    @Column(name = "profile_id", nullable = false)
    private UUID profileId;

    @Column(nullable = false, length = 80)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "is_default", nullable = false)
    private boolean isDefault = false;

    @Column(nullable = false)
    private int priority = 100;

    @Column(name = "http_method", nullable = false, length = 10)
    private String httpMethod;

    @Column(name = "path_pattern", nullable = false, length = 300)
    private String pathPattern;

    @Column(name = "header_conditions", columnDefinition = "TEXT")
    private String headerConditions;

    @Column(name = "body_conditions", columnDefinition = "TEXT")
    private String bodyConditions;

    @Column(name = "require_token", nullable = false)
    private boolean requireToken = false;

    @Column(nullable = false, length = 30)
    private String mode = ReceiverMode.NORMAL.name();

    @Column(name = "fail_count_target", nullable = false)
    private int failCountTarget = 0;

    @Column(name = "fail_count_used", nullable = false)
    private int failCountUsed = 0;

    @Column(name = "slow_delay_ms", nullable = false)
    private int slowDelayMs = 0;

    @Column(name = "response_status", nullable = false)
    private int responseStatus = 200;

    @Column(name = "response_headers", columnDefinition = "TEXT")
    private String responseHeaders;

    @Column(name = "response_body", columnDefinition = "TEXT")
    private String responseBody;

    @Column(name = "response_delay_ms", nullable = false)
    private int responseDelayMs = 0;

    @Column(name = "replay_first_response", nullable = false)
    private boolean replayFirstResponse = false;

    public UUID getProfileId() { return profileId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public boolean isEnabled() { return enabled; }
    public boolean isDefault() { return isDefault; }
    public int getPriority() { return priority; }
    public String getHttpMethod() { return httpMethod; }
    public String getPathPattern() { return pathPattern; }
    public String getHeaderConditions() { return headerConditions; }
    public String getBodyConditions() { return bodyConditions; }
    public boolean isRequireToken() { return requireToken; }
    public String getMode() { return mode; }
    public int getFailCountTarget() { return failCountTarget; }
    public int getFailCountUsed() { return failCountUsed; }
    public int getSlowDelayMs() { return slowDelayMs; }
    public int getResponseStatus() { return responseStatus; }
    public String getResponseHeaders() { return responseHeaders; }
    public String getResponseBody() { return responseBody; }
    public int getResponseDelayMs() { return responseDelayMs; }
    public boolean isReplayFirstResponse() { return replayFirstResponse; }

    public void setProfileId(UUID profileId) { this.profileId = profileId; }
    public void setCode(String code) { this.code = code; }
    public void setName(String name) { this.name = name; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void setDefault(boolean isDefault) { this.isDefault = isDefault; }
    public void setPriority(int priority) { this.priority = priority; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }
    public void setPathPattern(String pathPattern) { this.pathPattern = pathPattern; }
    public void setHeaderConditions(String headerConditions) { this.headerConditions = headerConditions; }
    public void setBodyConditions(String bodyConditions) { this.bodyConditions = bodyConditions; }
    public void setRequireToken(boolean requireToken) { this.requireToken = requireToken; }
    public void setMode(String mode) { this.mode = mode; }
    public void setFailCountTarget(int failCountTarget) { this.failCountTarget = failCountTarget; }
    public void setFailCountUsed(int failCountUsed) { this.failCountUsed = failCountUsed; }
    public void setSlowDelayMs(int slowDelayMs) { this.slowDelayMs = slowDelayMs; }
    public void setResponseStatus(int responseStatus) { this.responseStatus = responseStatus; }
    public void setResponseHeaders(String responseHeaders) { this.responseHeaders = responseHeaders; }
    public void setResponseBody(String responseBody) { this.responseBody = responseBody; }
    public void setResponseDelayMs(int responseDelayMs) { this.responseDelayMs = responseDelayMs; }
    public void setReplayFirstResponse(boolean replayFirstResponse) { this.replayFirstResponse = replayFirstResponse; }
}

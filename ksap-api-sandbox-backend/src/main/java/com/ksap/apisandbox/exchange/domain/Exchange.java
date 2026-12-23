package com.ksap.apisandbox.exchange.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "exchange")
public class Exchange extends BaseEntity {

    @Column(name = "profile_id", nullable = false)
    private UUID profileId;

    @Column(nullable = false, length = 10)
    private String direction;

    @Column(nullable = false, length = 10)
    private String method;

    @Column(nullable = false, length = 1000)
    private String url;

    @Column(name = "status_code", nullable = false)
    private int statusCode;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(name = "request_headers", columnDefinition = "TEXT")
    private String requestHeaders;

    @Column(name = "request_body", columnDefinition = "TEXT")
    private String requestBody;

    @Column(name = "request_truncated", nullable = false)
    private boolean requestTruncated;

    @Column(name = "request_bytes", nullable = false)
    private long requestBytes;

    @Column(name = "response_headers", columnDefinition = "TEXT")
    private String responseHeaders;

    @Column(name = "response_body", columnDefinition = "TEXT")
    private String responseBody;

    @Column(name = "response_truncated", nullable = false)
    private boolean responseTruncated;

    @Column(name = "response_bytes", nullable = false)
    private long responseBytes;

    @Column(name = "repeat_key", length = 200)
    private String repeatKey;

    @Column(name = "repeat_number", nullable = false)
    private int repeatNumber = 1;

    @Column(name = "receiver_id")
    private UUID receiverId;

    @Column(name = "template_id")
    private UUID templateId;

    @Column(name = "rule_id")
    private UUID ruleId;

    @Column(name = "scenario_run_id")
    private UUID scenarioRunId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    public Exchange() {}

    public UUID getProfileId() { return profileId; }
    public String getDirection() { return direction; }
    public String getMethod() { return method; }
    public String getUrl() { return url; }
    public int getStatusCode() { return statusCode; }
    public long getDurationMs() { return durationMs; }
    public String getRequestHeaders() { return requestHeaders; }
    public String getRequestBody() { return requestBody; }
    public boolean isRequestTruncated() { return requestTruncated; }
    public long getRequestBytes() { return requestBytes; }
    public String getResponseHeaders() { return responseHeaders; }
    public String getResponseBody() { return responseBody; }
    public boolean isResponseTruncated() { return responseTruncated; }
    public long getResponseBytes() { return responseBytes; }
    public String getRepeatKey() { return repeatKey; }
    public int getRepeatNumber() { return repeatNumber; }
    public UUID getReceiverId() { return receiverId; }
    public UUID getTemplateId() { return templateId; }
    public UUID getRuleId() { return ruleId; }
    public UUID getScenarioRunId() { return scenarioRunId; }
    public Instant getOccurredAt() { return occurredAt; }

    public void setProfileId(UUID profileId) { this.profileId = profileId; }
    public void setDirection(String direction) { this.direction = direction; }
    public void setMethod(String method) { this.method = method; }
    public void setUrl(String url) { this.url = url; }
    public void setStatusCode(int statusCode) { this.statusCode = statusCode; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }
    public void setRequestHeaders(String requestHeaders) { this.requestHeaders = requestHeaders; }
    public void setRequestBody(String requestBody) { this.requestBody = requestBody; }
    public void setRequestTruncated(boolean requestTruncated) { this.requestTruncated = requestTruncated; }
    public void setRequestBytes(long requestBytes) { this.requestBytes = requestBytes; }
    public void setResponseHeaders(String responseHeaders) { this.responseHeaders = responseHeaders; }
    public void setResponseBody(String responseBody) { this.responseBody = responseBody; }
    public void setResponseTruncated(boolean responseTruncated) { this.responseTruncated = responseTruncated; }
    public void setResponseBytes(long responseBytes) { this.responseBytes = responseBytes; }
    public void setRepeatKey(String repeatKey) { this.repeatKey = repeatKey; }
    public void setRepeatNumber(int repeatNumber) { this.repeatNumber = repeatNumber; }
    public void setReceiverId(UUID receiverId) { this.receiverId = receiverId; }
    public void setTemplateId(UUID templateId) { this.templateId = templateId; }
    public void setRuleId(UUID ruleId) { this.ruleId = ruleId; }
    public void setScenarioRunId(UUID scenarioRunId) { this.scenarioRunId = scenarioRunId; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
}

package com.ksap.apisandbox.send.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "template")
public class Template extends BaseEntity {

    @Column(name = "profile_id", nullable = false)
    private UUID profileId;

    @Column(nullable = false, length = 80)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "http_method", nullable = false, length = 10)
    private String httpMethod;

    @Column(name = "path_template", nullable = false, length = 500)
    private String pathTemplate;

    @Column(columnDefinition = "TEXT")
    private String headers;

    @Column(name = "body_template", columnDefinition = "TEXT")
    private String bodyTemplate;

    public UUID getProfileId() { return profileId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getHttpMethod() { return httpMethod; }
    public String getPathTemplate() { return pathTemplate; }
    public String getHeaders() { return headers; }
    public String getBodyTemplate() { return bodyTemplate; }

    public void setProfileId(UUID profileId) { this.profileId = profileId; }
    public void setCode(String code) { this.code = code; }
    public void setName(String name) { this.name = name; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }
    public void setPathTemplate(String pathTemplate) { this.pathTemplate = pathTemplate; }
    public void setHeaders(String headers) { this.headers = headers; }
    public void setBodyTemplate(String bodyTemplate) { this.bodyTemplate = bodyTemplate; }
}

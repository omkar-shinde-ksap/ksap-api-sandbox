package com.ksap.apisandbox.send.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "template_extract")
public class TemplateExtract extends BaseEntity {

    @Column(name = "template_id", nullable = false)
    private UUID templateId;

    @Column(nullable = false, length = 20)
    private String source = "RESPONSE";

    @Column(name = "var_name", nullable = false, length = 100)
    private String varName;

    @Column(name = "json_path", nullable = false, length = 300)
    private String jsonPath;

    public UUID getTemplateId() { return templateId; }
    public String getSource() { return source; }
    public String getVarName() { return varName; }
    public String getJsonPath() { return jsonPath; }

    public void setTemplateId(UUID templateId) { this.templateId = templateId; }
    public void setSource(String source) { this.source = source; }
    public void setVarName(String varName) { this.varName = varName; }
    public void setJsonPath(String jsonPath) { this.jsonPath = jsonPath; }
}

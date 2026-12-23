package com.ksap.apisandbox.profile.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "secret")
public class Secret extends BaseEntity {

    @Column(name = "profile_id", nullable = false)
    private UUID profileId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "source_type", nullable = false, length = 20)
    private String sourceType;

    @Column(name = "reference_value", nullable = false, length = 500)
    private String referenceValue;

    public UUID getProfileId() { return profileId; }
    public String getName() { return name; }
    public String getSourceType() { return sourceType; }
    public String getReferenceValue() { return referenceValue; }

    public void setProfileId(UUID profileId) { this.profileId = profileId; }
    public void setName(String name) { this.name = name; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public void setReferenceValue(String referenceValue) { this.referenceValue = referenceValue; }
}

package com.ksap.apisandbox.profile.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "profile_variable")
public class ProfileVariable extends BaseEntity {

    @Column(name = "profile_id", nullable = false)
    private UUID profileId;

    @Column(name = "var_key", nullable = false, length = 100)
    private String varKey;

    @Column(name = "var_value", nullable = false, columnDefinition = "TEXT")
    private String varValue;

    public UUID getProfileId() { return profileId; }
    public String getVarKey() { return varKey; }
    public String getVarValue() { return varValue; }

    public void setProfileId(UUID profileId) { this.profileId = profileId; }
    public void setVarKey(String varKey) { this.varKey = varKey; }
    public void setVarValue(String varValue) { this.varValue = varValue; }
}

package com.ksap.apisandbox.scenario.domain;

import com.ksap.apisandbox.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "scenario")
public class Scenario extends BaseEntity {

    @Column(name = "profile_id", nullable = false)
    private UUID profileId;

    @Column(nullable = false, length = 80)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    public UUID getProfileId() { return profileId; }
    public String getCode() { return code; }
    public String getName() { return name; }

    public void setProfileId(UUID profileId) { this.profileId = profileId; }
    public void setCode(String code) { this.code = code; }
    public void setName(String name) { this.name = name; }
}

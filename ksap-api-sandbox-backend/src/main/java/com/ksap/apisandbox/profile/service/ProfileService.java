package com.ksap.apisandbox.profile.service;

import com.ksap.apisandbox.profile.domain.Profile;
import com.ksap.apisandbox.profile.domain.ProfileVariable;
import com.ksap.apisandbox.profile.domain.Secret;
import com.ksap.apisandbox.profile.repository.ProfileRepository;
import com.ksap.apisandbox.profile.repository.ProfileVariableRepository;
import com.ksap.apisandbox.profile.repository.SecretRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final ProfileRepository profileRepository;
    private final ProfileVariableRepository variableRepository;
    private final SecretRepository secretRepository;

    public ProfileService(
            ProfileRepository profileRepository,
            ProfileVariableRepository variableRepository,
            SecretRepository secretRepository) {
        this.profileRepository = profileRepository;
        this.variableRepository = variableRepository;
        this.secretRepository = secretRepository;
    }

    public List<Profile> listProfiles() {
        return profileRepository.findAll();
    }

    public Profile getProfile(UUID id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Profile not found: " + id));
    }

    public Profile getProfileByCode(String code) {
        return profileRepository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Profile not found: " + code));
    }

    @Transactional
    public Profile createProfile(Profile input) {
        if (input.getCode() == null || input.getCode().isBlank()) {
            throw new IllegalArgumentException("Profile code is required");
        }
        if (input.getName() == null || input.getName().isBlank()) {
            throw new IllegalArgumentException("Profile name is required");
        }
        if (input.getTargetBaseUrl() == null || input.getTargetBaseUrl().isBlank()) {
            throw new IllegalArgumentException("targetBaseUrl is required");
        }
        Profile profile = new Profile();
        applyProfileFields(profile, input);
        return profileRepository.save(profile);
    }

    @Transactional
    public Profile updateProfile(UUID id, Profile input) {
        Profile profile = getProfile(id);
        applyProfileFields(profile, input);
        return profileRepository.save(profile);
    }

    @Transactional
    public Profile setEnabled(UUID id, boolean enabled) {
        Profile profile = getProfile(id);
        profile.setEnabled(enabled);
        return profileRepository.save(profile);
    }

    @Transactional
    public Profile setOverrideMode(UUID id, String overrideMode) {
        Profile profile = getProfile(id);
        profile.setOverrideMode((overrideMode == null || overrideMode.isBlank()) ? null : overrideMode.toUpperCase());
        return profileRepository.save(profile);
    }

    @Transactional
    public void deleteProfile(UUID id) {
        if (!profileRepository.existsById(id)) {
            throw new IllegalArgumentException("Profile not found: " + id);
        }
        profileRepository.deleteById(id);
    }

    @Transactional
    public synchronized long nextSeq(UUID profileId) {
        Profile profile = getProfile(profileId);
        long next = profile.getSeqCounter() + 1;
        profile.setSeqCounter(next);
        profileRepository.save(profile);
        return next;
    }

    public List<ProfileVariable> listVariables(UUID profileId) {
        getProfile(profileId);
        return variableRepository.findByProfileIdOrderByVarKeyAsc(profileId);
    }

    @Transactional
    public ProfileVariable upsertVariable(UUID profileId, String varKey, String varValue) {
        getProfile(profileId);
        if (varKey == null || varKey.isBlank()) {
            throw new IllegalArgumentException("varKey is required");
        }
        ProfileVariable variable = variableRepository.findByProfileIdAndVarKey(profileId, varKey)
                .orElseGet(ProfileVariable::new);
        variable.setProfileId(profileId);
        variable.setVarKey(varKey);
        variable.setVarValue(varValue == null ? "" : varValue);
        return variableRepository.save(variable);
    }

    @Transactional
    public void deleteVariable(UUID profileId, UUID variableId) {
        ProfileVariable variable = variableRepository.findById(variableId)
                .orElseThrow(() -> new IllegalArgumentException("Variable not found: " + variableId));
        if (!variable.getProfileId().equals(profileId)) {
            throw new IllegalArgumentException("Variable does not belong to profile");
        }
        variableRepository.delete(variable);
    }

    public List<Secret> listSecrets(UUID profileId) {
        getProfile(profileId);
        return secretRepository.findByProfileIdOrderByNameAsc(profileId);
    }

    @Transactional
    public Secret createSecret(UUID profileId, Secret input) {
        getProfile(profileId);
        if (input.getName() == null || input.getName().isBlank()) {
            throw new IllegalArgumentException("Secret name is required");
        }
        String sourceType = input.getSourceType() == null ? "" : input.getSourceType().toUpperCase();
        if (!"ENV".equals(sourceType) && !"FILE".equals(sourceType)) {
            throw new IllegalArgumentException("sourceType must be ENV or FILE");
        }
        if (input.getReferenceValue() == null || input.getReferenceValue().isBlank()) {
            throw new IllegalArgumentException("referenceValue is required");
        }
        Secret secret = new Secret();
        secret.setProfileId(profileId);
        secret.setName(input.getName());
        secret.setSourceType(sourceType);
        secret.setReferenceValue(input.getReferenceValue());
        return secretRepository.save(secret);
    }

    @Transactional
    public Secret updateSecret(UUID profileId, UUID secretId, Secret input) {
        Secret secret = secretRepository.findById(secretId)
                .orElseThrow(() -> new IllegalArgumentException("Secret not found: " + secretId));
        if (!secret.getProfileId().equals(profileId)) {
            throw new IllegalArgumentException("Secret does not belong to profile");
        }
        String sourceType = input.getSourceType() == null ? secret.getSourceType() : input.getSourceType().toUpperCase();
        if (!"ENV".equals(sourceType) && !"FILE".equals(sourceType)) {
            throw new IllegalArgumentException("sourceType must be ENV or FILE");
        }
        if (input.getName() != null && !input.getName().isBlank()) {
            secret.setName(input.getName());
        }
        secret.setSourceType(sourceType);
        if (input.getReferenceValue() != null && !input.getReferenceValue().isBlank()) {
            secret.setReferenceValue(input.getReferenceValue());
        }
        return secretRepository.save(secret);
    }

    @Transactional
    public void deleteSecret(UUID profileId, UUID secretId) {
        Secret secret = secretRepository.findById(secretId)
                .orElseThrow(() -> new IllegalArgumentException("Secret not found: " + secretId));
        if (!secret.getProfileId().equals(profileId)) {
            throw new IllegalArgumentException("Secret does not belong to profile");
        }
        secretRepository.delete(secret);
    }

    private void applyProfileFields(Profile target, Profile input) {
        if (input.getCode() != null && !input.getCode().isBlank()) {
            target.setCode(input.getCode());
        }
        if (input.getName() != null && !input.getName().isBlank()) {
            target.setName(input.getName());
        }
        target.setEnabled(input.isEnabled());
        target.setOverrideMode((input.getOverrideMode() == null || input.getOverrideMode().isBlank())
                ? null : input.getOverrideMode().toUpperCase());
        if (input.getTargetBaseUrl() != null && !input.getTargetBaseUrl().isBlank()) {
            target.setTargetBaseUrl(input.getTargetBaseUrl());
        }
        target.setTargetAuthType((input.getTargetAuthType() == null || input.getTargetAuthType().isBlank())
                ? "NONE" : input.getTargetAuthType().toUpperCase());
        target.setTargetAuthConfig(input.getTargetAuthConfig());
        target.setTargetSecretId(input.getTargetSecretId());
        target.setRepeatKeySource((input.getRepeatKeySource() == null || input.getRepeatKeySource().isBlank())
                ? "HEADER" : input.getRepeatKeySource().toUpperCase());
        target.setRepeatKeyName(input.getRepeatKeyName());
        target.setTokenReceiverEnabled(input.isTokenReceiverEnabled());
        target.setTokenClientId(input.getTokenClientId());
        target.setTokenSecretId(input.getTokenSecretId());
        target.setTokenTtlSeconds(input.getTokenTtlSeconds() == null ? 3600 : input.getTokenTtlSeconds());
        target.setStatusTemplateId(input.getStatusTemplateId());
    }
}

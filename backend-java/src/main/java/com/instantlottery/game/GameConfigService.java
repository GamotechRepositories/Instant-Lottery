package com.instantlottery.game;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class GameConfigService {

    private final GameConfigVersionRepository repository;
    private final ObjectMapper objectMapper;

    public GameConfigService(GameConfigVersionRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public GameConfigData getCurrentConfig() {
        return repository.findFirstByEffectiveFromLessThanEqualOrderByEffectiveFromDescCreatedAtDesc(Instant.now())
                .map(v -> deserialize(v.getConfigJson()))
                .orElseGet(GameConfigData::defaults);
    }

    @Transactional(readOnly = true)
    public GameConfigVersion getLatestVersionEntity() {
        return repository.findFirstByOrderByCreatedAtDesc().orElse(null);
    }

    @Transactional
    public GameConfigVersion saveNewConfig(GameConfigData data, UUID adminId) {
        return saveNewConfig(data, adminId, Instant.now(), null);
    }

    @Transactional
    public GameConfigVersion saveNewConfig(GameConfigData data, UUID adminId, Instant effectiveFrom, String reason) {
        int nextVersion = repository.findFirstByOrderByCreatedAtDesc()
                .map(v -> v.getVersionNumber() + 1)
                .orElse(1);
        GameConfigVersion version = new GameConfigVersion();
        version.setEffectiveFrom(effectiveFrom != null ? effectiveFrom : Instant.now());
        version.setConfigJson(serialize(data));
        version.setCreatedBy(adminId);
        version.setVersionNumber(nextVersion);
        version.setReason(reason);
        return repository.save(version);
    }

    @Transactional(readOnly = true)
    public java.util.List<GameConfigVersion> listVersions() {
        return repository.findAll(org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
    }

    public String serialize(GameConfigData data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize game config", e);
        }
    }

    public GameConfigData deserialize(String json) {
        try {
            return objectMapper.readValue(json, GameConfigData.class);
        } catch (JsonProcessingException e) {
            return GameConfigData.defaults();
        }
    }
}

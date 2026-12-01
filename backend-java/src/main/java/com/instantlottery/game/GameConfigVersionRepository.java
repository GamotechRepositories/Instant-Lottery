package com.instantlottery.game;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface GameConfigVersionRepository extends MongoRepository<GameConfigVersion, UUID> {
    Optional<GameConfigVersion> findFirstByEffectiveFromLessThanEqualOrderByEffectiveFromDescCreatedAtDesc(Instant now);
    Optional<GameConfigVersion> findFirstByOrderByCreatedAtDesc();
}

package com.instantlottery.round;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RoundSeedStore {

    private static final Logger log = LoggerFactory.getLogger(RoundSeedStore.class);
    private static final String KEY_PREFIX = "round:seed:";

    private final StringRedisTemplate redisTemplate;
    private final Map<UUID, String> localCache = new ConcurrentHashMap<>();

    public RoundSeedStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void saveSeed(UUID roundId, String serverSeed) {
        localCache.put(roundId, serverSeed);
        try {
            redisTemplate.opsForValue().set(KEY_PREFIX + roundId, serverSeed, Duration.ofHours(24));
        } catch (Exception ex) {
            log.warn("Could not persist round seed to Redis for round {}: {}", roundId, ex.getMessage());
        }
    }

    public Optional<String> getSeed(UUID roundId) {
        String local = localCache.get(roundId);
        if (local != null) {
            return Optional.of(local);
        }
        try {
            String remote = redisTemplate.opsForValue().get(KEY_PREFIX + roundId);
            if (remote != null) {
                localCache.put(roundId, remote);
                return Optional.of(remote);
            }
        } catch (Exception ex) {
            log.warn("Could not read round seed from Redis for round {}: {}", roundId, ex.getMessage());
        }
        return Optional.empty();
    }

    public void removeSeed(UUID roundId) {
        localCache.remove(roundId);
        try {
            redisTemplate.delete(KEY_PREFIX + roundId);
        } catch (Exception ignored) {
        }
    }
}

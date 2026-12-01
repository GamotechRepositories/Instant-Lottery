package com.instantlottery.round;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RoundSeedStore {

    private final Map<UUID, String> localCache = new ConcurrentHashMap<>();

    public void saveSeed(UUID roundId, String serverSeed) {
        localCache.put(roundId, serverSeed);
    }

    public Optional<String> getSeed(UUID roundId) {
        return Optional.ofNullable(localCache.get(roundId));
    }

    public void removeSeed(UUID roundId) {
        localCache.remove(roundId);
    }
}

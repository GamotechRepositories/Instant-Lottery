package com.instantlottery.common;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class RedisLockService {

    private final Map<String, LockEntry> locks = new ConcurrentHashMap<>();

    public String tryAcquire(String lockKey, Duration ttl) {
        String token = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();
        long expiresAt = now + Math.max(1L, ttl.toMillis());
        AtomicBoolean acquired = new AtomicBoolean(false);

        locks.compute(lockKey, (k, existing) -> {
            if (existing == null || existing.expiresAtMs() <= now) {
                acquired.set(true);
                return new LockEntry(token, expiresAt);
            }
            return existing;
        });

        return acquired.get() ? token : null;
    }

    public void release(String lockKey, String token) {
        if (token == null) {
            return;
        }
        locks.computeIfPresent(lockKey, (k, existing) -> token.equals(existing.token()) ? null : existing);
    }

    private record LockEntry(String token, long expiresAtMs) {
    }
}

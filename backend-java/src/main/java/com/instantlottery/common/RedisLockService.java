package com.instantlottery.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
public class RedisLockService {

    private static final Logger log = LoggerFactory.getLogger(RedisLockService.class);

    private final StringRedisTemplate redisTemplate;

    public RedisLockService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public String tryAcquire(String lockKey, Duration ttl) {
        String token = UUID.randomUUID().toString();
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, token, ttl);
            return Boolean.TRUE.equals(acquired) ? token : null;
        } catch (Exception ex) {
            log.warn("Redis lock acquisition failed for key {}: {}", lockKey, ex.getMessage());
            // Allow single-node fallback if Redis is temporarily unreachable
            return token;
        }
    }

    public void release(String lockKey, String token) {
        if (token == null) {
            return;
        }
        try {
            String current = redisTemplate.opsForValue().get(lockKey);
            if (token.equals(current)) {
                redisTemplate.delete(lockKey);
            }
        } catch (Exception ex) {
            log.debug("Redis lock release failed for key {}: {}", lockKey, ex.getMessage());
        }
    }
}

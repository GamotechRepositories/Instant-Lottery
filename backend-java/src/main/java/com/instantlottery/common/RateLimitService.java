package com.instantlottery.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class RateLimitService {

    private static final Logger log = LoggerFactory.getLogger(RateLimitService.class);

    private final StringRedisTemplate redisTemplate;
    private final Map<String, LocalWindow> localFallback = new ConcurrentHashMap<>();

    public RateLimitService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void checkRateLimit(String key, int maxRequests, int windowSeconds) {
        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
            }
            if (count != null && count > maxRequests) {
                throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED",
                        "Too many requests. Please wait a moment and try again.");
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.debug("Redis unavailable for rate limiting, using local fallback: {}", ex.getMessage());
            checkLocalFallback(key, maxRequests, windowSeconds);
        }
    }

    private void checkLocalFallback(String key, int maxRequests, int windowSeconds) {
        long now = System.currentTimeMillis();
        long windowMs = windowSeconds * 1000L;
        LocalWindow window = localFallback.compute(key, (k, existing) -> {
            if (existing == null || now - existing.windowStartMs > windowMs) {
                return new LocalWindow(now, new AtomicLong(1));
            }
            existing.count.incrementAndGet();
            return existing;
        });
        if (window.count.get() > maxRequests) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED",
                    "Too many requests. Please wait a moment and try again.");
        }
    }

    private record LocalWindow(long windowStartMs, AtomicLong count) {
    }
}

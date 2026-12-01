package com.instantlottery.common;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class RateLimitService {

    private final Map<String, LocalWindow> localWindows = new ConcurrentHashMap<>();

    public void checkRateLimit(String key, int maxRequests, int windowSeconds) {
        long now = System.currentTimeMillis();
        long windowMs = windowSeconds * 1000L;
        LocalWindow window = localWindows.compute(key, (k, existing) -> {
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

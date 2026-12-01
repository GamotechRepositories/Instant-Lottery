package com.instantlottery.websocket;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record UserEventMessage(
        String eventType,
        UUID userId,
        long availableBalanceMinor,
        Map<String, Object> payload,
        Instant timestamp
) {
}

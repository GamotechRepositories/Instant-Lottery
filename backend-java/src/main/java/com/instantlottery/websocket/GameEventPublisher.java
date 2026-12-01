package com.instantlottery.websocket;

import com.instantlottery.game.GameModeCode;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class GameEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public GameEventPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publishRoundEvent(GameModeCode mode, RoundEventMessage message) {
        messagingTemplate.convertAndSend("/topic/game/" + mode.name(), message);
        publishAdminEvent(message.eventType(), message);
    }

    public void publishUserEvent(UUID userId, UserEventMessage message) {
        messagingTemplate.convertAndSend("/topic/user/" + userId, message);
    }

    public void publishAdminEvent(String eventType, Object payload) {
        messagingTemplate.convertAndSend("/topic/admin/events", Map.of(
                "eventType", eventType,
                "payload", payload,
                "timestamp", Instant.now().toString()
        ));
    }
}

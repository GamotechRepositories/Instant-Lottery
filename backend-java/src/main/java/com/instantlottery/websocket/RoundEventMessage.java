package com.instantlottery.websocket;

import com.instantlottery.game.GameModeCode;
import com.instantlottery.round.RoundStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RoundEventMessage(
        String eventType,
        UUID roundId,
        GameModeCode gameMode,
        String periodNumber,
        RoundStatus status,
        long remainingSeconds,
        long bettingRemainingSeconds,
        Integer resultNumber,
        List<String> resultColors,
        String bigSmall,
        String serverSeedHash,
        String revealedServerSeed,
        Instant serverTime
) {
}

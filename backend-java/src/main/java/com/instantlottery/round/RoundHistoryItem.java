package com.instantlottery.round;

import com.instantlottery.game.GameModeCode;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RoundHistoryItem(
        UUID roundId,
        GameModeCode gameMode,
        String periodNumber,
        Integer resultNumber,
        List<String> colors,
        String bigSmall,
        String serverSeedHash,
        String revealedServerSeed,
        Instant settledAt
) {
}

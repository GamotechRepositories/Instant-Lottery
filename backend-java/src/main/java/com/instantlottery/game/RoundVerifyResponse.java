package com.instantlottery.game;

import com.instantlottery.round.RoundStatus;

import java.time.Instant;
import java.util.UUID;

public record RoundVerifyResponse(
        UUID roundId,
        GameModeCode gameMode,
        String periodNumber,
        RoundStatus status,
        Integer resultNumber,
        String serverSeedHash,
        String revealedServerSeed,
        boolean verified,
        String verificationFormula,
        Instant settledAt
) {
}

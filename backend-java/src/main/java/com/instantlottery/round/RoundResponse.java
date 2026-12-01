package com.instantlottery.round;

import com.instantlottery.game.GameModeCode;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RoundResponse(
        UUID roundId,
        GameModeCode gameMode,
        String periodNumber,
        RoundStatus status,
        Instant opensAt,
        Instant bettingClosesAt,
        Instant settlesAt,
        long remainingSeconds,
        long bettingRemainingSeconds,
        Integer resultNumber,
        List<String> resultColors,
        String bigSmall,
        String serverSeedHash,
        String revealedServerSeed,
        Instant serverTime
) {
    public static RoundResponse from(Round round, List<String> colors, String bigSmall) {
        Instant now = Instant.now();
        long remaining = Math.max(0L, Duration.between(now, round.getSettlesAt()).getSeconds());
        long bettingRemaining = Math.max(0L, Duration.between(now, round.getBettingClosesAt()).getSeconds());
        return new RoundResponse(
                round.getId(),
                round.getGameMode(),
                round.getPeriodNumber(),
                round.getStatus(),
                round.getOpensAt(),
                round.getBettingClosesAt(),
                round.getSettlesAt(),
                remaining,
                bettingRemaining,
                round.getResultNumber(),
                colors,
                bigSmall,
                round.getServerSeedHash(),
                round.getRevealedServerSeed(),
                now
        );
    }
}

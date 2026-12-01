package com.instantlottery.bet;

import com.instantlottery.game.GameModeCode;
import com.instantlottery.round.Round;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BetResponse(
        UUID betId,
        UUID roundId,
        GameModeCode gameMode,
        String periodNumber,
        SelectionType selectionType,
        Integer selectedNumber,
        long stakeMinor,
        BigDecimal multiplier,
        BetStatus status,
        long payoutMinor,
        Integer roundResultNumber,
        Instant createdAt,
        Instant settledAt
) {
    public static BetResponse from(Bet bet, Round round) {
        return new BetResponse(
                bet.getId(),
                bet.getRoundId(),
                round != null ? round.getGameMode() : null,
                round != null ? round.getPeriodNumber() : null,
                bet.getSelectionType(),
                bet.getSelectedNumber(),
                bet.getStakeMinor(),
                bet.getMultiplier(),
                bet.getStatus(),
                bet.getPayoutMinor(),
                round != null ? round.getResultNumber() : null,
                bet.getCreatedAt(),
                bet.getSettledAt()
        );
    }
}

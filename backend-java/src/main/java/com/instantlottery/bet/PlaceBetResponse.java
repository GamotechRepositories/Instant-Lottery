package com.instantlottery.bet;

import java.util.List;
import java.util.UUID;

public record PlaceBetResponse(
        UUID roundId,
        String clientBetId,
        long totalStakeMinor,
        long newBalanceMinor,
        List<BetResponse> bets
) {
}

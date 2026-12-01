package com.instantlottery.wallet;

import java.time.Instant;
import java.util.UUID;

public record WalletResponse(
        UUID walletId,
        UUID userId,
        long availableBalanceMinor,
        String currency,
        Instant updatedAt
) {
    public static WalletResponse from(Wallet wallet) {
        return new WalletResponse(
                wallet.getId(),
                wallet.getUserId(),
                wallet.getAvailableBalanceMinor(),
                wallet.getCurrency(),
                wallet.getUpdatedAt()
        );
    }
}

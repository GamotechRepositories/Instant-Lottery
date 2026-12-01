package com.instantlottery.wallet;

import java.time.Instant;
import java.util.UUID;

public record WalletTransactionResponse(
        UUID id,
        TransactionType type,
        long amountMinor,
        long balanceAfterMinor,
        String referenceId,
        Instant createdAt
) {
    public static WalletTransactionResponse from(WalletTransaction tx) {
        return new WalletTransactionResponse(
                tx.getId(),
                tx.getType(),
                tx.getAmountMinor(),
                tx.getBalanceAfterMinor(),
                tx.getReferenceId(),
                tx.getCreatedAt()
        );
    }
}

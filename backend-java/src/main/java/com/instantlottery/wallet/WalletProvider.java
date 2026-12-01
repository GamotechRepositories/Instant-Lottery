package com.instantlottery.wallet;

import java.util.UUID;

/**
 * Abstraction over wallet balance and ledger operations.
 * Default implementation uses virtual/demo credits; a licensed external
 * wallet provider can implement this interface later without changing game logic.
 */
public interface WalletProvider {

    Wallet createWalletForUser(UUID userId, long initialBalanceMinor);

    Wallet getWallet(UUID userId);

    Wallet debit(UUID userId, long amountMinor, String referenceId, String idempotencyKey);

    Wallet credit(UUID userId, TransactionType type, long amountMinor, String referenceId, String idempotencyKey);
}

package com.instantlottery.wallet;

import com.instantlottery.common.BusinessException;
import com.instantlottery.common.PageResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class WalletService {

    private final WalletProvider walletProvider;
    private final WalletTransactionRepository transactionRepository;
    private final boolean demoCreditsEnabled;
    private final long initialBalanceMinor;

    public WalletService(
            WalletProvider walletProvider,
            WalletTransactionRepository transactionRepository,
            @Value("${app.demo.credits-enabled:true}") boolean demoCreditsEnabled,
            @Value("${app.demo.initial-balance-minor:10000}") long initialBalanceMinor) {
        this.walletProvider = walletProvider;
        this.transactionRepository = transactionRepository;
        this.demoCreditsEnabled = demoCreditsEnabled;
        this.initialBalanceMinor = initialBalanceMinor;
    }

    @Transactional
    public Wallet createInitialWallet(UUID userId) {
        long grant = demoCreditsEnabled ? initialBalanceMinor : 0L;
        return walletProvider.createWalletForUser(userId, grant);
    }

    @Transactional(readOnly = true)
    public WalletResponse getWallet(UUID userId) {
        return WalletResponse.from(walletProvider.getWallet(userId));
    }

    @Transactional(readOnly = true)
    public PageResponse<WalletTransactionResponse> getTransactions(UUID userId, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        var txPage = transactionRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(Math.max(page, 0), safeSize))
                .map(WalletTransactionResponse::from);
        return PageResponse.from(txPage);
    }

    @Transactional
    public WalletResponse addDemoCredits(UUID userId, long amountMinor) {
        if (!demoCreditsEnabled) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "DEMO_CREDITS_DISABLED",
                    "Demo credits are disabled in this environment");
        }
        Wallet updated = walletProvider.credit(
                userId,
                TransactionType.DEMO_CREDIT,
                amountMinor,
                "DEMO_TOPUP",
                "DEMO:" + userId + ":" + UUID.randomUUID()
        );
        return WalletResponse.from(updated);
    }

    @Transactional
    public Wallet debitForBet(UUID userId, long amountMinor, String roundId, String idempotencyKey) {
        return walletProvider.debit(userId, amountMinor, roundId, idempotencyKey);
    }

    @Transactional
    public Wallet creditWin(UUID userId, long amountMinor, String betId) {
        return walletProvider.credit(userId, TransactionType.WIN_CREDIT, amountMinor, betId, "WIN:" + betId);
    }

    @Transactional
    public Wallet refundBet(UUID userId, long amountMinor, String betId) {
        return walletProvider.credit(userId, TransactionType.BET_REFUND, amountMinor, betId, "REFUND:" + betId);
    }

    public void syncAuthoritativeBalance(UUID userId, long authoritativeBalanceMinor) {
        if (walletProvider instanceof DemoWalletProvider demo) {
            demo.syncAuthoritativeBalance(userId, authoritativeBalanceMinor);
        }
    }
}

package com.instantlottery.wallet;

import com.instantlottery.common.BusinessException;
import com.instantlottery.common.OperationsClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
public class DemoWalletProvider implements WalletProvider {

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final MongoTemplate mongoTemplate;
    private final OperationsClient operationsClient;

    public DemoWalletProvider(
            WalletRepository walletRepository,
            WalletTransactionRepository transactionRepository,
            MongoTemplate mongoTemplate) {
        this(walletRepository, transactionRepository, mongoTemplate, null);
    }

    @Autowired
    public DemoWalletProvider(
            WalletRepository walletRepository,
            WalletTransactionRepository transactionRepository,
            MongoTemplate mongoTemplate,
            OperationsClient operationsClient) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.mongoTemplate = mongoTemplate;
        this.operationsClient = operationsClient;
    }

    @Override
    public Wallet createWalletForUser(UUID userId, long initialBalanceMinor) {
        return walletRepository.findByUserId(userId).orElseGet(() -> {
            Wallet wallet = new Wallet();
            wallet.setUserId(userId);
            wallet.setAvailableBalanceMinor(0L);
            wallet.setCurrency("CREDITS");
            Wallet saved = walletRepository.save(wallet);
            if (initialBalanceMinor > 0) {
                return credit(userId, TransactionType.DEMO_CREDIT, initialBalanceMinor,
                        "INITIAL_DEMO_GRANT", "INIT:" + userId);
            }
            return saved;
        });
    }

    @Override
    public Wallet getWallet(UUID userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "WALLET_NOT_FOUND", "Wallet not found"));
    }

    public void syncAuthoritativeBalance(UUID userId, long authoritativeBalanceMinor) {
        Query query = new Query(Criteria.where("userId").is(userId));
        Update update = new Update()
                .set("availableBalanceMinor", Math.max(0L, authoritativeBalanceMinor))
                .set("updatedAt", Instant.now());
        mongoTemplate.findAndModify(query, update, FindAndModifyOptions.options().returnNew(true), Wallet.class);
    }

    @Override
    public Wallet debit(UUID userId, long amountMinor, String referenceId, String idempotencyKey) {
        if (amountMinor <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_AMOUNT", "Debit amount must be positive");
        }
        if (idempotencyKey != null) {
            Optional<WalletTransaction> existing = transactionRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                return getWallet(userId);
            }
        }

        Optional<OperationsClient.LaunchSessionInfo> opsSession =
                operationsClient != null && operationsClient.isEnabled()
                        ? operationsClient.getUserSession(userId)
                        : Optional.empty();

        Wallet updated;
        if (opsSession.isPresent()) {
            OperationsClient.WalletOpResult opRes = operationsClient.creditTransfer(
                    opsSession.get(),
                    amountMinor,
                    0L,
                    "spin",
                    1,
                    idempotencyKey != null ? idempotencyKey : UUID.randomUUID().toString(),
                    referenceId != null ? referenceId : "round"
            );
            if (opRes.authoritativeBalanceMinor() != null) {
                syncAuthoritativeBalance(userId, opRes.authoritativeBalanceMinor());
                updated = getWallet(userId);
            } else {
                updated = localDebit(userId, amountMinor);
            }
        } else {
            updated = localDebit(userId, amountMinor);
        }

        WalletTransaction tx = new WalletTransaction();
        tx.setWalletId(updated.getId());
        tx.setUserId(userId);
        tx.setType(TransactionType.BET_DEBIT);
        tx.setAmountMinor(-amountMinor);
        tx.setBalanceBeforeMinor(updated.getAvailableBalanceMinor() + amountMinor);
        tx.setBalanceAfterMinor(updated.getAvailableBalanceMinor());
        tx.setReferenceId(referenceId);
        tx.setIdempotencyKey(idempotencyKey);
        transactionRepository.save(tx);

        return updated;
    }

    private Wallet localDebit(UUID userId, long amountMinor) {
        Query query = new Query(Criteria.where("userId").is(userId)
                .and("availableBalanceMinor").gte(amountMinor));
        Update update = new Update()
                .inc("availableBalanceMinor", -amountMinor)
                .set("updatedAt", Instant.now());

        Wallet updated = mongoTemplate.findAndModify(
                query, update, FindAndModifyOptions.options().returnNew(true), Wallet.class);

        if (updated == null) {
            Wallet current = getWallet(userId);
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INSUFFICIENT_BALANCE",
                    "Insufficient credits. Available: " + current.getAvailableBalanceMinor() + ", required: " + amountMinor);
        }
        return updated;
    }

    @Override
    public Wallet credit(UUID userId, TransactionType type, long amountMinor, String referenceId, String idempotencyKey) {
        if (amountMinor <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_AMOUNT", "Credit amount must be positive");
        }
        if (idempotencyKey != null) {
            Optional<WalletTransaction> existing = transactionRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                return getWallet(userId);
            }
        }

        Optional<OperationsClient.LaunchSessionInfo> opsSession =
                operationsClient != null && operationsClient.isEnabled() && type != TransactionType.DEMO_CREDIT
                        ? operationsClient.getUserSession(userId)
                        : Optional.empty();

        Wallet updated;
        if (opsSession.isPresent()) {
            boolean isRefund = type == TransactionType.BET_REFUND;
            String gameType = isRefund ? "refund" : "spin";
            int ttype = isRefund ? 2 : 1;
            long betArg = isRefund ? amountMinor : 0L;
            long winArg = isRefund ? 0L : amountMinor;
            OperationsClient.WalletOpResult opRes = operationsClient.creditTransfer(
                    opsSession.get(),
                    betArg,
                    winArg,
                    gameType,
                    ttype,
                    idempotencyKey != null ? idempotencyKey : UUID.randomUUID().toString(),
                    referenceId != null ? referenceId : "round"
            );
            if (opRes.authoritativeBalanceMinor() != null) {
                syncAuthoritativeBalance(userId, opRes.authoritativeBalanceMinor());
                updated = getWallet(userId);
            } else {
                updated = localCredit(userId, amountMinor);
            }
        } else {
            updated = localCredit(userId, amountMinor);
        }

        WalletTransaction tx = new WalletTransaction();
        tx.setWalletId(updated.getId());
        tx.setUserId(userId);
        tx.setType(type);
        tx.setAmountMinor(amountMinor);
        tx.setBalanceBeforeMinor(updated.getAvailableBalanceMinor() - amountMinor);
        tx.setBalanceAfterMinor(updated.getAvailableBalanceMinor());
        tx.setReferenceId(referenceId);
        tx.setIdempotencyKey(idempotencyKey);
        transactionRepository.save(tx);

        return updated;
    }

    public WalletTransaction adminAdjust(UUID userId, boolean isCredit, long amountMinor,
                                         String referenceId, String idempotencyKey,
                                         String initiatedBy, String reason) {
        if (amountMinor <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_AMOUNT", "Adjustment amount must be positive");
        }
        if (idempotencyKey != null) {
            Optional<WalletTransaction> existing = transactionRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                return existing.get();
            }
        }
        Wallet updated = isCredit ? localCredit(userId, amountMinor) : localDebit(userId, amountMinor);
        WalletTransaction tx = new WalletTransaction();
        tx.setWalletId(updated.getId());
        tx.setUserId(userId);
        tx.setType(isCredit ? TransactionType.ADMIN_CREDIT : TransactionType.ADMIN_DEBIT);
        tx.setAmountMinor(isCredit ? amountMinor : -amountMinor);
        tx.setBalanceBeforeMinor(isCredit ? updated.getAvailableBalanceMinor() - amountMinor : updated.getAvailableBalanceMinor() + amountMinor);
        tx.setBalanceAfterMinor(updated.getAvailableBalanceMinor());
        tx.setReferenceId(referenceId);
        tx.setIdempotencyKey(idempotencyKey);
        tx.setInitiatedBy(initiatedBy);
        tx.setReason(reason);
        tx.setStatus("COMPLETED");
        return transactionRepository.save(tx);
    }

    private Wallet localCredit(UUID userId, long amountMinor) {
        Query query = new Query(Criteria.where("userId").is(userId));
        Update update = new Update()
                .inc("availableBalanceMinor", amountMinor)
                .set("updatedAt", Instant.now());

        Wallet updated = mongoTemplate.findAndModify(
                query, update, FindAndModifyOptions.options().returnNew(true), Wallet.class);

        if (updated == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "WALLET_NOT_FOUND", "Wallet not found");
        }
        return updated;
    }
}

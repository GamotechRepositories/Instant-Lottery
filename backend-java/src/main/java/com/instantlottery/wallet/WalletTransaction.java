package com.instantlottery.wallet;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "wallet_transactions")
@CompoundIndex(name = "idx_wallet_tx_user_created", def = "{'userId': 1, 'createdAt': -1}")
public class WalletTransaction {

    @Id
    private UUID id = UUID.randomUUID();

    private UUID walletId;

    private UUID userId;

    private TransactionType type;

    private long amountMinor;

    private long balanceAfterMinor;

    private String referenceId;

    @Indexed(unique = true, sparse = true)
    private String idempotencyKey;

    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getWalletId() { return walletId; }
    public void setWalletId(UUID walletId) { this.walletId = walletId; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }
    public long getAmountMinor() { return amountMinor; }
    public void setAmountMinor(long amountMinor) { this.amountMinor = amountMinor; }
    public long getBalanceAfterMinor() { return balanceAfterMinor; }
    public void setBalanceAfterMinor(long balanceAfterMinor) { this.balanceAfterMinor = balanceAfterMinor; }
    public String getReferenceId() { return referenceId; }
    public void setReferenceId(String referenceId) { this.referenceId = referenceId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

package com.instantlottery.wallet;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "wallets")
public class Wallet {

    @Id
    private UUID id = UUID.randomUUID();

    @Indexed(unique = true)
    private UUID userId;

    private long availableBalanceMinor = 0L;

    private String currency = "CREDITS";

    @Version
    private Long version;

    private Instant updatedAt = Instant.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public long getAvailableBalanceMinor() { return availableBalanceMinor; }
    public void setAvailableBalanceMinor(long availableBalanceMinor) { this.availableBalanceMinor = availableBalanceMinor; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

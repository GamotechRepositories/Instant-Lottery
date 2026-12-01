package com.instantlottery.wallet;

import com.instantlottery.common.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DemoWalletProviderTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private WalletTransactionRepository transactionRepository;

    @Mock
    private MongoTemplate mongoTemplate;

    private DemoWalletProvider provider;
    private UUID userId;
    private Wallet wallet;

    @BeforeEach
    void setUp() {
        provider = new DemoWalletProvider(walletRepository, transactionRepository, mongoTemplate);
        userId = UUID.randomUUID();
        wallet = new Wallet();
        wallet.setId(UUID.randomUUID());
        wallet.setUserId(userId);
        wallet.setAvailableBalanceMinor(5000L);
    }

    @Test
    void shouldDebitWalletAndCreateTransaction() {
        Wallet debited = new Wallet();
        debited.setId(wallet.getId());
        debited.setUserId(userId);
        debited.setAvailableBalanceMinor(3500L);

        when(transactionRepository.findByIdempotencyKey("BET:1")).thenReturn(Optional.empty());
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(Wallet.class)))
                .thenReturn(debited);

        Wallet updated = provider.debit(userId, 1500L, "round-1", "BET:1");

        assertThat(updated.getAvailableBalanceMinor()).isEqualTo(3500L);
        verify(transactionRepository).save(argThat(tx ->
                tx.getType() == TransactionType.BET_DEBIT
                        && tx.getAmountMinor() == -1500L
                        && tx.getBalanceAfterMinor() == 3500L));
    }

    @Test
    void shouldThrowOnInsufficientBalance() {
        when(transactionRepository.findByIdempotencyKey("BET:2")).thenReturn(Optional.empty());
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(Wallet.class)))
                .thenReturn(null);
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.of(wallet));

        assertThatThrownBy(() -> provider.debit(userId, 9000L, "round-1", "BET:2"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Insufficient credits");
    }

    @Test
    void shouldIgnoreDuplicateDebitWithSameIdempotencyKey() {
        WalletTransaction existing = new WalletTransaction();
        when(transactionRepository.findByIdempotencyKey("BET:DUP")).thenReturn(Optional.of(existing));
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.of(wallet));

        Wallet result = provider.debit(userId, 1000L, "round-1", "BET:DUP");

        assertThat(result.getAvailableBalanceMinor()).isEqualTo(5000L);
        verify(mongoTemplate, never()).findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(Wallet.class));
    }
}

package com.instantlottery.wallet;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.UUID;

public interface WalletAdjustmentRepository extends MongoRepository<WalletAdjustment, UUID> {
    long countByStatus(WalletAdjustment.AdjustmentStatus status);
    Page<WalletAdjustment> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<WalletAdjustment> findByStatusOrderByCreatedAtDesc(WalletAdjustment.AdjustmentStatus status, Pageable pageable);
}

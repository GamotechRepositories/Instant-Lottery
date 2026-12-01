package com.instantlottery.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.UUID;

public interface RiskFlagRepository extends MongoRepository<RiskFlag, UUID> {
    Page<RiskFlag> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<RiskFlag> findByStatusOrderByCreatedAtDesc(RiskFlag.Status status, Pageable pageable);
    List<RiskFlag> findByUserIdOrderByCreatedAtDesc(UUID userId);
    long countByStatusIn(List<RiskFlag.Status> statuses);
}

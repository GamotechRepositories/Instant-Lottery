package com.instantlottery.bet;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BetRepository extends MongoRepository<Bet, UUID> {
    List<Bet> findByUserIdAndClientBetId(UUID userId, String clientBetId);
    List<Bet> findByRoundId(UUID roundId);
    List<Bet> findByRoundIdAndStatus(UUID roundId, BetStatus status);
    List<Bet> findByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, BetStatus status);
    Page<Bet> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
    Page<Bet> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<Bet> findByStatusOrderByCreatedAtDesc(BetStatus status, Pageable pageable);
    Page<Bet> findByRoundIdOrderByCreatedAtDesc(UUID roundId, Pageable pageable);
    long countByCreatedAtGreaterThanEqual(Instant since);
    List<Bet> findByCreatedAtGreaterThanEqual(Instant since);
    List<Bet> findByStatusAndSettledAtGreaterThanEqual(BetStatus status, Instant since);
}

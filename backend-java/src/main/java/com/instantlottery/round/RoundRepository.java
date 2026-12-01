package com.instantlottery.round;

import com.instantlottery.game.GameModeCode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoundRepository extends MongoRepository<Round, UUID> {
    Optional<Round> findFirstByGameModeAndStatusInOrderByOpensAtDesc(GameModeCode gameMode, List<RoundStatus> statuses);
    List<Round> findByStatusIn(List<RoundStatus> statuses);
    Page<Round> findByGameModeAndStatusOrderByOpensAtDesc(GameModeCode gameMode, RoundStatus status, Pageable pageable);
    List<Round> findTop20ByGameModeAndStatusOrderBySettledAtDesc(GameModeCode gameMode, RoundStatus status);
    Page<Round> findAllByOrderByOpensAtDesc(Pageable pageable);
    long countByStatusIn(List<RoundStatus> statuses);
    Optional<Round> findFirstByGameModeAndPeriodNumberStartingWithOrderByPeriodNumberDesc(GameModeCode gameMode, String prefix);
}

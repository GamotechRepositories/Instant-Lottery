package com.instantlottery.game;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface GameModeRepository extends MongoRepository<GameMode, String> {
    Optional<GameMode> findByCode(GameModeCode code);
    List<GameMode> findByActiveTrueOrderByRoundDurationSecondsAsc();
    List<GameMode> findAllByOrderByRoundDurationSecondsAsc();
}

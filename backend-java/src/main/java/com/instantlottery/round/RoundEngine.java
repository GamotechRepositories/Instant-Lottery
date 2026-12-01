package com.instantlottery.round;

import com.instantlottery.common.RedisLockService;
import com.instantlottery.game.GameConfigService;
import com.instantlottery.game.GameMode;
import com.instantlottery.game.GameModeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class RoundEngine {

    private static final Logger log = LoggerFactory.getLogger(RoundEngine.class);

    private final GameModeRepository gameModeRepository;
    private final RoundRepository roundRepository;
    private final RoundService roundService;
    private final GameConfigService gameConfigService;
    private final RedisLockService redisLockService;

    public RoundEngine(
            GameModeRepository gameModeRepository,
            RoundRepository roundRepository,
            RoundService roundService,
            GameConfigService gameConfigService,
            RedisLockService redisLockService) {
        this.gameModeRepository = gameModeRepository;
        this.roundRepository = roundRepository;
        this.roundService = roundService;
        this.gameConfigService = gameConfigService;
        this.redisLockService = redisLockService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void restoreOrInitializeRounds() {
        try {
            List<GameMode> activeModes = gameModeRepository.findByActiveTrueOrderByRoundDurationSecondsAsc();
            for (GameMode mode : activeModes) {
                roundService.ensureActiveRoundForMode(mode);
            }
            log.info("RoundEngine initialized for {} active game modes", activeModes.size());
        } catch (Exception ex) {
            log.error("Failed to initialize RoundEngine on startup", ex);
        }
    }

    @Scheduled(fixedRate = 1000L)
    public void tick() {
        List<GameMode> activeModes = gameModeRepository.findByActiveTrueOrderByRoundDurationSecondsAsc();
        Instant now = Instant.now();
        boolean maintenance = gameConfigService.getCurrentConfig().maintenanceMode();

        for (GameMode mode : activeModes) {
            String lockKey = "lock:round:mode:" + mode.getCode().name();
            String token = redisLockService.tryAcquire(lockKey, Duration.ofSeconds(3));
            if (token == null) {
                continue;
            }
            try {
                Round round = roundRepository.findFirstByGameModeAndStatusInOrderByOpensAtDesc(
                        mode.getCode(), List.of(RoundStatus.OPEN, RoundStatus.LOCKED)).orElse(null);

                if (round == null) {
                    if (!maintenance) {
                        roundService.createNextRound(mode);
                    }
                    continue;
                }

                if (round.getStatus() == RoundStatus.OPEN && !now.isBefore(round.getBettingClosesAt())) {
                    roundService.lockRound(round);
                }

                if (!now.isBefore(round.getSettlesAt())) {
                    roundService.settleRound(round);
                    if (!maintenance) {
                        roundService.createNextRound(mode);
                    }
                } else {
                    roundService.publishTick(round);
                }
            } catch (Exception ex) {
                log.error("Error in RoundEngine tick for mode {}", mode.getCode(), ex);
            } finally {
                redisLockService.release(lockKey, token);
            }
        }
    }
}

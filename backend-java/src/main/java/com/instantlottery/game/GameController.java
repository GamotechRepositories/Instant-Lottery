package com.instantlottery.game;

import com.instantlottery.common.BusinessException;
import com.instantlottery.common.PageResponse;
import com.instantlottery.round.Round;
import com.instantlottery.round.RoundHistoryItem;
import com.instantlottery.round.RoundRepository;
import com.instantlottery.round.RoundResponse;
import com.instantlottery.round.RoundService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/game")
public class GameController {

    private final GameModeRepository gameModeRepository;
    private final GameConfigService gameConfigService;
    private final RoundService roundService;
    private final RoundRepository roundRepository;
    private final ProvablyFairService provablyFairService;

    public GameController(
            GameModeRepository gameModeRepository,
            GameConfigService gameConfigService,
            RoundService roundService,
            RoundRepository roundRepository,
            ProvablyFairService provablyFairService) {
        this.gameModeRepository = gameModeRepository;
        this.gameConfigService = gameConfigService;
        this.roundService = roundService;
        this.roundRepository = roundRepository;
        this.provablyFairService = provablyFairService;
    }

    @GetMapping("/modes")
    public List<GameModeResponse> getModes() {
        return gameModeRepository.findByActiveTrueOrderByRoundDurationSecondsAsc()
                .stream()
                .map(GameModeResponse::from)
                .toList();
    }

    @GetMapping("/config")
    public GameConfigData getPublicConfig() {
        return gameConfigService.getCurrentConfig();
    }

    @GetMapping("/current-round")
    public RoundResponse getCurrentRound(@RequestParam(defaultValue = "LOTTERY_30S") GameModeCode mode) {
        return roundService.getCurrentRound(mode);
    }

    @GetMapping("/rounds/history")
    public PageResponse<RoundHistoryItem> getRoundHistory(
            @RequestParam(defaultValue = "LOTTERY_30S") GameModeCode mode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return roundService.getRoundHistory(mode, page, size);
    }

    @GetMapping("/rounds/{roundId}/verify")
    public RoundVerifyResponse verifyRound(@PathVariable UUID roundId) {
        Round round = roundRepository.findById(roundId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ROUND_NOT_FOUND", "Round not found"));
        boolean verified = provablyFairService.verifyRound(
                round.getRevealedServerSeed(),
                round.getServerSeedHash(),
                round.getPeriodNumber(),
                round.getGameMode(),
                round.getResultNumber()
        );
        return new RoundVerifyResponse(
                round.getId(),
                round.getGameMode(),
                round.getPeriodNumber(),
                round.getStatus(),
                round.getResultNumber(),
                round.getServerSeedHash(),
                round.getRevealedServerSeed(),
                verified,
                "SHA-256(seed + ':' + periodNumber + ':' + gameMode) == serverSeedHash; uint32(SHA-256('RESULT:' + seed + ':' + periodNumber + ':' + gameMode)[0..3]) % 10 == resultNumber",
                round.getSettledAt()
        );
    }
}

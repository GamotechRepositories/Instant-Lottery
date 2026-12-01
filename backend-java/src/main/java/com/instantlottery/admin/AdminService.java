package com.instantlottery.admin;

import com.instantlottery.bet.*;
import com.instantlottery.common.BusinessException;
import com.instantlottery.common.PageResponse;
import com.instantlottery.game.*;
import com.instantlottery.round.Round;
import com.instantlottery.round.RoundRepository;
import com.instantlottery.round.RoundStatus;
import com.instantlottery.user.User;
import com.instantlottery.user.UserRepository;
import com.instantlottery.user.UserStatus;
import com.instantlottery.wallet.WalletTransaction;
import com.instantlottery.wallet.WalletTransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final BetRepository betRepository;
    private final RoundRepository roundRepository;
    private final GameModeRepository gameModeRepository;
    private final GameConfigService gameConfigService;
    private final AuditLogRepository auditLogRepository;
    private final AuditLogService auditLogService;
    private final WalletTransactionRepository walletTransactionRepository;
    private final ProvablyFairService provablyFairService;

    public AdminService(
            UserRepository userRepository,
            BetRepository betRepository,
            RoundRepository roundRepository,
            GameModeRepository gameModeRepository,
            GameConfigService gameConfigService,
            AuditLogRepository auditLogRepository,
            AuditLogService auditLogService,
            WalletTransactionRepository walletTransactionRepository,
            ProvablyFairService provablyFairService) {
        this.userRepository = userRepository;
        this.betRepository = betRepository;
        this.roundRepository = roundRepository;
        this.gameModeRepository = gameModeRepository;
        this.gameConfigService = gameConfigService;
        this.auditLogRepository = auditLogRepository;
        this.auditLogService = auditLogService;
        this.walletTransactionRepository = walletTransactionRepository;
        this.provablyFairService = provablyFairService;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        Instant startOfDay = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
        long activeUsers = userRepository.countByStatus(UserStatus.ACTIVE);
        long betsToday = betRepository.countByCreatedAtGreaterThanEqual(startOfDay);
        long stakedToday = betRepository.findByCreatedAtGreaterThanEqual(startOfDay)
                .stream().mapToLong(Bet::getStakeMinor).sum();
        long payoutsToday = betRepository.findByStatusAndSettledAtGreaterThanEqual(BetStatus.WON, startOfDay)
                .stream().mapToLong(Bet::getPayoutMinor).sum();
        long activeRounds = roundRepository.countByStatusIn(List.of(RoundStatus.OPEN, RoundStatus.LOCKED));
        boolean maintenance = gameConfigService.getCurrentConfig().maintenanceMode();

        return new AdminDashboardResponse(
                activeUsers,
                betsToday,
                stakedToday,
                payoutsToday,
                stakedToday - payoutsToday,
                activeRounds,
                maintenance
        );
    }

    @Transactional(readOnly = true)
    public AdminConfigPayload getConfig() {
        GameConfigData config = gameConfigService.getCurrentConfig();
        List<GameModeResponse> modes = gameModeRepository.findAllByOrderByRoundDurationSecondsAsc()
                .stream().map(GameModeResponse::from).toList();
        return new AdminConfigPayload(config, modes);
    }

    @Transactional
    public AdminConfigPayload updateConfig(UpdateAdminConfigRequest request, UUID adminId) {
        GameConfigData incoming = request.gameConfig();
        if (incoming.minBetMinor() <= 0 || incoming.maxBetMinor() < incoming.minBetMinor()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_CONFIG",
                    "maxBetMinor must be >= minBetMinor and minBetMinor > 0");
        }
        if (incoming.maxWinPerRoundMinor() < incoming.maxBetMinor()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_CONFIG",
                    "maxWinPerRoundMinor must be >= maxBetMinor");
        }

        GameConfigData previous = gameConfigService.getCurrentConfig();
        GameConfigVersion savedVersion = gameConfigService.saveNewConfig(incoming, adminId);

        auditLogService.record(
                adminId,
                "UPDATE_GAME_CONFIG",
                "GAME_CONFIG_VERSION",
                savedVersion.getId().toString(),
                gameConfigService.serialize(previous),
                savedVersion.getConfigJson()
        );

        if (request.gameModes() != null) {
            for (UpdateAdminConfigRequest.GameModeUpdateItem item : request.gameModes()) {
                if (item.roundDurationSeconds() <= item.bettingCloseOffsetSeconds()) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_GAME_MODE",
                            "Round duration must be greater than betting close offset for " + item.code());
                }
                GameMode mode = gameModeRepository.findByCode(item.code())
                        .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "MODE_NOT_FOUND",
                                "Game mode not found: " + item.code()));
                String prevMode = mode.getRoundDurationSeconds() + "/" + mode.getBettingCloseOffsetSeconds() + "/" + mode.isActive();
                mode.setRoundDurationSeconds(item.roundDurationSeconds());
                mode.setBettingCloseOffsetSeconds(item.bettingCloseOffsetSeconds());
                mode.setActive(item.active());
                gameModeRepository.save(mode);
                String newMode = mode.getRoundDurationSeconds() + "/" + mode.getBettingCloseOffsetSeconds() + "/" + mode.isActive();
                if (!prevMode.equals(newMode)) {
                    auditLogService.record(adminId, "UPDATE_GAME_MODE", "GAME_MODE", item.code().name(), prevMode, newMode);
                }
            }
        }

        return getConfig();
    }

    @Transactional(readOnly = true)
    public PageResponse<Map<String, Object>> getRounds(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<Round> rounds = roundRepository.findAllByOrderByOpensAtDesc(PageRequest.of(Math.max(page, 0), safeSize));
        return PageResponse.from(rounds.map(r -> {
            boolean verified = r.getStatus() == RoundStatus.SETTLED && provablyFairService.verifyRound(
                    r.getRevealedServerSeed(), r.getServerSeedHash(), r.getPeriodNumber(), r.getGameMode(), r.getResultNumber());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("roundId", r.getId());
            m.put("gameMode", r.getGameMode());
            m.put("periodNumber", r.getPeriodNumber());
            m.put("status", r.getStatus());
            m.put("resultNumber", r.getResultNumber());
            m.put("serverSeedHash", r.getServerSeedHash());
            m.put("revealedServerSeed", r.getRevealedServerSeed());
            m.put("verified", verified);
            m.put("opensAt", r.getOpensAt());
            m.put("settledAt", r.getSettledAt());
            return m;
        }));
    }

    @Transactional(readOnly = true)
    public PageResponse<Map<String, Object>> getBets(BetStatus status, UUID roundId, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pr = PageRequest.of(Math.max(page, 0), safeSize);
        Page<Bet> bets;
        if (roundId != null) {
            bets = betRepository.findByRoundIdOrderByCreatedAtDesc(roundId, pr);
        } else if (status != null) {
            bets = betRepository.findByStatusOrderByCreatedAtDesc(status, pr);
        } else {
            bets = betRepository.findAllByOrderByCreatedAtDesc(pr);
        }

        Set<UUID> userIds = bets.getContent().stream().map(Bet::getUserId).collect(Collectors.toSet());
        Map<UUID, String> usernames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));

        Set<UUID> roundIds = bets.getContent().stream().map(Bet::getRoundId).collect(Collectors.toSet());
        Map<UUID, Round> rounds = roundRepository.findAllById(roundIds).stream()
                .collect(Collectors.toMap(Round::getId, r -> r));

        return PageResponse.from(bets.map(b -> {
            Round r = rounds.get(b.getRoundId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("betId", b.getId());
            m.put("userId", b.getUserId());
            m.put("username", usernames.getOrDefault(b.getUserId(), b.getUserId().toString()));
            m.put("roundId", b.getRoundId());
            m.put("periodNumber", r != null ? r.getPeriodNumber() : null);
            m.put("gameMode", r != null ? r.getGameMode() : null);
            m.put("selectionType", b.getSelectionType());
            m.put("selectedNumber", b.getSelectedNumber());
            m.put("stakeMinor", b.getStakeMinor());
            m.put("multiplier", b.getMultiplier());
            m.put("status", b.getStatus());
            m.put("payoutMinor", b.getPayoutMinor());
            m.put("createdAt", b.getCreatedAt());
            return m;
        }));
    }

    @Transactional(readOnly = true)
    public PageResponse<Map<String, Object>> getTransactions(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<WalletTransaction> txs = walletTransactionRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(page, 0), safeSize));
        Set<UUID> userIds = txs.getContent().stream().map(WalletTransaction::getUserId).collect(Collectors.toSet());
        Map<UUID, String> usernames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));

        return PageResponse.from(txs.map(tx -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", tx.getId());
            m.put("userId", tx.getUserId());
            m.put("username", usernames.getOrDefault(tx.getUserId(), tx.getUserId().toString()));
            m.put("type", tx.getType());
            m.put("amountMinor", tx.getAmountMinor());
            m.put("balanceAfterMinor", tx.getBalanceAfterMinor());
            m.put("referenceId", tx.getReferenceId());
            m.put("createdAt", tx.getCreatedAt());
            return m;
        }));
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLog> getAuditLogs(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), safeSize)));
    }
}

package com.instantlottery.admin;

import com.instantlottery.bet.Bet;
import com.instantlottery.bet.BetRepository;
import com.instantlottery.bet.BetStatus;
import com.instantlottery.bet.SelectionType;
import com.instantlottery.game.*;
import com.instantlottery.round.Round;
import com.instantlottery.round.RoundRepository;
import com.instantlottery.round.RoundStatus;
import com.instantlottery.user.User;
import com.instantlottery.user.UserRepository;
import com.instantlottery.user.UserRole;
import com.instantlottery.user.UserStatus;
import com.instantlottery.wallet.WalletAdjustment;
import com.instantlottery.wallet.WalletAdjustmentRepository;
import com.instantlottery.wallet.WalletTransaction;
import com.instantlottery.wallet.WalletTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminAnalyticsService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);

    private final UserRepository userRepository;
    private final BetRepository betRepository;
    private final RoundRepository roundRepository;
    private final GameModeRepository gameModeRepository;
    private final GameConfigService gameConfigService;
    private final WalletTransactionRepository walletTransactionRepository;
    private final WalletAdjustmentRepository walletAdjustmentRepository;
    private final RiskFlagRepository riskFlagRepository;

    public AdminAnalyticsService(
            UserRepository userRepository,
            BetRepository betRepository,
            RoundRepository roundRepository,
            GameModeRepository gameModeRepository,
            GameConfigService gameConfigService,
            WalletTransactionRepository walletTransactionRepository,
            WalletAdjustmentRepository walletAdjustmentRepository,
            RiskFlagRepository riskFlagRepository) {
        this.userRepository = userRepository;
        this.betRepository = betRepository;
        this.roundRepository = roundRepository;
        this.gameModeRepository = gameModeRepository;
        this.gameConfigService = gameConfigService;
        this.walletTransactionRepository = walletTransactionRepository;
        this.walletAdjustmentRepository = walletAdjustmentRepository;
        this.riskFlagRepository = riskFlagRepository;
    }

    public record DateWindow(Instant start, Instant end) {
    }

    public DateWindow resolveWindow(String range, Instant from, Instant to) {
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        String normalized = range == null ? "TODAY" : range.trim().toUpperCase();
        return switch (normalized) {
            case "YESTERDAY" -> {
                LocalDate y = today.minusDays(1);
                yield new DateWindow(y.atStartOfDay().toInstant(ZoneOffset.UTC), today.atStartOfDay().toInstant(ZoneOffset.UTC));
            }
            case "7D" -> new DateWindow(today.minusDays(6).atStartOfDay().toInstant(ZoneOffset.UTC), now);
            case "30D" -> new DateWindow(today.minusDays(29).atStartOfDay().toInstant(ZoneOffset.UTC), now);
            case "CUSTOM" -> new DateWindow(
                    from != null ? from : today.atStartOfDay().toInstant(ZoneOffset.UTC),
                    to != null ? to : now
            );
            default -> new DateWindow(today.atStartOfDay().toInstant(ZoneOffset.UTC), now);
        };
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboard(String range, Instant from, Instant to, GameModeCode modeFilter) {
        DateWindow w = resolveWindow(range, from, to);
        Instant startOfToday = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);

        List<Round> allRounds = roundRepository.findAll();
        Map<UUID, Round> roundMap = allRounds.stream().collect(Collectors.toMap(Round::getId, r -> r));

        List<Bet> windowBets = betRepository.findAll().stream()
                .filter(b -> !b.getCreatedAt().isBefore(w.start()) && !b.getCreatedAt().isAfter(w.end()))
                .filter(b -> {
                    if (modeFilter == null) return true;
                    Round r = roundMap.get(b.getRoundId());
                    return r != null && r.getGameMode() == modeFilter;
                })
                .toList();

        long totalBets = windowBets.size();
        long grossBetAmount = windowBets.stream().mapToLong(Bet::getStakeMinor).sum();
        long totalPayout = windowBets.stream()
                .filter(b -> b.getStatus() == BetStatus.WON)
                .mapToLong(Bet::getPayoutMinor)
                .sum();
        long netRevenue = grossBetAmount - totalPayout;
        double marginPct = grossBetAmount > 0 ? Math.round((netRevenue * 10000.0) / grossBetAmount) / 100.0 : 0.0;

        long activeUsers = userRepository.countByStatus(UserStatus.ACTIVE);
        long newUsersToday = userRepository.findAll().stream()
                .filter(u -> u.getRole() == UserRole.USER && u.getCreatedAt() != null && !u.getCreatedAt().isBefore(startOfToday))
                .count();
        long activeUsersNow = windowBets.stream().map(Bet::getUserId).distinct().count();
        long openRounds = roundRepository.countByStatusIn(List.of(RoundStatus.OPEN, RoundStatus.LOCKED));
        long suspiciousBets = betRepository.findAll().stream().filter(Bet::isRiskFlagged).count()
                + riskFlagRepository.countByStatusIn(List.of(RiskFlag.Status.OPEN, RiskFlag.Status.UNDER_REVIEW));
        long pendingAdjustments = walletAdjustmentRepository.countByStatus(WalletAdjustment.AdjustmentStatus.PENDING_APPROVAL);
        boolean maintenance = gameConfigService.getCurrentConfig().maintenanceMode();

        Map<String, Object> res = new LinkedHashMap<>();
        // Backward-compatible keys
        res.put("activeUsers", activeUsers);
        res.put("totalBetsToday", totalBets);
        res.put("totalStakedTodayMinor", grossBetAmount);
        res.put("totalPayoutsTodayMinor", totalPayout);
        res.put("gameMarginTodayMinor", netRevenue);
        res.put("activeRounds", openRounds);
        res.put("maintenanceMode", maintenance);
        // Extended Admin KPIs
        res.put("activeUsersNow", Math.max(activeUsersNow, activeUsers));
        res.put("newUsersToday", newUsersToday);
        res.put("grossBetAmountMinor", grossBetAmount);
        res.put("totalPayoutMinor", totalPayout);
        res.put("netRevenueMinor", netRevenue);
        res.put("marginPercentage", marginPct);
        res.put("currentOpenRounds", openRounds);
        res.put("suspiciousBetsCount", suspiciousBets);
        res.put("pendingWalletAdjustments", pendingAdjustments);
        res.put("systemStatus", maintenance ? "MAINTENANCE" : "HEALTHY");
        return res;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboardCharts(String range, Instant from, Instant to, GameModeCode modeFilter) {
        DateWindow w = resolveWindow(range, from, to);
        Map<UUID, Round> roundMap = roundRepository.findAll().stream().collect(Collectors.toMap(Round::getId, r -> r));

        List<Bet> bets = betRepository.findAll().stream()
                .filter(b -> !b.getCreatedAt().isBefore(w.start()) && !b.getCreatedAt().isAfter(w.end()))
                .filter(b -> {
                    if (modeFilter == null) return true;
                    Round r = roundMap.get(b.getRoundId());
                    return r != null && r.getGameMode() == modeFilter;
                })
                .toList();

        // 1. Hourly Bet vs Payout (00..23)
        long[] hourlyStakes = new long[24];
        long[] hourlyPayouts = new long[24];
        for (Bet b : bets) {
            int hour = b.getCreatedAt().atZone(ZoneOffset.UTC).getHour();
            hourlyStakes[hour] += b.getStakeMinor();
            if (b.getStatus() == BetStatus.WON) {
                hourlyPayouts[hour] += b.getPayoutMinor();
            }
        }
        List<Map<String, Object>> hourlyBetVsPayout = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            hourlyBetVsPayout.add(Map.of(
                    "hour", String.format("%02d:00", h),
                    "betAmount", hourlyStakes[h],
                    "payoutAmount", hourlyPayouts[h]
            ));
        }

        // 2. Daily Revenue
        Map<String, long[]> dailyMap = new TreeMap<>();
        for (Bet b : bets) {
            String day = DATE_FMT.format(b.getCreatedAt());
            long[] pair = dailyMap.computeIfAbsent(day, k -> new long[2]);
            pair[0] += b.getStakeMinor();
            if (b.getStatus() == BetStatus.WON) {
                pair[1] += b.getPayoutMinor();
            }
        }
        List<Map<String, Object>> dailyRevenue = dailyMap.entrySet().stream()
                .map(e -> Map.<String, Object>of(
                        "date", e.getKey(),
                        "grossBet", e.getValue()[0],
                        "payout", e.getValue()[1],
                        "netRevenue", e.getValue()[0] - e.getValue()[1]
                ))
                .toList();

        // 3. Game Mode Performance
        Map<String, long[]> modeStats = new LinkedHashMap<>();
        for (GameModeCode code : GameModeCode.values()) {
            modeStats.put(code.name(), new long[3]); // bets, stake, payout
        }
        for (Bet b : bets) {
            Round r = roundMap.get(b.getRoundId());
            if (r == null || r.getGameMode() == null) continue;
            long[] arr = modeStats.get(r.getGameMode().name());
            if (arr != null) {
                arr[0] += 1;
                arr[1] += b.getStakeMinor();
                if (b.getStatus() == BetStatus.WON) arr[2] += b.getPayoutMinor();
            }
        }
        List<Map<String, Object>> gameModePerformance = modeStats.entrySet().stream()
                .map(e -> Map.<String, Object>of(
                        "mode", e.getKey(),
                        "betCount", e.getValue()[0],
                        "grossBet", e.getValue()[1],
                        "payout", e.getValue()[2],
                        "netRevenue", e.getValue()[1] - e.getValue()[2]
                ))
                .toList();

        // 4. Top Selected Numbers (0..9)
        long[] numberCounts = new long[10];
        long[] numberStakes = new long[10];
        for (Bet b : bets) {
            if (b.getSelectionType() == SelectionType.NUMBER && b.getSelectedNumber() != null
                    && b.getSelectedNumber() >= 0 && b.getSelectedNumber() <= 9) {
                numberCounts[b.getSelectedNumber()]++;
                numberStakes[b.getSelectedNumber()] += b.getStakeMinor();
            }
        }
        List<Map<String, Object>> topSelectedNumbers = new ArrayList<>();
        for (int n = 0; n <= 9; n++) {
            topSelectedNumbers.add(Map.of("number", String.valueOf(n), "count", numberCounts[n], "stake", numberStakes[n]));
        }

        // 5. Color distribution & Big vs Small
        long green = 0, red = 0, violet = 0, big = 0, small = 0;
        for (Bet b : bets) {
            switch (b.getSelectionType()) {
                case GREEN -> green += b.getStakeMinor();
                case RED -> red += b.getStakeMinor();
                case VIOLET -> violet += b.getStakeMinor();
                case BIG -> big += b.getStakeMinor();
                case SMALL -> small += b.getStakeMinor();
                default -> {}
            }
        }
        List<Map<String, Object>> colorDistribution = List.of(
                Map.of("name", "GREEN", "value", green),
                Map.of("name", "RED", "value", red),
                Map.of("name", "VIOLET", "value", violet)
        );
        List<Map<String, Object>> bigVsSmall = List.of(
                Map.of("name", "BIG", "value", big),
                Map.of("name", "SMALL", "value", small)
        );

        // 6. User registrations
        Map<String, Long> regMap = new TreeMap<>();
        userRepository.findAll().stream()
                .filter(u -> u.getCreatedAt() != null && !u.getCreatedAt().isBefore(w.start()) && !u.getCreatedAt().isAfter(w.end()))
                .forEach(u -> regMap.merge(DATE_FMT.format(u.getCreatedAt()), 1L, Long::sum));
        List<Map<String, Object>> userRegistrations = regMap.entrySet().stream()
                .map(e -> Map.<String, Object>of("date", e.getKey(), "count", e.getValue()))
                .toList();

        Map<String, Object> charts = new LinkedHashMap<>();
        charts.put("hourlyBetVsPayout", hourlyBetVsPayout);
        charts.put("dailyRevenue", dailyRevenue);
        charts.put("gameModePerformance", gameModePerformance);
        charts.put("topSelectedNumbers", topSelectedNumbers);
        charts.put("colorDistribution", colorDistribution);
        charts.put("bigVsSmall", bigVsSmall);
        charts.put("userRegistrations", userRegistrations);
        return charts;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getLiveRounds() {
        return gameModeRepository.findAllByOrderByRoundDurationSecondsAsc().stream()
                .map(mode -> buildLiveRoundPayload(mode.getCode(), mode))
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getLiveRound(GameModeCode modeCode) {
        GameMode mode = gameModeRepository.findByCode(modeCode).orElse(null);
        return buildLiveRoundPayload(modeCode, mode);
    }

    private Map<String, Object> buildLiveRoundPayload(GameModeCode modeCode, GameMode mode) {
        Optional<Round> activeOpt = roundRepository.findFirstByGameModeAndStatusInOrderByOpensAtDesc(
                modeCode, List.of(RoundStatus.OPEN, RoundStatus.LOCKED));
        List<Round> settled = roundRepository.findTop20ByGameModeAndStatusOrderBySettledAtDesc(modeCode, RoundStatus.SETTLED);
        List<Map<String, Object>> last10 = settled.stream().limit(10).map(r -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("roundId", r.getId());
            item.put("periodNumber", r.getPeriodNumber());
            item.put("resultNumber", r.getResultNumber());
            item.put("resultColors", r.getResultNumber() != null ? ResultColorHelper.colorsFor(r.getResultNumber()) : List.of());
            item.put("bigSmall", r.getResultNumber() != null ? (r.getResultNumber() >= 5 ? "BIG" : "SMALL") : null);
            return item;
        }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("gameMode", modeCode.name());
        res.put("displayName", mode != null ? mode.getDisplayName() : modeCode.name());
        res.put("active", mode == null || mode.isActive());

        if (activeOpt.isPresent()) {
            Round r = activeOpt.get();
            Instant now = Instant.now();
            long remaining = Math.max(0L, Duration.between(now, r.getSettlesAt()).getSeconds());
            List<Bet> roundBets = betRepository.findByRoundId(r.getId());
            long totalStake = roundBets.stream().mapToLong(Bet::getStakeMinor).sum();
            long totalPlayers = roundBets.stream().map(Bet::getUserId).distinct().count();

            long greenTotal = 0, redTotal = 0, violetTotal = 0, bigTotal = 0, smallTotal = 0;
            long[] numberTotals = new long[10];
            for (Bet b : roundBets) {
                switch (b.getSelectionType()) {
                    case GREEN -> greenTotal += b.getStakeMinor();
                    case RED -> redTotal += b.getStakeMinor();
                    case VIOLET -> violetTotal += b.getStakeMinor();
                    case BIG -> bigTotal += b.getStakeMinor();
                    case SMALL -> smallTotal += b.getStakeMinor();
                    case NUMBER -> {
                        if (b.getSelectedNumber() != null && b.getSelectedNumber() >= 0 && b.getSelectedNumber() <= 9) {
                            numberTotals[b.getSelectedNumber()] += b.getStakeMinor();
                        }
                    }
                }
            }
            List<Map<String, Object>> numberDist = new ArrayList<>();
            for (int i = 0; i <= 9; i++) {
                numberDist.add(Map.of("number", String.valueOf(i), "stakeMinor", numberTotals[i]));
            }

            res.put("roundId", r.getId());
            res.put("periodNumber", r.getPeriodNumber());
            res.put("status", r.getStatus().name());
            res.put("remainingSeconds", remaining);
            res.put("bettingClosesAt", r.getBettingClosesAt());
            res.put("settlesAt", r.getSettlesAt());
            res.put("totalBetAmountMinor", totalStake);
            res.put("totalPlayers", totalPlayers);
            res.put("greenBetTotalMinor", greenTotal);
            res.put("redBetTotalMinor", redTotal);
            res.put("violetBetTotalMinor", violetTotal);
            res.put("bigBetTotalMinor", bigTotal);
            res.put("smallBetTotalMinor", smallTotal);
            res.put("numberDistribution", numberDist);
        } else {
            res.put("status", "IDLE");
            res.put("remainingSeconds", 0);
            res.put("totalBetAmountMinor", 0L);
            res.put("totalPlayers", 0L);
            res.put("greenBetTotalMinor", 0L);
            res.put("redBetTotalMinor", 0L);
            res.put("violetBetTotalMinor", 0L);
            res.put("bigBetTotalMinor", 0L);
            res.put("smallBetTotalMinor", 0L);
            res.put("numberDistribution", List.of());
        }

        res.put("lastResult", last10.isEmpty() ? null : last10.get(0));
        res.put("last10Results", last10);
        return res;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getDailyReport(Instant from, Instant to, GameModeCode modeFilter) {
        DateWindow w = resolveWindow(from != null || to != null ? "CUSTOM" : "30D", from, to);
        Map<UUID, Round> roundMap = roundRepository.findAll().stream().collect(Collectors.toMap(Round::getId, r -> r));
        Map<String, long[]> byDate = new TreeMap<>(Comparator.reverseOrder());

        betRepository.findAll().stream()
                .filter(b -> !b.getCreatedAt().isBefore(w.start()) && !b.getCreatedAt().isAfter(w.end()))
                .filter(b -> modeFilter == null || (roundMap.get(b.getRoundId()) != null && roundMap.get(b.getRoundId()).getGameMode() == modeFilter))
                .forEach(b -> {
                    String day = DATE_FMT.format(b.getCreatedAt());
                    long[] arr = byDate.computeIfAbsent(day, k -> new long[3]);
                    arr[0] += 1;
                    arr[1] += b.getStakeMinor();
                    if (b.getStatus() == BetStatus.WON) arr[2] += b.getPayoutMinor();
                });

        return byDate.entrySet().stream().map(e -> {
            long stake = e.getValue()[1];
            long payout = e.getValue()[2];
            long net = stake - payout;
            double margin = stake > 0 ? Math.round((net * 10000.0) / stake) / 100.0 : 0.0;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", e.getKey());
            m.put("totalBets", e.getValue()[0]);
            m.put("grossBetMinor", stake);
            m.put("totalPayoutMinor", payout);
            m.put("netRevenueMinor", net);
            m.put("marginPercentage", margin);
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getGameModesReport(Instant from, Instant to) {
        DateWindow w = resolveWindow(from != null || to != null ? "CUSTOM" : "30D", from, to);
        Map<UUID, Round> roundMap = roundRepository.findAll().stream().collect(Collectors.toMap(Round::getId, r -> r));
        Map<GameModeCode, long[]> map = new EnumMap<>(GameModeCode.class);
        for (GameModeCode c : GameModeCode.values()) map.put(c, new long[3]);

        betRepository.findAll().stream()
                .filter(b -> !b.getCreatedAt().isBefore(w.start()) && !b.getCreatedAt().isAfter(w.end()))
                .forEach(b -> {
                    Round r = roundMap.get(b.getRoundId());
                    if (r != null && r.getGameMode() != null) {
                        long[] arr = map.get(r.getGameMode());
                        arr[0]++;
                        arr[1] += b.getStakeMinor();
                        if (b.getStatus() == BetStatus.WON) arr[2] += b.getPayoutMinor();
                    }
                });

        return map.entrySet().stream().map(e -> {
            long stake = e.getValue()[1];
            long payout = e.getValue()[2];
            long net = stake - payout;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("gameMode", e.getKey().name());
            m.put("totalBets", e.getValue()[0]);
            m.put("grossBetMinor", stake);
            m.put("totalPayoutMinor", payout);
            m.put("netRevenueMinor", net);
            m.put("marginPercentage", stake > 0 ? Math.round((net * 10000.0) / stake) / 100.0 : 0.0);
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getUsersReport(Instant from, Instant to, String search) {
        DateWindow w = resolveWindow(from != null || to != null ? "CUSTOM" : "30D", from, to);
        List<Bet> bets = betRepository.findAll().stream()
                .filter(b -> !b.getCreatedAt().isBefore(w.start()) && !b.getCreatedAt().isAfter(w.end()))
                .toList();
        Map<UUID, long[]> userStats = new HashMap<>();
        for (Bet b : bets) {
            long[] arr = userStats.computeIfAbsent(b.getUserId(), k -> new long[3]);
            arr[0]++;
            arr[1] += b.getStakeMinor();
            if (b.getStatus() == BetStatus.WON) arr[2] += b.getPayoutMinor();
        }
        String q = search == null ? "" : search.trim().toLowerCase();
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == UserRole.USER)
                .filter(u -> q.isEmpty() || u.getUsername().toLowerCase().contains(q)
                        || (u.getEmail() != null && u.getEmail().toLowerCase().contains(q)))
                .map(u -> {
                    long[] arr = userStats.getOrDefault(u.getId(), new long[3]);
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("userId", u.getId());
                    m.put("username", u.getUsername());
                    m.put("status", u.getStatus().name());
                    m.put("totalBets", arr[0]);
                    m.put("totalBetMinor", arr[1]);
                    m.put("totalPayoutMinor", arr[2]);
                    m.put("netProfitLossMinor", arr[2] - arr[1]);
                    return m;
                })
                .sorted((a, b) -> Long.compare((long) b.get("totalBetMinor"), (long) a.get("totalBetMinor")))
                .limit(200)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getWalletReport(Instant from, Instant to, String type) {
        DateWindow w = resolveWindow(from != null || to != null ? "CUSTOM" : "30D", from, to);
        Map<String, long[]> byType = new LinkedHashMap<>();
        for (WalletTransaction tx : walletTransactionRepository.findAll()) {
            if (tx.getCreatedAt().isBefore(w.start()) || tx.getCreatedAt().isAfter(w.end())) continue;
            if (type != null && !type.isBlank() && !tx.getType().name().equalsIgnoreCase(type)) continue;
            long[] arr = byType.computeIfAbsent(tx.getType().name(), k -> new long[2]);
            arr[0]++;
            arr[1] += Math.abs(tx.getAmountMinor());
        }
        return byType.entrySet().stream().map(e -> Map.<String, Object>of(
                "transactionType", e.getKey(),
                "count", e.getValue()[0],
                "totalAmountMinor", e.getValue()[1]
        )).toList();
    }

    public String exportReportCsv(String reportType, Instant from, Instant to, GameModeCode modeFilter) {
        StringBuilder sb = new StringBuilder();
        String rt = reportType == null ? "DAILY" : reportType.trim().toUpperCase();
        if ("GAME_MODES".equals(rt)) {
            sb.append("Game Mode,Total Bets,Gross Bet Minor,Total Payout Minor,Net Revenue Minor,Margin %\n");
            for (Map<String, Object> row : getGameModesReport(from, to)) {
                sb.append(csv(row.get("gameMode"))).append(',')
                  .append(row.get("totalBets")).append(',')
                  .append(row.get("grossBetMinor")).append(',')
                  .append(row.get("totalPayoutMinor")).append(',')
                  .append(row.get("netRevenueMinor")).append(',')
                  .append(row.get("marginPercentage")).append('\n');
            }
        } else if ("USERS".equals(rt)) {
            sb.append("User ID,Username,Status,Total Bets,Total Bet Minor,Total Payout Minor,Net Profit/Loss Minor\n");
            for (Map<String, Object> row : getUsersReport(from, to, null)) {
                sb.append(csv(row.get("userId"))).append(',')
                  .append(csv(row.get("username"))).append(',')
                  .append(csv(row.get("status"))).append(',')
                  .append(row.get("totalBets")).append(',')
                  .append(row.get("totalBetMinor")).append(',')
                  .append(row.get("totalPayoutMinor")).append(',')
                  .append(row.get("netProfitLossMinor")).append('\n');
            }
        } else {
            sb.append("Date,Total Bets,Gross Bet Minor,Total Payout Minor,Net Revenue Minor,Margin %\n");
            for (Map<String, Object> row : getDailyReport(from, to, modeFilter)) {
                sb.append(csv(row.get("date"))).append(',')
                  .append(row.get("totalBets")).append(',')
                  .append(row.get("grossBetMinor")).append(',')
                  .append(row.get("totalPayoutMinor")).append(',')
                  .append(row.get("netRevenueMinor")).append(',')
                  .append(row.get("marginPercentage")).append('\n');
            }
        }
        return sb.toString();
    }

    public static String csv(Object val) {
        if (val == null) return "";
        String s = String.valueOf(val);
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    static class ResultColorHelper {
        static List<String> colorsFor(int n) {
            if (n == 0) return List.of("RED", "VIOLET");
            if (n == 5) return List.of("GREEN", "VIOLET");
            if (n % 2 == 1) return List.of("GREEN");
            return List.of("RED");
        }
    }
}

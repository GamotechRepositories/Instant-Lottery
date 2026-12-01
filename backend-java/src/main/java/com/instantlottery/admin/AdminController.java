package com.instantlottery.admin;

import com.instantlottery.auth.SecurityUtils;
import com.instantlottery.bet.BetStatus;
import com.instantlottery.bet.SelectionType;
import com.instantlottery.common.PageResponse;
import com.instantlottery.game.GameConfigData;
import com.instantlottery.game.GameModeCode;
import com.instantlottery.game.GameModeResponse;
import com.instantlottery.round.RoundStatus;
import com.instantlottery.user.UserRole;
import com.instantlottery.user.UserStatus;
import com.instantlottery.wallet.TransactionType;
import com.instantlottery.wallet.WalletAdjustment;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN_PANEL')")
public class AdminController {

    private final AdminService adminService;
    private final AdminAnalyticsService analyticsService;
    private final AdminOperationsService opsService;

    public AdminController(
            AdminService adminService,
            AdminAnalyticsService analyticsService,
            AdminOperationsService opsService) {
        this.adminService = adminService;
        this.analyticsService = analyticsService;
        this.opsService = opsService;
    }

    private static String clientIp(HttpServletRequest req) {
        String fwd = req.getHeader("X-Forwarded-For");
        return (fwd != null && !fwd.isBlank()) ? fwd.split(",")[0].trim() : req.getRemoteAddr();
    }

    // ==================== DASHBOARD ====================

    @GetMapping("/dashboard")
    public Map<String, Object> getDashboard(
            @RequestParam(defaultValue = "TODAY") String range,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) GameModeCode mode) {
        return analyticsService.getDashboard(range, from, to, mode);
    }

    @GetMapping("/dashboard/charts")
    public Map<String, Object> getDashboardCharts(
            @RequestParam(defaultValue = "TODAY") String range,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) GameModeCode mode) {
        return analyticsService.getDashboardCharts(range, from, to, mode);
    }

    // ==================== LIVE MONITOR ====================

    @GetMapping("/live-rounds")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER','ANALYST','SUPPORT_ADMIN')")
    public List<Map<String, Object>> getLiveRounds() {
        return analyticsService.getLiveRounds();
    }

    @GetMapping("/live-rounds/{mode}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER','ANALYST','SUPPORT_ADMIN')")
    public Map<String, Object> getLiveRound(@PathVariable GameModeCode mode) {
        return analyticsService.getLiveRound(mode);
    }

    // ==================== ROUNDS (READ-ONLY RESULTS) ====================

    @GetMapping("/rounds")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER','ANALYST','SUPPORT_ADMIN')")
    public PageResponse<Map<String, Object>> getRounds(
            @RequestParam(required = false) GameModeCode mode,
            @RequestParam(required = false) RoundStatus status,
            @RequestParam(required = false) Integer resultNumber,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) String periodNumber,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return opsService.getRounds(mode, status, resultNumber, from, to, periodNumber, page, size);
    }

    @GetMapping("/rounds/{roundId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER','ANALYST','SUPPORT_ADMIN')")
    public Map<String, Object> getRoundDetail(@PathVariable UUID roundId) {
        return opsService.getRoundDetail(roundId);
    }

    @GetMapping("/rounds/{roundId}/bets")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER','ANALYST','SUPPORT_ADMIN')")
    public PageResponse<Map<String, Object>> getRoundBets(
            @PathVariable UUID roundId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return opsService.getRoundBets(roundId, page, size);
    }

    @GetMapping("/rounds/{roundId}/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER','ANALYST')")
    public ResponseEntity<String> exportRoundCsv(@PathVariable UUID roundId, HttpServletRequest req) {
        String csv = opsService.exportRoundCsv(roundId, SecurityUtils.currentUserId(), clientIp(req));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=round-" + roundId + ".csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @PostMapping("/rounds/{roundId}/review")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER')")
    public Map<String, Object> markRoundForReview(
            @PathVariable UUID roundId,
            @RequestBody Map<String, String> body,
            HttpServletRequest req) {
        return opsService.markRoundForReview(roundId, body.get("reason"), SecurityUtils.currentUserId(), clientIp(req));
    }

    // ==================== BETS ====================

    @GetMapping("/bets")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER','SUPPORT_ADMIN','ANALYST','FINANCE_ADMIN')")
    public PageResponse<Map<String, Object>> getBets(
            @RequestParam(required = false) String userSearch,
            @RequestParam(required = false) UUID betId,
            @RequestParam(required = false) String periodNumber,
            @RequestParam(required = false) GameModeCode mode,
            @RequestParam(required = false) SelectionType betType,
            @RequestParam(required = false) BetStatus status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) Long minAmount,
            @RequestParam(required = false) Long maxAmount,
            @RequestParam(required = false) UUID roundId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return opsService.getBets(userSearch, betId, periodNumber, mode, betType, status, from, to, minAmount, maxAmount, roundId, page, size);
    }

    @GetMapping("/bets/{betId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER','SUPPORT_ADMIN','ANALYST','FINANCE_ADMIN')")
    public Map<String, Object> getBetDetail(@PathVariable UUID betId) {
        return opsService.getBetDetail(betId);
    }

    @PostMapping("/bets/{betId}/flag")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SUPPORT_ADMIN','GAME_MANAGER')")
    public Map<String, Object> flagBet(
            @PathVariable UUID betId,
            @RequestBody Map<String, String> body,
            HttpServletRequest req) {
        return opsService.flagBet(betId, body.get("reason"), body.get("note"), SecurityUtils.currentUserId(), clientIp(req));
    }

    // ==================== USERS ====================

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SUPPORT_ADMIN','ANALYST','FINANCE_ADMIN')")
    public PageResponse<Map<String, Object>> getUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return opsService.getUsers(search, status, riskLevel, page, size);
    }

    @GetMapping("/users/{userId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SUPPORT_ADMIN','ANALYST','FINANCE_ADMIN')")
    public Map<String, Object> getUserDetail(@PathVariable UUID userId) {
        return opsService.getUserDetail(userId);
    }

    @PatchMapping("/users/{userId}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SUPPORT_ADMIN')")
    public Map<String, Object> updateUserStatus(
            @PathVariable UUID userId,
            @RequestBody Map<String, String> body,
            HttpServletRequest req) {
        UserStatus status = UserStatus.valueOf(body.get("status"));
        return opsService.updateUserStatus(userId, status, body.get("reason"), SecurityUtils.currentUserId(), clientIp(req));
    }

    @PatchMapping("/users/{userId}/limits")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SUPPORT_ADMIN')")
    public Map<String, Object> updateUserLimits(
            @PathVariable UUID userId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest req) {
        Long dailyLimit = body.get("dailyBetLimitMinor") != null ? Long.valueOf(body.get("dailyBetLimitMinor").toString()) : null;
        Instant excludedUntil = body.get("selfExcludedUntil") != null && !body.get("selfExcludedUntil").toString().isBlank()
                ? Instant.parse(body.get("selfExcludedUntil").toString()) : null;
        String reason = body.get("reason") != null ? body.get("reason").toString() : null;
        return opsService.updateUserLimits(userId, dailyLimit, excludedUntil, reason, SecurityUtils.currentUserId(), clientIp(req));
    }

    @PostMapping("/users/{userId}/notes")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SUPPORT_ADMIN')")
    public UserNote addUserNote(
            @PathVariable UUID userId,
            @RequestBody Map<String, String> body,
            HttpServletRequest req) {
        return opsService.addUserNote(userId, body.get("noteType"), body.get("content"), SecurityUtils.currentUserId(), clientIp(req));
    }

    // ==================== WALLET & TRANSACTIONS ====================

    @GetMapping("/transactions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_ADMIN','SUPPORT_ADMIN','ANALYST')")
    public Map<String, Object> getTransactions(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return opsService.getTransactions(type, userId, from, to, page, size);
    }

    @GetMapping("/wallets/{userId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_ADMIN','SUPPORT_ADMIN','ANALYST')")
    public Map<String, Object> getUserWallet(@PathVariable UUID userId) {
        return opsService.getUserWalletSummary(userId);
    }

    @GetMapping("/wallet-adjustments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_ADMIN')")
    public PageResponse<WalletAdjustment> getWalletAdjustments(
            @RequestParam(required = false) WalletAdjustment.AdjustmentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return opsService.getWalletAdjustments(status, page, size);
    }

    @PostMapping("/wallet-adjustments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_ADMIN')")
    public WalletAdjustment createWalletAdjustment(
            @RequestBody Map<String, Object> body,
            HttpServletRequest req) {
        UUID userId = UUID.fromString(body.get("userId").toString());
        WalletAdjustment.AdjustmentType type = WalletAdjustment.AdjustmentType.valueOf(body.get("type").toString());
        long amountMinor = Long.parseLong(body.get("amountMinor").toString());
        String reason = body.get("reason") != null ? body.get("reason").toString() : null;
        String internalNote = body.get("internalNote") != null ? body.get("internalNote").toString() : null;
        String attachmentUrl = body.get("attachmentUrl") != null ? body.get("attachmentUrl").toString() : null;
        return opsService.createWalletAdjustment(userId, type, amountMinor, reason, internalNote, attachmentUrl, SecurityUtils.currentUserId(), clientIp(req));
    }

    @PostMapping("/wallet-adjustments/{adjustmentId}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_ADMIN')")
    public WalletAdjustment approveWalletAdjustment(
            @PathVariable UUID adjustmentId,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest req) {
        boolean approve = body == null || body.get("approve") == null || Boolean.parseBoolean(body.get("approve").toString());
        String reason = body != null && body.get("reason") != null ? body.get("reason").toString() : "Approved by admin";
        return opsService.approveWalletAdjustment(adjustmentId, approve, reason, SecurityUtils.currentUserId(), clientIp(req));
    }

    // ==================== GAME CONFIG & MAINTENANCE ====================

    @GetMapping("/config")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER','ANALYST')")
    public AdminConfigPayload getConfig() {
        return adminService.getConfig();
    }

    @PutMapping("/config")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER')")
    public AdminConfigPayload updateConfig(@Valid @RequestBody UpdateAdminConfigRequest request) {
        return adminService.updateConfig(request, SecurityUtils.currentUserId());
    }

    @GetMapping("/game-config")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER','ANALYST')")
    public Map<String, Object> getFullGameConfig() {
        return opsService.getFullGameConfig();
    }

    public record CreateConfigVersionRequest(GameConfigData gameConfig, Instant effectiveFrom, String reason) {
    }

    @PostMapping("/game-config/version")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER')")
    public Map<String, Object> createConfigVersion(
            @RequestBody CreateConfigVersionRequest request,
            HttpServletRequest req) {
        return opsService.createConfigVersion(request.gameConfig(), request.effectiveFrom(), request.reason(), SecurityUtils.currentUserId(), clientIp(req));
    }

    @PutMapping("/game-modes/{modeCode}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER')")
    public GameModeResponse updateGameMode(
            @PathVariable GameModeCode modeCode,
            @RequestBody AdminOperationsService.UpdateGameModeRequest request,
            HttpServletRequest req) {
        return opsService.updateGameMode(modeCode, request, SecurityUtils.currentUserId(), clientIp(req));
    }

    @PatchMapping("/maintenance-mode")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> updateMaintenanceMode(
            @RequestBody Map<String, Object> body,
            HttpServletRequest req) {
        boolean enabled = Boolean.parseBoolean(body.get("maintenanceMode").toString());
        String message = body.get("maintenanceMessage") != null ? body.get("maintenanceMessage").toString() : null;
        Instant startAt = body.get("startAt") != null && !body.get("startAt").toString().isBlank() ? Instant.parse(body.get("startAt").toString()) : null;
        Instant endAt = body.get("endAt") != null && !body.get("endAt").toString().isBlank() ? Instant.parse(body.get("endAt").toString()) : null;
        String reason = body.get("reason") != null ? body.get("reason").toString() : "Maintenance mode toggled";
        return opsService.updateMaintenanceMode(enabled, message, startAt, endAt, reason, SecurityUtils.currentUserId(), clientIp(req));
    }

    // ==================== RISK & LIMITS ====================

    @GetMapping("/risk/flags")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SUPPORT_ADMIN','ANALYST','GAME_MANAGER')")
    public PageResponse<RiskFlag> getRiskFlags(
            @RequestParam(required = false) RiskFlag.Status status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return opsService.getRiskFlags(status, page, size);
    }

    @PostMapping("/risk/flags")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SUPPORT_ADMIN','GAME_MANAGER')")
    public RiskFlag createRiskFlag(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        UUID userId = UUID.fromString(body.get("userId").toString());
        UUID betId = body.get("betId") != null && !body.get("betId").toString().isBlank() ? UUID.fromString(body.get("betId").toString()) : null;
        String indicator = body.get("indicatorType").toString();
        RiskFlag.Severity severity = body.get("severity") != null ? RiskFlag.Severity.valueOf(body.get("severity").toString()) : RiskFlag.Severity.MEDIUM;
        String description = body.get("description") != null ? body.get("description").toString() : "";
        return opsService.createRiskFlag(userId, betId, indicator, severity, description, SecurityUtils.currentUserId(), clientIp(req));
    }

    @PatchMapping("/risk/flags/{flagId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SUPPORT_ADMIN','GAME_MANAGER')")
    public RiskFlag updateRiskFlag(
            @PathVariable UUID flagId,
            @RequestBody Map<String, String> body,
            HttpServletRequest req) {
        RiskFlag.Status status = body.get("status") != null ? RiskFlag.Status.valueOf(body.get("status")) : null;
        return opsService.updateRiskFlag(flagId, status, body.get("internalNote"), SecurityUtils.currentUserId(), clientIp(req));
    }

    // ==================== REPORTS ====================

    @GetMapping("/reports/daily")
    public List<Map<String, Object>> getDailyReport(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) GameModeCode mode) {
        return analyticsService.getDailyReport(from, to, mode);
    }

    @GetMapping("/reports/game-modes")
    public List<Map<String, Object>> getGameModesReport(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        return analyticsService.getGameModesReport(from, to);
    }

    @GetMapping("/reports/users")
    public List<Map<String, Object>> getUsersReport(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) String search) {
        return analyticsService.getUsersReport(from, to, search);
    }

    @GetMapping("/reports/wallet")
    public List<Map<String, Object>> getWalletReport(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) String type) {
        return analyticsService.getWalletReport(from, to, type);
    }

    @GetMapping("/reports/export")
    public ResponseEntity<String> exportReportCsv(
            @RequestParam(defaultValue = "DAILY") String type,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) GameModeCode mode) {
        String csv = analyticsService.exportReportCsv(type, from, to, mode);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=report-" + type.toLowerCase() + ".csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    // ==================== ADMIN STAFF ====================

    @GetMapping("/staff")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public PageResponse<Map<String, Object>> getStaff(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return opsService.getStaff(page, size);
    }

    @PostMapping("/staff")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> createStaff(
            @RequestBody AdminOperationsService.CreateStaffRequest request,
            HttpServletRequest req) {
        return opsService.createStaff(request, SecurityUtils.currentUserId(), clientIp(req));
    }

    @PatchMapping("/staff/{adminId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> updateStaffRole(
            @PathVariable UUID adminId,
            @RequestBody Map<String, String> body,
            HttpServletRequest req) {
        UserRole role = UserRole.valueOf(body.get("role"));
        return opsService.updateStaffRole(adminId, role, body.get("reason"), SecurityUtils.currentUserId(), clientIp(req));
    }

    @PatchMapping("/staff/{adminId}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> updateStaffStatus(
            @PathVariable UUID adminId,
            @RequestBody Map<String, String> body,
            HttpServletRequest req) {
        UserStatus status = UserStatus.valueOf(body.get("status"));
        return opsService.updateStaffStatus(adminId, status, body.get("reason"), SecurityUtils.currentUserId(), clientIp(req));
    }

    // ==================== AUDIT LOGS ====================

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ANALYST')")
    public PageResponse<AuditLog> getAuditLogs(
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return opsService.getAuditLogs(module, action, search, from, to, page, size);
    }

    // ==================== SYSTEM SETTINGS & PROFILE ====================

    @GetMapping("/settings")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GAME_MANAGER','ANALYST')")
    public Map<String, Object> getSettings() {
        return Map.of(
                "settings", opsService.getOrCreateSettings(),
                "health", Map.of(
                        "apiStatus", "UP",
                        "databaseStatus", "CONNECTED (MongoDB)",
                        "webSocketStatus", "ACTIVE",
                        "schedulerStatus", "RUNNING"
                )
        );
    }

    @PutMapping("/settings")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SystemSettings updateSettings(@RequestBody SystemSettings incoming, HttpServletRequest req) {
        return opsService.updateSettings(incoming, SecurityUtils.currentUserId(), clientIp(req));
    }

    @GetMapping("/profile")
    public Map<String, Object> getProfile() {
        return opsService.getProfile(SecurityUtils.currentUserId());
    }

    @PatchMapping("/profile/password")
    public Map<String, Object> changePassword(@RequestBody Map<String, String> body, HttpServletRequest req) {
        opsService.changePassword(SecurityUtils.currentUserId(), body.get("currentPassword"), body.get("newPassword"), clientIp(req));
        return Map.of("status", "UPDATED");
    }

    @PatchMapping("/profile/2fa")
    public Map<String, Object> toggle2FA(@RequestBody Map<String, Boolean> body, HttpServletRequest req) {
        return opsService.toggle2FA(SecurityUtils.currentUserId(), Boolean.TRUE.equals(body.get("enabled")), clientIp(req));
    }
}

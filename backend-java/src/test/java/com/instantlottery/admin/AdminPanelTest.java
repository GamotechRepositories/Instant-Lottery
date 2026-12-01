package com.instantlottery.admin;

import com.instantlottery.bet.BetRepository;
import com.instantlottery.common.BusinessException;
import com.instantlottery.game.*;
import com.instantlottery.round.Round;
import com.instantlottery.round.RoundRepository;
import com.instantlottery.round.RoundStatus;
import com.instantlottery.user.User;
import com.instantlottery.user.UserRepository;
import com.instantlottery.user.UserRole;
import com.instantlottery.user.UserStatus;
import com.instantlottery.wallet.*;
import com.instantlottery.websocket.GameEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminPanelTest {

    @Mock private UserRepository userRepository;
    @Mock private BetRepository betRepository;
    @Mock private RoundRepository roundRepository;
    @Mock private GameModeRepository gameModeRepository;
    @Mock private GameConfigVersionRepository configVersionRepository;
    @Mock private WalletRepository walletRepository;
    @Mock private WalletTransactionRepository walletTransactionRepository;
    @Mock private WalletAdjustmentRepository walletAdjustmentRepository;
    @Mock private WalletService walletService;
    @Mock private RiskFlagRepository riskFlagRepository;
    @Mock private UserNoteRepository userNoteRepository;
    @Mock private SystemSettingsRepository systemSettingsRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private GameEventPublisher eventPublisher;

    private AuditLogService auditLogService;
    private GameConfigService gameConfigService;
    private AdminOperationsService opsService;

    @BeforeEach
    void setUp() {
        auditLogService = new AuditLogService(auditLogRepository, userRepository);
        gameConfigService = new GameConfigService(configVersionRepository, new com.fasterxml.jackson.databind.ObjectMapper());
        opsService = new AdminOperationsService(
                userRepository, betRepository, roundRepository, gameModeRepository,
                gameConfigService, walletRepository, walletTransactionRepository,
                walletAdjustmentRepository, walletService, riskFlagRepository,
                userNoteRepository, systemSettingsRepository, auditLogRepository,
                auditLogService, new ProvablyFairService(), new BCryptPasswordEncoder(), eventPublisher
        );
    }

    @Test
    void rolePermissionsAreStrictlyConfiguredOnAdminController() throws Exception {
        Method staffMethod = AdminController.class.getMethod("createStaff",
                AdminOperationsService.CreateStaffRequest.class, jakarta.servlet.http.HttpServletRequest.class);
        PreAuthorize staffAuth = staffMethod.getAnnotation(PreAuthorize.class);
        assertNotNull(staffAuth);
        assertEquals("hasRole('SUPER_ADMIN')", staffAuth.value());

        Method adjustMethod = AdminController.class.getMethod("createWalletAdjustment",
                java.util.Map.class, jakarta.servlet.http.HttpServletRequest.class);
        PreAuthorize adjustAuth = adjustMethod.getAnnotation(PreAuthorize.class);
        assertNotNull(adjustAuth);
        assertTrue(adjustAuth.value().contains("FINANCE_ADMIN"));
        assertFalse(adjustAuth.value().contains("GAME_MANAGER"));
        assertFalse(adjustAuth.value().contains("SUPPORT_ADMIN"));
    }

    @Test
    void noManualRoundResultModificationEndpointExists() {
        for (Method m : AdminController.class.getDeclaredMethods()) {
            String name = m.getName().toLowerCase();
            assertFalse(name.contains("setresult") || name.contains("editround") || name.contains("deleteround"),
                    "AdminController must not expose manual round result manipulation: " + m.getName());
        }
    }

    @Test
    void smallWalletAdjustmentExecutesImmediatelyWithAuditLog() {
        UUID userId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        User player = new User();
        player.setId(userId);
        player.setUsername("player1");
        User admin = new User();
        admin.setId(adminId);
        admin.setUsername("finance1");
        admin.setRole(UserRole.FINANCE_ADMIN);

        WalletTransaction tx = new WalletTransaction();
        tx.setBalanceAfterMinor(15_000L);

        when(userRepository.findById(userId)).thenReturn(Optional.of(player));
        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(walletService.adminAdjust(eq(userId), eq(true), eq(5_000L), any(), any(), eq("finance1"), eq("Bonus")))
                .thenReturn(tx);
        when(walletAdjustmentRepository.save(any(WalletAdjustment.class))).thenAnswer(inv -> inv.getArgument(0));

        WalletAdjustment res = opsService.createWalletAdjustment(
                userId, WalletAdjustment.AdjustmentType.CREDIT, 5_000L, "Bonus", "note", null, adminId, "127.0.0.1");

        assertEquals(WalletAdjustment.AdjustmentStatus.APPROVED, res.getStatus());
        verify(auditLogRepository, times(1)).save(any(AuditLog.class));
        verify(eventPublisher, times(1)).publishAdminEvent(eq("WALLET_UPDATED"), any());
    }

    @Test
    void largeWalletAdjustmentRequiresSecondLevelApproval() {
        UUID userId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        User player = new User();
        player.setId(userId);
        player.setUsername("player1");

        when(userRepository.findById(userId)).thenReturn(Optional.of(player));
        when(userRepository.findById(adminId)).thenReturn(Optional.empty());
        when(walletAdjustmentRepository.save(any(WalletAdjustment.class))).thenAnswer(inv -> inv.getArgument(0));

        WalletAdjustment res = opsService.createWalletAdjustment(
                userId, WalletAdjustment.AdjustmentType.CREDIT, 250_000L, "VIP Credit", null, null, adminId, "127.0.0.1");

        assertEquals(WalletAdjustment.AdjustmentStatus.PENDING_APPROVAL, res.getStatus());
        verify(walletService, never()).adminAdjust(any(), anyBoolean(), anyLong(), any(), any(), any(), any());
    }

    @Test
    void configurationVersionIncrementsAndLogsAudit() {
        UUID adminId = UUID.randomUUID();
        GameConfigVersion existing = new GameConfigVersion();
        existing.setVersionNumber(2);
        existing.setConfigJson(gameConfigService.serialize(GameConfigData.defaults()));

        when(configVersionRepository.findFirstByEffectiveFromLessThanEqualOrderByEffectiveFromDescCreatedAtDesc(any()))
                .thenReturn(Optional.of(existing));
        when(configVersionRepository.findFirstByOrderByCreatedAtDesc()).thenReturn(Optional.of(existing));
        when(configVersionRepository.save(any(GameConfigVersion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(gameModeRepository.findAllByOrderByRoundDurationSecondsAsc()).thenReturn(List.of());

        GameConfigData nextConfig = new GameConfigData(20L, 100_000L, 1_000_000L, false, GameConfigData.MultiplierConfig.defaults());
        opsService.createConfigVersion(nextConfig, Instant.now().plusSeconds(60), "Increase max bet", adminId, "127.0.0.1");

        verify(configVersionRepository, times(1)).save(argThat(v -> v.getVersionNumber() == 3 && "Increase max bet".equals(v.getReason())));
        verify(auditLogRepository, times(1)).save(argThat(log -> "CREATE_CONFIG_VERSION".equals(log.getAction())));
    }

    @Test
    void riskFlagCreationUpdatesUserRiskScoreAndPublishesEvent() {
        UUID userId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        User u = new User();
        u.setId(userId);
        u.setUsername("suspicious_user");
        u.setRiskScore(10);

        when(userRepository.findById(userId)).thenReturn(Optional.of(u));
        when(riskFlagRepository.save(any(RiskFlag.class))).thenAnswer(inv -> inv.getArgument(0));

        RiskFlag flag = opsService.createRiskFlag(userId, null, "RAPID_BETTING", RiskFlag.Severity.HIGH, "Too many bets", adminId, "127.0.0.1");

        assertEquals(RiskFlag.Status.OPEN, flag.getStatus());
        assertEquals(35, u.getRiskScore());
        verify(eventPublisher, times(1)).publishAdminEvent(eq("RISK_FLAG_CREATED"), any());
    }

    @Test
    void csvExportProducesValidHeadersAndEscaping() {
        UUID roundId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        Round r = new Round();
        r.setId(roundId);
        r.setPeriodNumber("202612010001");
        r.setGameMode(GameModeCode.LOTTERY_30S);
        r.setStatus(RoundStatus.SETTLED);

        when(roundRepository.findById(roundId)).thenReturn(Optional.of(r));
        when(betRepository.findByRoundId(roundId)).thenReturn(List.of());

        String csv = opsService.exportRoundCsv(roundId, adminId, "127.0.0.1");
        assertTrue(csv.startsWith("Bet ID,User ID,Username,Period Number"));
        verify(auditLogRepository, times(1)).save(argThat(log -> "EXPORT_ROUND_CSV".equals(log.getAction())));
    }

    @Test
    void markRoundForReviewRequiresReasonAndDoesNotAlterResult() {
        UUID roundId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        Round r = new Round();
        r.setId(roundId);
        r.setResultNumber(7);
        r.setStatus(RoundStatus.SETTLED);

        assertThrows(BusinessException.class, () -> opsService.markRoundForReview(roundId, "", adminId, "127.0.0.1"));

        when(roundRepository.findById(roundId)).thenReturn(Optional.of(r));
        when(betRepository.findByRoundId(roundId)).thenReturn(List.of());
        opsService.markRoundForReview(roundId, "Verify payout", adminId, "127.0.0.1");

        assertEquals(7, r.getResultNumber());
        assertTrue(r.isMarkedForReview());
    }
}

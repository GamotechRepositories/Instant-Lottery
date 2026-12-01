package com.instantlottery.config;

import com.instantlottery.game.GameConfigData;
import com.instantlottery.game.GameConfigService;
import com.instantlottery.game.GameConfigVersionRepository;
import com.instantlottery.game.GameMode;
import com.instantlottery.game.GameModeCode;
import com.instantlottery.game.GameModeRepository;
import com.instantlottery.user.User;
import com.instantlottery.user.UserRepository;
import com.instantlottery.user.UserRole;
import com.instantlottery.user.UserStatus;
import com.instantlottery.wallet.WalletService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final WalletService walletService;
    private final GameModeRepository gameModeRepository;
    private final GameConfigVersionRepository gameConfigVersionRepository;
    private final GameConfigService gameConfigService;
    private final boolean demoCreditsEnabled;
    private final String demoAdminPassword;
    private final String demoPlayerPassword;

    public DemoDataSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            WalletService walletService,
            GameModeRepository gameModeRepository,
            GameConfigVersionRepository gameConfigVersionRepository,
            GameConfigService gameConfigService,
            @Value("${app.demo.credits-enabled:false}") boolean demoCreditsEnabled,
            @Value("${app.demo.admin-password:}") String demoAdminPassword,
            @Value("${app.demo.player-password:}") String demoPlayerPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.walletService = walletService;
        this.gameModeRepository = gameModeRepository;
        this.gameConfigVersionRepository = gameConfigVersionRepository;
        this.gameConfigService = gameConfigService;
        this.demoCreditsEnabled = demoCreditsEnabled;
        this.demoAdminPassword = demoAdminPassword;
        this.demoPlayerPassword = demoPlayerPassword;
    }

    @Override
    public void run(String... args) {
        seedGameModes();
        seedDefaultConfig();
        if (demoCreditsEnabled) {
            if (demoAdminPassword != null && !demoAdminPassword.isBlank()) {
                seedAccount("admin", "admin@instantlottery.local", demoAdminPassword, UserRole.ADMIN);
            }
            if (demoPlayerPassword != null && !demoPlayerPassword.isBlank()) {
                seedAccount("player1", "player1@instantlottery.local", demoPlayerPassword, UserRole.USER);
            }
        }
    }

    private void seedGameModes() {
        seedMode(GameModeCode.LOTTERY_30S, "Lottery 30s", 30, 5);
        seedMode(GameModeCode.LOTTERY_1M, "Lottery 1Min", 60, 5);
        seedMode(GameModeCode.LOTTERY_3M, "Lottery 3Min", 180, 5);
        seedMode(GameModeCode.LOTTERY_5M, "Lottery 5Min", 300, 5);
    }

    private void seedMode(GameModeCode code, String displayName, int durationSeconds, int closeOffsetSeconds) {
        if (gameModeRepository.findByCode(code).isPresent()) {
            return;
        }
        GameMode mode = new GameMode();
        mode.setCode(code);
        mode.setDisplayName(displayName);
        mode.setRoundDurationSeconds(durationSeconds);
        mode.setBettingCloseOffsetSeconds(closeOffsetSeconds);
        mode.setActive(true);
        gameModeRepository.save(mode);
        log.info("Seeded game mode {}", code);
    }

    private void seedDefaultConfig() {
        if (gameConfigVersionRepository.count() == 0) {
            gameConfigService.saveNewConfig(GameConfigData.defaults(), null);
            log.info("Seeded default game configuration in MongoDB");
        }
    }

    private void seedAccount(String username, String email, String rawPassword, UserRole role) {
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.save(user);
        walletService.createInitialWallet(saved.getId());
        log.info("Seeded demo {} account: {}", role, username);
    }
}

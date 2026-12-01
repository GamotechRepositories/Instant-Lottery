package com.instantlottery.auth;

import com.instantlottery.common.BusinessException;
import com.instantlottery.common.OperationsClient;
import com.instantlottery.common.RateLimitService;
import com.instantlottery.user.User;
import com.instantlottery.user.UserRepository;
import com.instantlottery.user.UserRole;
import com.instantlottery.user.UserStatus;
import com.instantlottery.wallet.WalletService;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final WalletService walletService;
    private final RateLimitService rateLimitService;
    private final OperationsClient operationsClient;
    private final int loginMaxAttempts;
    private final int loginWindowSeconds;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            WalletService walletService,
            RateLimitService rateLimitService,
            OperationsClient operationsClient,
            @Value("${app.rate-limit.login-max-attempts:10}") int loginMaxAttempts,
            @Value("${app.rate-limit.login-window-seconds:60}") int loginWindowSeconds) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.walletService = walletService;
        this.rateLimitService = rateLimitService;
        this.operationsClient = operationsClient;
        this.loginMaxAttempts = loginMaxAttempts;
        this.loginWindowSeconds = loginWindowSeconds;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new BusinessException(HttpStatus.CONFLICT, "USERNAME_EXISTS", "Username is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Email is already registered");
        }

        User user = new User();
        user.setUsername(request.username().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.USER);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.save(user);

        walletService.createInitialWallet(saved.getId());

        return new AuthResponse(
                jwtService.generateAccessToken(saved),
                jwtService.generateRefreshToken(saved),
                UserInfoResponse.from(saved)
        );
    }

    public AuthResponse login(LoginRequest request, String clientIp) {
        rateLimitService.checkRateLimit("rl:login:" + clientIp, loginMaxAttempts, loginWindowSeconds);

        String identifier = request.usernameOrEmail().trim();
        User user = userRepository.findByUsernameIgnoreCase(identifier)
                .or(() -> userRepository.findByEmailIgnoreCase(identifier))
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                        "Invalid username or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Invalid username or password");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCOUNT_" + user.getStatus().name(),
                    "Your account is " + user.getStatus().name().toLowerCase().replace('_', ' '));
        }

        user.setLastLoginAt(java.time.Instant.now());
        user.setLastLoginIp(clientIp);
        user.setUpdatedAt(java.time.Instant.now());
        userRepository.save(user);

        return new AuthResponse(
                jwtService.generateAccessToken(user),
                jwtService.generateRefreshToken(user),
                UserInfoResponse.from(user)
        );
    }

    public AuthResponse refresh(RefreshRequest request) {
        Claims claims;
        try {
            claims = jwtService.parseClaims(request.refreshToken());
        } catch (Exception ex) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                    "Invalid or expired refresh token");
        }
        if (!jwtService.isTokenType(claims, "REFRESH")) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                    "Token is not a refresh token");
        }
        UUID userId = jwtService.extractUserId(claims);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND", "User not found"));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED", "Your account is suspended");
        }

        return new AuthResponse(
                jwtService.generateAccessToken(user),
                jwtService.generateRefreshToken(user),
                UserInfoResponse.from(user)
        );
    }

    public UserInfoResponse me(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        return UserInfoResponse.from(user);
    }

    public AuthResponse launchSession(LaunchSessionRequest request) {
        OperationsClient.WalletOpResult opBalance = operationsClient.fetchInitialBalance(
                request.token(), request.partnerCode());

        String rawUsername = request.username() != null && !request.username().isBlank()
                ? request.username().trim()
                : "guest_" + request.partnerCode();

        String scopedKey = (request.partnerCode().trim() + "_" + rawUsername).toLowerCase();
        String safeEmail = scopedKey.replaceAll("[^a-z0-9._-]", "_") + "@partner.instantlottery.local";

        User user = userRepository.findByUsernameIgnoreCase(scopedKey)
                .or(() -> userRepository.findByEmailIgnoreCase(safeEmail))
                .orElseGet(() -> {
                    User created = new User();
                    created.setUsername(scopedKey);
                    created.setEmail(safeEmail);
                    created.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
                    created.setRole(UserRole.USER);
                    created.setStatus(UserStatus.ACTIVE);
                    User saved = userRepository.save(created);
                    walletService.createInitialWallet(saved.getId());
                    return saved;
                });

        long gid = 0L;
        if (request.gid() != null && !request.gid().isBlank()) {
            try {
                gid = Long.parseLong(request.gid().trim());
            } catch (NumberFormatException ignored) {
            }
        }
        operationsClient.saveUserSession(user.getId(), new OperationsClient.LaunchSessionInfo(
                request.token(),
                request.partnerCode().trim(),
                gid,
                request.userId(),
                request.currency() != null && !request.currency().isBlank() ? request.currency() : "INR"
        ));

        if (opBalance.success() && opBalance.authoritativeBalanceMinor() != null) {
            walletService.syncAuthoritativeBalance(user.getId(), opBalance.authoritativeBalanceMinor());
        }

        return new AuthResponse(
                jwtService.generateAccessToken(user),
                jwtService.generateRefreshToken(user),
                UserInfoResponse.from(user)
        );
    }
}

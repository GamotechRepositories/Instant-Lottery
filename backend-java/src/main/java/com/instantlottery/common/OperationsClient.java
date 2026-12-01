package com.instantlottery.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OperationsClient {

    private static final Logger log = LoggerFactory.getLogger(OperationsClient.class);
    private static final String SESSION_KEY_PREFIX = "ops:session:";

    public record LaunchSessionInfo(
            String token,
            String partnerCode,
            long gid,
            String userId,
            String currency
    ) {
    }

    public record WalletOpResult(
            boolean success,
            Long authoritativeBalanceMinor,
            String errorCode,
            String message
    ) {
    }

    private final boolean enabled;
    private final String apiUrl;
    private final String internalServiceKey;
    private final RestClient restClient;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Map<UUID, LaunchSessionInfo> activeSessions = new ConcurrentHashMap<>();

    public OperationsClient(
            @Value("${app.ops.enabled:false}") boolean enabled,
            @Value("${app.ops.api-url:}") String apiUrl,
            @Value("${app.ops.internal-service-key:}") String internalServiceKey) {
        this(enabled, apiUrl, internalServiceKey, null, new ObjectMapper());
    }

    @Autowired
    public OperationsClient(
            @Value("${app.ops.enabled:false}") boolean enabled,
            @Value("${app.ops.api-url:}") String apiUrl,
            @Value("${app.ops.internal-service-key:}") String internalServiceKey,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper) {
        this.enabled = enabled;
        this.apiUrl = apiUrl != null ? apiUrl.trim().replaceAll("/+$", "") : "";
        this.internalServiceKey = internalServiceKey != null ? internalServiceKey.trim() : "";
        this.restClient = RestClient.builder().build();
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public boolean isEnabled() {
        return enabled && !apiUrl.isEmpty() && !internalServiceKey.isEmpty();
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public void saveUserSession(UUID userId, LaunchSessionInfo info) {
        if (userId == null || info == null) {
            return;
        }
        activeSessions.put(userId, info);
        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set(
                        SESSION_KEY_PREFIX + userId,
                        objectMapper.writeValueAsString(info),
                        Duration.ofHours(24)
                );
            } catch (Exception ex) {
                log.debug("Could not persist ops session to Redis: {}", ex.getMessage());
            }
        }
    }

    public Optional<LaunchSessionInfo> getUserSession(UUID userId) {
        if (userId == null) {
            return Optional.empty();
        }
        LaunchSessionInfo local = activeSessions.get(userId);
        if (local != null) {
            return Optional.of(local);
        }
        if (redisTemplate != null) {
            try {
                String json = redisTemplate.opsForValue().get(SESSION_KEY_PREFIX + userId);
                if (json != null) {
                    LaunchSessionInfo info = objectMapper.readValue(json, LaunchSessionInfo.class);
                    activeSessions.put(userId, info);
                    return Optional.of(info);
                }
            } catch (Exception ex) {
                log.debug("Could not read ops session from Redis: {}", ex.getMessage());
            }
        }
        return Optional.empty();
    }

    /**
     * 2051: Fetch initial authoritative balance from Operations service.
     */
    @SuppressWarnings("unchecked")
    public WalletOpResult fetchInitialBalance(String token, String partnerCode) {
        if (!isEnabled()) {
            return new WalletOpResult(false, null, null, "Operations disabled");
        }
        try {
            Map<String, Object> body = Map.of(
                    "token", token,
                    "partner_code", partnerCode != null ? partnerCode : ""
            );
            Map<String, Object> response = restClient.post()
                    .uri(apiUrl + "/api/v1/wallet/balance")
                    .header("X-Internal-Key", internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            return parseWalletResponse(response);
        } catch (Exception ex) {
            log.warn("Operations 2051 balance call failed ({}): {}", apiUrl, ex.getMessage());
            return new WalletOpResult(false, null, null, ex.getMessage());
        }
    }

    /**
     * 2052: Execute credit-transfer on Operations service for bet, win, or refund.
     * Retries transient network/502 errors with the EXACT SAME tranId.
     */
    @SuppressWarnings("unchecked")
    public WalletOpResult creditTransfer(
            LaunchSessionInfo session,
            long betAmount,
            long winAmount,
            String gameType,
            int ttype,
            String tranId,
            String roundId) {
        if (!isEnabled() || session == null) {
            return new WalletOpResult(false, null, null, "Operations disabled or no session");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("token", session.token());
        body.put("partner_code", session.partnerCode());
        if (session.userId() != null && !session.userId().isBlank()) {
            body.put("user_id", session.userId());
        }
        body.put("gid", session.gid());
        body.put("bet", betAmount);
        body.put("win", winAmount);
        body.put("game_type", gameType);
        body.put("tranid", tranId);
        body.put("ttype", ttype);
        body.put("roundid", roundId);

        int maxAttempts = 3;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                Map<String, Object> response = restClient.post()
                        .uri(apiUrl + "/api/v1/wallet/credit-transfer")
                        .header("X-Internal-Key", internalServiceKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(Map.class);

                WalletOpResult result = parseWalletResponse(response);
                if (!result.success()) {
                    throw mapOperatorRejection(result);
                }
                return result;
            } catch (BusinessException ex) {
                throw ex;
            } catch (HttpClientErrorException ex) {
                WalletOpResult errResult = tryParseErrorBody(ex.getResponseBodyAsString());
                throw mapOperatorRejection(errResult != null
                        ? errResult
                        : new WalletOpResult(false, null, null, ex.getMessage()));
            } catch (HttpServerErrorException | ResourceAccessException ex) {
                log.warn("Operations 2052 transient error (attempt {}/{}, tranid={}): {}",
                        attempt, maxAttempts, tranId, ex.getMessage());
                if (attempt == maxAttempts) {
                    throw new BusinessException(HttpStatus.BAD_GATEWAY, "WALLET_PROVIDER_ERROR",
                            "Operator wallet service unavailable. Please retry.");
                }
                sleepQuietly(300L * attempt);
            } catch (Exception ex) {
                log.warn("Operations 2052 failed (tranid={}): {}", tranId, ex.getMessage());
                throw new BusinessException(HttpStatus.BAD_GATEWAY, "WALLET_PROVIDER_ERROR",
                        "Unable to complete wallet transfer with operator");
            }
        }
        throw new BusinessException(HttpStatus.BAD_GATEWAY, "WALLET_PROVIDER_ERROR",
                "Unable to complete wallet transfer with operator");
    }

    private BusinessException mapOperatorRejection(WalletOpResult result) {
        String code = result.errorCode() != null ? result.errorCode() : "";
        String msg = result.message() != null ? result.message() : "Wallet transfer rejected by operator";
        if (code.contains("ERR-0011") || code.contains("ERR-0012") || code.contains("ERR-0013")
                || msg.contains("ERR-0011") || msg.contains("ERR-0012") || msg.contains("ERR-0013")) {
            return new BusinessException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED",
                    "Session expired or invalid (" + (!code.isEmpty() ? code : "ERR-0011") + "). Please return to lobby.");
        }
        return new BusinessException(HttpStatus.BAD_REQUEST, "WALLET_TRANSFER_REJECTED", msg);
    }

    @SuppressWarnings("unchecked")
    private WalletOpResult tryParseErrorBody(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) {
            return null;
        }
        try {
            Map<String, Object> map = objectMapper.readValue(rawBody, Map.class);
            return parseWalletResponse(map);
        } catch (Exception ignored) {
            return null;
        }
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    public void notifyRoundSettled(String gameMode, String periodNumber, int resultNumber, long totalBets, long totalPayoutMinor) {
        if (!isEnabled()) {
            return;
        }
        try {
            Map<String, Object> payload = Map.of(
                    "game", "INSTANT_LOTTERY",
                    "gameMode", gameMode,
                    "periodNumber", periodNumber,
                    "resultNumber", resultNumber,
                    "totalBets", totalBets,
                    "totalPayoutMinor", totalPayoutMinor,
                    "settledAt", Instant.now().toString()
            );
            restClient.post()
                    .uri(apiUrl + "/api/internal/lottery/round-settled")
                    .header("X-Internal-Key", internalServiceKey)
                    .header("X-Internal-Service-Key", internalServiceKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.debug("Operations webhook notify skipped/failed ({}): {}", apiUrl, ex.getMessage());
        }
    }

    private WalletOpResult parseWalletResponse(Map<String, Object> response) {
        if (response == null) {
            return new WalletOpResult(false, null, null, "Empty response from operations");
        }
        Object statusObj = response.get("status");
        boolean ok = Boolean.TRUE.equals(statusObj)
                || "true".equalsIgnoreCase(String.valueOf(statusObj))
                || Integer.valueOf(1).equals(statusObj);

        Long balance = extractLong(response.get("balance"));
        if (balance == null) {
            balance = extractLong(response.get("availableBalance"));
        }
        if (balance == null && response.get("message") != null) {
            balance = extractLong(response.get("message"));
        }
        String errCode = response.get("code") != null ? String.valueOf(response.get("code"))
                : (response.get("error_code") != null ? String.valueOf(response.get("error_code")) : null);
        String msg = response.get("message") != null ? String.valueOf(response.get("message")) : null;
        return new WalletOpResult(ok, balance, errCode, msg);
    }

    private Long extractLong(Object val) {
        if (val == null) return null;
        if (val instanceof Number num) {
            return num.longValue();
        }
        try {
            return new BigDecimal(val.toString().trim()).longValue();
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}

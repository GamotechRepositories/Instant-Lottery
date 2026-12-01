package com.instantlottery.admin;

import com.instantlottery.common.BusinessException;
import com.instantlottery.common.OperationsClient;
import com.instantlottery.common.PageResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/internal")
public class InternalOpsController {

    private final AdminService adminService;
    private final OperationsClient operationsClient;
    private final boolean opsEnabled;
    private final String internalServiceKey;

    public InternalOpsController(
            AdminService adminService,
            OperationsClient operationsClient,
            @Value("${app.ops.enabled:false}") boolean opsEnabled,
            @Value("${app.ops.internal-service-key:}") String internalServiceKey) {
        this.adminService = adminService;
        this.operationsClient = operationsClient;
        this.opsEnabled = opsEnabled;
        this.internalServiceKey = internalServiceKey != null ? internalServiceKey.trim() : "";
    }

    private void verifyKey(String providedKey) {
        if (!opsEnabled || internalServiceKey.isEmpty()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "OPS_DISABLED",
                    "Operations integration is disabled");
        }
        if (providedKey == null || !MessageDigest.isEqual(
                internalServiceKey.getBytes(StandardCharsets.UTF_8),
                providedKey.trim().getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_SERVICE_KEY",
                    "Invalid internal service key");
        }
    }

    @GetMapping("/health")
    public Map<String, Object> health(
            @RequestHeader(value = "X-Internal-Service-Key", required = false) String key) {
        verifyKey(key);
        return Map.of(
                "status", "UP",
                "opsEnabled", opsEnabled,
                "operationsApiUrl", operationsClient.getApiUrl(),
                "timestamp", Instant.now()
        );
    }

    @GetMapping("/summary")
    public AdminDashboardResponse summary(
            @RequestHeader(value = "X-Internal-Service-Key", required = false) String key) {
        verifyKey(key);
        return adminService.getDashboard();
    }

    @GetMapping("/rounds")
    public PageResponse<Map<String, Object>> rounds(
            @RequestHeader(value = "X-Internal-Service-Key", required = false) String key,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        verifyKey(key);
        return adminService.getRounds(page, size);
    }

    @GetMapping("/config")
    public AdminConfigPayload config(
            @RequestHeader(value = "X-Internal-Service-Key", required = false) String key) {
        verifyKey(key);
        return adminService.getConfig();
    }
}

package com.instantlottery.admin;

import com.instantlottery.auth.SecurityUtils;
import com.instantlottery.bet.BetStatus;
import com.instantlottery.common.PageResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public AdminDashboardResponse getDashboard() {
        return adminService.getDashboard();
    }

    @GetMapping("/config")
    public AdminConfigPayload getConfig() {
        return adminService.getConfig();
    }

    @PutMapping("/config")
    public AdminConfigPayload updateConfig(@Valid @RequestBody UpdateAdminConfigRequest request) {
        return adminService.updateConfig(request, SecurityUtils.currentUserId());
    }

    @GetMapping("/rounds")
    public PageResponse<Map<String, Object>> getRounds(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.getRounds(page, size);
    }

    @GetMapping("/bets")
    public PageResponse<Map<String, Object>> getBets(
            @RequestParam(required = false) BetStatus status,
            @RequestParam(required = false) UUID roundId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.getBets(status, roundId, page, size);
    }

    @GetMapping("/transactions")
    public PageResponse<Map<String, Object>> getTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.getTransactions(page, size);
    }

    @GetMapping("/audit-logs")
    public PageResponse<AuditLog> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.getAuditLogs(page, size);
    }
}

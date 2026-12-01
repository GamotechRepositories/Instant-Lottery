package com.instantlottery.wallet;

import com.instantlottery.auth.SecurityUtils;
import com.instantlottery.common.PageResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/wallet")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping
    public WalletResponse getWallet() {
        UUID userId = SecurityUtils.currentUserId();
        return walletService.getWallet(userId);
    }

    @GetMapping("/transactions")
    public PageResponse<WalletTransactionResponse> getTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID userId = SecurityUtils.currentUserId();
        return walletService.getTransactions(userId, page, size);
    }

    @PostMapping("/demo-credit")
    public WalletResponse addDemoCredit(@Valid @RequestBody DemoCreditRequest request) {
        UUID userId = SecurityUtils.currentUserId();
        return walletService.addDemoCredits(userId, request.amountMinor());
    }
}

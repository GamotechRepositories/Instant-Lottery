package com.instantlottery.bet;

import com.instantlottery.auth.SecurityUtils;
import com.instantlottery.common.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bets")
public class BetController {

    private final BetService betService;

    public BetController(BetService betService) {
        this.betService = betService;
    }

    @PostMapping("/place")
    @ResponseStatus(HttpStatus.CREATED)
    public PlaceBetResponse placeBet(@Valid @RequestBody PlaceBetRequest request) {
        UUID userId = SecurityUtils.currentUserId();
        return betService.placeBet(userId, request);
    }

    @GetMapping("/my-history")
    public PageResponse<BetResponse> myHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID userId = SecurityUtils.currentUserId();
        return betService.getMyHistory(userId, page, size);
    }

    @GetMapping("/my-active")
    public List<BetResponse> myActive() {
        UUID userId = SecurityUtils.currentUserId();
        return betService.getMyActiveBets(userId);
    }
}

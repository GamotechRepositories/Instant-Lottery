package com.instantlottery.bet;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record PlaceBetRequest(
        @NotNull(message = "Round ID is required")
        UUID roundId,

        @NotBlank(message = "Client bet ID is required")
        @Size(max = 120, message = "Client bet ID too long")
        String clientBetId,

        @NotEmpty(message = "At least one bet item is required")
        @Size(max = 20, message = "Maximum 20 selections per request")
        @Valid
        List<BetItemRequest> items
) {
}

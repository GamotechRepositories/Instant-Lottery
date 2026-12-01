package com.instantlottery.bet;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BetItemRequest(
        @NotNull(message = "Selection type is required")
        SelectionType selectionType,

        @Min(value = 0, message = "Selected number must be between 0 and 9")
        @Max(value = 9, message = "Selected number must be between 0 and 9")
        Integer selectedNumber,

        @Min(value = 1, message = "Stake must be positive")
        long stakeMinor
) {
}

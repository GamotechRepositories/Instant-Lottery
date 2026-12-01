package com.instantlottery.wallet;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record DemoCreditRequest(
        @Min(value = 10, message = "Minimum demo credit is 10")
        @Max(value = 100000, message = "Maximum single demo credit is 100,000")
        long amountMinor
) {
}

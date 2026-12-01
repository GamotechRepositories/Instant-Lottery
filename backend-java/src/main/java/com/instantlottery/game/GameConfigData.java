package com.instantlottery.game;

import java.math.BigDecimal;

public record GameConfigData(
        long minBetMinor,
        long maxBetMinor,
        long maxWinPerRoundMinor,
        boolean maintenanceMode,
        MultiplierConfig multipliers
) {
    public record MultiplierConfig(
            BigDecimal GREEN_STANDARD,
            BigDecimal GREEN_FIVE,
            BigDecimal RED_STANDARD,
            BigDecimal RED_ZERO,
            BigDecimal VIOLET,
            BigDecimal NUMBER,
            BigDecimal BIG,
            BigDecimal SMALL
    ) {
        public static MultiplierConfig defaults() {
            return new MultiplierConfig(
                    new BigDecimal("1.96"),
                    new BigDecimal("1.47"),
                    new BigDecimal("1.96"),
                    new BigDecimal("1.47"),
                    new BigDecimal("4.41"),
                    new BigDecimal("8.82"),
                    new BigDecimal("1.96"),
                    new BigDecimal("1.96")
            );
        }
    }

    public static GameConfigData defaults() {
        return new GameConfigData(10L, 50_000L, 500_000L, false, MultiplierConfig.defaults());
    }
}

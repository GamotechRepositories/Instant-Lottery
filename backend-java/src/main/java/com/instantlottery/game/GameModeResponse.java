package com.instantlottery.game;

import java.math.BigDecimal;

public record GameModeResponse(
        String id,
        GameModeCode code,
        String displayName,
        int roundDurationSeconds,
        int bettingCloseOffsetSeconds,
        boolean active
) {
    public static GameModeResponse from(GameMode mode) {
        return new GameModeResponse(
                mode.getId(),
                mode.getCode(),
                mode.getDisplayName(),
                mode.getRoundDurationSeconds(),
                mode.getBettingCloseOffsetSeconds(),
                mode.isActive()
        );
    }
}

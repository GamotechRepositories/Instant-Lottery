package com.instantlottery.admin;

import com.instantlottery.game.GameConfigData;
import com.instantlottery.game.GameModeCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UpdateAdminConfigRequest(
        @NotNull(message = "gameConfig is required")
        @Valid
        GameConfigData gameConfig,

        List<GameModeUpdateItem> gameModes
) {
    public record GameModeUpdateItem(
            @NotNull GameModeCode code,
            @Min(15) int roundDurationSeconds,
            @Min(3) int bettingCloseOffsetSeconds,
            boolean active
    ) {
    }
}

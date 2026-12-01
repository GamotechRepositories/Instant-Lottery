package com.instantlottery.admin;

import com.instantlottery.game.GameConfigData;
import com.instantlottery.game.GameModeCode;
import com.instantlottery.game.GameModeResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AdminConfigPayload(
        GameConfigData gameConfig,
        List<GameModeResponse> gameModes
) {
}

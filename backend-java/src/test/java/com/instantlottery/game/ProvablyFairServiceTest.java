package com.instantlottery.game;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProvablyFairServiceTest {

    private final ProvablyFairService service = new ProvablyFairService();

    @Test
    void shouldGenerateValidSeedHashAndVerifyDeterministically() {
        String seed = service.generateServerSeed();
        String period = "202612010001";
        GameModeCode mode = GameModeCode.LOTTERY_30S;

        String hash = service.computeSeedHash(seed, period, mode);
        int result = service.deriveResultNumber(seed, period, mode);

        assertThat(result).isBetween(0, 9);
        assertThat(service.verifyRound(seed, hash, period, mode, result)).isTrue();
        assertThat(service.verifyRound(seed, hash, period, mode, (result + 1) % 10)).isFalse();
        assertThat(service.verifyRound(seed + "tamper", hash, period, mode, result)).isFalse();
    }
}

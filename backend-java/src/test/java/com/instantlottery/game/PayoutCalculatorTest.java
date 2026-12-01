package com.instantlottery.game;

import com.instantlottery.bet.SelectionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PayoutCalculatorTest {

    private final PayoutCalculator calculator = new PayoutCalculator();
    private final GameConfigData.MultiplierConfig multipliers = GameConfigData.MultiplierConfig.defaults();

    @ParameterizedTest
    @CsvSource({
            "0, SMALL, RED, VIOLET",
            "1, SMALL, GREEN, ''",
            "2, SMALL, RED, ''",
            "3, SMALL, GREEN, ''",
            "4, SMALL, RED, ''",
            "5, BIG, GREEN, VIOLET",
            "6, BIG, RED, ''",
            "7, BIG, GREEN, ''",
            "8, BIG, RED, ''",
            "9, BIG, GREEN, ''"
    })
    void shouldResolveColorsAndBigSmallForAllNumbers(int number, String expectedSize, String c1, String c2) {
        assertThat(calculator.resolveBigSmall(number)).isEqualTo(expectedSize);
        List<String> colors = calculator.resolveColors(number);
        assertThat(colors).contains(c1);
        if (!c2.isEmpty()) {
            assertThat(colors).contains(c2).hasSize(2);
        } else {
            assertThat(colors).hasSize(1);
        }
    }

    @Test
    void shouldCalculateGreenMultipliersForNumbers0To9() {
        for (int n = 0; n <= 9; n++) {
            BigDecimal m = calculator.resolveWinningMultiplier(SelectionType.GREEN, null, n, multipliers);
            if (n == 1 || n == 3 || n == 7 || n == 9) {
                assertThat(m).isEqualByComparingTo("1.96");
                assertThat(calculator.calculatePayoutMinor(1000L, m)).isEqualTo(1960L);
            } else if (n == 5) {
                assertThat(m).isEqualByComparingTo("1.47");
                assertThat(calculator.calculatePayoutMinor(1000L, m)).isEqualTo(1470L);
            } else {
                assertThat(m).isEqualByComparingTo("0");
                assertThat(calculator.calculatePayoutMinor(1000L, m)).isEqualTo(0L);
            }
        }
    }

    @Test
    void shouldCalculateRedMultipliersForNumbers0To9() {
        for (int n = 0; n <= 9; n++) {
            BigDecimal m = calculator.resolveWinningMultiplier(SelectionType.RED, null, n, multipliers);
            if (n == 2 || n == 4 || n == 6 || n == 8) {
                assertThat(m).isEqualByComparingTo("1.96");
                assertThat(calculator.calculatePayoutMinor(1000L, m)).isEqualTo(1960L);
            } else if (n == 0) {
                assertThat(m).isEqualByComparingTo("1.47");
                assertThat(calculator.calculatePayoutMinor(1000L, m)).isEqualTo(1470L);
            } else {
                assertThat(m).isEqualByComparingTo("0");
                assertThat(calculator.calculatePayoutMinor(1000L, m)).isEqualTo(0L);
            }
        }
    }

    @Test
    void shouldCalculateVioletMultipliersForNumbers0To9() {
        for (int n = 0; n <= 9; n++) {
            BigDecimal m = calculator.resolveWinningMultiplier(SelectionType.VIOLET, null, n, multipliers);
            if (n == 0 || n == 5) {
                assertThat(m).isEqualByComparingTo("4.41");
                assertThat(calculator.calculatePayoutMinor(1000L, m)).isEqualTo(4410L);
            } else {
                assertThat(m).isEqualByComparingTo("0");
            }
        }
    }

    @Test
    void shouldCalculateExactNumberAndBigSmallMultipliers() {
        for (int selected = 0; selected <= 9; selected++) {
            for (int result = 0; result <= 9; result++) {
                BigDecimal numMult = calculator.resolveWinningMultiplier(SelectionType.NUMBER, selected, result, multipliers);
                if (selected == result) {
                    assertThat(numMult).isEqualByComparingTo("8.82");
                    assertThat(calculator.calculatePayoutMinor(1000L, numMult)).isEqualTo(8820L);
                } else {
                    assertThat(numMult).isEqualByComparingTo("0");
                }
            }
        }

        for (int result = 0; result <= 9; result++) {
            BigDecimal bigMult = calculator.resolveWinningMultiplier(SelectionType.BIG, null, result, multipliers);
            BigDecimal smallMult = calculator.resolveWinningMultiplier(SelectionType.SMALL, null, result, multipliers);
            if (result >= 5) {
                assertThat(bigMult).isEqualByComparingTo("1.96");
                assertThat(smallMult).isEqualByComparingTo("0");
            } else {
                assertThat(bigMult).isEqualByComparingTo("0");
                assertThat(smallMult).isEqualByComparingTo("1.96");
            }
        }
    }
}

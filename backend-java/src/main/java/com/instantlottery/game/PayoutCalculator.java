package com.instantlottery.game;

import com.instantlottery.bet.SelectionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class PayoutCalculator {

    public boolean isGreen(int number) {
        return number == 1 || number == 3 || number == 5 || number == 7 || number == 9;
    }

    public boolean isRed(int number) {
        return number == 0 || number == 2 || number == 4 || number == 6 || number == 8;
    }

    public boolean isViolet(int number) {
        return number == 0 || number == 5;
    }

    public boolean isBig(int number) {
        return number >= 5 && number <= 9;
    }

    public boolean isSmall(int number) {
        return number >= 0 && number <= 4;
    }

    public List<String> resolveColors(int number) {
        if (number == 0) {
            return List.of("RED", "VIOLET");
        }
        if (number == 5) {
            return List.of("GREEN", "VIOLET");
        }
        return isGreen(number) ? List.of("GREEN") : List.of("RED");
    }

    public String resolveBigSmall(int number) {
        return isBig(number) ? "BIG" : "SMALL";
    }

    public BigDecimal resolveWinningMultiplier(
            SelectionType selectionType,
            Integer selectedNumber,
            int resultNumber,
            GameConfigData.MultiplierConfig multipliers) {

        return switch (selectionType) {
            case GREEN -> {
                if (resultNumber == 5) {
                    yield multipliers.GREEN_FIVE();
                }
                if (resultNumber == 1 || resultNumber == 3 || resultNumber == 7 || resultNumber == 9) {
                    yield multipliers.GREEN_STANDARD();
                }
                yield BigDecimal.ZERO;
            }
            case RED -> {
                if (resultNumber == 0) {
                    yield multipliers.RED_ZERO();
                }
                if (resultNumber == 2 || resultNumber == 4 || resultNumber == 6 || resultNumber == 8) {
                    yield multipliers.RED_STANDARD();
                }
                yield BigDecimal.ZERO;
            }
            case VIOLET -> isViolet(resultNumber) ? multipliers.VIOLET() : BigDecimal.ZERO;
            case NUMBER -> (selectedNumber != null && selectedNumber == resultNumber)
                    ? multipliers.NUMBER()
                    : BigDecimal.ZERO;
            case BIG -> isBig(resultNumber) ? multipliers.BIG() : BigDecimal.ZERO;
            case SMALL -> isSmall(resultNumber) ? multipliers.SMALL() : BigDecimal.ZERO;
        };
    }

    public BigDecimal resolveMaxDisplayMultiplier(
            SelectionType selectionType,
            GameConfigData.MultiplierConfig multipliers) {
        return switch (selectionType) {
            case GREEN -> multipliers.GREEN_STANDARD();
            case RED -> multipliers.RED_STANDARD();
            case VIOLET -> multipliers.VIOLET();
            case NUMBER -> multipliers.NUMBER();
            case BIG -> multipliers.BIG();
            case SMALL -> multipliers.SMALL();
        };
    }

    public long calculatePayoutMinor(long stakeMinor, BigDecimal multiplier) {
        if (multiplier == null || multiplier.compareTo(BigDecimal.ZERO) <= 0 || stakeMinor <= 0) {
            return 0L;
        }
        return BigDecimal.valueOf(stakeMinor)
                .multiply(multiplier)
                .setScale(0, RoundingMode.DOWN)
                .longValueExact();
    }
}

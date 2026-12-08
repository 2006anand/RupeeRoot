package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.ComponentScoreDto;
import com.rupeeroot.dto.health.ComponentStatus;
import com.rupeeroot.dto.health.ComponentType;
import com.rupeeroot.dto.health.TipDto;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

@Component
public class SavingsRateTipRule implements TipRule {

    private final HealthScoreCalculator calculator;

    public SavingsRateTipRule(HealthScoreCalculator calculator) {
        this.calculator = calculator;
    }

    @Override
    public ComponentType component() {
        return ComponentType.SAVINGS_RATE;
    }

    @Override
    public Optional<TipDto> evaluate(HealthInputs inputs, ComponentScoreDto current, int baselineTotalScore) {
        if (current.status() != ComponentStatus.OK || inputs.avgMonthlyIncome().compareTo(BigDecimal.ZERO) <= 0) {
            return Optional.empty();
        }
        if (current.score().compareTo(HealthScoreConfig.HUNDRED) >= 0) {
            return Optional.empty();
        }

        BigDecimal targetSavings = inputs.avgMonthlyIncome().multiply(HealthScoreConfig.TARGET_SAVINGS_RATE);
        BigDecimal extraNeeded = targetSavings.subtract(inputs.avgMonthlySavings())
                .setScale(0, RoundingMode.CEILING);
        if (extraNeeded.compareTo(BigDecimal.ZERO) <= 0) {
            return Optional.empty();
        }

        BigDecimal nextExpense = inputs.avgMonthlyExpense().subtract(extraNeeded);
        if (nextExpense.compareTo(BigDecimal.ZERO) < 0) {
            nextExpense = BigDecimal.ZERO;
        }
        Integer simScore = calculator.calculateBase(inputs.withAvgMonthlyExpense(nextExpense)).score();
        if (simScore == null) {
            return Optional.empty();
        }

        int gain = simScore - baselineTotalScore;
        if (gain < 1) {
            return Optional.empty();
        }

        String msg = "Save " + TipRule.formatInrWhole(extraNeeded)
                + " more a month to reach a 20% savings rate (+" + gain + " points)";
        return Optional.of(new TipDto(component(), msg, gain));
    }
}

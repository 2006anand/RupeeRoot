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
public class EmergencyFundTipRule implements TipRule {

    private final HealthScoreCalculator calculator;

    public EmergencyFundTipRule(HealthScoreCalculator calculator) {
        this.calculator = calculator;
    }

    @Override
    public ComponentType component() {
        return ComponentType.EMERGENCY_FUND;
    }

    @Override
    public Optional<TipDto> evaluate(HealthInputs inputs, ComponentScoreDto current, int baselineTotalScore) {
        if (current.status() != ComponentStatus.OK || inputs.avgMonthlyExpense().compareTo(BigDecimal.ZERO) <= 0) {
            return Optional.empty();
        }
        if (current.score().compareTo(HealthScoreConfig.HUNDRED) >= 0) {
            return Optional.empty();
        }

        BigDecimal target = inputs.avgMonthlyExpense().multiply(HealthScoreConfig.TARGET_EMERGENCY_MONTHS);
        BigDecimal shortfall = target.subtract(inputs.emergencyFundAmount()).setScale(0, RoundingMode.CEILING);
        if (shortfall.compareTo(BigDecimal.ZERO) <= 0) {
            return Optional.empty();
        }

        Integer simScore = calculator.calculateBase(inputs.withEmergencyFundAmount(target)).score();
        if (simScore == null) {
            return Optional.empty();
        }

        int gain = simScore - baselineTotalScore;
        if (gain < 1) {
            return Optional.empty();
        }

        String msg = "Add " + TipRule.formatInrWhole(shortfall)
                + " to your emergency fund to cover 3 months of expenses (+" + gain + " points)";
        return Optional.of(new TipDto(component(), msg, gain));
    }
}

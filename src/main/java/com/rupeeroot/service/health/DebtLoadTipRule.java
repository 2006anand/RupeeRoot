package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.ComponentScoreDto;
import com.rupeeroot.dto.health.ComponentStatus;
import com.rupeeroot.dto.health.ComponentType;
import com.rupeeroot.dto.health.TipDto;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

@Component
public class DebtLoadTipRule implements TipRule {

    private final HealthScoreCalculator calculator;

    public DebtLoadTipRule(HealthScoreCalculator calculator) {
        this.calculator = calculator;
    }

    @Override
    public ComponentType component() {
        return ComponentType.DEBT_LOAD;
    }

    @Override
    public Optional<TipDto> evaluate(HealthInputs inputs, ComponentScoreDto current, int baselineTotalScore) {
        if (current.status() != ComponentStatus.OK || inputs.outstandingOwed().compareTo(BigDecimal.ZERO) <= 0) {
            return Optional.empty();
        }
        if (current.score().compareTo(HealthScoreConfig.HUNDRED) >= 0) {
            return Optional.empty();
        }

        Integer simScore = calculator.calculateBase(inputs.withOutstandingOwed(BigDecimal.ZERO)).score();
        if (simScore == null) {
            return Optional.empty();
        }

        int gain = simScore - baselineTotalScore;
        if (gain < 1) {
            return Optional.empty();
        }

        String msg = "Settle " + TipRule.formatInrWhole(inputs.outstandingOwed())
                + " in unsettled IOUs to clear debt load (+" + gain + " points)";
        return Optional.of(new TipDto(component(), msg, gain));
    }
}

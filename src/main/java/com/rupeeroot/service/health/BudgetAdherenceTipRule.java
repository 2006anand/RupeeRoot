package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.ComponentScoreDto;
import com.rupeeroot.dto.health.ComponentStatus;
import com.rupeeroot.dto.health.ComponentType;
import com.rupeeroot.dto.health.TipDto;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class BudgetAdherenceTipRule implements TipRule {

    private final HealthScoreCalculator calculator;

    public BudgetAdherenceTipRule(HealthScoreCalculator calculator) {
        this.calculator = calculator;
    }

    @Override
    public ComponentType component() {
        return ComponentType.BUDGET_ADHERENCE;
    }

    @Override
    public Optional<TipDto> evaluate(HealthInputs inputs, ComponentScoreDto current, int baselineTotalScore) {
        if (current.status() != ComponentStatus.OK || inputs.budgets() == null || inputs.budgets().isEmpty()) {
            return Optional.empty();
        }
        if (current.score().compareTo(HealthScoreConfig.HUNDRED) >= 0) {
            return Optional.empty();
        }

        Optional<HealthInputs.BudgetUtilization> worstOpt = inputs.budgets().stream()
                .filter(b -> b.spentAmount().compareTo(b.limitAmount()) > 0)
                .max(Comparator.comparing(b -> b.spentAmount().subtract(b.limitAmount())));
        if (worstOpt.isEmpty()) {
            return Optional.empty();
        }

        HealthInputs.BudgetUtilization worst = worstOpt.get();
        BigDecimal overspend = worst.spentAmount().subtract(worst.limitAmount()).setScale(0, RoundingMode.CEILING);

        List<HealthInputs.BudgetUtilization> nextBudgets = inputs.budgets().stream()
                .map(b -> b.category().equals(worst.category())
                        ? new HealthInputs.BudgetUtilization(b.category(), b.limitAmount(), b.limitAmount())
                        : b)
                .toList();

        Integer simScore = calculator.calculateBase(inputs.withBudgets(nextBudgets)).score();
        if (simScore == null) {
            return Optional.empty();
        }

        int gain = simScore - baselineTotalScore;
        if (gain < 1) {
            return Optional.empty();
        }

        String msg = "Cut " + worst.category() + " spending by " + TipRule.formatInrWhole(overspend)
                + " a month to stay within budget (+" + gain + " points)";
        return Optional.of(new TipDto(component(), msg, gain));
    }
}

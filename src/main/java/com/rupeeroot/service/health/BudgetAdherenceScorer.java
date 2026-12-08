package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.ComponentScoreDto;
import com.rupeeroot.dto.health.ComponentStatus;
import com.rupeeroot.dto.health.ComponentType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class BudgetAdherenceScorer implements ComponentScorer {

    @Override
    public ComponentType type() {
        return ComponentType.BUDGET_ADHERENCE;
    }

    @Override
    public ComponentScoreDto score(HealthInputs inputs) {
        List<HealthInputs.BudgetUtilization> budgets = inputs.budgets();
        if (budgets == null || budgets.isEmpty()) {
            return new ComponentScoreDto(
                    type(),
                    null,
                    HealthScoreConfig.ZERO,
                    ComponentStatus.NO_DATA,
                    "No budgets configured for the last full month"
            );
        }

        BigDecimal totalBudgetScore = BigDecimal.ZERO;
        int withinLimitCount = 0;

        for (HealthInputs.BudgetUtilization b : budgets) {
            BigDecimal limit = b.limitAmount();
            BigDecimal spent = b.spentAmount() != null ? b.spentAmount() : BigDecimal.ZERO;

            BigDecimal singleScore;
            if (limit == null || limit.compareTo(BigDecimal.ZERO) <= 0) {
                singleScore = HealthScoreConfig.ZERO;
            } else {
                BigDecimal util = spent.divide(limit, 6, RoundingMode.HALF_UP);
                if (util.compareTo(BigDecimal.ONE) <= 0) {
                    singleScore = HealthScoreConfig.HUNDRED;
                    withinLimitCount++;
                } else {
                    BigDecimal penalty = util.subtract(BigDecimal.ONE)
                            .multiply(HealthScoreConfig.BUDGET_OVER_PENALTY_FACTOR);
                    singleScore = SavingsRateScorer.clampScore(HealthScoreConfig.HUNDRED.subtract(penalty));
                }
            }
            totalBudgetScore = totalBudgetScore.add(singleScore);
        }

        BigDecimal avgScore = totalBudgetScore
                .divide(BigDecimal.valueOf(budgets.size()), 2, RoundingMode.HALF_UP);

        String detail = withinLimitCount + " of " + budgets.size() + " budgets within limit last month";
        return new ComponentScoreDto(
                type(),
                avgScore,
                HealthScoreConfig.BASE_WEIGHTS.get(type()).setScale(2, RoundingMode.HALF_UP),
                ComponentStatus.OK,
                detail
        );
    }
}

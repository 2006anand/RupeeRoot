package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.ComponentScoreDto;
import com.rupeeroot.dto.health.ComponentStatus;
import com.rupeeroot.dto.health.ComponentType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class DebtLoadScorer implements ComponentScorer {

    @Override
    public ComponentType type() {
        return ComponentType.DEBT_LOAD;
    }

    @Override
    public ComponentScoreDto score(HealthInputs inputs) {
        BigDecimal income = inputs.avgMonthlyIncome();
        if (income.compareTo(BigDecimal.ZERO) <= 0) {
            return new ComponentScoreDto(
                    type(),
                    null,
                    HealthScoreConfig.ZERO,
                    ComponentStatus.NO_DATA,
                    "No monthly income recorded to evaluate debt ratio"
            );
        }

        BigDecimal owed = inputs.outstandingOwed() != null ? inputs.outstandingOwed() : BigDecimal.ZERO;
        BigDecimal ratio = owed.divide(income, 6, RoundingMode.HALF_UP);
        BigDecimal raw = BigDecimal.ONE.subtract(ratio).multiply(HealthScoreConfig.HUNDRED);
        BigDecimal score = SavingsRateScorer.clampScore(raw);

        BigDecimal pctRatio = ratio.multiply(HealthScoreConfig.HUNDRED).setScale(2, RoundingMode.HALF_UP);
        String detail = "Unsettled IOUs: ₹" + owed.setScale(2, RoundingMode.HALF_UP)
                + " (" + pctRatio + "% of avg monthly income)";
        return new ComponentScoreDto(
                type(),
                score,
                HealthScoreConfig.BASE_WEIGHTS.get(type()).setScale(2, RoundingMode.HALF_UP),
                ComponentStatus.OK,
                detail
        );
    }
}

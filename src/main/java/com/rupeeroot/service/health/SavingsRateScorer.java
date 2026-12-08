package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.ComponentScoreDto;
import com.rupeeroot.dto.health.ComponentStatus;
import com.rupeeroot.dto.health.ComponentType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class SavingsRateScorer implements ComponentScorer {

    @Override
    public ComponentType type() {
        return ComponentType.SAVINGS_RATE;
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
                    "No monthly income recorded in the lookback window"
            );
        }

        BigDecimal savings = inputs.avgMonthlySavings();
        BigDecimal rate = savings.divide(income, 6, RoundingMode.HALF_UP);
        BigDecimal pctRate = rate.multiply(HealthScoreConfig.HUNDRED).setScale(2, RoundingMode.HALF_UP);

        BigDecimal score;
        if (rate.compareTo(BigDecimal.ZERO) <= 0) {
            score = HealthScoreConfig.ZERO;
        } else {
            BigDecimal raw = rate.divide(HealthScoreConfig.TARGET_SAVINGS_RATE, 6, RoundingMode.HALF_UP)
                    .multiply(HealthScoreConfig.HUNDRED);
            score = clampScore(raw);
        }

        String detail = "Savings rate: " + pctRate + "% (target: 20.00%)";
        return new ComponentScoreDto(
                type(),
                score,
                HealthScoreConfig.BASE_WEIGHTS.get(type()).setScale(2, RoundingMode.HALF_UP),
                ComponentStatus.OK,
                detail
        );
    }

    static BigDecimal clampScore(BigDecimal raw) {
        if (raw.compareTo(BigDecimal.ZERO) < 0) {
            return HealthScoreConfig.ZERO;
        }
        if (raw.compareTo(HealthScoreConfig.HUNDRED) > 0) {
            return HealthScoreConfig.HUNDRED;
        }
        return raw.setScale(2, RoundingMode.HALF_UP);
    }
}

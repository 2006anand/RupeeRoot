package com.rupeeroot.service.health;

import com.rupeeroot.dto.health.ComponentScoreDto;
import com.rupeeroot.dto.health.ComponentStatus;
import com.rupeeroot.dto.health.ComponentType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class EmergencyFundScorer implements ComponentScorer {

    @Override
    public ComponentType type() {
        return ComponentType.EMERGENCY_FUND;
    }

    @Override
    public ComponentScoreDto score(HealthInputs inputs) {
        if (!inputs.hasEmergencyGoal()) {
            return new ComponentScoreDto(
                    type(),
                    HealthScoreConfig.ZERO,
                    HealthScoreConfig.BASE_WEIGHTS.get(type()).setScale(2, RoundingMode.HALF_UP),
                    ComponentStatus.OK,
                    "No emergency fund goal set (target: 3 months of expenses)"
            );
        }

        BigDecimal avgExpense = inputs.avgMonthlyExpense();
        BigDecimal efAmount = inputs.emergencyFundAmount();
        if (avgExpense.compareTo(BigDecimal.ZERO) <= 0) {
            if (efAmount.compareTo(BigDecimal.ZERO) <= 0) {
                return new ComponentScoreDto(
                        type(),
                        HealthScoreConfig.ZERO,
                        HealthScoreConfig.BASE_WEIGHTS.get(type()).setScale(2, RoundingMode.HALF_UP),
                        ComponentStatus.OK,
                        "₹0 saved with no monthly expenses recorded"
                );
            }
            return new ComponentScoreDto(
                    type(),
                    null,
                    HealthScoreConfig.ZERO,
                    ComponentStatus.NO_DATA,
                    "No monthly expenses recorded to measure coverage months"
            );
        }

        BigDecimal monthsCovered = efAmount.divide(avgExpense, 6, RoundingMode.HALF_UP);
        BigDecimal raw = monthsCovered.divide(HealthScoreConfig.TARGET_EMERGENCY_MONTHS, 6, RoundingMode.HALF_UP)
                .multiply(HealthScoreConfig.HUNDRED);
        BigDecimal score = SavingsRateScorer.clampScore(raw);

        BigDecimal displayMonths = monthsCovered.setScale(2, RoundingMode.HALF_UP);
        String detail = "Covers " + displayMonths + " months of expenses (target: 3.00 months)";
        return new ComponentScoreDto(
                type(),
                score,
                HealthScoreConfig.BASE_WEIGHTS.get(type()).setScale(2, RoundingMode.HALF_UP),
                ComponentStatus.OK,
                detail
        );
    }
}

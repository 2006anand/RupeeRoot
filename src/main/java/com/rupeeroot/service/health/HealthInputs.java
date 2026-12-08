package com.rupeeroot.service.health;

import java.math.BigDecimal;
import java.util.List;

public record HealthInputs(
        int fullMonthsCount,
        BigDecimal avgMonthlyIncome,
        BigDecimal avgMonthlyExpense,
        List<BudgetUtilization> budgets,
        boolean hasEmergencyGoal,
        BigDecimal emergencyFundAmount,
        BigDecimal outstandingOwed
) {
    public record BudgetUtilization(String category, BigDecimal limitAmount, BigDecimal spentAmount) {
    }

    public BigDecimal avgMonthlySavings() {
        return avgMonthlyIncome.subtract(avgMonthlyExpense);
    }

    public HealthInputs withAvgMonthlyExpense(BigDecimal nextExpense) {
        return new HealthInputs(fullMonthsCount, avgMonthlyIncome, nextExpense, budgets, hasEmergencyGoal, emergencyFundAmount, outstandingOwed);
    }

    public HealthInputs withBudgets(List<BudgetUtilization> nextBudgets) {
        return new HealthInputs(fullMonthsCount, avgMonthlyIncome, avgMonthlyExpense, nextBudgets, hasEmergencyGoal, emergencyFundAmount, outstandingOwed);
    }

    public HealthInputs withEmergencyFundAmount(BigDecimal nextAmount) {
        return new HealthInputs(fullMonthsCount, avgMonthlyIncome, avgMonthlyExpense, budgets, true, nextAmount, outstandingOwed);
    }

    public HealthInputs withOutstandingOwed(BigDecimal nextOwed) {
        return new HealthInputs(fullMonthsCount, avgMonthlyIncome, avgMonthlyExpense, budgets, hasEmergencyGoal, emergencyFundAmount, nextOwed);
    }
}

package com.rupeeroot.dto.analytics;

import com.rupeeroot.dto.budget.BudgetResponse;

import java.util.List;

public record AnalyticsTrendsDto(
        List<WeeklySpendDto> weeklySpending,
        List<BudgetResponse> budgets
) {
}

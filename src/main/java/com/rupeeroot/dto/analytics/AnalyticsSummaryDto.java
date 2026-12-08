package com.rupeeroot.dto.analytics;

import java.math.BigDecimal;

public record AnalyticsSummaryDto(
        BigDecimal totalBalance,
        BigDecimal totalIncome,
        BigDecimal totalExpenses,
        BigDecimal monthlyIncome,
        BigDecimal monthlyExpenses,
        BigDecimal monthlySavings,
        BigDecimal filteredIncome,
        BigDecimal filteredExpenses,
        BigDecimal filteredSavings,
        BigDecimal savingsRatePercent,
        BigDecimal dailySafeToSpend
) {
}

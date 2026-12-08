package com.rupeeroot.dto.budget;

import java.math.BigDecimal;

public record BudgetResponse(
        Long id,
        String category,
        Integer budgetMonth,
        Integer budgetYear,
        BigDecimal limitAmount,
        BigDecimal spent,
        BigDecimal remaining,
        BigDecimal utilizationPercent,
        String alertLevel
) {
}

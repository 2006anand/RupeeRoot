package com.rupeeroot.dto.analytics;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ExpenseBreakdownResponse(
        AnalyticsPeriod period,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal totalExpenses,
        List<CategoryBreakdownDto> categories
) {
}
